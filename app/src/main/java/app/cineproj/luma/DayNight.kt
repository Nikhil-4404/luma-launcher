package app.cineproj.luma

import android.app.TimePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

internal val scheduleModes=listOf("Off","Follow Android","Set times")
private val scheduleKeys=setOf("scheduleMode","dayStart","nightStart","dayStyle","nightStyle","scheduleArt","lastPeriod")
// A schedule may restyle the clock and icons. Never replace app assignments or user shortcuts.
internal val scheduledKeys=setOf("theme","look","accentColor","clockColor","iconColor","appColor","railColor",
    "followColors","autoText","darkText","style","twoTone","fontSpec","face","clockShadow","clockGlass",
    "dockGlass","glassBlur","glassAlpha","iconMode","iconShape","flatIcons","dateAlign","dateFormat")

internal fun nightPeriod(minute:Int,start:Int,end:Int)=
    if(start<end)minute !in start until end else minute in end until start

internal fun periodKey(now:LocalDateTime,day:Int,night:Int,isNight:Boolean):String{
    val start=if(isNight)night else day
    val date=if(now.hour*60+now.minute<start)now.toLocalDate().minusDays(1) else now.toLocalDate()
    return "$date/$start"
}

@Composable internal fun ScheduledAppearance(host:MainActivity,now:LocalDateTime){
    val s=host.settings
    val systemDark=isSystemInDarkTheme()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(s.scheduleMode,s.lastPeriod,now,systemDark,host.resume){
        if(!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) || host.preview || s.scheduleMode==0)return@LaunchedEffect
        val local=LocalDateTime.now()
        val dark=if(s.scheduleMode==1)systemDark else nightPeriod(local.hour*60+local.minute,s.dayStart,s.nightStart)
        val period=if(s.scheduleMode==1)"system/$dark" else periodKey(local,s.dayStart,s.nightStart,dark)
        if(s.lastPeriod==period)return@LaunchedEffect
        val choice=if(dark)s.nightStyle else s.dayStyle
        val draft=Settings(host,s)
        val value=choice.substringAfter(':')
        when(choice.substringBefore(':')){
            "theme"->{
                val i=value.toIntOrNull()?.takeIf{it in themes.indices} ?: return@LaunchedEffect
                draft.preset(i,i*5,true)
                draft.appColor=0;draft.railColor=0;draft.iconColor=0
            }
            "look"->draft.selectLook(value.toIntOrNull()?.takeIf{it in homeLooks.indices} ?: return@LaunchedEffect,emptyList())
            "own"->draft.loadLocalLook(s.looksJson().optJSONObject(value) ?: return@LaunchedEffect)
            else->return@LaunchedEffect
        }
        val art=s.scheduleArt && draft.wall in 0 until themes.size*5
        val keys=if(art){
            draft.rotate=false
            host.wallpaperSync.disconnect()
            scheduledKeys+setOf("wall","dim","rotate")
        }else scheduledKeys
        draft.lastPeriod=period
        s.applyFrom(draft,keys+"lastPeriod")
    }
}

@Composable internal fun SchedulePanel(host:MainActivity,done:()->Unit){
    val s=host.settings
    val draft=remember {Settings(host,s)}
    val choices=remember(s.savedLooks){buildMap {
        s.looksJson().keys().forEach{put("own:$it",it)}
        homeLooks.forEachIndexed{i,item->put("look:$i",item.title)}
        themes.forEachIndexed{i,item->put("theme:$i",item.name)}
    }}
    var picker by remember {mutableStateOf<String?>(null)}
    val timed=draft.scheduleMode==2
    val enabled=draft.scheduleMode!=0
    val use24=android.text.format.DateFormat.is24HourFormat(host)
    SectionTitle("Switch styles")
    Options(scheduleModes,draft.scheduleMode){draft.scheduleMode=it}
    Note(when(draft.scheduleMode){
        1->"Use the night style when Android’s dark theme is on."
        2->"Switch at local times. Luma catches up when you return Home."
        else->"Keep your current appearance until you change it."
    })
    if(enabled){
        for(day in listOf(true,false)){
            val label=if(day)"Day" else "Night"
            val key=if(day)draft.dayStyle else draft.nightStyle
            val minute=if(day)draft.dayStart else draft.nightStart
            val clock=LocalTime.of(minute/60,minute%60).format(DateTimeFormatter.ofPattern(if(use24)"HH:mm" else "h:mm a"))
            Spacer(Modifier.height(10.dp))
            PanelGroup {
                StudioRow(if(day)"sun" else "clock","$label style",choices[key] ?: "Choose",false){picker=label}
                if(timed)StudioRow("clock","Starts at",clock){
                    TimePickerDialog(host,{_,h,m->
                        if(day)draft.dayStart=h*60+m else draft.nightStart=h*60+m
                    },minute/60,minute%60,use24).show()
                }
            }
        }
        Note("Switch clock style, colors, fonts and icons. Your app layout and gestures stay in place. Manual edits last until the next switch.")
        Toggle("Use bundled artwork in Luma",draft.scheduleArt){draft.scheduleArt=it}
        if(draft.scheduleArt)Note("Bundled images replace rotation in Luma only. Android Home and Lock stay unchanged. Personal photos are never selected automatically.")
    }
    val same=timed && draft.dayStart==draft.nightStart
    val missing=enabled && (draft.dayStyle !in choices || draft.nightStyle !in choices)
    if(same)Note("Choose two different start times.")
    if(missing)Note("Select a replacement for the deleted look.")
    Button(enabled=!same&&!missing,onClick={
        draft.lastPeriod=""
        s.applyFrom(draft,scheduleKeys)
        done()
    },modifier=Modifier.fillMaxWidth().padding(vertical=10.dp).heightIn(min=50.dp)){
        LumaText(if(enabled)"Apply schedule" else "Save")
    }
    picker?.let{label->
        AlertDialog(onDismissRequest={picker=null},title={Text("$label style")},text={
            LazyColumn(Modifier.heightIn(max=420.dp)){
                for((prefix,title) in listOf("own" to "Saved looks","look" to "Home looks","theme" to "Themes")){
                    val keys=choices.keys.filter{it.startsWith("$prefix:")}
                    if(keys.isNotEmpty())item{Group(title)}
                    items(keys,key={it}){key->
                        val index=key.substringAfter(':').toIntOrNull()
                        val id=when(prefix){
                            "look"->homeLooks[checkNotNull(index)].wall
                            "theme"->checkNotNull(index)*5
                            else->null
                        }
                        Row(Modifier.fillMaxWidth().clickable{
                            if(label=="Day")draft.dayStyle=key else draft.nightStyle=key
                            picker=null
                        }.padding(vertical=6.dp).heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically){
                            if(id!=null)Box(Modifier.size(36.dp,44.dp).clip(RoundedCornerShape(10.dp))){Thumb(host,id)}
                            sText(choices.getValue(key),Modifier.weight(1f).padding(start=10.dp))
                            if(key==(if(label=="Day")draft.dayStyle else draft.nightStyle))
                                Glyph("check",Modifier.size(18.dp),studioTint())
                        }
                    }
                }
            }
        },confirmButton={TextButton(onClick={picker=null}){Text("Cancel")}})
    }
}
