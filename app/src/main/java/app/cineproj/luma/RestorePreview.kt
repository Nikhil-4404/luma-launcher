package app.cineproj.luma

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal fun importSelection(changes:Map<String,Any>,keepArt:Boolean,keepGestures:Boolean)=
    changes.filterKeys {key->(!keepArt || key !in keepWallpaper) && (!keepGestures || key !in gestureBindings)}

@Composable internal fun ColumnScope.RestorePreview(host:MainActivity,style:Map<String,Any>,active:List<Entry>,
                                       cancel:()->Unit,done:()->Unit){
    val live=host.settings
    val changes=live.differences(style)
    var keepArt by remember(style){mutableStateOf(false)}
    var keepGestures by remember(style){mutableStateOf(true)}
    val selected=importSelection(changes,keepArt,keepGestures)
    val preview=remember(selected,live.pins,live.pinGroups){
        Settings(host,live).apply {loadDraft(selected)}
    }
    val affectsArt=selected.keys.any {it in keepWallpaper}
    StudioTop("Restore appearance",cancel,null)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()){
        val height=(maxHeight*.58f).coerceIn(235.dp,462.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=18.dp,vertical=8.dp),
            horizontalAlignment=Alignment.CenterHorizontally){
            LookPreview(host,preview,active,Modifier.height(height).aspectRatio(.47f),compact=false)
            Spacer(Modifier.height(12.dp))
            if(changes.keys.any {it in keepWallpaper})Toggle("Keep my wallpaper",keepArt){keepArt=it}
            if(changes.keys.any {it in gestureBindings})Toggle("Keep my gestures",keepGestures){keepGestures=it}
            val groups=buildList {
                val keys=selected.keys
                if(affectsArt)add("wallpaper")
                if(keys.any {it in clockKeys})add("clock")
                if("face" in keys || "fontSpec" in keys)add("fonts")
                if(keys.any {it in colorKeys || it=="theme" || it=="look"})add("colors and style")
                if(keys.any {it in iconKeys})add("icons")
                if(keys.any {it in sectionKeys(Page.DRAWER,0)})add("drawer")
                if(keys.any {it in sectionKeys(Page.PINS,0)})add("favorites layout")
                if(keys.any {it in sectionKeys(Page.MENU,2)})add("gestures and motion")
            }
            if(selected.isEmpty())Note("No changes to apply.")
            else {
                val summary=if(groups.size<2)groups.joinToString()
                    else groups.dropLast(1).joinToString()+" and "+groups.last()
                Note("This style changes your $summary.")
            }
            Note("Your pinned apps, folders and privacy choices stay in place. Android wallpapers stay unchanged.")
        }
    }
    Row(Modifier.fillMaxWidth().padding(16.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
        OutlinedButton(onClick=cancel,modifier=Modifier.weight(1f)){Text("Cancel")}
        Button(enabled=selected.isNotEmpty() && !host.wallpaperSync.busy,modifier=Modifier.weight(1f),onClick={
            if(host.pendingAppearance!==style || host.wallpaperSync.busy)return@Button
            live.rememberPrevious()
            live.applyFrom(preview,selected.keys)
            if(affectsArt)host.wallpaperSync.disconnect()
            done()
            host.message("Appearance restored")
        }){Text("Apply")}
    }
}
