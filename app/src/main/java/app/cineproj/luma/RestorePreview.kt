package app.cineproj.luma

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// Each portable field belongs to exactly one switch, even when several editors expose it.
internal fun importGroup(key:String):String?=when(key){
    !in fileAppearanceKeys(0)->null
    in keepWallpaper->"Wallpaper"
    in gestureBindings->"Gestures"
    "fontSpec","face"->"Fonts"
    "clockGlass","dockGlass","glassAlpha","glassBlur"->"Glass"
    in retainedIconKeys->"Icons and labels"
    "theme","look","darkText",in colorKeys->"Colors and style"
    in clockKeys->"Clock"
    in sectionKeys(Page.PINS,0)->"Favorites layout"
    in sectionKeys(Page.DRAWER,0)->"App drawer"
    in sectionKeys(Page.MENU,2)->"Motion and status bar"
    else->null
}

internal fun importSelection(changes:Map<String,Any>,skip:Set<String>)=
    changes.filterKeys {key->importGroup(key)?.let {it !in skip}==true}

private fun String.fieldName()=when(this){
    "wall"->"Image"
    "saves"->"Starred wallpapers"
    "scale"->"Clock size"
    "detailScale"->"Details size"
    "posX"->"Horizontal position"
    "posY"->"Vertical position"
    "fontSpec"->"Fonts"
    "face"->"App font"
    "iconLink"->"Match Home icon size"
    "pinSize"->"Home icon size"
    "drawerNames"->"Show app names"
    "pinLabels"->"Favorite labels"
    else->replace(Regex("[A-Z]")){" "+it.value.lowercase()}.replaceFirstChar { it.uppercase() }
}

internal fun importValue(key:String,value:Any):String{
    if(value is Boolean)return if(value)"On" else "Off"
    if(value is Float)return "${(value*100).roundToInt()}%"
    if(key=="fontSpec"){
        val f=FontSet.decode(value as String)
        val title=if(f.packName=="Custom")listOf(f.ui.title,f.clock?.title?:"Clock default",
            f.apps.title,f.digits?.title?:"Inherit").joinToString(" / ") else f.packName
        return "$title · ${f.size}%"
    }
    if(key=="saves")return (value as String).split('|').mapNotNull {it.toIntOrNull()}.joinToString { (it+1).toString() }.ifEmpty {"None"}
    val n=value as Int
    return when(key){
        "wall"->when(n){-1->"Phone wallpaper";in 0..59->"${themes[n/5].name} ${n%5+1}";else->"Personal image"}
        "theme"->themes[n].name
        "look"->homeLooks.getOrNull(n)?.title?:"Custom"
        "style"->clockNames[n]
        "face"->legacyFaces[n].title
        "iconShape"->shapes[n]
        "iconMode"->iconNames[n]
        "pinLayout"->listOf("Horizontal","Vertical","Grid")[n]
        "dockShape"->listOf("Round","Soft","Square","Cut")[n]
        "hour"->listOf("System","12 hour","24 hour")[n]
        "dateAlign"->listOf("Left","Center","Right")[n]
        "dateFormat"->datePatterns[n]
        "motion"->listOf("Off","Fast","Normal","Gentle")[n]
        "haptics"->listOf("Off","Light","Tick","Firm")[n]
        "railMarker"->listOf("Circle","Dot","Color")[n]
        "drawerTools"->listOf("Stack","Row","Center")[n]
        in gestureBindings->gestureNames[n]?:"Off"
        "rotationHours"->"$n h"
        "delaySeconds"->"$n s"
        "pinSize","drawerIconSize","dockGap","iconGap","rowHeight","gearSize"->"$n dp"
        "scale","detailScale","dim","drawerStart","drawerTransparency","pinX","pinY","dockOpacity",
        "clockShadow","railZoom","railOffset","glassAlpha","gearAlpha"->if(n<0)"Auto" else "$n%"
        in colorKeys->if(n==0)"Default" else "#%06X".format(n and 0xffffff)
        else->n.toString()
    }
}

@Composable internal fun ColumnScope.RestorePreview(host:MainActivity,style:Map<String,Any>,active:List<Entry>,
                                       cancel:()->Unit,done:()->Unit){
    val live=host.settings
    val changes=live.differences(style)
    val groups=remember(changes){changes.keys.groupBy(::importGroup).filterKeys {it!=null}}
    var skip by remember(style){mutableStateOf(setOf("Gestures"))}
    val selected=importSelection(changes,skip)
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
            if(groups.isNotEmpty())SectionTitle("Choose what to restore","Current → File")
            groups.forEach { (group,keys)->
                if(group!=null)key(group){
                    var expanded by remember {mutableStateOf(false)}
                    PanelGroup {
                        Toggle(group,group !in skip){skip=if(it)skip-group else skip+group}
                        val fields=if(expanded)keys else keys.take(1)
                        Note(fields.joinToString("\n"){name->
                            val from=importValue(name,live.appearanceValue(name))
                            val to=importValue(name,changes.getValue(name))
                            "${name.fieldName()}  $from → $to"
                        })
                        if(keys.size>1)TextButton(onClick={expanded=!expanded}){
                            Text(if(expanded)"Show less" else "Show all ${keys.size} changes")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if(selected.isEmpty())Note("No changes to apply.")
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
