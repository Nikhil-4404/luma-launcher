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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val charcoal=Color(0xff121615)
val panel=Color(0xff202523)
val muted=Color(0xffafb9b4)
@Composable fun studioTint()=MaterialTheme.colorScheme.primary
@Composable fun sText(text:String,modifier:Modifier=Modifier,size:Int=16,color:Color=Color.White,bold:Boolean=false){
    Text(text,modifier,color=color,fontSize=size.sp,fontWeight=if(bold)FontWeight.SemiBold else FontWeight.Normal,
        maxLines=1,overflow=TextOverflow.Ellipsis,fontFamily=Face.GOOGLE.family,lineHeight=(size+4).sp)
}

@Composable fun StudioTop(title:String,back:()->Unit,done:(()->Unit)?,label:String="Apply",close:Boolean=false,enabled:Boolean=true){
    Row(Modifier.fillMaxWidth().heightIn(min=59.dp).padding(start=6.dp,end=18.dp,top=3.dp,bottom=5.dp),
        verticalAlignment=Alignment.CenterVertically){
        IconButton(onClick=back,enabled=enabled){
            if(close)Icon(Icons.Default.Close,"Close") else Icon(Icons.AutoMirrored.Filled.ArrowBack,"Back")
        }
        sText(title,Modifier.weight(1f).padding(end=6.dp),24,bold=true)
        if(done!=null)Button(onClick=done,enabled=enabled,contentPadding=PaddingValues(horizontal=20.dp,vertical=9.dp)){
            sText(label,size=15,color=ink,bold=true)
        }
    }
}
@Composable fun PanelGroup(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(23.dp)).padding(horizontal=16.dp),content=content)
}
@Composable fun StudioRow(glyph:String,name:String,value:String="",divider:Boolean=true,
                          extra:@Composable ()->Unit={},action:()->Unit){
    val accent=studioTint()
    if(divider)HorizontalDivider(Modifier.padding(start=35.dp),color=Color.White.copy(.075f))
    Row(Modifier.fillMaxWidth().heightIn(min=55.dp).clickable(onClick=action).padding(vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Glyph(glyph,Modifier.size(21.dp),accent)
        sText(name,Modifier.weight(1f),16)
        if(value.isNotEmpty())sText(value,Modifier.widthIn(max=121.dp),14,muted)
        extra()
        Glyph("chev",Modifier.size(16.dp),muted)
    }
}
@Composable fun StudioTabs(names:List<String>,index:Int,select:(Int)->Unit){
    Row(Modifier.fillMaxWidth().padding(top=3.dp,bottom=13.dp).drawBehind {
        drawLine(Color.White.copy(.1f),Offset(0f,size.height),Offset(size.width,size.height))
    }){
        val primary=studioTint()
        names.forEachIndexed {i,label->
            val on=i==index
            Column(Modifier.weight(1f).height(50.dp).clickable{select(i)}.semantics {selected=on},
                horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center){sText(label,size=14,color=if(on)primary else muted,bold=on)}
                Box(Modifier.height(3.dp).fillMaxWidth(.65f).background(if(on)primary else Color.Transparent,CircleShape))
            }
        }
    }
}
@Composable fun SectionTitle(name:String,more:String="",action:(()->Unit)?=null){
    Row(Modifier.fillMaxWidth().padding(top=15.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
        sText(name,Modifier.weight(1f),16,bold=true)
        if(more.isNotEmpty())Row(if(action==null)Modifier else Modifier.clickable(onClick=action),verticalAlignment=Alignment.CenterVertically){
            sText(more,size=14,color=studioTint(),bold=true)
            if(action!=null)Glyph("chev",Modifier.size(16.dp),studioTint())
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun StudioSlider(label:String,value:Int,range:IntRange,suffix:String="%",change:(Int)->Unit){
    SectionTitle(label,"$value$suffix")
    Slider(value.toFloat(),{change(it.roundToInt())},valueRange=range.first.toFloat()..range.last.toFloat(),
        modifier=Modifier.fillMaxWidth().height(30.dp).semantics {contentDescription=label},
        thumb={Box(Modifier.size(20.dp).background(studioTint(),CircleShape))},
        track={val fraction=(value-range.first).toFloat()/(range.last-range.first)
            Box(Modifier.height(7.dp).fillMaxWidth().background(Color(0xff414944),CircleShape)){
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f,1f)).background(studioTint(),CircleShape))
            }
        })
}
@Composable fun StudioChip(selected:Boolean,modifier:Modifier,label:String,action:()->Unit,content:@Composable BoxScope.()->Unit){
    val shape=RoundedCornerShape(17.dp)
    Box(modifier.clip(shape).background(if(selected)studioTint().copy(.15f) else panel)
        .then(if(selected)Modifier.border(1.4.dp,studioTint(),shape) else Modifier)
        .clickable(onClick=action).semantics {contentDescription=label;this.selected=selected},
        contentAlignment=Alignment.Center,content=content)
}
val colorSamples=listOf(0xffffffff,0xffbfe9cf,0xfff6dbaf,0xffffb9b4,0xffb8ccff,0xffd4bced).map {Color(it)}
@Composable fun ColorChoice(host:MainActivity,s:Settings,target:ColorTarget,label:String=target.title,set:(Int)->Unit){
    val selected=target.selected(s)
    var edit by remember {mutableStateOf(false)}
    SectionTitle(label,"Custom"){edit=true}
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.SpaceBetween){
        val colors=colorSamples+Color(0xff202523)
        for(i in colors.indices){
            val wheel=i==colors.lastIndex
            val c=colors[i]
            val on=if(wheel)selected!=0 && colorSamples.none{it.toArgb()==selected} else c.toArgb()==selected
            val thumb=Modifier.fillMaxSize(.88f).clip(CircleShape)
            Box(Modifier.weight(1f,fill=false).widthIn(max=44.dp).aspectRatio(1f).then(if(on)Modifier.border(1.5.dp,studioTint(),CircleShape) else Modifier)
                .clickable {if(wheel)edit=true else set(c.toArgb())}
                .semantics {contentDescription=if(wheel)"Choose custom ${target.title.lowercase()} color" else hexLabel(c);this.selected=on},
                contentAlignment=Alignment.Center){
                Box(if(wheel)thumb.background(Brush.sweepGradient(hueColors)) else thumb.background(c),contentAlignment=Alignment.Center){
                    if(wheel)Box(Modifier.size(24.dp).background(if(on)Color(selected) else charcoal,CircleShape))
                    else if(on)Glyph("check",Modifier.size(21.dp),ink)
                }
            }
        }
    }
    if(edit)ColorPicker(host,s,target,selected,{edit=false}){color->
        set(color)
        edit=false
    }
}
