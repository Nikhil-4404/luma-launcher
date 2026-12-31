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

@Composable fun StudioHub(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit,find:()->Unit,
                          restore:()->Unit,weather:Forecast?,failed:Boolean){
    val real=host.settings
    val session=LocalSession.current
    val s=session.draft
    val tab=session.hubTab
    val open=go
    var save by remember {mutableStateOf(false)}
    StudioTop("Customize",back,{go(Page.HOME)},close=true)

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=18.dp)){
        val preview=(maxHeight*.315f).coerceIn(158.dp,253.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=28.dp)){
            LookPreview(host,s,active,Modifier.fillMaxWidth().height(preview),weather=weather,failed=failed)
            StudioTabs(listOf("Appearance","Layout","Gestures"),tab){session.hubTab=it}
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
                    StudioRow("label","Drawer & alphabet",if(s.drawerGrid)"Grid" else "List"){open(Page.DRAWER)}
                    StudioRow("grid","App icons & labels"){open(Page.ART)}
                    StudioRow("move","Clock position"){session.clockTab=1;open(Page.CLOCK)}

                }
                else->{
                    SectionTitle("Animation speed")
                    Options(listOf("Off","Fast","Normal","Gentle"),s.motion){s.motion=it}
                    GestureControls(s)
                    Group("Status bar")
                    Toggle("Auto-hide on Home",s.hideStatus){s.hideStatus=it}
                    if(s.hideStatus){
                        Toggle("Use Android’s temporary bar",s.systemReveal){s.systemReveal=it}
                        Note(if(s.systemReveal)"Android controls the tint and timeout." else "Swipe down near the top for a three-second reveal.")
                    }
                }
            }
            OutlinedButton(onClick={save=true},modifier=Modifier.fillMaxWidth().padding(top=17.dp).heightIn(min=48.dp)){
                Glyph("save",Modifier.size(19.dp),studioTint())
                sText("Save as new look",Modifier.padding(start=9.dp),15,studioTint(),true)
            }
            Spacer(Modifier.height(15.dp))
            PanelGroup{
                StudioRow("star","Saved looks",real.looksJson().length().toString(),false){open(Page.STYLES)}
                StudioRow("wall","Themes","12 collections"){open(Page.LOOKS)}
                StudioRow("clock","Lock screen","Wallpaper"){open(Page.LOCK)}
                StudioRow("sun","At a glance","Weather & agenda"){open(Page.DETAILS)}
                StudioRow("clock","Day & night",scheduleModes[real.scheduleMode]){open(Page.SCHEDULE)}
                StudioRow("label","Drawer & alphabet",if(s.drawerGrid)"Grid" else "List"){open(Page.DRAWER)}
            }
            SectionTitle("Apps")
            PanelGroup{
                StudioRow("search","Search all apps",divider=false){session.finish(find)}
                StudioRow("grid","Favorites"){open(Page.PINS)}
                StudioRow("label","Hidden apps"){open(Page.HIDDEN)}
            }
            SectionTitle("Luma")
            Action(if(host.defaultHome)"Change default Home" else "Set as default Home"){host.setHome()}
            Action("Save appearance","Export without photos or app data"){host.backup(s)}
            Action("Restore appearance","Preview a style file before applying"){session.finish(restore)}
            Action("Privacy & security","App locks, calendar and saved photos"){open(Page.PRIVACY)}
            Action("About & privacy","Help, data use and font credits"){open(Page.ABOUT)}
        }
    }
    if(save)LookName(real,""){name->
        if(name!=null){real.rememberLook(name,s);host.message("Saved $name")}
        save=false
    }
}

@Composable fun LookName(s:Settings,old:String,copy:Boolean=false,finish:(String?)->Unit){
    var value by remember{mutableStateOf(old)}
    val name=value.trim()
    val exists=s.looksJson().has(name) && name!=old
    AlertDialog(onDismissRequest={finish(null)},title={Text(if(copy)"Duplicate look" else if(old.isEmpty())"Save as new look" else "Rename look")},
        text={Column{
            OutlinedTextField(value,{value=it.take(36)},singleLine=true,label={Text("Look name")},isError=exists)
            if(exists)Note("That name is already in use.")
            if(old.isEmpty())Note("Saved on this phone with your clock, colors, icons, layout and favorites. Personal photos stay in their current slots.")
        }},confirmButton={TextButton(enabled=name.isNotEmpty()&&!exists,onClick={finish(name)}){Text("Save")}},
        dismissButton={TextButton(onClick={finish(null)}){Text("Cancel")}})
}

@Composable fun ColorStudio(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit){
    val s=LocalSession.current.draft
    val computed=WallpaperTint(host,s)
    LaunchedEffect(computed,s.followColors){if(s.followColors && computed!=null)s.accentColor=computed.toArgb()}
    EditorFrame("Colors",back,{go(Page.HOME)},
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
