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

@Composable fun LookLibrary(host:MainActivity,active:List<Entry>,back:()->Unit,go:(Page)->Unit){
    val s=host.settings
    val saved=remember(s.savedLooks){s.looksJson()}
    val names=remember(saved){saved.keys().asSequence().toList()}
    var chosen by remember {mutableStateOf<String?>(null)}
    var editName by remember {mutableStateOf<String?>(null)}
    var deleting by remember {mutableStateOf<String?>(null)}
    var duplicate by remember {mutableStateOf<String?>(null)}
    var updating by remember {mutableStateOf<String?>(null)}
    val previous=remember(s.previousLook){runCatching{JSONObject(s.previousLook)}.getOrNull()}
    val sync=host.wallpaperSync
    val name=chosen
    if(name!=null){
        val index=name.removePrefix("built:").toIntOrNull()?.takeIf {name.startsWith("built:") && it in homeLooks.indices}
        val undo=name=="previous"
        val title=when {undo->"Previous appearance";index!=null->homeLooks[index].title;else->name.removePrefix("own:")}
        val source=if(undo)checkNotNull(previous) else if(index==null)saved.getJSONObject(title) else null
        val draft=remember(name,active,s.photoVersion,s.cropVersion){Settings(host,s).apply{
            if(index!=null)selectLook(index,active)
            else loadLocalLook(checkNotNull(source))
        }}
        val customIcons=s.iconPack.isNotEmpty() || s.overrides.isNotEmpty()
        var keepIcons by remember(name){mutableStateOf(index!=null && customIcons)}
        val named=index==null && !undo
        var keepFavorites by remember(name){mutableStateOf(named)}
        var keepGestures by remember(name){mutableStateOf(named)}
        var target by remember(name){mutableStateOf(if(!undo && s.syncAndroidHome && draft.wall>=0)WallpaperTarget.HOME else WallpaperTarget.PRIVATE)}
        val phone=savedPhoneWallpaper(source?.optInt("wall",Int.MIN_VALUE),draft.today())
        val canChange=phone || draft.today()!=-1
        var keep by remember(name){mutableStateOf(!canChange)}
        val preview=remember(keep,keepIcons,keepFavorites,keepGestures,draft){Settings(host,draft).apply{
            keepAssignmentsFrom(s,keepFavorites,keepGestures)
            if(keep){
                wall=s.wall;rotate=s.rotate;dim=s.dim;saves=s.saves;rotationHours=s.rotationHours
            }
            if(keepIcons)loadDraft(s.snapshot().filterKeys {it in retainedIconKeys})
        }}
        val busy=sync.busy
        fun finish(){
            if(busy)return
            val old=s.localLook().toString()
            fun apply(){
                s.previousLook=old
                s.applyLook(preview,keep)
                go(Page.HOME)
            }
            if(keep)apply()
            else if(phone){sync.disconnect();apply()}
            else sync.applyArtwork(preview.today(),target){
                if(target==WallpaperTarget.LOCK)go(Page.HOME) else apply()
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
                if(!keep && phone)Note("Luma will show your current phone wallpaper. Android wallpapers stay unchanged.")
                if(!keep && !phone)DestinationPicker(target,true,!busy){target=it}
                val lock=!keep && !phone && target==WallpaperTarget.LOCK
                if(lock)Note("Only the wallpaper changes. Android controls the lock screen clock.")
                else{
                    if(!busy){
                        Toggle("Keep my icons",keepIcons){keepIcons=it}
                        if(index==null || draft.pins!=s.pins){
                            Toggle("Keep my favorites",keepFavorites){keepFavorites=it}
                            if(keepFavorites)Note("Keep your apps, order and folders. The look sets visibility and layout.")
                        }
                        if(index==null)Toggle("Keep my gestures",keepGestures){keepGestures=it}
                    }
                    if(!canChange)Note("The saved image is unavailable. Your current wallpaper will stay in place.")
                    if(!keep && preview.rotate)Note("Applies today’s image and keeps this look’s rotation schedule on Home.")
                    if(!s.weatherEnabled && draft.look in listOf(1,5))Note("Sample temperature. Choose a city in At a glance to enable weather.")
                    if(index!=null && preview.homePins && s.pinned.isEmpty() && preview.pinned.isNotEmpty())
                        Note("Suggested favorites are shown. Change them under Layout → Favorites.")
                }
                Button(enabled=!busy,onClick=::finish,modifier=Modifier.fillMaxWidth().heightIn(min=50.dp)){
                    Text(if(busy)"Applying…" else if(keep || phone)"Apply look" else if(lock)"Apply to lock screen" else when(target){
                        WallpaperTarget.BOTH->"Apply look to both"
                        WallpaperTarget.PRIVATE->"Apply in Luma"
                        else->"Apply look to Home"
                    })
                }
                if(!keep && preview.today()>=0)PhotoCredit(host,preview.today())
                Spacer(Modifier.height(14.dp))
            }
        }
        return
    }
    StudioTop("Home looks",back,null)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(15.dp)){
        if(previous!=null)item{
            Action("Restore previous appearance","Preview before restoring"){chosen="previous"}
        }
        if(names.isNotEmpty()){
            item{SectionTitle("Saved looks")}
            items(names,key={"own:$it"}){item->
                var menu by remember {mutableStateOf(false)}
                val sample=remember(saved,item,s.photoVersion,s.cropVersion){
                    Settings(host,s).apply {loadLocalLook(saved.getJSONObject(item))}
                }
                Row(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(21.dp))
                    .clickable {chosen="own:$item"}.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
                    LookPreview(host,sample,active,Modifier.width(62.dp).height(122.dp),compact=false,expand=false)
                    Column(Modifier.weight(1f).padding(horizontal=14.dp)){
                        sText(item,size=18,bold=true)
                        sText(clockNames[sample.style]+" · "+sample.fonts().packName,size=13,color=muted)
                    }
                    Box{
                        IconButton(onClick={menu=true}){Icon(Icons.Default.MoreVert,"Options for $item")}
                        DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
                            DropdownMenuItem(text={Text("Update from Home")},onClick={menu=false;updating=item})
                            DropdownMenuItem(text={Text("Duplicate")},onClick={menu=false;duplicate=item})
                            DropdownMenuItem(text={Text("Rename")},onClick={menu=false;editName=item})
                            DropdownMenuItem(text={Text("Delete")},onClick={menu=false;deleting=item})
                        }
                    }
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
    duplicate?.let {source->
        LookName(s,"",copy=true){newName->
            if(newName!=null)s.savedLooks=s.looksJson().put(newName,saved.getJSONObject(source)).toString()
            duplicate=null
        }
    }
    updating?.let {item->
        AlertDialog(onDismissRequest={updating=null},title={Text("Update $item?")},
            text={Text("Replace the saved look with your current Home appearance and favorites.")},
            confirmButton={TextButton(onClick={s.rememberLook(item);updating=null}){Text("Update")}},
            dismissButton={TextButton(onClick={updating=null}){Text("Cancel")}})
    }
    editName?.let{old->
        LookName(s,old){updated->
            if(updated!=null && old!=updated){
                val copy=s.looksJson()
                copy.put(updated,copy.remove(old))
                s.savedLooks=copy.toString()
                if(s.dayStyle=="own:$old")s.dayStyle="own:$updated"
                if(s.nightStyle=="own:$old")s.nightStyle="own:$updated"
            }
            editName=null
        }
    }
    deleting?.let {old->
        AlertDialog(onDismissRequest={deleting=null},title={Text("Delete $old?")},
            text={Text(if(s.scheduleMode!=0 && "own:$old" in listOf(s.dayStyle,s.nightStyle))
                "Deleting this look will turn off Day & night. Your current Home will stay the same."
                else "Your current Home screen will stay the same.")},confirmButton={
                TextButton(onClick={
                    if("own:$old" in listOf(s.dayStyle,s.nightStyle))s.scheduleMode=0
                    val copy=s.looksJson();copy.remove(old);s.savedLooks=copy.toString();deleting=null
                }){Text("Delete")}
            },dismissButton={TextButton(onClick={deleting=null}){Text("Cancel")}})
    }
}
