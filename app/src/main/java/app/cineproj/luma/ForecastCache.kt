package app.cineproj.luma

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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
