package app.cineproj.luma

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

import android.app.WallpaperManager
import android.app.WallpaperColors
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun Settings.today(now:LocalDateTime=LocalDateTime.now())=
    wallpaperIndex(wall,rotate,rotationSlot(now,rotationHours),favorites)
@Composable private fun previewImage(host:MainActivity,id:Int):ImageBitmap? {
    if(id==-1)return null
    if(id>=0)return host.thumbnails.image(id)
    val v=host.artVersion(id)
    val bmp by key(id,v){produceState(host.cachedArt(id,v)){if(value==null)value=host.art(id,v)}}
    return bmp?.asImageBitmap()
}
@Composable fun PreviewArt(host:MainActivity,s:Settings,dim:Int=s.dim,expandAtEnd:Boolean=false):android.graphics.Bitmap?{
    val id=s.today()
    val art=previewImage(host,id)
    if(art!=null)Image(art,null,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize())
    else if(id==-1)Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(s.settingsColor(),ink))),contentAlignment=Alignment.TopCenter){
        val space=if(expandAtEnd)Modifier.padding(end=50.dp) else Modifier
        Text("Sample background",fontSize=11.sp,lineHeight=14.sp,color=Color.White,
            modifier=space.padding(6.dp).background(ink.copy(.72f),RoundedCornerShape(10.dp))
                .padding(horizontal=8.dp,vertical=4.dp))
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=dim/100f)))
    return art?.asAndroidBitmap()
}
@Composable fun WallpaperTint(host:MainActivity,s:Settings):Color?{
    val id=s.today()
    val version=host.artVersion(id)
    val result by produceState<Color?>(null,id,version,if(id==-1)host.resume else 0){
        value=withContext(Dispatchers.IO){
            runCatching {
                val colors=if(id==-1)WallpaperManager.getInstance(host).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                else{
                    val image=if(id>=0)host.assets.open("thumbs/$id.jpg").use { BitmapFactory.decodeStream(it) }
                        else host.applicationContext.openWallpaper(id).use {
                            BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=8})
                        }
                    requireNotNull(image)
                    try{WallpaperColors.fromBitmap(image)}finally{image.recycle()}
                }
                val c=colors?.secondaryColor ?: colors?.primaryColor
                c?.let {safeTint(Color(it.toArgb()))}
            }.getOrNull()
        }
    }
    return result
}

// Draw the corresponding area of a bounded preview into the glass layer only.
// The wallpaper surface and foreground text are never blurred.
@Composable fun Frost(host:MainActivity,s:Settings,amount:Int,modifier:Modifier){
    if(amount<=0 || android.os.Build.VERSION.SDK_INT<31)return
    val art=previewImage(host,s.today()) ?:return
    val root=LocalView.current
    var origin by remember {mutableStateOf(Offset.Zero)}
    Canvas(modifier.onGloballyPositioned {origin=it.positionInRoot()}.blur(amount.dp)){
        val w=root.width.coerceAtLeast(1);val h=root.height.coerceAtLeast(1)
        val frame=coverCrop(art.width,art.height,w,h,100,50,50)
        drawImage(art,dstOffset=IntOffset((frame.x-origin.x).roundToInt(),(frame.y-origin.y).roundToInt()),
            dstSize=IntSize(frame.width.roundToInt(),frame.height.roundToInt()))
        drawRect(Color.Black.copy(alpha=s.dim/100f))
    }
}
@Composable fun Glass(host:MainActivity,s:Settings,modifier:Modifier,preview:Boolean=false,
                      shape:Shape=RoundedCornerShape(30.dp),opacity:Int=-1){
    if(opacity==0)return
    val alpha=(if(opacity<0)s.glassAlpha else opacity)/100f
    Box(modifier.clip(shape).border(1.dp,Color.White.copy(if(opacity<0).32f else alpha*.6f),shape)){
        if(!preview)Frost(host,s,s.glassBlur,Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.linearGradient(
            listOf(Color.White.copy(alpha),Color.White.copy(alpha*.46f),Color.Black.copy(if(opacity<0).075f else alpha*.34f)))))
    }
}
