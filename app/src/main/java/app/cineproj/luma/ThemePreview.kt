package app.cineproj.luma

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import org.json.JSONArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal data class Credit(val author:String,val url:String)

internal fun readCredits(context:android.content.Context):List<Credit?> {
    val rows=JSONArray(context.assets.open("photo-credits.json").bufferedReader().use {it.readText()})
    return List(rows.length()){id->
        val row=rows.optJSONObject(id)
        if(id==AUTUMN_WALL || row==null)null else Credit(row.getString("author"),row.getString("source"))
    }
}

@Composable fun PhotoCredit(host:MainActivity,id:Int){
    val credits by produceState<List<Credit?>?>(null,host){
        value=withContext(Dispatchers.IO){host.credits}
    }
    val credit=credits?.getOrNull(id)
    val label=when {
        id==AUTUMN_WALL -> "Autumn 1  ·  Luma original"
        credit!=null -> "Photo by "+credit.author+"  ·  CC0  ↗"
        credits==null -> ""
        else -> "Credit unavailable"
    }
    TextButton(onClick={
        if(credit!=null)host.open(Intent(Intent.ACTION_VIEW, Uri.parse(credit.url)))
    },enabled=credit!=null,modifier=Modifier.fillMaxWidth()){
        Text(label,color=subtle,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable fun ThemeCard(host:MainActivity,index:Int,select:()->Unit){
    val theme=themes[index]
    val active=host.settings.theme==index
    val shape=RoundedCornerShape(21.dp)
    Box(Modifier.fillMaxWidth().aspectRatio(.70f).clip(shape).background(tile)
        .then(if(active)Modifier.border(2.dp,theme.accent,shape) else Modifier)
        .selectable(active,onClick=select)){
        Thumb(host,index*5)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            listOf(Color.Black.copy(.26f),Color.Transparent,Color.Black.copy(.83f)))))
        ClockText(theme.clock,previewTime(),LocalDate.now().dayOfWeek.name.take(3),23f,
            Color.White,Modifier.padding(start=13.dp,top=25.dp,end=12.dp),
            Shadow(Color.Black.copy(.55f),Offset(0f,1f),6f),theme.typography.clock)
        if(active)Icon(Icons.Default.Check,"Current accent",Modifier.align(Alignment.TopEnd).padding(9.dp)
            .background(theme.accent,CircleShape).padding(3.dp).size(14.dp),tint=ink)
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(13.dp)){
            LumaText(theme.name,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=17.sp,maxLines=1,fit=true)
            Row(verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(8.dp).background(theme.accent,CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(theme.pack,color=theme.accent,fontSize=12.sp,maxLines=1)
            }
        }
    }
}

@Composable fun ThemePreview(host:MainActivity,index:Int,done:()->Unit){
    val s=host.settings
    val theme=themes[index]
    var wall by remember(index){mutableIntStateOf(s.wall.takeIf { it in index*5..index*5+4 } ?: index*5)}
    var paired by remember(index){mutableStateOf(false)}
    val fonts=if(paired)theme.typography else s.fonts()
    val day=LocalDate.now()
    Row(Modifier.fillMaxWidth().padding(top=13.dp),horizontalArrangement=Arrangement.spacedBy(15.dp,Alignment.CenterHorizontally),
        verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.height(325.dp).aspectRatio(.45f).clip(RoundedCornerShape(22.dp)).background(tile)){
            Crossfade(wall,animationSpec=tween(motionMs(LocalMotion.current,205)),label="Theme photo"){ id->
                Thumb(host,id)
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(theme.dim/100f)))
            CompositionLocalProvider(LocalFonts provides fonts){
                Column(Modifier.fillMaxWidth().padding(start=11.dp,top=70.dp,end=8.dp)){
                    ClockText(theme.clock,previewTime(),day.dayOfWeek.name.take(3),22f,Color.White,
                        shadow=Shadow(Color.Black.copy(.7f),Offset(0f,1f),6f))
                    LumaText(day.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM")),
                        color=Color.White,fontSize=9.sp,maxLines=1,fit=true)
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(7.dp).size(45.dp,2.dp).background(Color.White,CircleShape))
        }
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            repeat(5){n->
                val id=index*5+n
                val active=id==wall
                val shape=RoundedCornerShape(13.dp)
                Box(Modifier.size(56.dp,58.dp).clip(shape).background(tile)
                    .selectable(active){wall=id}.semantics {contentDescription=theme.name+" "+(n+1)}
                    .then(if(active)Modifier.border(2.dp,theme.accent,shape)else Modifier)){
                    Thumb(host,id)
                    if(active)Icon(Icons.Default.Check,null,Modifier.align(Alignment.Center)
                        .background(theme.accent,CircleShape).size(22.dp).padding(3.dp),tint=ink)
                }
            }
        }
    }
    PhotoCredit(host,wall)
    val busy=host.wallpaperSync.busy
    var target by remember(index){mutableStateOf(if(s.syncAndroidHome)WallpaperTarget.HOME else WallpaperTarget.PRIVATE)}
    DestinationPicker(target,!s.syncAndroidHome,!busy){target=it}
    if(target==WallpaperTarget.LOCK)Note("Only the image changes. Home keeps its theme and fonts.")
    else Toggle("Use "+theme.pack+" fonts",paired){paired=it}
    Button(onClick={
        val old=s.localLook().toString()
        val destination=target
        host.wallpaperSync.applyArtwork(wall,destination,theme=index,paired=paired){
            if(destination!=WallpaperTarget.LOCK)s.previousLook=old
            done()
        }
    },
        enabled=!busy,colors=ButtonDefaults.buttonColors(containerColor=theme.accent,contentColor=ink),
        modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){
        LumaText(if(busy)"Applying…" else target.applyLabel(),maxLines=1,fit=true)
    }
    Action("Use accent only","Keep your wallpaper, fonts and clock"){s.rememberPrevious();s.theme=index;s.accentColor=0;s.followColors=false;done()}
}
