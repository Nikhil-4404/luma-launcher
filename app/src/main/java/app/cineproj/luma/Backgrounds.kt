package app.cineproj.luma

import android.graphics.Bitmap
import android.graphics.Canvas as NativeCanvas
import android.graphics.ColorFilter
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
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
data class Framing(val x:Int,val y:Int,val zoom:Int,val dim:Int) {
    fun draw(canvas:NativeCanvas,bitmap:Bitmap,width:Int,height:Int){
        if(width<=0 || height<=0)return
        val crop=coverCrop(bitmap.width,bitmap.height,width,height,zoom,x,y)
        val bounds=RectF(crop.x,crop.y,crop.x+crop.width,crop.y+crop.height)
        val paint=Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        canvas.drawBitmap(bitmap,null,bounds,paint)
        canvas.drawARGB(dim.coerceIn(0,75)*255/100,0,0,0)
    }
}

internal class LockDraft(host:MainActivity){
    val options=Settings(host,host.settings)
    var photo by mutableStateOf<Bitmap?>(null)
    var target by mutableStateOf(WallpaperTarget.LOCK)
}

class WallpaperCrop(private val bitmap:Bitmap,val frame:Framing,private val aspect:Float){
    fun saveSource(file:File){
        file.outputStream().use {check(bitmap.compress(Bitmap.CompressFormat.JPEG,95,it))}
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
    val config=LocalConfiguration.current
    val aspect=(minOf(config.screenWidthDp,config.screenHeightDp).toFloat()/
        maxOf(config.screenWidthDp,config.screenHeightDp).coerceAtLeast(1)).coerceIn(.32f,1f)
    val id=s.lockArt
    val version=host.artVersion(id)
    val bitmap=if(id==PENDING_LOCK)draft.photo else key(id,version){
        produceState(host.cachedArt(id,version)){value=host.art(id,version)}.value
    }
    val frame=Framing(s.lockX,s.lockY,s.lockZoom,s.lockDim)
    val target=draft.target
    val current=wallpaperIndex(s.wall,s.rotate,LocalDate.now().toEpochDay(),s.favorites)
    val busy=host.wallpaperSync.busy
    val canEdit=!busy && !host.importing
    val canApply=canEdit && bitmap!=null
    val apply={
        val photo=bitmap
        if(photo!=null && canEdit)host.wallpaperSync.applyArtwork(
            id,target,crop=WallpaperCrop(photo,frame,aspect),done=done)
    }
    val number=if(android.text.format.DateFormat.is24HourFormat(host))"HH:mm" else "h:mm"
    Column(Modifier.padding(horizontal=18.dp,vertical=10.dp)){
        PanelHeader(Page.LOCK,"Lock screen",back,canApply,apply)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=16.dp)){
            Group("Apply wallpaper to")
            DestinationPicker(target,enabled=canEdit){draft.target=it}
            Row(Modifier.fillMaxWidth().padding(top=14.dp),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.weight(1f).heightIn(max=350.dp).aspectRatio(aspect)
                    .clip(RoundedCornerShape(18.dp)).background(tile),contentAlignment=Alignment.TopCenter){
                    val sample=bitmap
                    if(sample!=null)Canvas(Modifier.fillMaxSize()){
                        drawIntoCanvas { frame.draw(it.nativeCanvas,sample,size.width.roundToInt(),size.height.roundToInt()) }
                    }else LumaText("Select an image",modifier=Modifier.align(Alignment.Center),fontSize=13.sp)
                    LumaText(LocalTime.now().format(DateTimeFormatter.ofPattern(number)),color=Color.White,fit=true,
                        modifier=Modifier.padding(top=27.dp),fontWeight=FontWeight.Light,fontSize=30.sp,maxLines=1)
                }
                Column(Modifier.weight(1.14f).padding(start=10.dp)){
                    LumaText("Wallpaper preview",fontSize=15.sp,color=MaterialTheme.colorScheme.primary)
                    LumaText("Choose an image, then tap Done to apply it. The clock is a preview.",
                        color=subtle,fontSize=13.sp,lineHeight=18.sp,modifier=Modifier.padding(vertical=9.dp))
                    FilledTonalButton(enabled=canEdit,onClick=host::importLock){LumaText("Choose photo")}
                    if(current!=-1)TextButton(enabled=canEdit,onClick={
                        s.lockArt=current
                        s.resetLockCrop(s.dim)
                        host.message("Home art selected. Tap Done to apply.")
                    }){LumaText("Use Home art")}
                    else LumaText("Choose the original Home photo to reuse it here.",fontSize=12.sp,color=subtle)
                }
            }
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
            Scale("Dim wallpaper",s.lockDim,0..75,"%"){s.lockDim=it}
            Scale("Zoom",s.lockZoom,100..200,"%"){s.lockZoom=it}
            Scale("Horizontal crop",s.lockX,0..100,"%"){s.lockX=it}
            Scale("Vertical crop",s.lockY,0..100,"%"){s.lockY=it}
            Action("Reset crop and dimming"){s.resetLockCrop()}
            RemovePrivatePhotos(host,-3,done)
        }
    }
}
