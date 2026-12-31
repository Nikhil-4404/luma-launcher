package app.cineproj.luma

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.text.TextAutoSize

import androidx.compose.animation.core.*
import android.app.WallpaperManager
import androidx.compose.ui.input.pointer.util.VelocityTracker

data class Placement(val x:Float,val y:Float,val scale:Int)
fun Settings.placement()=Placement(posX,posY,scale)

enum class Page { PRIVACY, STYLES, RESTORE, ART, PALETTE, FONTS, LOCK, ADD_PINS, POSITION, TIME_ACTION, TIME_PICKER, WATCH, HOME, INTRO, MENU, CLOCK, LOOKS, WALLS, THEME, DRAWER, DETAILS, APP, HIDDEN, PINS, WEATHER, ABOUT, AGENDA, SCHEDULE }
val ink=Color(0xff111318)
val tile=Color(0xff21242a)
val subtle=Color(0xffbfc1c7)
val warm=Color(0xffffc08c)

@Composable fun Luma(host:MainActivity) {
    val s=host.settings
    val fonts=remember(s.fontSpec,s.face){s.fonts()}
    CompositionLocalProvider(LocalFonts provides fonts,LocalMotion provides s.motion){
        ProvideClockReadings(host){LumaContent(host)}
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun LumaContent(host:MainActivity) {
    val s=host.settings
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    var now by remember { mutableStateOf(LocalDateTime.now().withSecond(0).withNano(0)) }
    val agenda=rememberAgenda(host,now)
    val next=remember(agenda,now,s.hour){
        agenda.items?.takeIf{it.isNotEmpty()}?.let{
            nextLabel(it,now,s.hour==2 || s.hour==0 && android.text.format.DateFormat.is24HourFormat(host))
        }
    }
    val app=host.application as LumaApplication
    val grant=app.weather
    var weather by remember(grant) { mutableStateOf<Forecast?>(null) }
    var weatherError by remember(grant) { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){
            while(isActive){
                now=LocalDateTime.now().withSecond(0).withNano(0)
                delay(60050L-System.currentTimeMillis()%60000)
            }
        }
    }
    LaunchedEffect(grant,retry,lifecycle){
        if(grant==null)return@LaunchedEffect
        val forecasts=grant.cache
        val city=grant.city
        weatherError=false
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED){
            while(isActive && app.weather===grant){
                weather=forecasts.current(city)
                val result=forecasts.get(city)
                if(app.weather!==grant)break
                // Replace a previous version's search text only after the saved ID resolves.
                grant.selectedName?.let {if(s.city!=it)s.setWeather(it,grant.placeId)}
                weather=result.forecast
                weatherError=result.forecast==null
                delay((result.expires-android.os.SystemClock.elapsedRealtime()).coerceAtLeast(1L))
            }
        }
    }
    var page by host.currentPage
    var editor by remember {mutableStateOf<EditSession?>(null)}
    var picked by remember { mutableStateOf<Entry?>(null) }
    var rail by remember { mutableStateOf(false) }
    var browsing by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var candidate by remember { mutableIntStateOf(0) }
    var draft by remember { mutableStateOf(s.placement()) }
    var tools by remember { mutableStateOf(true) }
    var timerReveal by remember { mutableIntStateOf(0) }
    val dynamic=if(s.followColors)WallpaperTint(host,s) else null
    LaunchedEffect(dynamic){if(s.followColors && dynamic!=null)s.accentColor=dynamic.toArgb()}
    val accent=s.settingsColor()
    val active=remember(host.entries,s.aliases,s.hidden){visibleApps(host.entries,s.blocked,s.names())}
    val directory=remember(active,s.pins,s.drawerGrid,s.drawerColumns){
        AppDirectory(active,s.pinned,includeEmpty=false,grid=s.drawerGrid,columns=s.drawerColumns)
    }
    // A pointer gesture may outlive the first asynchronous package load.
    val currentDirectory by rememberUpdatedState(directory)
    val state=rememberLazyListState()
    val searchState=rememberLazyListState()
    val focus=LocalFocusManager.current
    val home=page==Page.HOME
    val edit=page==Page.POSITION
    val reveal=remember { DrawerReveal() }
    val speed=LocalMotion.current
    val travel=with(LocalDensity.current){210.dp.toPx()}
    LaunchedEffect(browsing,reveal.tracking,reveal.releases,speed){reveal.settle(browsing,speed)}
    fun clear(){browsing=false;rail=false;reveal.release()}
    val access=host.access
    fun go(p:Page){
        if(page==Page.RESTORE && p!=Page.RESTORE)host.pendingAppearance=null
        if(page==Page.WALLS && p!=Page.WALLS)host.discardPendingPhoto()
        if(p.editable && !page.editable)editor=EditSession(host)
        if(p!=page)access.cancel()
        if(p!=Page.HIDDEN)access.leaveHidden()
        if(p==Page.HOME)access.lock()
        if(p==Page.APP)focus.clearFocus()
        if((p==Page.HOME && page!=Page.APP) || p==Page.MENU || p==Page.POSITION)clear()
        if(p==Page.POSITION){draft=s.placement();tools=true}
        page=p
    }
    fun fromEditor(p:Page){
        val session=editor ?: return
        when {
            p==Page.HOME -> {session.apply();go(p)}
            p.editable -> {
                if(page!=p)session.path.addLast(page)
                go(p)
            }
            else -> session.finish{go(p)}
        }
    }
    fun choose(l:Char){
        searching=l=='?'
        query=""
        if(searching)searchState.requestScrollToItem(0)
        else state.requestScrollToItem(currentDirectory.jump(l))
        reveal.release()
        browsing=true
        rail=false
    }
    fun gesture(action:Int){
        when(action){
            0 -> choose('★')
            1 -> choose('?')
            2 -> go(Page.MENU)
            10 -> go(Page.AGENDA)
            11 -> go(Page.WEATHER)
            12 -> go(Page.WATCH)
            13 -> if(!host.openVisibleShortcut(Intent(AlarmClock.ACTION_SHOW_ALARMS)))host.message("No available alarm app")
            14 -> if(s.hideRail)rail=!rail else choose(currentDirectory.letters.first{it!='★'})
        }
    }
    fun back(){
        if(page.editable){
            val session=editor ?: return go(Page.HOME)
            val parent=session.path.removeLastOrNull()
            if(parent==null)session.finish{go(Page.HOME)} else go(parent)
            return
        }
        when(page){
            Page.HOME -> clear()
            Page.INTRO -> {s.welcome=false;go(Page.HOME)}
            Page.WEATHER,Page.WATCH,Page.AGENDA -> go(Page.HOME)
            Page.APP -> {picked=null;go(Page.HOME)}
            Page.THEME -> page=Page.LOOKS
            Page.POSITION -> go(Page.CLOCK)
            else -> go(Page.MENU)
        }
    }
    val wall=s.today(now)
    val sync=host.wallpaperSync
    if(home && !browsing && s.scheduleMode!=0 && !sync.busy)ScheduledAppearance(host,now)
    LaunchedEffect(wall,host.resume,sync.busy,s.linkedHomeId){
        if(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))sync.refresh(wall)
    }
    // Use Android's actual surface after it confirms the image. This also shares its
    // wallpaper crop with the system launcher and the return-to-Home animation.
    val displayWall=if(sync.matched(wall)) -1 else wall
    val systemLight by produceState(false,displayWall,host.resume,s.linkedHomeId){
        if(displayWall==-1)value=withContext(Dispatchers.IO){
            runCatching {
                val color=WallpaperManager.getInstance(host).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                color!=null && Color(color.primaryColor.toArgb()).luminance()>.52f
            }.getOrDefault(false)
        }
    }
    LaunchedEffect(host.epoch){ if(host.epoch>0)clear() }
    LaunchedEffect(home){if(home)editor=null}
    LaunchedEffect(rail,browsing,s.delaySeconds,s.hideRail,home){
        if(home && rail && !browsing && s.hideRail){
            delay(s.delaySeconds*1000L);rail=false
        }
    }
    // AndroidX dispatches both button and gesture Back, including Android 16.
    // Preview may be dismissed. An active Home task stays at its root.
    val guardedSettings=s.lockSettings && page!=Page.HOME && page!=Page.WATCH && page!=Page.INTRO
    val guardedHidden=s.lockHidden && page==Page.HIDDEN
    val blocked=(guardedSettings && !access.settingsOpen) || (guardedHidden && !access.hiddenOpen)
    BackHandler(enabled=!home || browsing || rail || !host.preview) {
        if(blocked)go(Page.HOME) else back()
    }
    SecureWindow(host,guardedSettings || guardedHidden)
    val showRail=home && (rail || browsing || !s.hideRail)
    MaterialTheme(colorScheme=darkColorScheme(primary=accent,onPrimary=ink,surface=ink,background=ink,
        onSurface=Color.White,onBackground=Color.White,surfaceContainer=tile,secondaryContainer=Color(0xff30353c),onSecondaryContainer=Color.White)){
        // Keep locked content out of composition, including dialogs and outgoing animations.
        if(blocked){
            PrivacyCurtain(host,guardedHidden){go(Page.HOME)}
            return@MaterialTheme
        }
        if(page.editable)editor?.let {ConfirmEdits(it)}
        Box(Modifier.fillMaxSize()){
            val art=HomeBackground(host,displayWall,host.artVersion(displayWall))
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=s.dim/100f)))
            val placement=if(edit)draft else s.placement()
            val darkText=s.clockIsDark(art,placement,if(displayWall==-1)systemLight else null)
            val darkStatus=home && !browsing && remember(art,s.dim,systemLight){
                isLight(art,.5f,.025f,s.dim,systemLight)
            }
            val hide=home && s.hideStatus
            val visible=WindowInsets.areStatusBarsVisible
            LaunchedEffect(hide,darkStatus,host.resume,s.systemReveal){
                host.bars(hide,darkStatus)
            }
            LaunchedEffect(hide,visible,timerReveal,s.systemReveal){
                if(hide && visible && !s.systemReveal){
                    delay(3000)
                    host.bars(true,darkStatus)
                }
            }
            if(!browsing && home){
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility
                    .union(WindowInsets.navigationBarsIgnoringVisibility).union(WindowInsets.displayCutout))
                    .combinedClickable(
                        onClickLabel=if(!s.hideRail)"Search apps" else if(rail)"Hide alphabet" else "Show alphabet",
                        onLongClickLabel="Hold wallpaper",
                        onLongClick={gesture(s.hold)},
                        onDoubleClick=if(s.doubleTap!=3)({gesture(s.doubleTap)}) else null,
                        onClick={if(!s.hideRail)choose('?')else rail=!rail})
                    .pointerInput(s.swipeUp,s.swipeDown,s.swipeLeft,s.swipeRight,s.systemReveal,s.hideStatus,travel){
                        val velocity=VelocityTracker()
                        var vertical=0f
                        var horizontal=0f
                        var top=false
                        detectDragGestures(onDragStart={
                            velocity.resetTracking()
                            vertical=0f;horizontal=0f
                            top=it.y<56.dp.toPx() && s.hideStatus && !s.systemReveal
                        },onDragEnd={
                            val threshold=42.dp.toPx()
                            if(abs(horizontal)>abs(vertical)){
                                if(abs(horizontal)>threshold)gesture(if(horizontal<0)s.swipeLeft else s.swipeRight)
                            }else if(vertical>threshold){
                                if(top){timerReveal++;host.bars(false,darkStatus)}
                                else gesture(s.swipeDown)
                            }else if(s.swipeUp==0){
                                if(shouldOpen(-vertical/density,-velocity.calculateVelocity().y/density))gesture(0)
                            }else if(vertical< -threshold)gesture(s.swipeUp)
                            reveal.release()
                        },onDragCancel={reveal.release()}){change,distance->
                            change.consume()
                            velocity.addPosition(change.uptimeMillis,change.position)
                            horizontal+=distance.x
                            vertical+=distance.y
                            if(s.swipeUp==0 && (vertical< -abs(horizontal) || reveal.tracking)){
                                if(!reveal.tracking){
                                    searching=false
                                    query=""
                                    state.requestScrollToItem(0)
                                }
                                reveal.move(if(abs(horizontal)>abs(vertical))0f else drawerFraction(-vertical,travel))
                            }
                        }
                    }.semantics {contentDescription="Luma home"
                        customActions=listOf(CustomAccessibilityAction("Search apps"){choose('?');true},
                            CustomAccessibilityAction("Customize"){go(Page.MENU);true})})
            }
            if(edit) Box(Modifier.fillMaxSize().clickable(interactionSource=null,indication=null){tools=!tools})
            val hidden by remember { derivedStateOf {reveal.progress>=1f} }
            val foreground=Modifier.fillMaxSize().graphicsLayer {
                alpha=(1f-reveal.progress*2.1f).coerceAtLeast(0f)
                translationY=-travel*.22f*reveal.progress
            }
            // An invisible rail can catch a scrub on bare wallpaper, never a tap on a favorite.
            if(home) Box(Modifier.align(if(s.left)Alignment.CenterStart else Alignment.CenterEnd)
                .zIndex(if(showRail)1f else 0f)){
                Alphabet(host,directory,state,browsing,searching,showRail,darkText,{rail=true}){letter -> choose(letter)}
            }
            if(!hidden){
                Box(foreground){
                    HomeClock(host,now,next,weather,weatherError,showRail,darkText,placement,edit,
                        {draft=it},{tools=false},{go(Page.CLOCK)},{go(Page.WEATHER)},onAgenda={go(Page.AGENDA)}){
                        when(s.timeAction){
                            2 -> go(Page.WATCH)
                            4 -> Unit
                            else -> if(!host.openTime())go(Page.TIME_PICKER)
                        }
                    }
                }
            }
            if(!hidden && home && s.homePins){
                val favorites=directory.favorites
                if(favorites.isNotEmpty())Box(foreground){HomeFavorites(host,favorites,showRail,
                    {host.start(it)},{picked=it;go(Page.APP)})}
            }
            if(!browsing && home && s.homeGear){
                SettingsGear(Modifier.align(if(s.left)Alignment.TopEnd else Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.displayCutout))
                    .padding(12.dp).graphicsLayer { alpha=(1f-reveal.progress*2.1f).coerceAtLeast(0f) },
                    s.gearSize.dp,s.gearAlpha/100f){go(Page.MENU)}
            }
            if(!browsing && home && !host.defaultHome){
                FilledTonalButton(onClick=host::setHome,modifier=Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding().padding(bottom=12.dp)){
                    LumaText("Preview   ·   Set as default Home")
                }
            }
            if(browsing || reveal.visible){
                val shade=if(searching)ink.copy(.94f) else Color.Black.copy(1f-s.drawerTransparency/100f)
                if(!searching && s.drawerBlur>0)Frost(host,s,s.drawerBlur,Modifier.fillMaxSize().graphicsLayer{alpha=reveal.progress})
                Box(Modifier.fillMaxSize().drawBehind { drawRect(shade.copy(alpha=shade.alpha*reveal.progress)) })
                Box(Modifier.fillMaxSize().graphicsLayer{
                    translationY=(1f-reveal.progress)*travel
                    alpha=((reveal.progress-.20f)*1.25f).coerceIn(0f,1f)
                }){
                    CompositionLocalProvider(LocalContentColor provides Color.White){
                        Drawer(host,active,directory,if(searching)searchState else state,searching,reveal,travel,
                            query,{query=it;searchState.requestScrollToItem(0)},{choose('?')},{clear()},
                            {clear();host.start(it)}, {picked=it;go(Page.APP)},{go(Page.MENU)})
                    }
                }
            }
            if(edit && !tools)LumaText("Tap wallpaper for controls",color=Color.White,modifier=Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(12.dp).background(ink.copy(.82f),CircleShape).padding(12.dp))
            if(edit && tools)PositionControls(draft,{draft=it},{tools=false},::back){
                s.posX=draft.x;s.posY=draft.y;s.scale=draft.scale
                go(Page.HOME)
            }
            val target=if(edit)Page.HOME else page
            key(guardedSettings,guardedHidden){
                AnimatedContent(target,transitionSpec={
                    when {
                        initialState==Page.HOME -> (fadeIn(tween(motionMs(speed,165),easing=FastOutSlowInEasing))+slideInVertically(tween(motionMs(speed,235),easing=FastOutSlowInEasing)){it/5}) togetherWith fadeOut(tween(motionMs(speed,90),easing=FastOutSlowInEasing))
                        targetState==Page.HOME -> fadeIn(tween(motionMs(speed,75),easing=FastOutSlowInEasing)) togetherWith (fadeOut(tween(motionMs(speed,150),easing=FastOutSlowInEasing))+slideOutVertically(tween(motionMs(speed,180),easing=FastOutSlowInEasing)){it/6})
                        else -> {
                            val dir=if(targetState==Page.MENU || initialState==Page.THEME || initialState==Page.TIME_PICKER) -1 else 1
                            (fadeIn(tween(motionMs(speed,165),easing=FastOutSlowInEasing))+slideInHorizontally(tween(motionMs(speed,210),easing=FastOutSlowInEasing)){dir*it/7}) togetherWith
                                (fadeOut(tween(motionMs(speed,110),easing=FastOutSlowInEasing))+slideOutHorizontally(tween(motionMs(speed,170),easing=FastOutSlowInEasing)){-dir*it/8})
                        }
                    }.using(null)
                },modifier=Modifier.fillMaxSize(),label="Customize"){p->
                    if(p!=Page.HOME){
                        CompositionLocalProvider(LocalAgenda provides agenda,LocalSystemLight provides (if(displayWall==-1)wall to systemLight else null)){
                            if(p.editable){
                                val session=remember {editor}
                                if(session!=null)EditorPanel(host,p,active,session,weather,weatherError,::back,::fromEditor,
                                    {go(Page.HOME);choose('?')},{go(Page.HOME);host.restore()})
                            }else Panels(host,p,active,picked,candidate,weather,weatherError,{grant?.cache?.invalidate();retry++},::back,::go,
                                {candidate=it;page=Page.THEME})
                        }
                    }
                }
            }
        }
    }
}

private val LocalSystemLight=compositionLocalOf<Pair<Int,Boolean>?>{null}

@Composable fun Settings.clockIsDark(bitmap:android.graphics.Bitmap?,placement:Placement=this.placement(),
                                    systemLight:Boolean?=LocalSystemLight.current?.takeIf {it.first==today()}?.second):Boolean {
    if(!autoText)return darkText
    return remember(bitmap,placement,dim,systemLight){
        isLight(if(systemLight!=null)null else bitmap,.12f+placement.x*.76f,.09f+placement.y*.82f,dim,systemLight==true)
    }
}

private fun isLight(bitmap:android.graphics.Bitmap?,x:Float,y:Float,dim:Int,systemLight:Boolean):Boolean {
    if(bitmap==null)return systemLight && dim<35
    var total=0f
    for(i in -1..1)for(j in -1..1) {
        val px=((x+i*.085f).coerceIn(0f,1f)*(bitmap.width-1)).roundToInt()
        val py=((y+j*.018f).coerceIn(0f,1f)*(bitmap.height-1)).roundToInt()
        total+=Color(bitmap.getPixel(px,py)).luminance()
    }
    return total/9f*(1f-dim/100f).pow(2.2f)>.24f
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun HomeClock(host:MainActivity,now:LocalDateTime,event:String?,weather:Forecast?,failed:Boolean,
                       visibleRail:Boolean,dark:Boolean,placement:Placement,edit:Boolean,
                       move:(Placement)->Unit,hideTools:()->Unit,onStyle:()->Unit,onForecast:()->Unit,
                       preview:Boolean=false,s:Settings=host.settings,onBounds:((Rect)->Unit)?=null,
                       onAgenda:()->Unit={},onTime:()->Unit){
    val density=LocalDensity.current
    val current by rememberUpdatedState(placement)
    val fg=s.inkColor(if(dark)Color(0xff111216) else Color.White)
    val reserve=if(visibleRail && !s.hideRail) 53.dp else 12.dp
    val padLeft=if(s.left) reserve else 12.dp
    val padRight=if(!s.left) reserve else 12.dp
    val safe=WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.navigationBarsIgnoringVisibility)
        .union(WindowInsets.displayCutout)
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(safe).padding(top=6.dp,bottom=8.dp)){
        var item by remember {mutableStateOf(IntSize.Zero)}
        val w=constraints.maxWidth;val h=constraints.maxHeight
        val start=with(density){padLeft.roundToPx()};val end=with(density){padRight.roundToPx()}
        val size=minOf(50f,maxWidth.value*.118f,maxHeight.value*.128f)*placement.scale/100
        val cap=maxWidth-padLeft-padRight
        val dx by rememberUpdatedState(w-item.width-start-end)
        val dy by rememberUpdatedState(h-item.height)
        val adjust=if(!edit)Modifier else Modifier.pointerInput(Unit){
            var value=current
            detectDragGestures(onDragStart={
                value=current
                host.tick()
                hideTools()
            }){change,amount->
                change.consume()
                value=value.copy(x=moved(value.x,amount.x,dx),y=moved(value.y,amount.y,dy))
                move(value)
            }
        }
        Box(Modifier.absoluteOffset {
            val margin=with(density){12.dp.roundToPx()}
            val x=placed(placement.x,w,item.width,margin,margin).coerceIn(start,(w-end-item.width).coerceAtLeast(start))
            IntOffset(x,placed(placement.y,h,item.height,0,0))
        }.widthIn(max=cap).heightIn(max=maxHeight).onSizeChanged {item=it}.then(adjust)
            .then(if(onBounds==null)Modifier else Modifier.onGloballyPositioned {onBounds(it.boundsInRoot())})){
            ClockBlock(host,s,now,size,fg,event,weather,failed,edit || preview,preview,onStyle,onForecast,onTime,onAgenda)
        }
    }
}

@Composable fun ClockBlock(host:MainActivity,s:Settings,now:LocalDateTime,size:Float,fg:Color,
        event:String?=null,weather:Forecast?=null,failed:Boolean=false,edit:Boolean=true,preview:Boolean=true,
        onStyle:()->Unit={},onForecast:()->Unit={},onTime:()->Unit={},onAgenda:()->Unit={}){
    val use24=s.hour==2 || (s.hour==0 && android.text.format.DateFormat.is24HourFormat(host))
    val time=now.format(DateTimeFormatter.ofPattern(if(use24)"HH:mm" else "h:mm"))
    val date=now.format(DateTimeFormatter.ofPattern(if(s.style==18)"d MMM" else datePatterns[s.dateFormat]))
        .let {if(s.dateFormat in 2..3 || s.look==3)it.uppercase() else it}
    val alignment=when(s.dateAlign){1->Alignment.CenterHorizontally;2->Alignment.End;else->Alignment.Start}
    val shadow=Shadow(Color.Black.copy(alpha=s.clockShadow/100f),Offset(1f,2f),8f)
    val details=(size*s.detailScale/s.scale*.32f).coerceIn(11f,26f)
    val infoStyle=TextStyle(color=fg,fontSize=details.sp,shadow=shadow,
        letterSpacing=if(s.dateFormat in 2..3).10.em else 0.em)
    val sample=preview && !host.settings.weatherEnabled && s.look in listOf(1,5)
    val weatherVisible=host.settings.weatherEnabled || sample
    val credit=weather!=null && host.settings.weatherEnabled
    val degrees=(weather?.degrees ?: if(sample)24.0 else null)?.let {
        (if(weather?.stale==true)"~" else "")+displayTemperature(it,host.settings.fahrenheit)+"°"
    } ?: if(failed)"Retry" else "…"
    val condition=if(sample)WeatherCondition.SUN else weather?.condition
    val weatherTap=if(edit)Modifier else Modifier.clickable(onClick=onForecast)
    val dateTap=if(edit)Modifier else Modifier.clickable{if(s.event)onAgenda() else host.calendarView()}
    val smart=smartLine(host,s,now,use24)
    Box {
        if(s.clockGlass)Glass(host,s,Modifier.matchParentSize(),preview)
        Row(Modifier.padding(horizontal=if(s.clockGlass)20.dp else 4.dp,vertical=if(s.clockGlass)12.dp else 4.dp),
            verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f,fill=false),horizontalAlignment=alignment){
                if(s.showGreeting)LumaText(greeting(now.hour),style=infoStyle,maxLines=1,fit=true)
                ClockText(s.style,time,now.dayOfWeek.name.take(3),size,fg,
                    if(edit)Modifier else Modifier.combinedClickable(onClickLabel="Time shortcut",onLongClickLabel="Clock settings",
                        onLongClick=onStyle,onClick=onTime),shadow,custom=s.fonts().clock,twoTone=s.twoTone)
                if(s.date || (weatherVisible&&!s.clockGlass) || s.style==18){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        if(s.date||s.style==18){
                            LumaText(listOfNotNull(if(s.style==18)time else null,if(s.date)date else null).joinToString("  ·  "),
                                style=infoStyle,maxLines=1,fit=true,overflow=TextOverflow.Ellipsis,
                                modifier=Modifier.weight(1f,fill=false).then(dateTap).padding(vertical=3.dp))
                        }
                        if(weatherVisible&&!s.clockGlass)Row(weatherTap.padding(start=6.dp,top=4.dp,bottom=4.dp),
                            verticalAlignment=Alignment.CenterVertically){
                            if(s.date)LumaText(" ·  ",style=infoStyle)
                            condition?.let { Glyph(it.glyph,Modifier.size(details.dp).semantics { contentDescription=it.label },
                                if(it==WeatherCondition.SUN && !s.darkText)Color(0xffffdf9c) else fg) }
                            LumaText(" $degrees",style=infoStyle)
                        }
                    }
                }
                if(credit && !s.clockGlass)WeatherLink(host,WeatherCredit.FORECAST,infoStyle,edit)
                if(smart.isNotEmpty())LumaText(smart,style=infoStyle,maxLines=1,fit=true,overflow=TextOverflow.Ellipsis)
                if(s.event && event!=null)LumaText(event,style=infoStyle,maxLines=1,overflow=TextOverflow.Ellipsis,
                    modifier=dateTap.padding(vertical=4.dp))
            }
            if(s.clockGlass && weatherVisible){
                Spacer(Modifier.width(16.dp))
                Box(Modifier.height(58.dp).width(1.dp).background(fg.copy(.38f)))
                Column(Modifier.padding(start=16.dp,end=6.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Column(weatherTap,horizontalAlignment=Alignment.CenterHorizontally){
                        condition?.let { Glyph(it.glyph,Modifier.size(26.dp).semantics { contentDescription=it.label },fg) }
                        LumaText(degrees,fontSize=21.sp,color=fg,maxLines=1,fit=true)
                    }
                    if(credit)Box(Modifier.widthIn(max=90.dp)){WeatherLink(host,WeatherCredit.FORECAST,infoStyle,edit)}
                }
            }
        }
    }
}

fun MainActivity.calendarView(day:LocalDate=LocalDate.now()){
    val instant=day.atTime(LocalTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val agenda=Intent(Intent.ACTION_VIEW,Uri.parse("content://com.android.calendar/time/"+instant))
    if(!openVisibleShortcut(agenda))message("No available calendar app")
}

val clockNames=listOf("Classic","Light","Rounded","Geometric","Brush","Ink","Stencil","Pixel","Inline","Stripes",
    "Bold","Editorial","Thin stack","Split light","Heavy stack","Split heavy","Condensed","Round stack","Day","Script")
private val fontMap=intArrayOf(0,0,R.font.righteous,R.font.audiowide,R.font.pacifico,R.font.caveatbrush,
    R.font.blackopsone,R.font.pressstart2p,R.font.bungeeinline,R.font.monoton,R.font.bungee,R.font.abrilfatface,
    0,0,R.font.bungee,R.font.bungee,R.font.bebasneue,R.font.righteous,R.font.spacemono,R.font.allura)
@Composable fun ClockText(index:Int,time:String,day:String,size:Float,fg:Color,mod:Modifier=Modifier,shadow:Shadow?=null,custom:Face?=LocalFonts.current.clock,twoTone:Boolean=false){
    val stack=index in 12..17
    val face=custom?.family ?: remember(index){if(fontMap[index]==0)FontFamily.SansSerif else FontFamily(Font(fontMap[index]))}
    val weight=if(index in listOf(1,12,13))FontWeight.Light else FontWeight.Normal
    val digits=if(stack)time.padStart(5,'0').replace(':','\n') else if(index==18)day else time
    val label=buildAnnotatedString {
        append(digits)
        if(stack && twoTone)addStyle(SpanStyle(color=fg.copy(alpha=.66f)),3,digits.length)
        else if(index==13||index==15){
            addStyle(SpanStyle(color=fg.copy(alpha=.48f)),0,1)
            addStyle(SpanStyle(color=fg.copy(alpha=.48f)),digits.length-1,digits.length)
        }
    }
    val px=if(custom!=null)size else when(index){7->size*.69f;9,10,14,15->size*.86f;else->size}
    // A changed auto-size ceiling alone can leave the previous measured layout in place.
    // Recreate the text node on resize, keeping user gestures and clock placement intact.
    key(index,px,face) {
        Text(label,modifier=mod,color=fg,fontFamily=face,fontWeight=weight,maxLines=if(stack)2 else 1,softWrap=false,
            style=TextStyle(shadow=shadow,lineHeight=if(stack)1.em else 1.27.em),
            autoSize=TextAutoSize.StepBased(minFontSize=10.sp,maxFontSize=px.coerceAtLeast(11f).sp,stepSize=1.sp))
    }
}
