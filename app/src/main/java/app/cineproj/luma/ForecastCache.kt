package app.cineproj.luma

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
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

data class HourForecast(val time:LocalDateTime,val degrees:Int?,val probability:Int?,val condition:WeatherCondition?)
data class DayForecast(val date:LocalDate,val low:Int?,val high:Int?,val probability:Int?,val condition:WeatherCondition?)
data class Forecast(val city:String,val degrees:Int,val days:List<DayForecast>,val condition:WeatherCondition?=null,
    val observed:LocalDateTime?=null,val humidity:Int?=null,val wind:Int?=null,
    val hours:List<HourForecast> = emptyList(),val zone:ZoneId?=null)

internal fun weatherReading(value:Double,range:IntRange):Int?=
    value.takeIf {it>=range.first && it<=range.last}?.roundToInt()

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
    val times=hourly.getJSONArray("time")
    val hours=nextWeatherHours(now,times.length(),times::getString).map {(i,time)->
        HourForecast(time,hourly.at("temperature_2m",i,-120..80),hourly.at("precipitation_probability",i,0..100),
            weatherCondition(hourly.at("weather_code",i,0..99) ?: -1,hourly.at("is_day",i,0..1) ?: -1))
    }
    val dates=daily.getJSONArray("time")
    val days=(0..6).map {i->
        DayForecast(LocalDate.parse(dates.getString(i)),daily.at("temperature_2m_min",i,-120..80),
            daily.at("temperature_2m_max",i,-120..80),daily.at("precipitation_probability_max",i,0..100),
            weatherCondition(daily.at("weather_code",i,0..99) ?: -1,1))
    }
    require(days.first().date==now.toLocalDate())
    return Forecast(city,requireNotNull(weatherReading(current.getDouble("temperature_2m"),-120..80)),days,
        weatherCondition(current.optInt("weather_code",-1),current.optInt("is_day",-1)),observed,
        weatherReading(current.optDouble("relative_humidity_2m"),0..100),
        weatherReading(current.optDouble("wind_speed_10m"),0..600),hours,zone)
}

internal fun untilNextHour(now:LocalDateTime):Long=
    Duration.between(now,now.plusHours(1).truncatedTo(ChronoUnit.HOURS)).toMillis().coerceAtLeast(60_000L)

// One city, process memory only. Home and Preview share requests. Callers use
// the main thread for state and supply a monotonic clock for expiration.
class ForecastCache(private val now:()->Long,private val fetch:(String)->Forecast) {
    data class Result(val city:String,val forecast:Forecast?,val expires:Long)
    private var cached:Result?=null
    private var generation=0
    private val lock=Mutex()

    fun clear(){
        generation++
        cached=null
    }

    suspend fun get(city:String):Result=lock.withLock {
        require(city.isNotBlank())
        cached?.takeIf {it.city==city && it.expires>now()}?.let {return@withLock it}
        val request=generation
        val value=withContext(Dispatchers.IO){runCatching {fetch(city)}.getOrNull()}
        val lifetime=when{
            value==null -> 15*60_000L
            value.zone==null -> 120*60_000L
            else -> untilNextHour(LocalDateTime.now(value.zone))
        }
        Result(city,value,now()+lifetime).also {if(request==generation)cached=it}
    }
}
