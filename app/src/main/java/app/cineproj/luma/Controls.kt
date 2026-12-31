package app.cineproj.luma

import android.os.SystemClock
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable fun BoxScope.PositionControls(
    value:Placement,change:(Placement)->Unit,hide:()->Unit,cancel:()->Unit,apply:()->Unit
){
    val top=remember { value.y>.5f }
    Surface(Modifier.align(if(top)Alignment.TopCenter else Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.safeDrawing).padding(10.dp)
        .widthIn(max=490.dp).fillMaxWidth().heightIn(max=300.dp),
        color=ink.copy(alpha=.97f),contentColor=Color.White,shape=RoundedCornerShape(26.dp)){
        Column(Modifier.padding(horizontal=12.dp,vertical=8.dp).verticalScroll(rememberScrollState())){
            Row(verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick=cancel){LumaText("Cancel")}
                TextButton(onClick={change(Placement(.12f,.30f,100))}){LumaText("Reset")}
                Spacer(Modifier.weight(1f))
                Button(onClick=apply){LumaText("Apply")}
            }
            LumaText("Drag the clock or choose a position",fontSize=14.sp,modifier=Modifier.padding(start=6.dp))
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.background(tile,RoundedCornerShape(15.dp)).padding(4.dp)){
                    for(r in 0..2)Row{
                        for(c in 0..2){
                            val (x,y)=anchor(3*r+c)
                            val current=value.x==x && value.y==y
                            Box(Modifier.size(36.dp).clip(CircleShape)
                                .clickable { change(value.copy(x=x,y=y)) }
                                .semantics {contentDescription=listOf("Top","Middle","Bottom")[r]+" "+listOf("left","center","right")[c]; selected=current},
                                contentAlignment=Alignment.Center){
                                Box(Modifier.size(if(current)18.dp else 8.dp)
                                    .background(if(current)MaterialTheme.colorScheme.primary else subtle,CircleShape))
                            }
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)){
                    Axis("X",value.x,0f..1f){change(value.copy(x=it))}
                    Axis("Y",value.y,0f..1f){change(value.copy(y=it))}
                    Axis("Time",value.scale.toFloat(),55f..220f){change(value.copy(scale=it.roundToInt()))}
                }
            }
            TextButton(onClick=hide,modifier=Modifier.align(Alignment.CenterHorizontally)){LumaText("Hide controls · tap wallpaper to show")}
        }
    }
}
@Composable private fun Axis(name:String,value:Float,range:ClosedFloatingPointRange<Float>,set:(Float)->Unit){
    val percent=if(name=="Time")value.roundToInt() else (value*100).roundToInt()
    Row(verticalAlignment=Alignment.CenterVertically){
        LumaText(name,fontSize=12.sp,maxLines=1,fit=true,modifier=Modifier.width(38.dp))
        Slider(value,set,valueRange=range,modifier=Modifier.weight(1f).semantics {contentDescription=name})
        LumaText("$percent%",color=MaterialTheme.colorScheme.primary,fontSize=12.sp,maxLines=1,fit=true,modifier=Modifier.width(42.dp))
    }
}

@Composable fun ClockTargets(host:MainActivity,active:List<Entry>,select:()->Unit){
    val s=LocalSession.current.draft
    var filter by remember { mutableStateOf("") }
    val results=remember(active,filter){matching(active,'?',filter,emptyList())}
    Note("Choose the app Luma should open when you tap the time.")
    OutlinedTextField(filter,{filter=it},textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),visualTransformation=inputNumbers(),placeholder={LumaText("Find an app")},singleLine=true,
        modifier=Modifier.fillMaxWidth().padding(vertical=6.dp))
    LazyColumn(Modifier.fillMaxWidth()){
        if(results.isEmpty())item { Note("No matches") }
        items(results,key={it.id}){app->
            val pick={
                s.timeTarget=app.id
                s.timeAction=3
                select()
            }
            AppItem(host,app,pick,pick)
        }
    }
}
val timeNames=listOf("Alarms","Clock app","Stopwatch","Choose an app","Do nothing")
@Composable fun ClockActions(host:MainActivity,go:(Page)->Unit,back:()->Unit){
    val s=LocalSession.current.draft
    val custom=host.entries.find { it.id==s.timeTarget && it.packageName !in s.blocked.hiddenPackages() }?.title
    Note("Tap the time on Home to use this shortcut.")
    timeNames.forEachIndexed { i,label->
        val help=when(i){
            0->"Open alarms, with the clock app as a fallback"
            2->"Use Luma’s built-in stopwatch"
            3->custom?:"Pick any installed app"
            else->""
        }
        Action((if(i==s.timeAction)"✓  " else "")+label,help){
            if(i==3)go(Page.TIME_PICKER) else {s.timeAction=i;back()}
        }
    }
}

@Composable fun Stopwatch(){
    var accumulated by rememberSaveable {mutableLongStateOf(0)}
    var start by rememberSaveable {mutableLongStateOf(0)}
    var now by remember {mutableLongStateOf(SystemClock.elapsedRealtime())}
    val running=start>0
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    if(running)LaunchedEffect(lifecycle,start){
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
            while(start>0){now=SystemClock.elapsedRealtime();delay(40)}
        }
    }
    val elapsed=accumulated+if(running)(now-start).coerceAtLeast(0) else 0
    Column(Modifier.fillMaxWidth().padding(top=52.dp),horizontalAlignment=Alignment.CenterHorizontally){
        LumaText("%02d:%02d.%02d".format(elapsed/60000,(elapsed/1000)%60,(elapsed/10)%100),
            face=LocalFonts.current.digits?:Face.MONO,fontSize=41.sp,maxLines=1,fit=true)
        Spacer(Modifier.height(36.dp))
        Primary(if(running)"Pause" else if(accumulated>0)"Resume" else "Start"){
            now=SystemClock.elapsedRealtime()
            if(running){accumulated+=now-start;start=0}else start=now
        }
        TextButton(onClick={start=0;accumulated=0}){ LumaText("Reset") }
        Note("Closing the stopwatch ends this session.")
    }
}

internal val gestureNames=mapOf(0 to "Apps",1 to "Search",2 to "Customize",14 to "Alphabet",
    10 to "Agenda",11 to "Weather",12 to "Stopwatch",13 to "Alarms",3 to "Off")

@Composable fun GestureControls(s:Settings){
    Group("Home gestures")
    listOf("Swipe up" to s::swipeUp, "Swipe down" to s::swipeDown,
        "Swipe left" to s::swipeLeft, "Swipe right" to s::swipeRight,
        "Double tap" to s::doubleTap, "Hold" to s::hold).forEach { (name,setting)->
        var expanded by remember {mutableStateOf(false)}
        Box {
            Action(name,gestureNames.getOrElse(setting.get()){"Off"}){expanded=true}
            DropdownMenu(expanded,{expanded=false}){
                gestureNames.forEach { (action,label)->
                    DropdownMenuItem(text={LumaText(label)},onClick={
                        setting.set(action)
                        expanded=false
                    })
                }
            }
        }
    }
    Note("Use gestures on blank wallpaper. Start sideways swipes away from the edges. For notifications or Quick Settings, swipe down from the top edge. If the status bar is hidden, swipe again.")
    Group("Touch feedback")
    Options(listOf("Off","Light","Tick","Firm"),s.haptics){s.haptics=it}
    Note("Feedback follows your phone’s vibration settings.")
}
