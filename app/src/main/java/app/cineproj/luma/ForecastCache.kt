package app.cineproj.luma

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.EmptyCoroutineContext
import java.net.HttpURLConnection
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import org.json.JSONObject

enum class WeatherCondition(val glyph:String,val label:String){
    SUN("sun","Clear"), NIGHT("moon","Clear night"), CLOUD("cloud","Cloudy"),
    FOG("fog","Fog"), RAIN("rain","Rain"), SNOW("snow","Snow"), STORM("storm","Thunderstorm")
}

// Open-Meteo WMO codes. Never imply clear skies for an unavailable condition.
fun weatherCondition(code:Int,day:Int):WeatherCondition?=when(code){
    0,1 -> when(day){1->WeatherCondition.SUN;0->WeatherCondition.NIGHT;else->null}
    2,3 -> WeatherCondition.CLOUD
    45,48 -> WeatherCondition.FOG
    51,53,55,56,57,61,63,65,66,67,80,81,82 -> WeatherCondition.RAIN
    71,73,75,77,85,86 -> WeatherCondition.SNOW
    95,96,97,99 -> WeatherCondition.STORM
    else -> null
}

data class HourForecast(val time:LocalDateTime,val degrees:Double?,val probability:Int?,val condition:WeatherCondition?)
data class DayForecast(val date:LocalDate,val low:Double?,val high:Double?,val probability:Int?,val condition:WeatherCondition?)
data class Forecast(val city:String,val degrees:Double,val days:List<DayForecast>,val condition:WeatherCondition?=null,
    val observed:LocalDateTime?=null,val humidity:Int?=null,val wind:Double?=null,
    val hours:List<HourForecast> = emptyList(),val zone:ZoneId?=null,val stale:Boolean=false,
    val refreshed:LocalDateTime?=null)

// Keep the original metric precision so changing units never needs a new request.
internal fun displayTemperature(celsius:Double,fahrenheit:Boolean)=
    (if(fahrenheit)celsius*1.8+32 else celsius).roundToInt()
internal fun displayWind(kmh:Double,mph:Boolean)=
    (if(mph)kmh/1.609344 else kmh).roundToInt()

private fun Double.bounded(range:IntRange)=takeIf {it>=range.first && it<=range.last}

internal fun weatherReading(value:Double,range:IntRange):Int?=
    value.bounded(range)?.roundToInt()

internal fun nextWeatherHours(now:LocalDateTime,count:Int,stamp:(Int)->String):List<Pair<Int,LocalDateTime>>{
    require(count in 24..192)
    return (0 until count).asSequence().map {i->i to LocalDateTime.parse(stamp(i))}
        .filter {it.second>now}.take(24).toList().also {require(it.size==24)}
}

// Open-Meteo timestamps use the requested city's wall clock, including fractional UTC offsets.
internal fun readForecast(city:String,data:JSONObject):Forecast{
    val zone=runCatching { ZoneId.of(data.getString("timezone")) }
        .getOrElse {ZoneOffset.ofTotalSeconds(data.getInt("utc_offset_seconds"))}
    val now=LocalDateTime.now(zone)
    val current=data.getJSONObject("current")
    val observed=LocalDateTime.parse(current.getString("time"))
    val hourly=data.getJSONObject("hourly")
    val daily=data.getJSONObject("daily")
    fun JSONObject.at(name:String,i:Int,range:IntRange)=
        weatherReading(optJSONArray(name)?.optDouble(i) ?: Double.NaN,range)
    fun JSONObject.temperature(name:String,i:Int)=optJSONArray(name)?.optDouble(i)?.bounded(-120..80)
    val times=hourly.getJSONArray("time")
    val hours=nextWeatherHours(now,times.length(),times::getString).map {(i,time)->
        HourForecast(time,hourly.temperature("temperature_2m",i),hourly.at("precipitation_probability",i,0..100),
            weatherCondition(hourly.at("weather_code",i,0..99) ?: -1,hourly.at("is_day",i,0..1) ?: -1))
    }
    val dates=daily.getJSONArray("time")
    val days=(0..6).map {i->
        DayForecast(LocalDate.parse(dates.getString(i)),daily.temperature("temperature_2m_min",i),
            daily.temperature("temperature_2m_max",i),daily.at("precipitation_probability_max",i,0..100),
            weatherCondition(daily.at("weather_code",i,0..99) ?: -1,1))
    }
    require(days.withIndex().all{(i,d)->d.date==now.toLocalDate().plusDays(i.toLong())})
    return Forecast(city,requireNotNull(current.getDouble("temperature_2m").bounded(-120..80)),days,
        weatherCondition(current.optInt("weather_code",-1),current.optInt("is_day",-1)),observed,
        weatherReading(current.optDouble("relative_humidity_2m"),0..100),
        current.optDouble("wind_speed_10m").bounded(0..600),hours,zone,refreshed=now)
}

internal fun untilNextHour(now:LocalDateTime):Long=
    Duration.between(now,now.plusHours(1).truncatedTo(ChronoUnit.HOURS)).toMillis().coerceAtLeast(60_000L)

private const val MAX_AGE=120*60_000L

internal fun forecastLifetime(observed:LocalDateTime,now:ZonedDateTime):Long{
    if(observed.toLocalDate()!=now.toLocalDate())return 0
    val age=Duration.between(ZonedDateTime.ofLocal(observed,now.zone,now.offset),now).toMillis()
    if(age< -15*60_000L)return 0
    val midnight=now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    return minOf(MAX_AGE-age.coerceAtLeast(0),Duration.between(now,midnight).toMillis()).coerceAtLeast(0)
}

internal data class WeatherPlace(val id:Int,val name:String,val region:String,val latitude:Double,val longitude:Double){
    val label get()=listOf(name,region).filter {it.isNotBlank()}.joinToString(", ")
    fun valid()=id>0 && name.isNotBlank() && latitude in -90.0..90.0 && longitude in -180.0..180.0
}

// Previous releases stored only the query. A chosen ID must never drift to another match.
internal fun resolvePlace(id:Int,search:()->List<WeatherPlace>,byId:(Int)->WeatherPlace?)=when {
    id==0 -> search().firstOrNull()
    id>0 -> byId(id)?.takeIf {it.id==id && it.valid()}
    else -> null
}

// One grant shared by Home and Preview. Re-enabling the same city creates a new grant.
internal class WeatherSession(val city:String,val placeId:Int=0,private var point:WeatherPlace?=null){
    val selectedName get()=if(placeId>0)point?.name else null
    fun location():WeatherPlace = point ?: requireNotNull(resolvePlace(placeId,::findCities,::placeById)).also {point=it}
    val cache=ForecastCache(android.os.SystemClock::elapsedRealtime){forecast()}
    @Volatile private var revoked=false
    @Volatile private var active:HttpURLConnection?=null

    fun revoke(){
        revoked=true
        cache.clear()
        // Some Android transports block in disconnect. Never wait for them on Home.
        val conn=active ?: return
        Dispatchers.IO.dispatch(EmptyCoroutineContext){runCatching {conn.disconnect()}}
    }

    // The cache mutex serializes both steps. Register before the final grant check
    // so revocation either stops this step or sees its connection.
    internal fun <T> withConnection(conn:HttpURLConnection,read:()->T):T{
        active=conn
        try{
            check(!revoked)
            val result=read()
            check(!revoked)
            return result
        }finally{
            active=null
            conn.disconnect()
        }
    }
}

// One city, process memory only. Home and Preview share requests. Callers use
// the main thread for state and supply a monotonic clock for expiration.
class ForecastCache(private val now:()->Long,private val fetch:(String)->Forecast) {
    data class Result(val city:String,val forecast:Forecast?,val expires:Long,val validUntil:Long)
    private var cached:Result?=null
    private var generation=0
    private val lock=Mutex()

    fun clear(){
        generation++
        cached=null
    }

    fun invalidate(){
        generation++
        cached=cached?.copy(expires=0)
    }

    fun current(city:String):Forecast?{
        val entry=cached?.takeIf{it.city==city && it.validUntil>now()} ?: return null
        val value=entry.forecast ?: return null
        if(value.zone!=null && value.observed!=null &&
            forecastLifetime(value.observed,ZonedDateTime.now(value.zone))==0L)return null
        return value
    }

    suspend fun get(city:String):Result=lock.withLock {
        require(city.isNotBlank())
        if(cached?.city!=city)clear()
        val previous=cached
        if(previous!=null && previous.expires>now() &&
            (previous.forecast==null || current(city)!=null))return@withLock previous
        val request=generation
        val value=withContext(Dispatchers.IO){runCatching {fetch(city)}.getOrNull()}
        val stamp=now()
        if(request!=generation)return@withLock Result(city,null,stamp,stamp)
        val local=value?.zone?.let {ZonedDateTime.now(it)}
        val lifetime=if(local!=null && value?.observed!=null)forecastLifetime(value.observed,local) else MAX_AGE
        val result=if(value!=null && lifetime>0){
            val period=if(local!=null)untilNextHour(local.toLocalDateTime()) else MAX_AGE
            Result(city,value,stamp+minOf(period,lifetime),stamp+lifetime)
        }else{
            // Retrying must never extend the lifetime of the last good observation.
            val old=current(city)
            val retry=if(previous==null || previous.forecast?.stale==false)60_000L else 15*60_000L
            if(old==null || previous==null)Result(city,null,stamp+retry,0)
            else{
                val at=old.zone?.let {LocalDateTime.now(it)}
                val hours=if(at==null)old.hours else old.hours.filter{it.time>at}
                Result(city,old.copy(stale=true,hours=hours),minOf(stamp+retry,previous.validUntil),previous.validUntil)
            }
        }
        result.also {cached=it}
    }
}
