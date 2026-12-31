package app.cineproj.luma

import android.provider.AlarmClock
import android.provider.CalendarContract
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
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.window.Dialog
import org.json.JSONObject
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable fun Action(label:String,note:String="",onClick:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=55.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick=onClick)
        .padding(horizontal=9.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)){
            LumaText(label,fontSize=17.sp,fontWeight=FontWeight.Medium)
            if(note.isNotEmpty()) LumaText(note,color=subtle,fontSize=13.sp,lineHeight=18.sp)
        }
        Text("›",color=MaterialTheme.colorScheme.primary,fontSize=24.sp)
    }
}
@Composable fun Toggle(label:String,on:Boolean,set:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=54.dp).toggleable(on){set(it)}.padding(horizontal=8.dp),
        verticalAlignment=Alignment.CenterVertically){
        LumaText(label,fontSize=16.sp,modifier=Modifier.weight(1f))
        Switch(checked=on,onCheckedChange=null)
    }
}
@Composable fun Scale(label:String,value:Int,range:IntRange,suffix:String="",set:(Int)->Unit) {
    Row(Modifier.padding(start=8.dp,end=8.dp,top=12.dp)){
        LumaText(label,Modifier.weight(1f));LumaText("$value$suffix",color=MaterialTheme.colorScheme.primary,maxLines=1,fit=true,modifier=Modifier.widthIn(max=110.dp))
    }
    Slider(value.toFloat(),{set(it.roundToInt())},valueRange=range.first.toFloat()..range.last.toFloat())
}
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Options(names:List<String>,current:Int,select:(Int)->Unit){
    FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp)){
        names.forEachIndexed { i,name-> FilterChip(selected=i==current,onClick={select(i)},label={LumaText(name)}) }
    }
}
@Composable fun Note(text:String){
    LumaText(text,color=subtle,fontSize=14.sp,lineHeight=20.sp,modifier=Modifier.padding(8.dp))
}
@Composable fun Primary(label:String,run:()->Unit){
    Button(onClick=run,modifier=Modifier.fillMaxWidth().padding(vertical=6.dp).heightIn(min=50.dp)){LumaText(label)}
}
@Composable fun Group(title:String){
    LumaText(title,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold,
        modifier=Modifier.padding(start=8.dp,top=18.dp,bottom=6.dp))
}

@Composable fun PanelHeader(page:Page,title:String,back:()->Unit,enabled:Boolean,done:()->Unit){
    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth().heightIn(min=58.dp)){
        if(page!=Page.INTRO) IconButton(onClick=back){
            Icon(if(page==Page.MENU||page==Page.APP)Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack,"Back")
        }
        LumaText(title,face=if(page==Page.APP)LocalFonts.current.apps else LocalFonts.current.ui,fit=true,fontSize=23.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
        if(page!=Page.INTRO&&page!=Page.MENU&&page!=Page.APP)
            TextButton(enabled=enabled,onClick=done){LumaText("Done",fit=true,maxLines=1,modifier=Modifier.widthIn(max=60.dp))}
    }
    HorizontalDivider(color=tile)
}

@Composable internal fun EditorPanel(host:MainActivity,page:Page,active:List<Entry>,session:EditSession,
        weather:Forecast?,failed:Boolean,back:()->Unit,go:(Page)->Unit,find:()->Unit,restore:()->Unit){
    val s=session.draft
    val apply={go(Page.HOME)}
    CompositionLocalProvider(LocalSession provides session,LocalEditor provides s,
        LocalFonts provides FontSet(Face.GOOGLE),LocalMotion provides s.motion){
        Surface(color=charcoal,contentColor=Color.White,modifier=Modifier.fillMaxSize().editTouches(session)
            .clickable(interactionSource=null,indication=null,onClick={})){
            Box(Modifier.safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter){
                Column(Modifier.widthIn(max=580.dp).fillMaxSize()){
                    Column(Modifier.fillMaxWidth().weight(1f)){
                        when(page){
                            Page.MENU->StudioHub(host,active,back,go,find,restore,weather,failed)
                            Page.CLOCK->ClockStudio(host,active,back,go,weather,failed)
                            Page.ART->IconStudio(host,active,back,go)
                            Page.PALETTE->ColorStudio(host,active,back,go)
                            Page.DRAWER->DrawerEditor(host,s,active,back,apply)
                            Page.FONTS->FontStudio(host,active,back,apply)
                            else->{
                                val title=when(page){
                                    Page.PINS->"Favorites"
                                    Page.ADD_PINS->"Choose favorites"
                                    Page.TIME_ACTION->"Tap the time"
                                    else->"Choose an app"
                                }
                                StudioTop(title,back,apply)
                                Column(Modifier.fillMaxSize().padding(horizontal=18.dp)){
                                    when(page){
                                        Page.PINS->FavoritesPanel(host,active,go,weather,failed)
                                        Page.ADD_PINS->PinPicker(host,active)
                                        Page.TIME_ACTION->Column(Modifier.verticalScroll(rememberScrollState())){
                                            ClockActions(host,go,back)
                                        }
                                        Page.TIME_PICKER->ClockTargets(host,active){
                                            if(session.path.isEmpty())apply() else back()
                                        }
                                        else->Unit
                                    }
                                }
                            }
                        }
                    }
                    EditorBar(page,session)
                }
            }
        }
    }
}

@Composable fun Panels(host:MainActivity,page:Page,active:List<Entry>,picked:Entry?,candidate:Int,weather:Forecast?,
                       failed:Boolean,retry:()->Unit,back:()->Unit,go:(Page)->Unit,preview:(Int)->Unit){
    val s=host.settings
    if(page==Page.STYLES || page==Page.RESTORE){
        Surface(color=charcoal,contentColor=Color.White,modifier=Modifier.fillMaxSize().clickable(
            interactionSource=null,indication=null,onClick={})){
            Box(Modifier.safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter){
                CompositionLocalProvider(LocalFonts provides FontSet(Face.GOOGLE)){
                    Column(Modifier.widthIn(max=580.dp).fillMaxSize()){
                        if(page==Page.STYLES)LookLibrary(host,active,back,go)
                        else host.pendingAppearance?.let {RestorePreview(host,it,active,back){go(Page.HOME)}}
                    }
                }
            }
        }
        return
    }

    val title=when(page){
        Page.LOCK->"Lock screen"
        Page.INTRO->"Welcome to Luma"
        Page.WATCH->"Stopwatch"

        Page.WALLS->"Wallpapers"
        Page.LOOKS->"Themes"
        Page.THEME->themes[candidate].name
        Page.APP->picked?.title?:"App"
        Page.PRIVACY->"Privacy & security"
        Page.HIDDEN->"Hidden apps"
        Page.DETAILS->"At a glance"
        Page.AGENDA->"Agenda"
        Page.SCHEDULE->"Day & night"
        Page.WEATHER->"Weather"
        Page.ABOUT->"About Luma"
        else->""
    }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.4f)).clickable(interactionSource=null,indication=null,onClick=back)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),contentAlignment=Alignment.BottomCenter){
        Surface(color=ink,contentColor=Color.White,shape=RoundedCornerShape(topStart=30.dp,topEnd=30.dp),
            modifier=Modifier.widthIn(max=580.dp).fillMaxWidth().then(when(page){
                Page.APP, Page.INTRO -> Modifier.wrapContentHeight()
                else -> Modifier.fillMaxHeight(.96f)
            })
                .clickable(interactionSource=null,indication=null){}) {
            key(page){
                if(page==Page.LOCK)LockEditor(host,back){go(Page.HOME)}
                else Column(Modifier.padding(horizontal=18.dp,vertical=10.dp)){
                    if(page!=Page.SCHEDULE)PanelHeader(page,title,back,true){go(Page.HOME)}
                    else StudioTop(title,back,null)
                    if(page==Page.WALLS || page==Page.LOOKS)Gallery(host,page,preview,go)
                    else Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=16.dp)){
                        when(page){
                            Page.INTRO->{
                                Group("Make Luma your Home")
                                Note("Select Luma in Android’s Home chooser so the Home gesture returns here. Preview leaves your current launcher in place.")
                                if(!host.defaultHome) Primary("Set as default Home"){s.welcome=false;go(Page.HOME);host.setHome()}
                                Group("Your wallpaper, your clock")
                                Note("Hold the time, then choose Position. The clock stays locked on Home.")
                                Group("Find your apps")
                                Note("Tap the wallpaper for A–Z. Swipe up for apps or down to search. Tap the gear beside Search for settings.")
                                Group("Make it yours")
                                Note("Hold the wallpaper for settings. You can switch back at any time in Android’s Home app settings.")
                                Action("Preview Luma"){s.welcome=false;go(Page.HOME)}
                                PrivacyPolicyEntry(host)
                            }
                            Page.WATCH->Stopwatch()
                            Page.AGENDA->AgendaSection(host)
                            Page.SCHEDULE->SchedulePanel(host){go(Page.HOME)}

                            Page.DETAILS->Details(host,weather,failed,retry)
                            Page.WEATHER->WeatherPanel(host,weather,failed,retry,forecastFirst=true)
                            Page.THEME->ThemePreview(host,candidate){go(Page.HOME)}
                            Page.APP->if(picked!=null)AppOptions(host,picked,back)
                            Page.PRIVACY->PrivacyPanel(host){go(Page.HOME)}
                            Page.HIDDEN->Organize(host,active,page)
                            Page.ABOUT->About(host)
                            else->Unit
                        }
                    }
                }
            }
        }
    }
}
fun previewTime()=LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm"))

@Composable fun Thumb(host:MainActivity,id:Int){
    val image=host.thumbnails.image(id)
    image?.let {Image(it,null,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize())}
}

@Composable fun Gallery(host:MainActivity,page:Page,preview:(Int)->Unit,go:(Page)->Unit){
    val s=host.settings
    var saved by remember {mutableStateOf(false)}
    var chosen by remember {mutableIntStateOf(-1)}
    val theme=page==Page.LOOKS
    val selected=if(!theme && host.pendingPhoto!=0)PICKED_PHOTO else chosen
    val today=s.today()
    val starred=s.favorites
    val ids=if(theme)(0..11).toList() else (0..59).filter{!saved||it.toString() in starred}
    LazyVerticalGrid(columns=GridCells.Adaptive(if(theme)130.dp else 93.dp),
        horizontalArrangement=Arrangement.spacedBy(9.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        item(span={GridItemSpan(maxLineSpan)}){
            if(theme)Note("Choose a look, then pick one of five backgrounds. Matching fonts are optional.")
            else Column {
                val sync=host.wallpaperSync
                Toggle("Sync Android Home",s.syncAndroidHome){
                    if(!sync.busy){
                        s.syncAndroidHome=it
                        sync.disconnect()
                    }
                }
                if(s.syncAndroidHome){
                    Note("Home is the default for new images. Luma only stays private. Rotation follows an existing Home match.")
                    when {
                        sync.busy -> Note("Updating Android Home…")
                        sync.matched(today) -> Note("Android Home is synced.")
                        today!=-1 -> {
                            if(sync.notice.isNotEmpty())Note(sync.notice)
                            Action("Match Home now","Use the current Luma image on Android Home"){sync.matchHome()}
                        }
                    }
                }else Note("Luma only is the default. Choose another destination to update Android.")
                Action("Show phone wallpaper","Follow the current Android background"){
                    if(!sync.busy){sync.disconnect();s.rotate=false;s.wall=-1;go(Page.HOME)}
                }
                Action(if(host.importing)"Loading…" else "Choose a photo",
                    "Preview it and choose where to apply it"){
                    if(!host.importing && !sync.busy)host.importImage()
                }
                if(today!=-1){
                    Action("Edit current wallpaper","Crop, brightness, blur and dimming"){if(!sync.busy)chosen=today}
                    Action("Save a copy","Export the current image as a JPEG"){host.saveHomeImage(today)}
                }
                if(host.photoFile.exists()){
                    Action("Use my last photo"){chosen=-2}
                }
                RemovePrivatePhotos(host,-2){go(Page.HOME)}
                Toggle("Rotate wallpapers",s.rotate,sync::setRotation)
                if(s.rotate){
                    Group("Change wallpaper every")
                    Options(listOf("1 hr","3 hr","6 hr","12 hr","Day","Week"),rotationIntervals.indexOf(s.rotationHours)){
                        if(!sync.busy)s.rotationHours=rotationIntervals[it]
                    }
                    Note((if(starred.isEmpty())"Cycles through all 60 designs." else "Cycles through starred designs.")+
                        " Updates when Luma is visible, using local time.")
                }
                Scale("Dim background",s.dim,0..75,"%"){s.dim=it}
                Options(listOf("All 60","Saved · "+starred.size),if(saved)1 else 0){saved=it==1}
                if(ids.isEmpty())Note("Open a wallpaper and save it with the star.")
            }
        }
        items(ids.size,key={ids[it]}){n->
            val id=ids[n]
            if(theme) ThemeCard(host,id){preview(id)}
            else Column(Modifier.clip(RoundedCornerShape(15.dp)).clickable{chosen=id}){
                Box(Modifier.fillMaxWidth().aspectRatio(.56f).clip(RoundedCornerShape(15.dp)).background(tile)){
                    Thumb(host,id)
                    if(id.toString() in starred)Icon(Icons.Default.Star,"Saved",Modifier.padding(5.dp).size(19.dp),tint=warm)
                    if(today==id)Icon(Icons.Default.Check,"Selected",Modifier.align(Alignment.TopEnd).padding(6.dp)
                        .background(ink,CircleShape).padding(3.dp).size(16.dp),tint=Color.White)
                }
                LumaText(themes[id/5].name+" "+(id%5+1),fontSize=12.sp,fit=true,maxLines=1,
                    color=subtle,modifier=Modifier.fillMaxWidth().padding(4.dp))
            }
        }
    }
    if(selected!=-1)key(selected){
        val busy=host.wallpaperSync.busy
        var target by remember {
            val newImage=selected>=0 || selected==PICKED_PHOTO
            mutableStateOf(if(s.syncAndroidHome && (newImage || host.wallpaperSync.matched(selected)))
                WallpaperTarget.HOME else WallpaperTarget.PRIVATE)
        }
        fun close(){
            if(selected==PICKED_PHOTO)host.discardPendingPhoto()
            chosen=-1
        }
        val source=wallpaperBitmap(host,selected)
        val aspect=wallpaperAspect()
        val defaults=Framing(dim=if(target==WallpaperTarget.LOCK)0 else s.dim)
        var edited by remember {mutableStateOf<Framing?>(null)}
        val frame=edited ?: defaults
        val (photo,ready)=softenedPreview(source,frame.blur)
        Dialog(onDismissRequest={if(!busy)close()},properties=androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth=false,decorFitsSystemWindows=false)){
            Surface(color=ink,contentColor=Color.White,modifier=Modifier.fillMaxSize()){
                Box(Modifier.safeDrawingPadding(),contentAlignment=Alignment.TopCenter){
                    Column(Modifier.widthIn(max=580.dp).fillMaxSize().padding(horizontal=18.dp)){
                        StudioTop("Wallpaper",{close()},null,close=true,enabled=!busy)
                        CropEditor(host,photo,frame,aspect,target,{if(!busy)edited=it},actions={
                            if(selected>=0){
                                val id=selected.toString()
                                TextButton(enabled=!busy,onClick={
                                    s.saves=(if(id in starred)starred-id else starred+id).joinToString("|")
                                }){
                                    Icon(Icons.Default.Star,null,tint=if(id in starred)warm else Color.Gray)
                                    LumaText(if(id in starred)"Saved" else "Save",Modifier.padding(start=6.dp))
                                }
                            }
                            if(selected>=0)PhotoCredit(host,selected)
                        },raw=frame==defaults){
                            DestinationPicker(target,true,!busy){target=it}
                            Button(onClick={
                                if(source!=null && photo!=null){
                                    val crop=if(frame==defaults)null else WallpaperCrop(source,frame,aspect,photo)
                                    host.wallpaperSync.applyArtwork(selected,target,crop=crop){close();go(Page.HOME)}
                                }
                            },enabled=!busy && ready,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                                LumaText(if(busy)"Applying…" else target.applyLabel())
                            }
                            CropControls(frame){if(!busy)edited=it}
                        }
                    }
                }
            }
        }
    }
}

@Composable fun AppOptions(host:MainActivity,entry:Entry,back:()->Unit){
    val s=host.settings
    val id=entry.id
    val pinned=id in s.pinned
    var label by remember{mutableStateOf(entry.title)}
    val installed=host.entries.find {it.id==id}
    val original=installed?.title?:entry.title
    var customize by remember {mutableStateOf(false)}
    if(customize)SymbolDialog(entry,s){customize=false}
    Note(original+" · "+id.substringBefore('/'))
    Action("Change icon",s.overrides[id]?:"Follow icon style"){customize=true}
    Action(if(pinned)"Remove from favorites" else "Add to favorites"){
        s.pins=(if(pinned)s.pinned-id else s.pinned+id).joinToString("|");back()
    }
    AppPersonalization(host,entry,back)
    Action("Hide from Luma","Find hidden apps under Customize. This does not lock the app."){
        val hide={s.hideApp(id);back()}
        if(s.lockHidden)host.access.authenticate("Hide app in Luma",hide) else hide()
    }
    Action("Android app info"){host.start(entry,true)}
    if(installed?.canUninstall==true)Action("Uninstall","Android will ask you to confirm removal."){
        back()
        host.requestUninstall(installed)
    }
    OutlinedTextField(label,{label=it.take(60)},textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),visualTransformation=inputNumbers(),label={LumaText("App name")},singleLine=true,modifier=Modifier.fillMaxWidth())
    Primary("Save name"){
        val names=JSONObject(s.names())
        if(label.isBlank()||label.trim()==original)names.remove(id) else names.put(id,label.trim())
        s.aliases=names.toString();back()
    }
    TextButton(onClick={label=original}){LumaText("Reset name")}
}
@Composable fun Organize(host:MainActivity,active:List<Entry>,page:Page,scroll:ScrollState?=null){
    val pin=page==Page.PINS
    val s=if(pin)LocalEditor.current ?: host.settings else host.settings
    val list=remember(pin,active,s.pins,s.hidden,host.entries){
        if(pin)matching(active,'★',"",s.pinned) else {
            val blocked=s.blocked.hiddenPackages()
            host.entries.filter {it.packageName in blocked}.distinctBy {it.packageName}
        }
    }
    if(list.isEmpty()) Note(if(pin)"Hold an app in search or the alphabet list to add a favorite." else "No hidden apps.")
    val groups=s.groups()
    var dragged by remember(list){mutableIntStateOf(-1)}
    var target by remember(list){mutableIntStateOf(-1)}
    var delta by remember(list){mutableFloatStateOf(0f)}
    list.forEachIndexed { i,e-> key(e.id){
        val moving=dragged==i
        val shift=when{
            dragged<0 -> 0
            i>dragged && i<=target -> -1
            i<dragged && i>=target -> 1
            else -> 0
        }
        var rowY by remember {mutableFloatStateOf(0f)}
        Row(Modifier.fillMaxWidth().heightIn(min=60.dp).onPlaced {rowY=it.positionInParent().y}
            .zIndex(if(moving)1f else 0f).graphicsLayer {translationY=if(moving)delta else shift*size.height}
            .background(if(moving)tile else Color.Transparent,RoundedCornerShape(15.dp)),
            verticalAlignment=Alignment.CenterVertically){
            if(pin){
                fun move(to:Int){
                    s.pins=reorderPins(s.pinned,list.map {it.id},i,to).joinToString("|")
                }
                Box(Modifier.width(48.dp).height(60.dp).semantics {contentDescription="Drag to reorder "+e.title}
                    .pointerInput(list,i){
                        detectVerticalDragGestures(
                            onDragStart={dragged=i;target=i;delta=0f;host.tick()},
                            onDragCancel={dragged=-1},
                            onDragEnd={move(target);dragged=-1}
                        ){change,dy->
                            change.consume()
                            val y=rowY+delta-(scroll?.value ?: 0)
                            val extra=if(scroll!=null && (dy>0 && y+size.height>scroll.viewportSize || dy<0 && y<0))
                                scroll.dispatchRawDelta(dy) else 0f
                            delta=(delta+dy+extra).coerceIn(-i*size.height.toFloat(),(list.lastIndex-i)*size.height.toFloat())
                            target=i+(delta/size.height).roundToInt()
                        }
                    },contentAlignment=Alignment.Center){Icon(Icons.Default.Menu,null,tint=subtle)}
                Box(Modifier.weight(1f)){
                    FavoriteGroupPicker(e.title,groups,groups.members[e.id] ?: 0,groups.items.indices.toList()){choice->
                        s.pinGroups=groups.assign(e.id,choice).encode()
                    }
                }
                IconButton(enabled=i>0,onClick={move(i-1)}){Icon(Icons.Default.KeyboardArrowUp,"Move up")}
                IconButton(enabled=i<list.lastIndex,onClick={move(i+1)}){Icon(Icons.Default.KeyboardArrowDown,"Move down")}
                IconButton(onClick={s.pins=(s.pinned-e.id).joinToString("|")}){Icon(Icons.Default.Close,"Unpin")}
            }else{
                LumaText(e.title,Modifier.weight(1f),face=LocalFonts.current.apps,fontSize=LocalFonts.current.labelSize(16).sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                TextButton(onClick={
                    s.hidden=s.blocked.filterNot {it.substringBefore('/')==e.packageName}.joinToString("|")
                }){ LumaText("Show") }
            }
        }
    }}
}
@Composable fun Details(host:MainActivity,weather:Forecast?,failed:Boolean,retry:()->Unit){
    val s=host.settings
    Toggle("Show date",s.date){s.date=it}
    AgendaSection(host)
    Group("Weather")
    WeatherPanel(host,weather,failed,retry)
}
@Composable private fun WeatherPanel(host:MainActivity,weather:Forecast?,failed:Boolean,retry:()->Unit,forecastFirst:Boolean=false){
    val s=host.settings
    val grant=(host.application as LumaApplication).weather
    var city by remember(s.city,grant){mutableStateOf(s.city)}
    var lookup by remember(grant){mutableStateOf<WeatherSession?>(null)}
    val focus=LocalFocusManager.current
    val active=s.weatherEnabled
    val refresh=active && s.city==city.trim()
    val quickRetry=refresh && weather?.stale==true && forecastFirst
    if(active){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Column(Modifier.weight(1f)){
                Group("Temperature")
                Options(listOf("°C","°F"),if(s.fahrenheit)1 else 0){s.fahrenheit=it==1}
            }
            Column(Modifier.weight(1f)){
                Group("Wind speed")
                Options(listOf("km/h","mph"),if(s.windMph)1 else 0){s.windMph=it==1}
            }
        }
    }
    if(quickRetry)Primary("Retry now",retry)
    if(active && weather!=null && forecastFirst)WeatherOutlook(host,weather)
    if(active && weather==null)Note(if(failed)"Weather unavailable. Check your connection or try another city." else "Loading weather…")
    if(!active && s.city.isNotBlank())Note("Weather is off. Confirm your saved city to resume forecasts.")
    Note("Find city sends your search to Open-Meteo. Choosing a result enables forecasts using that city's coordinates. No GPS. The service sees your IP and may keep logs with coordinates for up to 90 days.")
    PrivacyPolicyEntry(host)
    OutlinedTextField(city,{city=it.take(100)},textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),
        visualTransformation=inputNumbers(),label={LumaText("City")},singleLine=true,modifier=Modifier.fillMaxWidth())
    if(refresh && !quickRetry)Primary("Refresh forecast",retry)
    if(city.isNotBlank()){
        val find={
            focus.clearFocus()
            lookup=WeatherSession(city.trim())
        }
        if(refresh)Action("Find city","Choose another match for this name",find)
        else Primary("Find city",find)
    }
    lookup?.let {request->
        CityPicker(host,request,{lookup=null}){place->
            if(lookup===request && (host.application as LumaApplication).weather===grant){
                lookup=null
                host.setWeather(place)
            }
        }
    }
    if(s.city.isNotBlank())Action(if(active)"Turn off weather" else "Forget saved city"){host.setWeather(null);city=""}
    if(!active || weather==null)WeatherCredits(host)
    else if(!forecastFirst)WeatherOutlook(host,weather)
}
@Composable private fun CityPicker(host:MainActivity,request:WeatherSession,cancel:()->Unit,choose:(WeatherPlace)->Unit){
    var matches by remember(request){mutableStateOf<List<WeatherPlace>?>(null)}
    var failed by remember(request){mutableStateOf(false)}
    DisposableEffect(request){onDispose {request.revoke()}}
    LaunchedEffect(request){
        val result=withContext(Dispatchers.IO){runCatching {request.findCities()}.getOrNull()}
        failed=result==null
        matches=result.orEmpty()
    }
    AlertDialog(onDismissRequest=cancel,title={Text("Choose a city")},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            when {
                failed->Note("City search unavailable. Check your connection and try again.")
                matches==null->LinearProgressIndicator(Modifier.fillMaxWidth())
                matches.isNullOrEmpty()->Note("No cities found. Check the spelling or include a region.")
                else->{
                    Note("Tap a city to show its weather.")
                    matches.orEmpty().forEach {place->
                        Action(place.name,place.region){choose(place)}
                    }
                }
            }
            WeatherLink(host,WeatherCredit.PLACES)
        }
    },confirmButton={TextButton(onClick=cancel){Text("Cancel")}})
}
@Composable fun About(host:MainActivity){
    Group("Luma 1.0.2")
    PrivacyPolicyEntry(host)
    Note("Hold an app to rename, pin, hide or uninstall it. Built-in apps have Android app info. Hold the wallpaper to reopen Customize. Hold the clock to edit its placement and size.")
    Action("Android Home settings","Select another launcher at any time"){host.homeSettings()}
    Note("Selected wallpapers can appear on Android Home, the lock screen or both. They can stay there after Luma is uninstalled. A photo on your lock screen is visible before unlocking. The alarms permission opens supported Clock screens. Luma never sets alarms. Weather is optional. Calendar data and app names stay local.")
    Group("Font licenses")
    val files=remember {host.assets.list("licenses").orEmpty().sorted()}
    var open by remember {mutableStateOf("")}
    files.forEach{ file->
        Action(file.removeSuffix(".txt").replaceFirstChar{it.uppercase()}){open=if(open==file)"" else file}
        if(open==file)Note(remember(file){host.assets.open("licenses/$file").bufferedReader().use{it.readText()}})
    }
}
