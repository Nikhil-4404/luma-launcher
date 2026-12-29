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
        notice=reason
    }

    // Called only for an explicit wallpaper choice, enabling sync or Match Home now.
    fun applySelection(id:Int){
        if(!s.syncAndroidHome || id==-1){disconnect();return}
        submit(id,null)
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
        }else if(s.rotate && !matched(id)){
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
                val result=withContext(Dispatchers.IO){
                    runCatching { write(id,target,expected,crop) }.getOrNull()
                }
                if(ticket!=revision)return@withLock
                busy=false
                if(result==null){
                    if(done==null)disconnect("Could not confirm Android Home. Tap Match Home now to retry.")
                    Toast.makeText(app,"Could not confirm the wallpaper change. Check your phone’s wallpaper settings.",Toast.LENGTH_LONG).show()
                    return@withLock
                }
                val (selected,receipt)=result
                if(id==PICKED_PHOTO){
                    if(selected==-3)s.lockPhotoVersion++ else s.photoVersion++
                }
                if(crop!=null && selected==CROPPED_HOME && target!=WallpaperTarget.LOCK)s.cropVersion++
                if(target==WallpaperTarget.LOCK || target==WallpaperTarget.BOTH){
                    if(crop==null){
                        s.lockArt=selected
                        s.resetLockCrop()
                    }else{
                        if(id==PENDING_LOCK)s.lockPhotoVersion++
                        s.lockArt=checkNotNull(lockSourceAfterCrop(id,target))
                        // Both replaced the source when editing the existing Home crop.
                        if(id==CROPPED_HOME && target==WallpaperTarget.BOTH)s.resetLockCrop()
                        else {
                            s.lockX=crop.frame.x
                            s.lockY=crop.frame.y
                            s.lockZoom=crop.frame.zoom
                            s.lockDim=crop.frame.dim
                        }
                    }
                }
                if(target!=WallpaperTarget.LOCK){
                    if(done!=null){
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

    private suspend fun write(id:Int,target:WallpaperTarget,expected:Int?,crop:WallpaperCrop?):Pair<Int,Int>{
        val temp=if(crop!=null)File(app.cacheDir,"wallpaper-crop.jpg") else null
        val pending=if(id==PENDING_LOCK && lockSourceAfterCrop(id,target)!=null)
            File(app.filesDir,"lock-pending.jpg") else null
        try{
            if(pending!=null)requireNotNull(crop).saveSource(pending)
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
            val selected=when{
                temp!=null && target!=WallpaperTarget.LOCK -> {
                    check(temp.renameTo(File(app.filesDir,"home-crop.jpg")))
                    CROPPED_HOME
                }
                id==PICKED_PHOTO -> {
                    val lockOnly=target==WallpaperTarget.LOCK
                    val output=File(app.filesDir,if(lockOnly)"lock.jpg" else "photo.jpg")
                    check(File(app.cacheDir,"picked.jpg").renameTo(output))
                    if(lockOnly)-3 else -2
                }
                else -> id
            }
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
