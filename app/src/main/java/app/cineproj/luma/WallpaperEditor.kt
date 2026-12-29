package app.cineproj.luma

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlin.math.roundToInt

// Keep the point between the fingers under the gesture as the covered image grows.
internal fun cropAxis(offset:Float,length:Float,viewport:Int,ratio:Float,focus:Float,pan:Float):Int {
    val overflow=length*ratio-viewport
    if(overflow<.5f)return 50
    return ((focus*(ratio-1)-offset*ratio-pan)*100/overflow).roundToInt().coerceIn(0,100)
}

// A sliding box blur on a bounded copy. Transposing the output makes the second pass vertical.
internal fun blurPass(input:IntArray,output:IntArray,w:Int,h:Int,radius:Int){
    val count=radius*2+1
    for(y in 0 until h){
        var r=0;var g=0;var b=0
        fun add(x:Int,sign:Int){
            val p=input[y*w+x.coerceIn(0,w-1)]
            r+=(p ushr 16 and 255)*sign
            g+=(p ushr 8 and 255)*sign
            b+=(p and 255)*sign
        }
        for(k in -radius..radius)add(k,1)
        for(x in 0 until w){
            output[x*h+y]=0xff000000.toInt() or (r/count shl 16) or (g/count shl 8) or (b/count)
            add(x-radius,-1)
            add(x+radius+1,1)
        }
    }
}

private fun softened(source:Bitmap,blur:Int):Bitmap{
    val factor=minOf(1f,820f/maxOf(source.width,source.height))
    val w=(source.width*factor).roundToInt().coerceAtLeast(1)
    val h=(source.height*factor).roundToInt().coerceAtLeast(1)
    val pixels=IntArray(w*h)
    val tmp=IntArray(w*h)
    val small=Bitmap.createScaledBitmap(source,w,h,true)
    small.getPixels(pixels,0,w,0,0,w,h)
    if(small!==source)small.recycle()
    repeat(2){
        blurPass(pixels,tmp,w,h,blur)
        blurPass(tmp,pixels,h,w,blur)
    }
    return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888)
}

@Composable internal fun wallpaperBitmap(host:MainActivity,id:Int):Bitmap?{
    val version=host.artVersion(id)
    return key(id,version){
        produceState(host.cachedArt(id,version)){if(value==null)value=host.art(id,version)}.value
    }
}

// The preview and saved crop share the same bitmap, including on Android 10.
@Composable internal fun softenedPreview(source:Bitmap?,blur:Int):Pair<Bitmap?,Boolean>{
    if(source==null || blur==0)return source to (source!=null)
    val resolved=key(source){
        produceState(0 to source,blur){
            delay(50)
            value=blur to withContext(Dispatchers.Default){softened(source,blur.coerceIn(1,24))}
        }.value
    }
    return resolved.second to (resolved.first==blur)
}

@Composable internal fun wallpaperAspect():Float{
    val size=LocalWindowInfo.current.containerSize
    return (minOf(size.width,size.height).toFloat()/maxOf(size.width,size.height).coerceAtLeast(1)).coerceIn(.32f,1f)
}

@Composable internal fun CropPreview(host:MainActivity,bitmap:Bitmap?,frame:Framing,lock:Boolean,
        aspect:Float,modifier:Modifier,change:(Framing)->Unit){
    val latest by rememberUpdatedState(frame)
    val update by rememberUpdatedState(change)
    Box(modifier.aspectRatio(aspect).clip(RoundedCornerShape(18.dp)).background(tile),contentAlignment=Alignment.Center){
        if(bitmap==null){
            LumaText("Select an image",fontSize=13.sp)
            return@Box
        }
        @Composable fun picture(){
            Canvas(Modifier.fillMaxSize()){
                drawIntoCanvas {frame.draw(it.nativeCanvas,bitmap,size.width.roundToInt(),size.height.roundToInt())}
            }
        }
        if(lock){
            picture()
            val number=if(android.text.format.DateFormat.is24HourFormat(host))"HH:mm" else "h:mm"
            val label=java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern(number))
            LumaText(label,color=Color.White,fit=true,modifier=Modifier.align(Alignment.TopCenter)
                .padding(top=27.dp),fontSize=27.sp,maxLines=1)
        }else{
            val s=host.settings
            val active=remember(host.entries,s.hidden,s.aliases){visibleApps(host.entries,s.blocked,s.names())}
            val pins=remember(active,s.pins){matching(active,'★',"",s.pinned)}
            val size=LocalWindowInfo.current.containerSize
            if(size.width>0 && size.height>0)HomePreview(host,pins,active,IntSize(minOf(size.width,size.height),
                maxOf(size.width,size.height)),null,null,false,s,previewDark=s.clockIsDark(bitmap,systemLight=null)){picture()}
            else picture()
        }
        Box(Modifier.matchParentSize().semantics{contentDescription=if(lock)"Lock screen preview" else "Home screen preview"}
            .pointerInput(bitmap){
                detectTransformGestures {center,pan,zoom,_->
                    val old=latest
                    val target=(old.zoom*zoom).roundToInt().coerceIn(100,200)
                    val ratio=target.toFloat()/old.zoom
                    val bounds=coverCrop(bitmap.width,bitmap.height,size.width,size.height,old.zoom,old.x,old.y)
                    update(old.copy(zoom=target,
                        x=cropAxis(bounds.x,bounds.width,size.width,ratio,center.x,pan.x),
                        y=cropAxis(bounds.y,bounds.height,size.height,ratio,center.y,pan.y)))
                }
            })
    }
}

@Composable internal fun CropControls(frame:Framing,change:(Framing)->Unit){
    StudioSlider("Zoom",frame.zoom,100..200){change(frame.copy(zoom=it))}
    StudioSlider("Horizontal crop",frame.x,0..100){change(frame.copy(x=it))}
    StudioSlider("Vertical crop",frame.y,0..100){change(frame.copy(y=it))}
    StudioSlider("Brightness",frame.brightness,-50..50){change(frame.copy(brightness=it))}
    StudioSlider("Blur",frame.blur,0..24,""){change(frame.copy(blur=it))}
    StudioSlider("Dim wallpaper",frame.dim,0..75){change(frame.copy(dim=it))}
    Action("Reset crop and effects"){change(Framing())}
}

@Composable internal fun CropEditor(host:MainActivity,photo:Bitmap?,frame:Framing,aspect:Float,
        target:WallpaperTarget,change:(Framing)->Unit,actions:@Composable ColumnScope.()->Unit,
        raw:Boolean=false,controls:@Composable ColumnScope.()->Unit){
    var lock by remember(target){mutableStateOf(target==WallpaperTarget.LOCK)}
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val fixed=maxHeight>=420.dp
        val height=if(fixed)(maxHeight*.44f).coerceIn(210.dp,350.dp) else 248.dp
        @Composable fun preview(){
            Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center){
                    val preview=if(raw && lock)frame.copy(dim=0) else frame
                    CropPreview(host,photo,preview,lock,aspect,Modifier.heightIn(max=height),change)
                }
                Column(Modifier.weight(1.14f).padding(start=10.dp)){
                    sText(if(lock)"Lock preview" else "Home preview",size=15,color=studioTint(),bold=true)
                    LumaText("Pinch to zoom and drag to position. The clock is a preview.",
                        color=subtle,fontSize=13.sp,lineHeight=18.sp,modifier=Modifier.padding(vertical=6.dp))
                    if(target==WallpaperTarget.BOTH)TextButton(onClick={lock=!lock}){
                        LumaText(if(lock)"View Home" else "View lock screen")
                    }
                    actions()
                }
            }
        }
        Column{
            if(fixed)preview()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom=16.dp)){
                if(!fixed)preview()
                controls()
            }
        }
    }
}
