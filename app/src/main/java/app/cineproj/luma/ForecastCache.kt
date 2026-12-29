package app.cineproj.luma

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
        val minutes=if(value==null)15L else 120L
        Result(city,value,now()+minutes*60_000).also {if(request==generation)cached=it}
    }
}
