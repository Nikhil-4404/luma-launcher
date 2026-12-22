package app.cineproj.luma

import android.content.Intent
import android.net.Uri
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

@Composable fun Panels(host:MainActivity,page:Page,active:List<Entry>,picked:Entry?,candidate:Int,weather:Forecast?,
                       failed:Boolean,retry:()->Unit,back:()->Unit,go:(Page)->Unit,preview:(Int)->Unit,find:()->Unit){
    val s=host.settings
    if(page==Page.MENU || page==Page.CLOCK || page==Page.ART || page==Page.STYLES || page==Page.PALETTE){
        Surface(color=charcoal,contentColor=Color.White,modifier=Modifier.fillMaxSize().clickable(
            interactionSource=null,indication=null,onClick={})){
            Box(Modifier.safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter){
                CompositionLocalProvider(LocalFonts provides FontSet(Face.GOOGLE)){
                    Column(Modifier.widthIn(max=580.dp).fillMaxSize()){
                        when(page){
                            Page.MENU->StudioHub(host,active,back,go,find)
                            Page.CLOCK->ClockStudio(host,active,back,go)
                            Page.ART->IconStudio(host,active,back,go)
                            Page.STYLES->LookLibrary(host,active,back,go)
                            Page.PALETTE->ColorStudio(host,active,back,go)
                            else->Unit
                        }
                    }
                }
            }
        }
        return
    }
    val title=when(page){
        Page.ART,Page.PALETTE,Page.STYLES->""
        Page.LOCK->"Lock screen"
        Page.ADD_PINS->"Choose favorites"
        Page.INTRO->"Welcome to Luma"
        Page.MENU->"Customize"
        Page.FONTS->"Font packs"
        Page.CLOCK->"Clock style"
        Page.POSITION->"Position"
        Page.TIME_PICKER->"Choose an app"
        Page.TIME_ACTION->"Tap the time"
        Page.WATCH->"Stopwatch"
        Page.LETTERS->"Home & gestures"
        Page.WALLS->"Wallpapers"
        Page.LOOKS->"Themes"
        Page.THEME->themes[candidate].name
        Page.APP->picked?.title?:"App"
        Page.PINS->"Favorites"
        Page.HIDDEN->"Hidden apps"
        Page.DETAILS->"At a glance"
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
                else if(page==Page.FONTS){
                    // Keep the editor readable even when the preview uses a display face.
                    CompositionLocalProvider(LocalFonts provides FontSet()){
                        FontStudio(host,active,back){draft->s.applyFonts(draft);go(Page.HOME)}
                    }
                }else Column(Modifier.padding(horizontal=18.dp,vertical=10.dp)){
                    PanelHeader(page,title,back,true){go(Page.HOME)}
                    if(page==Page.PINS)FavoritesPanel(host,active,go,weather,failed)
                    else if(page==Page.ADD_PINS)PinPicker(host,active)
                    else if(page==Page.TIME_PICKER)ClockTargets(host,active){go(Page.HOME)}
                    else if(page==Page.WALLS || page==Page.LOOKS)Gallery(host,page,preview,go)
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
                            }
                            Page.TIME_ACTION->ClockActions(host,go)
                            Page.WATCH->Stopwatch()
                            Page.LETTERS->HomeOptions(host)
                            Page.DETAILS, Page.WEATHER->Details(host,weather,failed,retry)
                            Page.THEME->ThemePreview(host,candidate){go(Page.HOME)}
                            Page.APP->if(picked!=null)AppOptions(host,picked,back)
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
@Composable fun HomeOptions(host:MainActivity){
    val s=host.settings
    Group("Animation speed")
    Options(listOf("Off","Fast","Normal","Gentle"),s.motion){s.motion=it}
    GestureControls(s)
    Group("App drawer")
    Toggle("Settings gear on Home",s.homeGear){s.homeGear=it}
    Note("The gear is always available beside Search in the app drawer.")
    Scale("Opening position",s.drawerStart,0..60,"%"){s.drawerStart=it}
    Scale("Wallpaper transparency",s.drawerTransparency,0..100,"%"){s.drawerTransparency=it}
    Note("Opening position leaves space above your first apps. Scroll up to fill the screen. At 100% transparency the drawer adds no tint.")
    Group("Alphabet")
    Toggle("Auto-hide A–Z",s.hideRail){s.hideRail=it}
    if(s.hideRail){
        val times=listOf(1,3,5,10)
        Options(times.map{"$it sec"},times.indexOf(s.delaySeconds)){s.delaySeconds=times[it]}
    }
    Toggle("Show letters on the left",s.left){s.left=it}
    Note("Tap the wallpaper or slide along the edge for A–Z. Scroll anywhere in the list. Pull down from the top of the list to return Home.")
    Group("Status bar")
    Toggle("Auto-hide on Home",s.hideStatus){s.hideStatus=it}
    if(s.hideStatus){
        Toggle("Use Android’s temporary bar",s.systemReveal){s.systemReveal=it}
        Note(if(s.systemReveal)"Swipe down from the top edge. Your phone controls the tint and timeout."
            else "Swipe down near the top for a three-second reveal. If edge gestures differ on your device, try Android’s temporary bar.")
    }
    Group("App list")
    Toggle("Show app icons",s.icons){s.icons=it;if(!it)s.drawerNames=true}
    Options(listOf("Sans","Serif","Mono","Round"),legacyFaces.indexOf(LocalFonts.current.apps)){
        s.face=it
        s.applyFonts(s.fonts().copy(apps=legacyFaces[it]))
    }
    Scale("Base app name size",s.textSize,14..26," sp"){s.textSize=it}
    Scale("Row height",s.rowHeight,48..78," dp"){s.rowHeight=it}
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
    LaunchedEffect(host.pendingPhoto,theme){if(!theme && host.pendingPhoto!=0)chosen=PICKED_PHOTO}
    val today=wallpaperIndex(s.wall,s.rotate,LocalDate.now().toEpochDay(),s.favorites)
    val starred=s.favorites
    val ids=if(theme)(0..11).toList() else (0..59).filter{!saved||it.toString() in starred}
    LazyVerticalGrid(columns=GridCells.Adaptive(if(theme)130.dp else 93.dp),
        horizontalArrangement=Arrangement.spacedBy(9.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        item(span={GridItemSpan(maxLineSpan)}){
            if(theme)Note("Choose a look, then pick one of five backgrounds. Matching fonts are optional.")
            else Column {
                val sync=host.wallpaperSync
                Toggle("Sync Android Home",s.syncAndroidHome){
                    s.syncAndroidHome=it
                    if(it)sync.applySelection(today) else sync.disconnect()
                }
                if(s.syncAndroidHome){
                    Note("Home is the default for new images. You can also choose Lock only or Both. Daily rotation updates Home only.")
                    when {
                        sync.busy -> Note("Updating Android Home…")
                        sync.matched(today) -> Note("Android Home is synced.")
                        today!=-1 -> {
                            if(sync.notice.isNotEmpty())Note(sync.notice)
                            Action("Match Home now","Use the current Luma image on Android Home"){sync.applySelection(today)}
                        }
                    }
                }else Note("Luma only is the default. Choose another destination to update Android.")
                Action("Show phone wallpaper","Follow the current Android background"){host.selectWallpaper(-1);go(Page.HOME)}
                Action(if(host.importing)"Loading…" else "Choose a photo",
                    "Preview it and choose where to apply it"){
                    if(!host.importing && !sync.busy)host.importImage()
                }
                if(today!=-1)Action("Save a copy","Export the current image as a JPEG"){host.saveHomeImage(today)}
                if(host.photoFile.exists()){
                    Action("Use my last photo"){chosen=-2}
                    Action("Remove private copy","Your original photo stays on your phone"){
                        if(host.photoFile.delete()){
                            if(s.wall==-2){
                                s.wall=-1
                                if(!s.rotate)sync.disconnect()
                            }
                            if(s.lockArt==-2)s.lockArt=AUTUMN_WALL
                            host.forgetArt()
                            s.photoVersion++
                            host.message("Private copy removed")
                            go(Page.HOME)
                        }else host.message("Could not remove photo")
                    }
                }
                Toggle("Rotate daily",s.rotate){
                    s.rotate=it
                    sync.applySelection(wallpaperIndex(s.wall,it,LocalDate.now().toEpochDay(),s.favorites))
                }
                if(s.rotate) Note(if(starred.isEmpty())"Cycles through all 60 designs." else "Cycles through starred designs.")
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
    if(chosen!=-1)key(chosen){
        val selected=chosen
        val busy=host.wallpaperSync.busy
        var target by remember {mutableStateOf(if(s.syncAndroidHome)WallpaperTarget.HOME else WallpaperTarget.PRIVATE)}
        fun close(){
            if(selected==PICKED_PHOTO)host.discardPendingPhoto()
            chosen=-1
        }
        Dialog(onDismissRequest={if(!busy)close()}){
            Surface(color=ink,contentColor=Color.White,shape=RoundedCornerShape(24.dp)){
                Column(Modifier.padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally){
                    Box(Modifier.weight(1f,fill=false).aspectRatio(.45f).clip(RoundedCornerShape(18.dp)).background(tile)){
                        WallpaperPreview(host,selected)
                        if(selected>=0){
                            val id=selected.toString()
                            IconButton(onClick={s.saves=(if(id in starred)starred-id else starred+id).joinToString("|")},
                                modifier=Modifier.align(Alignment.TopEnd).padding(8.dp).background(ink,CircleShape)){
                                Icon(Icons.Default.Star,"Toggle saved",tint=if(id in starred)warm else Color.Gray)
                            }
                        }
                    }
                    if(selected>=0)PhotoCredit(host,selected)
                    DestinationPicker(target,!s.syncAndroidHome,!busy){target=it}
                    Button(onClick={
                        host.wallpaperSync.applyArtwork(selected,target){close();go(Page.HOME)}
                    },enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                        LumaText(if(busy)"Applying…" else target.applyLabel())
                    }
                    TextButton(enabled=!busy,onClick={close()}){LumaText("Cancel")}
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
    val original=host.entries.find {it.id==id}?.title?:entry.title
    var customize by remember {mutableStateOf(false)}
    if(customize)SymbolDialog(entry,s){customize=false}
    Note(original+" · "+id.substringBefore('/'))
    Action("Change icon",s.overrides[id]?:"Follow icon style"){customize=true}
    Action(if(pinned)"Remove from favorites" else "Add to favorites"){
        s.pins=(if(pinned)s.pinned-id else s.pinned+id).joinToString("|");back()
    }
    Action("Hide from Luma","Find hidden apps under Customize. This does not lock the app."){
        s.hidden=(s.blocked+id).joinToString("|");back()
    }
    Action("Android app info"){host.start(entry,true)}
    OutlinedTextField(label,{label=it.take(60)},textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),visualTransformation=inputNumbers(),label={LumaText("App name")},singleLine=true,modifier=Modifier.fillMaxWidth())
    Primary("Save name"){
        val names=JSONObject(s.names())
        if(label.isBlank()||label.trim()==original)names.remove(id) else names.put(id,label.trim())
        s.aliases=names.toString();back()
    }
    TextButton(onClick={label=original}){LumaText("Reset name")}
}
@Composable fun Organize(host:MainActivity,active:List<Entry>,page:Page){
    val s=host.settings
    val pin=page==Page.PINS
    val list=remember(pin,active,s.pins,s.hidden,host.entries){
        if(pin)matching(active,'★',"",s.pinned) else host.entries.filter{it.id in s.blocked}
    }
    if(list.isEmpty()) Note(if(pin)"Hold an app in search or the alphabet list to add a favorite." else "No hidden apps.")
    list.forEachIndexed { i,e->
        Row(Modifier.fillMaxWidth().heightIn(min=58.dp),verticalAlignment=Alignment.CenterVertically){
            LumaText(e.title,Modifier.weight(1f),face=LocalFonts.current.apps,fontSize=LocalFonts.current.labelSize(16).sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(pin){
                fun move(to:Int){
                    val fresh=list.map{it.id}.toMutableList()
                    fresh.add(to,fresh.removeAt(i));s.pins=(fresh+s.pinned.filter{it !in fresh}).joinToString("|")
                }
                IconButton(enabled=i>0,onClick={move(i-1)}){Icon(Icons.Default.KeyboardArrowUp,"Move up")}
                IconButton(enabled=i<list.lastIndex,onClick={move(i+1)}){Icon(Icons.Default.KeyboardArrowDown,"Move down")}
                IconButton(onClick={s.pins=(s.pinned-e.id).joinToString("|")}){Icon(Icons.Default.Close,"Unpin")}
            }else TextButton(onClick={s.hidden=(s.blocked-e.id).joinToString("|")}){ LumaText("Show") }
        }
    }
}
@Composable fun Details(host:MainActivity,weather:Forecast?,failed:Boolean,retry:()->Unit){
    val s=host.settings
    var city by remember{mutableStateOf(s.city)}
    Toggle("Show date",s.date){s.date=it}
    Toggle("Next calendar event",s.event&&host.hasCalendar()){host.calendar(it)}
    Note("Shows the next event starting within 7 days. Event titles stay on this device and appear on Home.")
    Group("Weather")
    Note("Enter a city to show °C beside your clock. Luma sends the city name and its coordinates to Open-Meteo. No GPS access.")
    OutlinedTextField(city,{city=it.take(100)},textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),visualTransformation=inputNumbers(),label={LumaText("City")},singleLine=true,modifier=Modifier.fillMaxWidth())
    if(city.isNotBlank())Primary(if(s.city==city.trim()) "Refresh forecast" else "Show weather"){
        if(s.city==city.trim())retry() else s.city=city.trim();s.showWeather=true
    }
    if(s.city.isNotBlank()){
        if(weather!=null){
            Group(weather.city+"   "+weather.degrees+"°C")
            weather.days.forEach { Note(it) }
        }else Note(if(failed)"Weather unavailable. Check your connection or try another city." else "Loading weather…")
        Action("Turn off weather"){s.city="";city=""}
    }
    Action("Weather data by Open-Meteo","City data from GeoNames · Open provider website"){
        host.open(Intent(Intent.ACTION_VIEW,Uri.parse("https://open-meteo.com/")))
    }
}
@Composable fun About(host:MainActivity){
    Group("Luma 0.8.1 · Personal build")
    Note("Tap the wallpaper for apps, then hold an app to rename, pin or hide it. Hold the wallpaper to reopen Customize. Hold the clock to edit its placement and size.")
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
