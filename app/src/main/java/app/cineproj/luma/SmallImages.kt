package app.cineproj.luma

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Cache and generation are owned by the UI thread. A key always goes through the
// same lane, so Home and the drawer can share one decode even on a cache miss.
class SmallImages<K:Any>(megabytes:Int,private val load:(K)->Bitmap?) {
    private val cache=object:LruCache<K,ImageBitmap>(megabytes*1024*1024){
        override fun sizeOf(key:K,value:ImageBitmap)=value.width*value.height*4
    }
    private val lanes=Array(3){Mutex()}
    private var revision by mutableIntStateOf(0)
    private var trims=0

    @Composable fun image(id:K,resumeAt:Long=0L):ImageBitmap? {
        val version=revision
        return key(id,version){
            val hit=remember {cache.get(id)}
            hit ?: produceState<ImageBitmap?>(null){
                // Lazy rows that disappear during a fast jump cancel before decoding.
                if(resumeAt>0L)delay(resumeAt-android.os.SystemClock.uptimeMillis())
                val lane=lanes[Math.floorMod(id.hashCode(),lanes.size)]
                val generation=trims
                value=lane.withLock {
                    if(version!=revision)return@withLock null
                    cache.get(id) ?: withContext(Dispatchers.IO) {
                        runCatching {load(id)?.asImageBitmap()}.getOrNull()
                    }?.takeIf {version==revision}?.also {
                        if(trims==generation)cache.put(id,it)
                    }
                }
            }.value
        }
    }

    fun invalidate(changed:(K)->Boolean){
        cache.snapshot().keys.filter(changed).forEach {cache.remove(it)}
        revision++
    }

    fun trim(){
        trims++
        cache.evictAll()
    }
}
