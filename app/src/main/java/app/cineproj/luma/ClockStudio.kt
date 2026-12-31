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

@Composable fun ClockStudio(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit,weather:Forecast?,failed:Boolean){
    val session=LocalSession.current
    val s=session.draft
    val tab=session.clockTab
    var faces by remember {mutableStateOf(false)}
    fun setClock(i:Int){
        s.style=i;s.twoTone=false
        s.applyFonts(s.fonts().copy(clock=null))
    }
    val now=LocalDateTime.now()
    val sample=now.format(DateTimeFormatter.ofPattern(if(s.hour==2 || s.hour==0 && android.text.format.DateFormat.is24HourFormat(host))"HH:mm" else "h:mm"))
    EditorFrame("Clock",back,{go(Page.HOME)},
        {LookPreview(host,s,active,it,movable=true,weather=weather,failed=failed)},
        {StudioTabs(listOf("Style","Position","Details"),tab){session.clockTab=it}}){
        when(tab){
            0->{
                SectionTitle("Clock face","All 20"){faces=true}
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    val facesList=listOf(0,11,7,16).toMutableList()
                    if(s.style !in facesList)facesList[3]=s.style
                    facesList.forEach {i->
                        StudioChip(s.style==i,Modifier.weight(1f).height(62.dp),clockNames[i],{setClock(i)}){
                            ClockText(i,sample,"FRI",if(i in 12..17)22f else 25f,if(s.style==i)studioTint() else Color.White,Modifier.padding(5.dp),custom=null)
                        }
                    }
                }
                StudioSlider("Time size",s.scale,55..220){s.scale=it}
                StudioSlider("Date size",s.detailScale,55..220){s.detailScale=it}
                ColorChoice(host,s,ColorTarget.CLOCK,"Text color"){s.clockColor=it;s.autoText=false}
                Toggle("Automatic contrast",s.autoText){s.autoText=it;s.clockColor=if(it)0 else Color.White.toArgb()}
                if(s.style in 12..17)Toggle("Two-tone digits",s.twoTone){s.twoTone=it}
                StudioSlider("Text shadow",s.clockShadow,0..100){s.clockShadow=it}
                Toggle("Glass clock",s.clockGlass){s.clockGlass=it}
                if(s.clockGlass)GlassSettings(s)
                Action("Clock font",s.fonts().clock?.title?:"Use the clock face"){go(Page.FONTS)}
            }
            1->{
                SectionTitle("Alignment","Reset"){s.posX=.12f;s.posY=.30f}
                PanelGroup{
                    for(r in 0..2)Row{
                        for(c in 0..2){
                            val (x,y)=anchor(r*3+c)
                            val on=x==s.posX && y==s.posY
                            val label=listOf("Top","Middle","Bottom")[r]+" "+listOf("left","center","right")[c]
                            Box(Modifier.weight(1f).height(51.dp).clickable {s.posX=x;s.posY=y}
                                .semantics {selected=on;contentDescription=label},contentAlignment=Alignment.Center){
                                if(on)Box(Modifier.size(28.dp).background(studioTint().copy(.26f),CircleShape))
                                Box(Modifier.size(if(on)14.dp else 10.dp).background(if(on)studioTint() else muted.copy(.6f),CircleShape))
                            }
                        }
                    }
                }
                StudioSlider("Horizontal position",(s.posX*100).roundToInt(),0..100){s.posX=it/100f}
                StudioSlider("Vertical position",(s.posY*100).roundToInt(),0..100){s.posY=it/100f}
                Note("Expand the preview to position the clock alongside favorites and the alphabet. The clock stays locked on Home.")
            }
            2->{
                PanelGroup{
                    Toggle("Show date",s.date){s.date=it}
                    Toggle("Live weather",host.settings.weatherEnabled){
                        if(it)go(Page.DETAILS) else host.setWeather(null)
                    }
                    StudioRow("sun","Weather & calendar",if(host.settings.weatherEnabled)host.settings.city else "Set up"){go(Page.DETAILS)}
                    StudioRow("clock","Tap the time",timeNames[s.timeAction]){go(Page.TIME_ACTION)}
                }
                SectionTitle("Smart clock")
                PanelGroup{
                    Toggle("Greeting",s.showGreeting){s.showGreeting=it}
                    Toggle("Battery percentage",s.showBattery){s.showBattery=it}
                    Toggle("Next alarm",s.showAlarm){s.showAlarm=it}
                }
                Note("Live weather is separate from your style. Turning it off immediately clears the city and forecast.")
                SectionTitle("Time format")
                Options(listOf("System","12 hour","24 hour"),s.hour){s.hour=it}
                if(s.date){
                    SectionTitle("Date alignment")
                    Options(listOf("Left","Center","Right"),s.dateAlign){s.dateAlign=it}
                    SectionTitle("Date format")
                    datePatterns.forEachIndexed{i,format->
                        val text=now.format(DateTimeFormatter.ofPattern(format))
                        Action((if(s.dateFormat==i)"✓  " else "")+text){s.dateFormat=i}
                    }
                }
            }
        }
    }
    if(faces)Dialog(onDismissRequest={faces=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.fillMaxSize(),color=charcoal,contentColor=Color.White){
            Column(Modifier.safeDrawingPadding()){
                StudioTop("Clock faces",{faces=false},null)
                LazyColumn(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    items(10){r->
                        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            repeat(2){c->
                                val index=2*r+c
                                StudioChip(s.style==index,Modifier.weight(1f).height(124.dp),clockNames[index],{setClock(index);faces=false}){
                                    Box(Modifier.fillMaxSize()){
                                        PreviewArt(host,s,48)
                                        ClockText(index,sample,now.dayOfWeek.name.take(3),if(index in 12..17)34f else 38f,
                                            Color.White,Modifier.align(Alignment.Center).padding(start=12.dp,end=12.dp,bottom=18.dp),custom=null)
                                        sText(clockNames[index],Modifier.align(Alignment.BottomStart).padding(11.dp),13)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable fun GlassSettings(s:Settings){
    StudioSlider("Glass tint",s.glassAlpha,5..85){s.glassAlpha=it}
    if(android.os.Build.VERSION.SDK_INT>=31 && s.wall!=-1)
        StudioSlider("Blur",s.glassBlur,0..32," dp"){s.glassBlur=it}
    else Note("Blur is available with Luma artwork on Android 12 and newer.")
}
