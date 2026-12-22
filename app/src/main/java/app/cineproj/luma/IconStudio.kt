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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable fun IconStudio(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit){
    val s=remember(host){Settings(host,host.settings)}
    var picker by remember {mutableStateOf(false)}
    var packsOpen by remember {mutableStateOf(false)}
    var individual by remember {mutableStateOf<Entry?>(null)}
    val samples=remember(active,s.pins){(matching(active,'★',"",s.pinned)+active).distinctBy{it.id}.take(8)}
    val preview=if(s.iconMode==0 || s.iconPack.isNotBlank() || s.overrides.isNotEmpty())samples.ifEmpty{sampleEntries} else sampleEntries
    EditorFrame("App icons",back,{host.settings.applyFrom(s,iconKeys);go(Page.HOME)},{area->
        BoxWithConstraints(area.clip(RoundedCornerShape(25.dp))){
            PreviewArt(host,s,38)
            val cellWidth=maxWidth/4-4.dp
            val side=minOf(s.drawerIconSize.dp,(maxHeight/2-34.dp).coerceAtLeast(24.dp),maxWidth/4-8.dp)
            Column(Modifier.fillMaxSize().padding(horizontal=6.dp),verticalArrangement=Arrangement.SpaceEvenly){
                for(row in preview.chunked(4)){
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceAround){
                        row.forEach {entry->
                            Column(Modifier.width(cellWidth).clickable {
                                if(entry.id.startsWith("demo/"))picker=true else individual=entry
                            },horizontalAlignment=Alignment.CenterHorizontally){
                                AppArt(host,s,entry,side)
                                if(s.drawerNames)sText(entry.title,Modifier.padding(top=6.dp),13)
                            }
                        }
                    }
                }
            }
        }
    }){
        SectionTitle("Icon style","Icon packs"){packsOpen=true}
        Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
            iconNames.forEachIndexed {i,label->
                StudioChip(s.iconMode==i && s.iconPack.isEmpty(),Modifier.weight(1f).height(81.dp),label,{
                    s.iconMode=i;s.iconPack="";s.icons=true;s.flatIcons=false
                }){
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        AppArt(host,s,sampleEntries[3],34.dp,i,1,allowPack=false)
                        sText(label,Modifier.padding(top=6.dp),13,if(s.iconMode==i)studioTint() else Color.White)
                    }
                }
            }
        }
        if(s.iconPack.isNotEmpty())Note("Using "+s.iconPack)
        SectionTitle("Shape",shapes[s.iconShape])
        Row(Modifier.background(panel,RoundedCornerShape(20.dp)).padding(5.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)){
            shapes.forEachIndexed{i,name->
                StudioChip(s.iconShape==i,Modifier.weight(1f).height(46.dp),name,{s.iconShape=i}){
                    Box(Modifier.size(26.dp).background(if(s.iconShape==i)studioTint() else muted,iconMask(i)))
                }
            }
        }
        StudioSlider("Icon size",s.drawerIconSize,24..64," dp"){s.drawerIconSize=it;if(s.iconLink)s.pinSize=it}
        Spacer(Modifier.height(14.dp))
        PanelGroup{
            Toggle("Show app names",s.drawerNames){s.drawerNames=it;if(!it)s.icons=true}
            StudioRow("grid","Individual apps",if(s.overrides.isEmpty())"Edit" else s.overrides.size.toString()){picker=true}
        }
        Toggle("Match Home icon size",s.iconLink){s.iconLink=it;if(it)s.pinSize=s.drawerIconSize}
        if(!s.iconLink)StudioSlider("Home icon size",s.pinSize,24..64," dp"){s.pinSize=it}
        if(s.iconMode==2) Toggle("Outline only",s.flatIcons){s.flatIcons=it}
        if(s.iconMode!=0){
            ColorChoice(host,s,ColorTarget.ICONS,"Icon color"){s.iconColor=it}
            TextButton(onClick={s.iconColor=0}){Text("Use default colors")}
        }
        StudioSlider("Space before name",s.iconGap,0..30," dp"){s.iconGap=it}
        StudioSlider("Favorite spacing",s.dockGap,0..40," dp"){s.dockGap=it}
        Toggle("Glass dock",s.dockGlass){s.dockGlass=it}
        if(s.dockGlass)GlassSettings(s)
        Note("Built-in styles use symbols for common apps and initials for other apps. Tap Individual apps to change a symbol.")
    }
    if(packsOpen){
        val installed by produceState<List<Pair<String,String>>?>(null){value=withContext(Dispatchers.IO){host.packCatalog.discover()}}
        AlertDialog(onDismissRequest={packsOpen=false},title={Text("Icon packs")},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Action("Luma icons","Use built-in styles"){s.iconPack="";packsOpen=false}
                if(installed==null)CircularProgressIndicator()
                else if(installed!!.isEmpty())Note("No compatible packs found. Install an Android icon pack with an appfilter index, then reopen this list.")
                installed?.forEach {(id,name)->Action(name,if(s.iconPack==id)"Selected" else id){
                    s.iconPack=id;s.icons=true;packsOpen=false
                }}
                Note("Apps missing from a pack use the selected Luma style.")
            }
        },confirmButton={TextButton(onClick={packsOpen=false}){Text("Close")}})
    }
    if(picker)Dialog(onDismissRequest={picker=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.fillMaxSize(),color=charcoal,contentColor=Color.White){
            Column(Modifier.safeDrawingPadding()){
                StudioTop("Individual apps",{picker=false},{picker=false},"Done")
                var query by remember {mutableStateOf("")}
                OutlinedTextField(query,{query=it},label={Text("Find an app")},singleLine=true,modifier=Modifier.fillMaxWidth().padding(16.dp))
                val filtered=remember(query,active){matching(active,'?',query,emptyList())}
                LazyColumn(Modifier.weight(1f).padding(horizontal=18.dp)){
                    items(filtered,key={it.id}){entry->
                        Row(Modifier.fillMaxWidth().clickable {individual=entry}.padding(vertical=8.dp),
                            verticalAlignment=Alignment.CenterVertically){
                            AppArt(host,s,entry,40.dp)
                            sText(entry.title,Modifier.weight(1f).padding(horizontal=14.dp))
                            sText(s.overrides[entry.id] ?: "Default",size=13,color=muted)
                        }
                    }
                }
            }
        }
    }
    individual?.let {entry->
        SymbolDialog(entry,s){individual=null}
    }
}
@Composable fun SymbolDialog(entry:Entry,s:Settings,close:()->Unit){
    AlertDialog(onDismissRequest=close,title={Text(entry.title)},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            Action("Follow icon style"){s.setChoice(entry.id,"");close()}
            Action("Original app icon"){s.setChoice(entry.id,"original");close()}
            SectionTitle("Choose a symbol")
            symbolNames.chunked(4).forEach{names->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                    names.forEach {name->
                        IconButton(onClick={s.setChoice(entry.id,name);close()},modifier=Modifier.semantics {contentDescription=name}){
                            Glyph(name,Modifier.size(25.dp),if(s.overrides[entry.id]==name)studioTint() else Color.White)
                        }
                    }
                }
            }
        }
    },confirmButton={TextButton(onClick=close){Text("Cancel")}})
}
