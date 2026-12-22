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

@Composable fun LookLibrary(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit){
    val s=host.settings
    val saved=remember(s.savedLooks){s.looksJson()}
    val names=remember(saved){saved.keys().asSequence().toList()}
    var chosen by remember {mutableStateOf<String?>(null)}
    var editName by remember {mutableStateOf<String?>(null)}
    var deleting by remember {mutableStateOf<String?>(null)}
    val sync=host.wallpaperSync
    val name=chosen
    if(name!=null){
        val index=name.removePrefix("built:").toIntOrNull()?.takeIf {name.startsWith("built:") && it in homeLooks.indices}
        val title=if(index==null)name.removePrefix("own:") else homeLooks[index].title
        val draft=remember(name,active){Settings(host,s).apply{
            if(index!=null)selectLook(index,active) else loadLocalLook(saved.getJSONObject(title))
        }}
        var target by remember(name){mutableStateOf(if(s.syncAndroidHome)WallpaperTarget.HOME else WallpaperTarget.PRIVATE)}
        var keep by remember(name){mutableStateOf(draft.wall==-1)}
        val canChange=draft.wall!=-1
        val preview=remember(keep,draft){if(!keep)draft else Settings(host,draft).apply{
            wall=s.wall;rotate=s.rotate;dim=s.dim
        }}
        val busy=sync.busy
        fun finish(){
            if(busy)return
            if(keep){s.applyLook(draft,true);go(Page.HOME)}
            else sync.applyArtwork(draft.wall,target){
                if(target!=WallpaperTarget.LOCK)s.applyLook(draft,false)
                go(Page.HOME)
            }
        }
        BackHandler {if(!busy)chosen=null}
        StudioTop(title,{chosen=null},null,enabled=!busy)
        BoxWithConstraints(Modifier.fillMaxSize()){
            val photoHeight=(maxHeight*.56f).coerceIn(260.dp,520.dp)
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=8.dp),
                horizontalAlignment=Alignment.CenterHorizontally){
                LookPreview(host,preview,active,Modifier.height(photoHeight).aspectRatio(.47f),compact=false)
                if(canChange && !busy)Toggle("Keep my wallpaper",keep){keep=it}
                if(!keep)DestinationPicker(target,true,!busy){target=it}
                val lock=!keep && target==WallpaperTarget.LOCK
                if(lock)Note("Only the wallpaper changes. Android controls the lock screen clock.")
                else{
                    if(!canChange)Note("This look uses your current wallpaper.")
                    if(draft.showWeather && s.city.isBlank())Note("Sample temperature. Choose a city in At a glance to enable weather.")
                    if(index!=null && draft.homePins && s.pinned.isEmpty() && draft.pinned.isNotEmpty())
                        Note("Suggested favorites are shown. Change them under Layout → Favorites.")
                }
                Button(enabled=!busy,onClick=::finish,modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)){
                    Text(if(busy)"Applying…" else if(keep)"Apply look" else if(lock)"Apply to lock screen" else when(target){
                        WallpaperTarget.BOTH->"Apply look to both"
                        WallpaperTarget.PRIVATE->"Apply in Luma"
                        else->"Apply look to Home"
                    })
                }
                if(!keep && draft.wall>=0)PhotoCredit(host,draft.wall)
                Spacer(Modifier.height(14.dp))
            }
        }
        return
    }
    StudioTop("Home looks",back,null)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
        if(names.isNotEmpty()){
            item{SectionTitle("Saved looks")}
            items(names,key={"own:$it"}){item->
                Row(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(22.dp)).padding(horizontal=8.dp),
                    verticalAlignment=Alignment.CenterVertically){
                    Box(Modifier.weight(1f)){Action(item){chosen="own:$item"}}
                    IconButton(onClick={editName=item}){Icon(Icons.Default.Edit,"Rename $item")}
                    IconButton(onClick={deleting=item}){Icon(Icons.Default.Delete,"Delete $item")}
                }
            }
        }
        item{SectionTitle("Included styles")}
        items(3){row->
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                repeat(2){col->
                    val i=row*2+col
                    val look=homeLooks[i]
                    val sample=remember(active,s.pins){Settings(host,s).apply{selectLook(i,active)}}
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(panel).clickable {chosen="built:$i"}){
                        LookPreview(host,sample,active,Modifier.fillMaxWidth().aspectRatio(.5f),compact=false,expand=false)
                        Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                            sText(look.title,Modifier.weight(1f),16,bold=true)
                            if(i==s.look)Glyph("check",Modifier.size(19.dp),studioTint())
                        }
                    }
                }
            }
        }
        item{Spacer(Modifier.height(20.dp))}
    }
    editName?.let{old->
        LookName(s,old){updated->
            if(updated!=null && old!=updated){
                val copy=s.looksJson()
                copy.put(updated,copy.remove(old))
                s.savedLooks=copy.toString()
            }
            editName=null
        }
    }
    deleting?.let {old->
        AlertDialog(onDismissRequest={deleting=null},title={Text("Delete $old?")},
            text={Text("Your current Home screen will stay the same.")},confirmButton={
                TextButton(onClick={
                    val copy=s.looksJson();copy.remove(old);s.savedLooks=copy.toString();deleting=null
                }){Text("Delete")}
            },dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})
    }
}
