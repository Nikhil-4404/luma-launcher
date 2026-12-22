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
import org.json.JSONObject

@Composable fun StudioHub(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit,find:()->Unit){
    val real=host.settings
    val s=remember(host){Settings(host,real)}
    var tab by remember {mutableIntStateOf(0)}
    var save by remember {mutableStateOf(false)}
    var layout by remember {mutableStateOf("")}
    val keys=setOf("swipeUp","swipeDown","hold","doubleTap","motion","haptics","textSize","rowHeight",
        "drawerStart","drawerTransparency","drawerBlur","hideRail","left","railSize","railHeight","railMarker",
        "railOffset","railZoom","gearSize","gearAlpha","drawerTools","homeGear")
    fun commit(){real.applyFrom(s,keys)}
    fun open(page:Page){commit();go(page)}
    StudioTop("Customize",back,{commit();go(Page.HOME)},close=true)
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=18.dp)){
        val preview=(maxHeight*.315f).coerceIn(158.dp,253.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=28.dp)){
            LookPreview(host,s,active,Modifier.fillMaxWidth().height(preview))
            StudioTabs(listOf("Appearance","Layout","Gestures"),tab){tab=it}
            when(tab){
                0->PanelGroup{
                    StudioRow("star","Home looks",homeLooks.getOrNull(s.look)?.title?:"6 styles",false){open(Page.STYLES)}
                    val id=s.today()
                    StudioRow("wall","Wallpaper",if(id>=0)themes[id/5].name else if(id==-1)"Phone" else "Photo",
                        extra={if(id>=0)Box(Modifier.size(28.dp,33.dp).clip(RoundedCornerShape(9.dp))){Thumb(host,id)}}){open(Page.WALLS)}
                    StudioRow("color","Colors",extra={
                        Row(horizontalArrangement=Arrangement.spacedBy((-5).dp)){
                            for(c in listOf(s.settingsColor(),s.tint(),lerp(s.color(),ink,.42f),s.inkColor(Color.White))){
                                Box(Modifier.size(23.dp).background(c,CircleShape).border(1.5.dp,panel,CircleShape))
                            }
                        }
                    }){open(Page.PALETTE)}
                    StudioRow("clock","Clock",clockNames[s.style]){open(Page.CLOCK)}
                    StudioRow("grid","App icons",if(s.iconPack.isEmpty())iconNames[s.iconMode] else "Icon pack"){open(Page.ART)}
                    StudioRow("type","Fonts",s.fonts().packName){open(Page.FONTS)}
                }
                1->PanelGroup{
                    StudioRow("grid","Favorites",if(s.homePins)listOf("Horizontal","Vertical","Grid")[s.pinLayout] else "Hidden",false){open(Page.PINS)}
                    StudioRow("type","App names","${s.textSize} sp"){layout="App names"}
                    StudioRow("label","Alphabet",if(s.hideRail)"Auto-hide" else "Visible"){layout="Alphabet"}
                    StudioRow("move","Drawer height","${s.drawerStart}%"){layout="Drawer height"}
                    StudioRow("color","Transparency","${s.drawerTransparency}%"){layout="Transparency"}
                    StudioRow("search","Floating controls"){layout="Floating controls"}
                }
                else->{
                    SectionTitle("Animation speed")
                    Options(listOf("Off","Fast","Normal","Gentle"),s.motion){s.motion=it}
                    GestureControls(s)
                }
            }
            OutlinedButton(onClick={save=true},modifier=Modifier.fillMaxWidth().padding(top=17.dp).heightIn(min=48.dp)){
                Glyph("save",Modifier.size(19.dp),studioTint())
                sText("Save as new look",Modifier.padding(start=9.dp),15,studioTint(),true)
            }
            Spacer(Modifier.height(15.dp))
            PanelGroup{
                StudioRow("star","Saved looks",s.looksJson().length().toString(),false){open(Page.STYLES)}
                StudioRow("wall","Themes","12 collections"){open(Page.LOOKS)}
                StudioRow("clock","Lock screen","Wallpaper"){open(Page.LOCK)}
                StudioRow("sun","At a glance","Weather"){open(Page.DETAILS)}
                StudioRow("move","Home & gestures"){open(Page.LETTERS)}
            }
            SectionTitle("Apps")
            PanelGroup{
                StudioRow("search","Search all apps",divider=false){commit();find()}
                StudioRow("grid","Favorites"){open(Page.PINS)}
                StudioRow("label","Hidden apps"){open(Page.HIDDEN)}
            }
            SectionTitle("Luma")
            Action(if(host.defaultHome)"Change default Home" else "Set as default Home"){host.setHome()}
            Action("Save appearance","Export without photos or app data"){commit();host.backup()}
            Action("Restore appearance","Replace style settings from a file"){host.restore();go(Page.HOME)}
            Action("Privacy & security","App locks, calendar and saved photos"){open(Page.PRIVACY)}
            Action("About & privacy","Help, data use and font credits"){open(Page.ABOUT)}
        }
    }
    if(save)LookName(real,""){name->
        if(name!=null){commit();real.rememberLook(name);host.message("Saved $name")}
        save=false
    }
    if(layout.isNotBlank())AlertDialog(onDismissRequest={layout=""},title={Text(layout)},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            when(layout){
                "App names"->{
                    Scale("Text size",s.textSize,14..26," sp"){s.textSize=it}
                    Scale("Row height",s.rowHeight,48..78," dp"){s.rowHeight=it}
                    Action("App icons and labels"){open(Page.ART)}
                }
                "Alphabet"->{
                    Toggle("Auto-hide",s.hideRail){s.hideRail=it}
                    Toggle("Show on the left",s.left){s.left=it}
                    Scale("Letter size",s.railSize,10..20," dp"){s.railSize=it}
                    Scale("Spacing",s.railHeight,12..27," dp"){s.railHeight=it}
                    Scale("Vertical position",s.railOffset,0..100,"%"){s.railOffset=it}
                    Scale("Magnification",s.railZoom,100..165,"%"){s.railZoom=it}
                    Options(listOf("Circle","Dot","Color"),s.railMarker){s.railMarker=it}
                }
                "Drawer height"->Scale("Opening position",s.drawerStart,0..60,"%"){s.drawerStart=it}
                "Transparency"->{
                    Scale("Transparency",s.drawerTransparency,0..100,"%"){s.drawerTransparency=it}
                    if(android.os.Build.VERSION.SDK_INT>=31 && s.wall!=-1)
                        Scale("Drawer blur",s.drawerBlur,0..32," dp"){s.drawerBlur=it}
                }
                else->{
                    Toggle("Settings gear on Home",s.homeGear){s.homeGear=it}
                    Scale("Button size",s.gearSize,39..64," dp"){s.gearSize=it}
                    Scale("Background opacity",s.gearAlpha,0..100,"%"){s.gearAlpha=it}
                    Options(listOf("Stack","Row","Center"),s.drawerTools){s.drawerTools=it}
                }
            }
        }
    },confirmButton={TextButton(onClick={layout=""}){Text("Done")}})
}

@Composable fun LookName(s:Settings,old:String,finish:(String?)->Unit){
    var value by remember{mutableStateOf(old)}
    val name=value.trim()
    val exists=s.looksJson().has(name) && name!=old
    AlertDialog(onDismissRequest={finish(null)},title={Text(if(old.isEmpty())"Save as new look" else "Rename look")},
        text={Column{
            OutlinedTextField(value,{value=it.take(36)},singleLine=true,label={Text("Look name")},isError=exists)
            if(exists)Note("That name is already in use.")
            if(old.isEmpty())Note("Saved on this phone with your clock, colors, icons, layout and favorites. Personal photos stay in their current slots.")
        }},confirmButton={TextButton(enabled=name.isNotEmpty()&&!exists,onClick={finish(name)}){Text("Save")}},
        dismissButton={TextButton(onClick={finish(null)}){Text("Cancel")}})
}

@Composable fun ColorStudio(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit){
    val s=remember{Settings(host,host.settings)}
    val computed=WallpaperTint(host,s)
    LaunchedEffect(computed,s.followColors){if(s.followColors && computed!=null)s.accentColor=computed.toArgb()}
    EditorFrame("Colors",back,{host.settings.applyFrom(s,colorKeys);go(Page.HOME)},
        {LookPreview(host,s,active,it)}){
        Toggle("Follow wallpaper colors",s.followColors){s.followColors=it}
        ColorChoice(host,s,ColorTarget.ACCENT){s.followColors=false;s.accentColor=it}
        ColorChoice(host,s,ColorTarget.CLOCK){s.clockColor=it;s.autoText=false}
        ColorChoice(host,s,ColorTarget.ICONS){s.iconColor=it}
        ColorChoice(host,s,ColorTarget.NAMES){s.appColor=it}
        ColorChoice(host,s,ColorTarget.ALPHABET){s.railColor=it}
        TextButton(onClick={
            s.followColors=false;s.accentColor=0;s.clockColor=0;s.autoText=true
            s.iconColor=0;s.appColor=0;s.railColor=0
        }){Text("Reset colors")}
    }
}
