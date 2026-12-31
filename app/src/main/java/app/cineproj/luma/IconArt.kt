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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import java.util.Locale

private val strokes=mapOf(
    "x" to "M6 6l12 12M6 18L18 6",
    "left" to "M20 12H4m7-7-7 7 7 7",
    "chev" to "m9 5 7 7-7 7",
    "full" to "M4 9V4h5m6 0h5v5m0 6v5h-5m-6 0H4v-5",
    "check" to "M5 12l4.5 4.5L19 7",
    "moon" to "M21 14A9 9 0 0 1 10 3a8 8 0 1 0 11 11Z",
    "cloud" to "M6 18a4.5 4.5 0 0 1-.6-9A7 7 0 0 1 19 10a4 4 0 0 1-1 8Z",
    "rain" to "M6 14a4 4 0 0 1 0-8 6 6 0 0 1 11.5 1A3.5 3.5 0 1 1 18 14ZM8 17l-1 3m6-3-1 5m6-5-1 3",
    "storm" to "M6 15a4 4 0 0 1 0-8 6 6 0 0 1 11.5 1A3.5 3.5 0 1 1 18 15M13 11l-4 6h6l-4 5",
    "fog" to "M5 6h14M2 10h20M4 14h16M7 18h10",
    "snow" to "M12 2v20M3.3 7l17.4 10M3.3 17 20.7 7M9 4l3 3 3-3M9 20l3-3 3 3M4 10l4-1-1-4M20 14l-4 1 1 4M4 14l4 1-1 4M20 10l-4-1 1-4",
    "sun" to "M17 12a5 5 0 1 1-10 0 5 5 0 0 1 10 0M12 1v2m0 18v2M1 12h2m18 0h2M4 4l1.5 1.5m13 13L20 20M4 20l1.5-1.5m13-13L20 4",
    "wall" to "M6 3h12q3 0 3 3v12q0 3-3 3H6q-3 0-3-3V6q0-3 3-3ZM3 17l5-5 4 4 4-6 5 7M10 8a1 1 0 1 1-2 0 1 1 0 0 1 2 0",
    "color" to "M21.7 11c0 3-1.4 4.5-4.6 4.5h-2q-2.1 0-1.5 2.5c.6 2.1-.2 3.5-2.3 3.5A9.5 9.5 0 1 1 21.7 11ZM6.5 12.5h.2M8.5 8h.2m4.2-1.8h.2M17 9h.2",
    "clock" to "M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0M12 6v6l4 2",
    "grid" to "M4 3h5q1 0 1 1v5q0 1-1 1H4q-1 0-1-1V4q0-1 1-1Zm11 0h5q1 0 1 1v5q0 1-1 1h-5q-1 0-1-1V4q0-1 1-1ZM4 14h5q1 0 1 1v5q0 1-1 1H4q-1 0-1-1v-5q0-1 1-1Zm11 0h5q1 0 1 1v5q0 1-1 1h-5q-1 0-1-1v-5q0-1 1-1Z",
    "type" to "M2 19 8 4l6 15M4.2 14h7.6M21.5 19v-8m0 4a3.2 4 0 1 1-6.4 0 3.2 4 0 0 1 6.4 0",
    "label" to "M4 7V4h16v3M12 4v16m-4 0h8",
    "save" to "M5 21V5q0-2 2-2h10q2 0 2 2v16l-7-4.5ZM12 7v6m-3-3h6",
    "move" to "M12 2v20M9 5l3-3 3 3M9 19l3 3 3-3M2 12h20M5 9l-3 3 3 3m14-6 3 3-3 3",
    "Phone" to "M5 3h3l2 5-3 2q1 4 7 7l2-3 5 2v3c0 1-1 2-3 2C10 21 3 14 3 6q0-3 2-3Z",
    "Chat" to "M3 19l1-4a9 9 0 1 1 4 5l-5 1ZM8 10h8m-8 4h5",
    "Music" to "M9 18V6l11-2v12M9 18a3.5 3 0 1 1-7 0 3.5 3 0 1 1 7 0m11-2a3.5 3 0 1 1-7 0 3.5 3 0 1 1 7 0M9 10l11-2",
    "Camera" to "M8 6l2-3h4l2 3h3q3 0 3 3v9q0 2-3 2H5q-3 0-3-2V9q0-3 3-3ZM16 13a4 4 0 1 1-8 0 4 4 0 1 1 8 0",
    "Files" to "M2 7q0-3 3-3h5l2 2h7q3 0 3 3v9q0 2-3 2H5q-3 0-3-3ZM2 10h20",
    "Calendar" to "M6 5h12q3 0 3 3v10q0 3-3 3H6q-3 0-3-3V8q0-3 3-3ZM3 10h18M8 3v4m8-4v4M8 15l3 3 5-5",
    "plus" to "M12 5v14m-7-7h14",
    "star" to "M12 2l3 6.5 7 .9-5 5 1.3 7-6.3-3.5-6.3 3.5 1.3-7-5-5 7-.9Z",
    "search" to "M17 10a7 7 0 1 1-14 0 7 7 0 0 1 14 0ZM15 15l6 6",
    "Clock" to "M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0M12 6v6l4 2",
    "Gallery" to "M6 3h12q3 0 3 3v12q0 3-3 3H6q-3 0-3-3V6q0-3 3-3ZM3 17l5-5 4 4 4-6 5 7M10 8a1 1 0 1 1-2 0 1 1 0 0 1 2 0"
)
private val solids=mapOf(
    "Phone" to "M5 2h3q1 0 1.3 1l1.3 4.2q.4 1.1-.6 1.9l-2 1.5q1.6 3.7 5.7 5.7l1.7-2.2q.7-1 1.9-.5l3.8 1.2q1 .3 1 1.6v3q0 2.6-2.8 2.5C10.5 21 3 13.7 2.4 5Q2.2 2 5 2Z",
    "Chat" to "M12 2a10 9.5 0 1 1-4.9 17.8l-5.1 1 1.3-5A10 9.5 0 0 1 12 2ZM6.8 10h10.4V8.4H6.8Zm0 4h7.5v-1.6H6.8Z",
    "Music" to "M8 15.7V5q0-1 1-1l11-2q1-.2 1 1v13q0 3-4 3-3.5 0-3.5-3.1 0-3.4 5-3.3V7.3l-8 1.4V18q0 3.8-4.1 3.8-3.6 0-3.6-3.1 0-3.4 5.2-3Z",
    "Camera" to "M7 5.7L9 3h6l2 2.7h3Q23 5.7 23 9v9q0 3-3 3H4q-3 0-3-3V9q0-3.3 3-3.3ZM17 13a5 5 0 1 0-10 0 5 5 0 1 0 10 0ZM15.2 13a3.2 3.2 0 1 1-6.4 0 3.2 3.2 0 0 1 6.4 0",
    "Files" to "M1 6q0-2 2-2h6l2.5 2.6H21q2 0 2 2v9q0 2.5-2 2.5H3q-2 0-2-2.5ZM3 9h18v1.5H3Z",
    "Clock" to "M22.5 12a10.5 10.5 0 1 1-21 0 10.5 10.5 0 1 1 21 0ZM11 5v7.5l5.5 3.8 1.1-1.7-4.6-3.1V5Z",
    "Gallery" to "M5 2h14q3 0 3 3v14q0 3-3 3H5q-3 0-3-3V5q0-3 3-3ZM4.5 18h15l-4.8-7-3.8 4.9-2.6-3.2ZM10 8a2.1 2.1 0 1 1-4.2 0 2.1 2.1 0 0 1 4.2 0",
    "Calendar" to "M3 6q0-2 2-2h14q2 0 2 2v13q0 3-2 3H5q-2 0-2-3ZM5 8h14v1.5H5ZM7 15l4 4 6-6-1.5-1.5-4.6 4.7-2.5-2.5Z"
)
private val pixels=mapOf(
    "Phone" to "M1 1h5v5H4v2h2v2h2v2h2v-2h5v5H9v-1H7v-1H5v-2H3V9H2V7H1Z",
    "Chat" to "M3 2h10v1h2v9h-2v1H7v1H5v1H3v-3H1V3h2ZM4 6v2h2V6Zm4 0v2h2V6Zm4 0v2h1V6Z",
    "Music" to "M5 3h4V2h4V1h2v11h-1v1h-3v-1h-1v-2h1V9h2V5H9v1H7v8H6v1H2v-1H1v-2h1v-1h3Z",
    "Camera" to "M1 4h4V2h6v2h4v10H1Zm4 2v1H4v4h1v1h5v-1h1V7h-1V6Zm1 2h3v2H6Z",
    "Clock" to "M5 1h6v1h2v1h1v2h1v6h-1v2h-1v1h-2v1H5v-1H3v-1H2v-2H1V5h1V3h1V2h2ZM7 3v6h2v1h2v1h2V9h-2V8H9V3Z",
    "Gallery" to "M1 2h14v12H1ZM3 4v3h3V4ZM3 12h10V9h-1V7h-1V6H9v2H8v2H6V9H4v2H3Z",
    "Calendar" to "M1 3h3V1h2v2h4V1h2v2h3v11H1Zm2 2v1h10V5Zm1 4v2h1v1h3v-1h1v-1h1V9h1V7H9v1H8v1H7v1H6V9Z",
    "Files" to "M1 2h5v1h1v1h8v10H1ZM2 6v1h12V6Z"
)

val symbolNames=listOf("Phone","Chat","Music","Camera","Files","Gallery","Clock","Calendar","star","search","sun","grid","color","save")
val sampleEntries=symbolNames.take(8).map {Entry("demo/"+it,it)}
fun glyphFor(app:Entry):String?{
    val id=app.id.substringBefore('/').lowercase(Locale.ROOT)
    val title=app.title.lowercase(Locale.ROOT)
    return when{
        "dialer" in id || title=="phone" -> "Phone"
        "camera" in id || title=="camera" ->"Camera"
        "messaging" in id || title in listOf("messages","chat","messaging") -> "Chat"
        "music" in id || title=="music" ->"Music"
        "gallery" in id || "photos" in id || title in listOf("gallery","photos")->"Gallery"
        "calendar" in id || title=="calendar"->"Calendar"
        "deskclock" in id || title=="clock"->"Clock"
        "documentsui" in id || title=="files"->"Files"
        else->null
    }
}
@Composable fun Glyph(name:String,modifier:Modifier=Modifier.size(22.dp),color:Color=LocalContentColor.current,
                      solid:Boolean=false,pixel:Boolean=false){
    val pixelPath=if(pixel)pixels[name] else null
    val filled=pixelPath ?: if(solid)solids[name] else null
    val data=filled ?: strokes[name] ?: strokes.getValue("star")
    val path=remember(data){PathParser().parsePathString(data).toPath().apply{fillType=PathFillType.EvenOdd}}
    Canvas(modifier){
        val k=size.minDimension/(if(pixelPath!=null)16f else 24f)
        scale(k,k,Offset.Zero){
            drawPath(path,color,style=if(filled!=null)Fill else Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}
fun iconMask(n:Int):Shape=when(n){
    0->CircleShape
    1->RoundedCornerShape(32)
    2->RoundedCornerShape(16)
    3->RectangleShape
    else->RoundedCornerShape(50,50,7,50)
}
val naturalColors=listOf(0xff52ac72,0xff3978e1,0xffdb5b73,0xff6277d3,0xffedac55,0xff4caf9a,0xff4d94ae,0xffca6566)
val pixelColors=listOf(0xffc5f5bc,0xff9fddf0,0xffffb6c2,0xfff7dda3)
@Composable fun AppArt(host:MainActivity,s:Settings,app:Entry,side:Dp,mode:Int=s.iconMode,shape:Int=s.iconShape,
                       override:String?=s.overrides[app.id],allowPack:Boolean=true){
    val sample=app.id.startsWith("demo/")
    val glyph=remember(app,override){override?.takeIf {it in symbolNames} ?: glyphFor(app)}
    val index=(symbolNames.indexOf(glyph).takeIf {it>=0} ?: Math.floorMod(app.id.hashCode(),8))
    val usePack=allowPack && !sample && override==null && s.iconPack.isNotBlank()
    val packed=if(usePack)host.packArt.image(s.iconPack+"|"+app.id,host.iconResumeAt) else null
    val original=override=="original" || (mode==0 && override==null)
    val art=packed ?: if(!sample && original)host.icons.image(app.id,host.iconResumeAt) else null
    val base=s.tint()
    val tone=when(index%4){
        1 -> lerp(base,Color.White,.28f)
        2 -> lerp(base,Color.Black,.12f)
        else -> base
    }
    val flat=mode==3 || (mode==2 && s.flatIcons)
    val bg=when{
        mode==0 -> Color(naturalColors[index%8])
        flat -> Color.Transparent
        mode==2 -> lerp(tone,Color.Black,.80f)
        else->tone
    }
    val fg=when(mode){
        0->Color.White
        2->if(flat)base else safeTint(base)
        3->if(s.iconColor==0) Color(pixelColors[index%4]) else base
        else->readable(tone)
    }
    Box(Modifier.size(side),contentAlignment=Alignment.Center){
        if(art!=null){
            val clip=if(override=="original" || (shape==1 && !s.iconLink))Modifier else Modifier.clip(iconMask(shape))
            Image(art,null,modifier=Modifier.fillMaxSize().then(clip))
        }else if(original && !sample){
            LumaText(app.title.take(1),fontSize=(side.value*.54f).sp,color=Color.White)
        }else{
            Box(Modifier.fillMaxSize().background(bg,iconMask(shape)),contentAlignment=Alignment.Center){
                if(glyph!=null)Glyph(glyph,Modifier.fillMaxSize(if(flat).88f else .56f),fg,mode!=2,mode==3)
                else{
                    val letters=remember(app.title){
                        val words=app.title.trim().split(" ","-").filter{it.isNotBlank()}
                        if(words.size>=2)words.take(2).joinToString(""){it.take(1)}.uppercase() else app.title.take(2).uppercase()
                    }
                    LumaText(letters,color=fg,fontSize=(side.value*if(flat).50f else .39f).sp,maxLines=1,fit=true,
                        fontWeight=FontWeight.Bold,face=if(mode==3)Face.PIXELIFY else Face.GOOGLE)
                }
            }
        }
    }
}
