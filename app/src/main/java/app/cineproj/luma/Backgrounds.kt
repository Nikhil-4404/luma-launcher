package app.cineproj.luma

import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import java.io.File
import kotlin.math.roundToInt

// Keep the selected JPEG on the actual Home window between app launches. Compose
// draws the dim layer and controls over it. No extra screen-sized bitmap is needed.
private class HomeArt(private val image:Bitmap):Drawable(){
    private val paint=Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val target=RectF()
    override fun onBoundsChange(bounds:Rect){
        if(bounds.isEmpty)return
        val crop=coverCrop(image.width,image.height,bounds.width(),bounds.height(),100,50,50)
        target.set(crop.x,crop.y,crop.x+crop.width,crop.y+crop.height)
        target.offset(bounds.left.toFloat(),bounds.top.toFloat())
    }
    override fun draw(canvas:NativeCanvas)=canvas.drawBitmap(image,null,target,paint)
    override fun setAlpha(alpha:Int){paint.alpha=alpha;invalidateSelf()}
    override fun setColorFilter(filter:ColorFilter?){paint.colorFilter=filter;invalidateSelf()}
    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity()=PixelFormat.OPAQUE
}

@Composable fun HomeBackground(host:MainActivity,id:Int,version:Int):Bitmap?{
    val phone=id == -1
    val bitmap=if(phone)null else key(host,id,version){
        produceState(host.cachedArt(id,version)){
            if(value==null)value=host.art(id,version)
        }.value
    }
    val window=host.window
    DisposableEffect(window,phone,bitmap){
        if(phone){
            window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            window.addFlags(FLAG_SHOW_WALLPAPER)
        }else{
            window.clearFlags(FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(bitmap?.let(::HomeArt) ?: ColorDrawable(ink.toArgb()))
        }
        // The window owns its background until a replacement is ready or it is destroyed.
        onDispose {}
    }
    return bitmap
}

// The sample clock is preview-only. Both preview and Android use the same framing.
data class Framing(val x:Int=50,val y:Int=50,val zoom:Int=100,val dim:Int=0,val brightness:Int=0,val blur:Int=0) {
    fun draw(canvas:NativeCanvas,bitmap:Bitmap,width:Int,height:Int){
        if(width<=0 || height<=0)return
        val crop=coverCrop(bitmap.width,bitmap.height,width,height,zoom,x,y)
        val bounds=RectF(crop.x,crop.y,crop.x+crop.width,crop.y+crop.height)
        val paint=Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        if(brightness!=0){
            val gain=1f+brightness.coerceIn(-50,50)/100f
            paint.colorFilter=ColorMatrixColorFilter(floatArrayOf(
                gain,0f,0f,0f,0f, 0f,gain,0f,0f,0f, 0f,0f,gain,0f,0f, 0f,0f,0f,1f,0f))
        }
        canvas.drawBitmap(bitmap,null,bounds,paint)
        canvas.drawARGB(dim.coerceIn(0,75)*255/100,0,0,0)
    }
}

internal var Settings.lockFrame:Framing
    get()=Framing(lockX,lockY,lockZoom,lockDim,lockBrightness,lockBlur)
    set(value){
        lockX=value.x
        lockY=value.y
        lockZoom=value.zoom
        lockDim=value.dim
        lockBrightness=value.brightness
        lockBlur=value.blur
    }

internal class LockDraft(host:MainActivity){
    val options=Settings(host,host.settings)
    var photo by mutableStateOf<Bitmap?>(null)
    var target by mutableStateOf(WallpaperTarget.LOCK)
}

class WallpaperCrop(private val source:Bitmap,val frame:Framing,private val aspect:Float,private val bitmap:Bitmap=source){
    fun saveSource(file:File){
        file.outputStream().use {check(source.compress(Bitmap.CompressFormat.JPEG,95,it))}
    }
    fun render(file:File){
        val height=minOf(3200,(1440/aspect).roundToInt())
        val width=(height*aspect).roundToInt()
        val output=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        try{
            frame.draw(NativeCanvas(output),bitmap,width,height)
            file.outputStream().use { check(output.compress(Bitmap.CompressFormat.JPEG,95,it)) }
        }finally{output.recycle()}
    }
}

@Composable fun DestinationPicker(target:WallpaperTarget,allowPrivate:Boolean=false,
                                  enabled:Boolean=true,choose:(WallpaperTarget)->Unit){
    val options=WallpaperTarget.entries.filter { allowPrivate || it!=WallpaperTarget.PRIVATE }
    Column(Modifier.fillMaxWidth().padding(vertical=6.dp).selectableGroup()){
        options.chunked(if(allowPrivate)2 else 3).forEach { row->
            Row(Modifier.fillMaxWidth().padding(vertical=2.dp).background(tile,RoundedCornerShape(16.dp)).padding(4.dp)){
                row.forEach { option->
                    val selected=option==target
                    Box(Modifier.weight(1f).heightIn(min=46.dp).clip(RoundedCornerShape(13.dp))
                        .background(if(selected)MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected,enabled=enabled,role=Role.RadioButton){choose(option)}
                        .padding(horizontal=5.dp),contentAlignment=Alignment.Center){
                        LumaText(option.label,fontSize=14.sp,fit=true,maxLines=1,fontWeight=FontWeight.Medium,
                            color=if(selected)ink else Color.White)
                    }
                }
            }
        }
    }
}

fun WallpaperTarget.applyLabel()=when(this){
    WallpaperTarget.HOME -> "Apply to Home"
    WallpaperTarget.LOCK -> "Apply to lock screen"
    WallpaperTarget.BOTH -> "Apply to both"
    WallpaperTarget.PRIVATE -> "Use in Luma"
}

@Composable fun LockEditor(host:MainActivity,back:()->Unit,done:()->Unit){
    val draft=remember(host){host.lockDraft()}
    val s=draft.options
    val aspect=wallpaperAspect()
    val id=s.lockArt
    val source=if(id==PENDING_LOCK)draft.photo else wallpaperBitmap(host,id)
    val frame=s.lockFrame
    val (bitmap,ready)=softenedPreview(source,frame.blur)
    val target=draft.target
    val current=s.today()
    val busy=host.wallpaperSync.busy
    val canEdit=!busy && !host.importing
    val canApply=canEdit && ready
    val apply={
        if(canApply && source!=null && bitmap!=null)host.wallpaperSync.applyArtwork(
            id,target,crop=WallpaperCrop(source,frame,aspect,bitmap),done=done)
    }
    Column(Modifier.padding(horizontal=18.dp,vertical=10.dp)){
        PanelHeader(Page.LOCK,"Lock screen",back,canApply,apply)
        CropEditor(host,bitmap,frame,aspect,target,{if(canEdit)s.lockFrame=it},actions={
            FilledTonalButton(enabled=canEdit,onClick=host::importLock){LumaText("Choose photo")}
            if(current!=-1)TextButton(enabled=canEdit,onClick={
                s.lockArt=current
                s.resetLockCrop(s.dim)
                host.message("Home art selected. Tap Done to apply.")
            }){LumaText("Use Home art")}
            else LumaText("Choose the original Home photo to reuse it here.",fontSize=12.sp,color=subtle)
        }){
            DestinationPicker(target,enabled=canEdit){draft.target=it}
            Button(enabled=canApply,onClick=apply,
                modifier=Modifier.fillMaxWidth().padding(vertical=8.dp).heightIn(min=48.dp)){
                LumaText(if(busy)"Applying…" else target.applyLabel())
            }
            LazyRow(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                items(60,key={it}){n->
                    val shape=RoundedCornerShape(13.dp)
                    Box(Modifier.size(69.dp,109.dp).clip(shape)
                        .border(if(id==n)3.dp else 0.dp,if(id==n)MaterialTheme.colorScheme.primary else Color.Transparent,shape)
                        .clickable(enabled=canEdit,onClickLabel="Choose "+themes[n/5].name+" "+(n%5+1)){s.lockArt=n;s.resetLockCrop()}){
                        Thumb(host,n)
                    }
                }
            }
            if(host.lockFile.exists()){
                TextButton(enabled=canEdit,onClick={s.lockArt=-3;s.resetLockCrop()}){LumaText("Use last lock photo")}
            }
            CropControls(frame){if(canEdit)s.lockFrame=it}
            RemovePrivatePhotos(host,-3,done)
        }
    }
}
