package app.cineproj.luma

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.BatteryManager
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

internal fun greeting(hour:Int)=when(hour){
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..21 -> "Good evening"
    else -> "Good night"
}

private fun clockFormat(use24:Boolean)=DateTimeFormatter.ofPattern(if(use24)"HH:mm" else "h:mm a")

internal fun alarmText(now:LocalDateTime,alarm:LocalDateTime?,use24:Boolean):String {
    if(alarm==null || !alarm.isAfter(now))return "No alarm"
    val day=when(alarm.toLocalDate()){
        now.toLocalDate()->""
        now.toLocalDate().plusDays(1)->"Tomorrow "
        else->alarm.format(DateTimeFormatter.ofPattern("EEE "))
    }
    return "Alarm · "+day+alarm.format(clockFormat(use24))
}

internal fun batteryPercent(level:Int,scale:Int):Int?=
    if(scale>0 && level in 0..scale)(100.0*level/scale).roundToInt() else null

private fun Context.clockChanges(action:String)=callbackFlow<Intent>{
    val receiver=object:BroadcastReceiver(){
        override fun onReceive(context:Context,intent:Intent){
            if(intent.action==action)trySend(intent)
        }
    }
    val registered=runCatching{
        ContextCompat.registerReceiver(this@clockChanges,receiver,IntentFilter(action),ContextCompat.RECEIVER_NOT_EXPORTED)
    }.isSuccess
    // Battery sends a sticky initial value. Alarm changes only signal subsequent updates.
    if(action==AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)trySend(Intent(action))
    awaitClose{if(registered)unregisterReceiver(receiver)}
}.conflate()

private class ClockReadings(host:MainActivity,scope:CoroutineScope){
    private val active=SharingStarted.WhileSubscribed(replayExpirationMillis=0)
    val battery=host.clockChanges(Intent.ACTION_BATTERY_CHANGED).map {
        batteryPercent(it.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),it.getIntExtra(BatteryManager.EXTRA_SCALE,-1))
    }.stateIn(scope,active,null)
    val alarm=host.clockChanges(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED).map {
        withContext(Dispatchers.IO){
            runCatching{host.getSystemService(AlarmManager::class.java).nextAlarmClock?.triggerTime}.getOrNull()
        }
    }.stateIn(scope,active,null)
}

private val LocalReadings=staticCompositionLocalOf<ClockReadings>{error("Missing clock provider")}

@Composable internal fun ProvideClockReadings(host:MainActivity,content:@Composable ()->Unit){
    val scope=rememberCoroutineScope()
    val readings=remember(host){ClockReadings(host,scope)}
    CompositionLocalProvider(LocalReadings provides readings,content=content)
}

@Composable internal fun smartLine(host:MainActivity,s:Settings,now:LocalDateTime,use24:Boolean):String{
    if(!s.showBattery && !s.showAlarm)return ""
    val readings=LocalReadings.current
    val level=if(s.showBattery)readings.battery.collectAsStateWithLifecycle(host,Lifecycle.State.RESUMED).value else null
    val alarm=if(s.showAlarm){
        val trigger=readings.alarm.collectAsStateWithLifecycle(host,Lifecycle.State.RESUMED).value
        alarmText(now,trigger?.let{LocalDateTime.ofInstant(Instant.ofEpochMilli(it),ZoneId.systemDefault())},use24)
    }else null
    return listOfNotNull(level?.let{"$it% battery"},alarm).joinToString("   ·   ")
}

internal data class AgendaEvent(val start:LocalDateTime,val end:LocalDateTime,val allDay:Boolean,val title:String){
    fun on(day:LocalDate)=start<day.plusDays(1).atStartOfDay() && end>day.atStartOfDay()
    fun time(day:LocalDate,use24:Boolean):String {
        if(allDay || start<day.atStartOfDay() && end>=day.plusDays(1).atStartOfDay())return "All day"
        val format=clockFormat(use24)
        if(start.toLocalDate()<day)return "Until "+end.format(format)
        if(end.toLocalDate()>day)return "From "+start.format(format)
        return start.format(format)+" – "+end.format(format)
    }
}

internal fun agendaEvent(begin:Long,finish:Long,allDay:Boolean,title:String?,zone:ZoneId):AgendaEvent{
    // CalendarContract stores all-day dates at UTC midnight, even west of UTC.
    val at=if(allDay)ZoneOffset.UTC else zone
    val start=LocalDateTime.ofInstant(Instant.ofEpochMilli(begin),at)
    val end=LocalDateTime.ofInstant(Instant.ofEpochMilli(finish),at)
    return AgendaEvent(start,if(end>start)end else if(allDay)start.plusDays(1) else start.plusMinutes(1),
        allDay,title?.trim()?.take(180)?.ifBlank{null} ?: "Event")
}

internal fun nextLabel(items:List<AgendaEvent>,now:LocalDateTime,use24:Boolean):String?{
    val next=items.asSequence().filter{it.end>now}.minWithOrNull(compareBy<AgendaEvent>(
        {when{
            it.start>now -> 2
            it.allDay -> 1
            else -> 0
        }},{it.start})) ?: return null
    val whenText=when{
        next.allDay && next.start<=now -> "All day"
        next.allDay -> next.start.format(DateTimeFormatter.ofPattern("EEE"))
        next.start<=now -> "Now"
        else -> next.start.format(DateTimeFormatter.ofPattern("EEE "))+next.start.format(clockFormat(use24))
    }
    return whenText+"  ·  "+next.title
}

// Cover both UTC all-day events and local timed events without fetching two extra days.
internal fun agendaBounds(today:LocalDate,zone:ZoneId):Pair<Long,Long>{
    val last=today.plusDays(7)
    val from=minOf(today.atStartOfDay(ZoneOffset.UTC),today.atStartOfDay(zone))
    val until=maxOf(last.atStartOfDay(ZoneOffset.UTC),last.atStartOfDay(zone))
    return from.toInstant().toEpochMilli() to until.toInstant().toEpochMilli()
}

private fun MainActivity.readAgenda(today:LocalDate,zone:ZoneId,hideTitles:Boolean):List<AgendaEvent>{
    val first=today.atStartOfDay()
    val last=first.plusDays(7)
    val (from,until)=agendaBounds(today,zone)
    val uri=CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(uri,from)
    ContentUris.appendId(uri,until)
    return checkNotNull(contentResolver.query(uri.build(),eventColumns(hideTitles),
        "visible=1 AND (eventStatus!=2 OR eventStatus IS NULL)",null,"begin ASC")).use { cursor ->
        buildList {
            while(size<250 && cursor.moveToNext()){
                val item=agendaEvent(cursor.getLong(0),cursor.getLong(2),cursor.getInt(1)==1,
                    if(hideTitles)"Busy" else cursor.getString(3),zone)
                if(item.end>first && item.start<last)add(item)
            }
        }.sortedBy{it.start}
    }
}

internal data class Agenda(val today:LocalDate,val items:List<AgendaEvent>?=null,val failed:Boolean=false)
internal val LocalAgenda=compositionLocalOf{Agenda(LocalDate.now())}

private fun MainActivity.calendarChanges()=callbackFlow<Unit>{
    val observer=object:ContentObserver(null){
        override fun onChange(selfChange:Boolean){trySend(Unit)}
    }
    val registered=runCatching{
        contentResolver.registerContentObserver(CalendarContract.CONTENT_URI,true,observer)
    }.isSuccess
    trySend(Unit)
    awaitClose{if(registered)contentResolver.unregisterContentObserver(observer)}
}.conflate()

@Composable internal fun rememberAgenda(host:MainActivity,now:LocalDateTime):Agenda{
    val today=now.toLocalDate()
    val hide=host.settings.concealEvent
    val on=host.settings.event && remember(host.resume){host.hasCalendar()}
    if(!on)return remember(today){Agenda(today)}
    val zone=ZoneId.systemDefault()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var agenda by remember(hide,today,zone){mutableStateOf(Agenda(today))}
    LaunchedEffect(hide,today,zone,lifecycle){
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
            host.calendarChanges().collect {
                val items=withContext(Dispatchers.IO){runCatching{host.readAgenda(today,zone,hide)}.getOrNull()}
                agenda=Agenda(today,items,items==null)
                delay(250) // Coalesce provider notifications from a single sync.
            }
        }
    }
    return agenda
}

@Composable internal fun AgendaSection(host:MainActivity){
    val s=host.settings
    val agenda=LocalAgenda.current
    val on=s.event && host.hasCalendar()
    Toggle("Next calendar event",on){host.calendar(it)}
    if(!on){
        Note("Enable calendar access for your next event and a seven-day agenda. Events stay on this device.")
        return
    }
    CalendarPrivacy(s)
    val today=agenda.today
    var day by remember(today){mutableStateOf(today)}
    val use24=s.hour==2 || s.hour==0 && android.text.format.DateFormat.is24HourFormat(host)
    val tint=studioTint()
    SectionTitle(if(day==today)"Today" else day.format(DateTimeFormatter.ofPattern("EEEE, d MMM")),"Calendar"){
        host.calendarView(day)
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        repeat(7){index->
            val date=today.plusDays(index.toLong())
            val active=date==day
            val color=if(active)ink else Color.White
            Column(Modifier.width(52.dp).clip(RoundedCornerShape(17.dp)).background(if(active)tint else tile)
                .clickable{day=date}.semantics{selected=active}.padding(vertical=10.dp),
                horizontalAlignment=Alignment.CenterHorizontally){
                sText(date.format(DateTimeFormatter.ofPattern("EEE")),size=12,color=color)
                sText(date.dayOfMonth.toString(),size=20,color=color,bold=true)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    val events=remember(agenda,day){agenda.items?.filter{it.on(day)}}
    when{
        agenda.failed->Note("Couldn’t read the calendar. Check calendar access or open Calendar.")
        events==null->Note("Loading events…")
        events.isEmpty()->Note("No events scheduled for this day.")
        else->PanelGroup{
            events.forEachIndexed {i,event->
                if(i>0)androidx.compose.material3.HorizontalDivider(color=ink)
                Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.size(4.dp,37.dp).background(tint,RoundedCornerShape(2.dp)))
                    Column(Modifier.padding(start=12.dp)){
                        sText(event.time(day,use24),size=13,color=tint)
                        sText(event.title,bold=true)
                    }
                }
            }
        }
    }
    if(agenda.items?.size==250)Note("Showing up to 250 events this week. Open Calendar for the full list.")
}
