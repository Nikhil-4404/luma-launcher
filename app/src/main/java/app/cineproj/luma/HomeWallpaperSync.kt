package app.cineproj.luma

import android.app.WallpaperManager
import android.app.WallpaperManager.FLAG_SYSTEM
import android.app.WallpaperManager.FLAG_LOCK
import android.widget.Toast
import androidx.compose.runtime.*
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Home and Preview share one writer. A switch of activity must not start another
// write or abandon the verification of a write Android has already accepted.
class HomeWallpaperSync(private val app:LumaApplication){
    private val s get()=app.options
    private val manager by lazy { WallpaperManager.getInstance(app) }
    private val scope=MainScope()
    private val gate=Mutex()
    // A confirmed Apply might still be consuming the picked file when Home is pressed.
    fun discardPickerFile(){
        scope.launch(start=CoroutineStart.UNDISPATCHED){
            gate.withLock { File(app.cacheDir,"picked.jpg").delete() }
        }
    }
    private var revision=0
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf("")
        private set

    private fun source(id:Int)=when(id){
        -2 -> "photo/${s.photoVersion}"
        CROPPED_HOME -> "crop/${s.cropVersion}"
        else -> "catalog/$PHOTO_CATALOG/$id"
    }
    private fun homeId()=runCatching { manager.getWallpaperId(FLAG_SYSTEM) }.getOrNull()

    fun matched(id:Int)=id!=-1 && s.syncAndroidHome && s.linkedHomeId>0 && s.linkedArtwork==source(id)

    fun disconnect(reason:String=""){
        revision++
        busy=false
        s.linkedHomeId=0
        s.linkedArtwork=""
        s.rotationReturn=""
        notice=reason
    }

    fun matchHome(){
        if(busy)return
        val id=s.today()
        if(s.syncAndroidHome && id!=-1)submit(id,null)
    }

    fun setRotation(enabled:Boolean){
        if(busy || s.rotate==enabled)return
        // Only an already linked version may return after a rotation. Matching
        // a bundled slide never grants access to the underlying personal photo.
        val original=source(s.wall)
        val linked=s.syncAndroidHome && s.linkedHomeId>0
        val allowed=rotationCanWrite(enabled,linked,original,s.linkedArtwork,s.rotationReturn)
        s.rotationReturn=if(enabled && allowed)original else ""
        s.rotate=enabled
        val id=s.today()
        if(!allowed || id==-1)disconnect()
        else if(!matched(id))submit(id,s.linkedHomeId)
    }

    // A resume can verify a link or advance an established daily rotation.
    // An install, appearance restore or external wallpaper change cannot start a link.
    suspend fun refresh(id:Int){
        val expected=s.linkedHomeId
        if(busy || !s.syncAndroidHome || expected<=0 || id==-1)return
        val seen=revision
        val current=withContext(Dispatchers.IO){homeId()}
        if(seen!=revision || busy)return
        if(current!=expected){
            disconnect("Android Home changed or could not be checked. Tap Match Home now to reconnect.")
        }else if(s.rotate && id>=0 && id==s.today() && !matched(id)){
            submit(id,expected)
        }
    }

    private fun submit(id:Int,expected:Int?){
        enqueue(id,WallpaperTarget.HOME,expected=expected)
    }

    fun applyArtwork(id:Int,target:WallpaperTarget,crop:WallpaperCrop?=null,
                     theme:Int?=null,paired:Boolean=false,done:()->Unit){
        if(busy)return
        enqueue(id,target,crop=crop,theme=theme,paired=paired,done=done)
    }

    // A manual change is committed to Luma only after Android confirms its destination.
    // Background Home matching never changes the theme, rotation, or lock selection.
    private fun enqueue(id:Int,target:WallpaperTarget,expected:Int?=null,crop:WallpaperCrop?=null,
                        theme:Int?=null,paired:Boolean=false,done:(()->Unit)?=null){
        val ticket=++revision
        busy=true
        notice=""
        scope.launch {
            gate.withLock {
                if(ticket!=revision)return@withLock
                val copy=lockCopy(id,target,crop!=null,s.lockArt)
                val result=withContext(Dispatchers.IO){
                    runCatching { write(id,target,expected,crop,copy) }.getOrNull()
                }
                if(ticket!=revision)return@withLock
                busy=false
                if(result==null){
                    if(done==null)disconnect("Could not confirm Android Home. Tap Match Home now to retry.")
                    Toast.makeText(app,"Could not confirm the wallpaper change. Check your phone’s wallpaper settings.",Toast.LENGTH_LONG).show()
                    return@withLock
                }
                val (selected,receipt)=result
                if(id==PICKED_PHOTO && target!=WallpaperTarget.LOCK)s.photoVersion++
                if(copy!=null){
                    s.lockPhotoVersion++
                    s.lockArt=-3
                }
                if(crop!=null && selected==CROPPED_HOME && target!=WallpaperTarget.LOCK)s.cropVersion++
                if(target==WallpaperTarget.LOCK || target==WallpaperTarget.BOTH){
                    s.lockArt=checkNotNull(lockSourceAfterCrop(id,target))
                    s.lockFrame=crop?.frame ?: Framing()
                }
                if(target!=WallpaperTarget.LOCK){
                    if(done!=null){
                        s.rotationReturn=""
                        if(theme!=null)s.preset(theme,selected,paired)
                        else{
                            s.wall=selected
                            s.rotate=false
                            if(crop!=null)s.dim=0 // Dimming is already in the rendered JPEG.
                        }
                    }
                    if(target==WallpaperTarget.PRIVATE || !s.syncAndroidHome){
                        s.linkedHomeId=0
                        s.linkedArtwork=""
                    }else{
                        s.linkedArtwork=source(selected)
                        s.linkedHomeId=receipt
                    }
                }
                if(done!=null){
                    val message=when(target){
                        WallpaperTarget.HOME -> "Home wallpaper updated"
                        WallpaperTarget.LOCK -> "Lock screen wallpaper updated"
                        WallpaperTarget.BOTH -> "Home and lock wallpapers updated"
                        WallpaperTarget.PRIVATE -> "Luma wallpaper updated"
                    }
                    Toast.makeText(app,message,Toast.LENGTH_SHORT).show()
                    done()
                }
            }
        }
    }

    private suspend fun write(id:Int,target:WallpaperTarget,expected:Int?,crop:WallpaperCrop?,copy:Int?):Pair<Int,Int>{
        val temp=if(crop!=null)File(app.cacheDir,"wallpaper-crop.jpg") else null
        val pending=if(copy!=null)File(app.filesDir,"lock-pending.jpg") else null
        try{
            if(pending!=null){
                if(copy==PENDING_LOCK)requireNotNull(crop).saveSource(pending)
                else app.openWallpaper(checkNotNull(copy)).use {input->pending.outputStream().use {input.copyTo(it)}}
            }
            if(temp!=null)requireNotNull(crop).render(temp)
            var receipt=0
            if(target!=WallpaperTarget.PRIVATE){
                check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed)
                if(expected!=null)check(homeId()==expected)
                val flags=when(target){
                    WallpaperTarget.HOME -> FLAG_SYSTEM
                    WallpaperTarget.LOCK -> FLAG_LOCK
                    WallpaperTarget.BOTH -> FLAG_SYSTEM or FLAG_LOCK
                    WallpaperTarget.PRIVATE -> error("Local selection")
                }
                val input=temp?.inputStream() ?: app.openWallpaper(id)
                receipt=input.use { manager.setStream(it,null,false,flags) }
                check(receipt>0)
                check(confirm(target,receipt))
            }
            val original=if(id==PICKED_PHOTO && target!=WallpaperTarget.LOCK){
                check(File(app.cacheDir,"picked.jpg").renameTo(File(app.filesDir,"photo.jpg")))
                -2
            }else id
            val selected=if(temp!=null && target!=WallpaperTarget.LOCK){
                check(temp.renameTo(File(app.filesDir,"home-crop.jpg")))
                CROPPED_HOME
            }else original
            if(pending!=null)check(pending.renameTo(File(app.filesDir,"lock.jpg")))
            return selected to receipt
        }finally{
            temp?.delete()
            pending?.delete()
        }
    }

    private suspend fun confirm(target:WallpaperTarget,receipt:Int):Boolean {
        for(wait in listOf(0L,100L,250L,500L,1000L)){
            delay(wait)
            val home=if(target==WallpaperTarget.LOCK)null else homeId()
            val lock=if(target==WallpaperTarget.HOME)null else manager.getWallpaperId(FLAG_LOCK)
            if(wallpaperConfirmed(target,receipt,home,lock))return true
        }
        return false
    }
}

fun android.content.Context.openWallpaper(id:Int):java.io.InputStream=when(id){
    -2 -> File(filesDir,"photo.jpg").inputStream()
    -3 -> File(filesDir,"lock.jpg").inputStream()
    CROPPED_HOME -> File(filesDir,"home-crop.jpg").inputStream()
    PICKED_PHOTO -> File(cacheDir,"picked.jpg").inputStream()
    else -> assets.open("walls/$id.jpg")
}
