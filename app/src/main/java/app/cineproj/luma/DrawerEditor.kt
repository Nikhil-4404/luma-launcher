package app.cineproj.luma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable fun DrawerEditor(host:MainActivity,s:Settings,active:List<Entry>,back:()->Unit,apply:()->Unit){
    var tab by remember {mutableIntStateOf(0)}
    var large by remember {mutableStateOf(false)}
    val directory=remember(active,s.pins,s.drawerGrid,s.drawerColumns){
        AppDirectory(active,s.pinned,includeEmpty=false,grid=s.drawerGrid,columns=s.drawerColumns)
    }
    EditorFrame("App drawer",back,apply,
        {modifier->
            Box(modifier.clip(RoundedCornerShape(23.dp)).background(panel)){
                DrawerPreview(host,s,active,directory,true)
            }
        },
        {
            Row(Modifier.fillMaxWidth()){
                Box(Modifier.weight(1f)){
                    StudioTabs(listOf("Apps","Alphabet","Buttons"),tab){tab=it}
                }
                IconButton(onClick={large=true},modifier=Modifier.padding(top=3.dp)
                    .semantics {contentDescription="Expand drawer preview"}){
                    Glyph("full",Modifier.size(20.dp),studioTint())
                }
            }
        }){
        when(tab){
            0->{
                Options(listOf("List","Grid"),if(s.drawerGrid)1 else 0){s.drawerGrid=it==1}
                if(s.drawerGrid){
                    SectionTitle("Grid columns")
                    Options(listOf("3","4","5","6"),s.drawerColumns-3){s.drawerColumns=it+3}
                }
                StudioSlider("Opening position",s.drawerStart,0..60){s.drawerStart=it}
                StudioSlider("Wallpaper transparency",s.drawerTransparency,0..100){s.drawerTransparency=it}
                if(android.os.Build.VERSION.SDK_INT>=31 && s.today()!=-1)
                    StudioSlider("Drawer blur",s.drawerBlur,0..32," dp"){s.drawerBlur=it}
                PanelGroup{
                    Toggle("Show app icons",s.icons){s.icons=it;if(!it)s.drawerNames=true}
                    if(s.icons)Toggle("Show app names",s.drawerNames){s.drawerNames=it}
                    if(s.drawerNames || !s.icons)Toggle("Two-line app names",s.twoLineNames){s.twoLineNames=it}
                }
                if(s.drawerNames || !s.icons){
                    StudioSlider("Text size",s.textSize,14..26," sp"){s.textSize=it}
                    ColorChoice(host,s,ColorTarget.NAMES){s.appColor=it}
                }
                StudioSlider("Minimum row height",s.rowHeight,48..78," dp"){s.rowHeight=it}
                SectionTitle("Search")
                PanelGroup{
                    Toggle("Frequently used apps",s.frequentApps){s.frequentApps=it}
                    Note("Show up to ${directory.columnCount} apps after opening them twice in Luma. Launch counts stay on this phone. Turn off and apply to erase them.")
                    if(host.settings.launchCounts.isNotEmpty()){
                        var confirm by remember {mutableStateOf(false)}
                        TextButton(onClick={confirm=true}){Text("Clear launch counts")}
                        if(confirm)AlertDialog(onDismissRequest={confirm=false},
                            title={Text("Clear launch counts?")},
                            text={Text("This clears suggestions immediately. Undo and Discard cannot restore them.")},
                            confirmButton={TextButton(onClick={confirm=false;host.settings.clearLaunchCounts()}){Text("Clear")}},
                            dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
                    }
                }
            }
            1->{
                PanelGroup{
                    Toggle("Auto-hide on Home",s.hideRail){s.hideRail=it}
                    if(s.hideRail){
                        val times=listOf(1,3,5,10)
                        Options(times.map{"$it sec"},times.indexOf(s.delaySeconds)){s.delaySeconds=times[it]}
                    }
                    Toggle("Show on the left",s.left){s.left=it}
                }
                StudioSlider("Letter size",s.railSize,10..20," dp"){s.railSize=it}
                StudioSlider("Spacing",s.railHeight,12..27," dp"){s.railHeight=it}
                StudioSlider("Vertical position",s.railOffset,0..100){s.railOffset=it}
                StudioSlider("Magnification",s.railZoom,100..165){s.railZoom=it}
                SectionTitle("Selected letter")
                Options(listOf("Circle","Dot","Color"),s.railMarker){s.railMarker=it}
                ColorChoice(host,s,ColorTarget.ALPHABET){s.railColor=it}
                if(s.railColor!=0)TextButton(onClick={s.railColor=0}){Text("Use automatic color")}
            }
            else->{
                Toggle("Settings gear on Home",s.homeGear){s.homeGear=it}
                StudioSlider("Button size",s.gearSize,39..64," dp"){s.gearSize=it}
                StudioSlider("Background opacity",s.gearAlpha,0..100){s.gearAlpha=it}
                SectionTitle("Search and settings")
                Options(listOf("Stack","Row","Center"),s.drawerTools){s.drawerTools=it}
            }
        }
    }
    if(large)Dialog(onDismissRequest={large=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        Box(Modifier.fillMaxSize().background(ink)){
            DrawerPreview(host,s,active,directory,false)
            FilledTonalButton(onClick={large=false},modifier=Modifier.align(Alignment.TopCenter).padding(8.dp)){
                Text("Done")
            }
        }
    }
}

@Composable private fun DrawerPreview(host:MainActivity,s:Settings,active:List<Entry>,directory:AppDirectory,compact:Boolean){
    val scroll=rememberLazyListState()
    LaunchedEffect(s.drawerStart,s.drawerGrid,s.drawerColumns){scroll.requestScrollToItem(0)}
    val fonts=remember(s.fontSpec,s.face){s.fonts()}
    val density=LocalDensity.current
    val scale=if(compact)Density(density.density*.78f,density.fontScale) else density
    CompositionLocalProvider(LocalDensity provides scale,LocalFonts provides fonts,LocalContentColor provides Color.White){
        Box(Modifier.fillMaxSize().clearAndSetSemantics{}){
            val blur=if(s.today()!=-1)s.drawerBlur else 0
            Box(Modifier.fillMaxSize().then(if(blur>0)Modifier.blur(blur.dp) else Modifier)){PreviewArt(host,s)}
            Box(Modifier.fillMaxSize().background(Color.Black.copy(1f-s.drawerTransparency/100f)))
            Drawer(host,active,directory,scroll,false,remember{DrawerReveal()},1f,
                "",{},{},{},{},{},{},s,preview=true,compact=compact)
            Box(Modifier.align(if(s.left)Alignment.CenterStart else Alignment.CenterEnd)){
                Alphabet(host,directory,scroll,true,false,true,false,{},s){letter->
                    if(letter!='?')scroll.requestScrollToItem(directory.jump(letter))
                }
            }
        }
    }
}
