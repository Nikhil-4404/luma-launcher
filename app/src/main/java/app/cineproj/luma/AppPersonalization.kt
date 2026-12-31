package app.cineproj.luma

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal data class AppStyle(val size:Int?=null,val color:Int?=null){
    companion object {
        fun checked(size:Int?,color:Int?)=AppStyle(size?.takeIf {it in 24..64},color?.takeIf {it ushr 24==255})
    }
}

@Composable internal fun AppPersonalization(host:MainActivity,entry:Entry,back:()->Unit){
    val s=host.settings
    val id=entry.id
    val style=s.appStyles[id] ?: AppStyle()
    var folder by remember {mutableStateOf(false)}
    var edit by remember {mutableStateOf(false)}
    var reset by remember {mutableStateOf(false)}
    Action("Move to favorites folder"){folder=true}
    Action("Icon size and label color"){edit=true}
    if(style!=AppStyle() || id in s.overrides || id in s.names()){
        Action("Reset app appearance"){reset=true}
    }
    if(reset)AlertDialog(onDismissRequest={reset=false},title={Text("Reset app appearance?")},
        text={Text("Restore this app’s original name and default icon, size and label color. Its favorites and folder stay in place.")},
        confirmButton={TextButton(onClick={s.resetAppAppearance(id);reset=false;back()}){Text("Reset")}},
        dismissButton={TextButton(onClick={reset=false}){Text("Cancel")}})
    if(folder)AppFolder(s,entry,{folder=false}){groups->
        s.moveToFolder(id,groups)
        folder=false
        back()
    }
    if(edit){
        var draft by remember {mutableStateOf(style)}
        var picking by remember {mutableStateOf(false)}
        val size=draft.size ?: s.drawerIconSize
        val color=draft.color ?: s.appColor
        AlertDialog(onDismissRequest={edit=false},title={Text("App appearance")},text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Row(Modifier.fillMaxWidth().heightIn(min=78.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(14.dp)){
                    AppArt(host,s,entry,size.dp)
                    LumaText(entry.title,Modifier.weight(1f),face=LocalFonts.current.apps,
                        color=if(color==0)Color.White else Color(color))
                }
                StudioSlider("Icon size",size,24..64," dp"){draft=draft.copy(size=it)}
                if(draft.size!=null)TextButton(onClick={draft=draft.copy(size=null)}){Text("Use layout sizes")}
                Action("Label color",draft.color?.let {hexLabel(Color(it))} ?: "Use layout color"){picking=true}
                if(draft.color!=null)TextButton(onClick={draft=draft.copy(color=null)}){Text("Use layout color")}
                Note("Applies to the drawer and Home favorites. Icons fit the available space.")
            }
        },dismissButton={TextButton(onClick={edit=false}){Text("Cancel")}},
            confirmButton={Button(onClick={s.setAppStyle(id,draft);edit=false;back()}){Text("Apply")}})
        if(picking)ColorPicker(host,s,ColorTarget.NAMES,color,{picking=false}){
            draft=draft.copy(color=it)
            picking=false
        }
    }
}

@Composable private fun AppFolder(s:Settings,app:Entry,cancel:()->Unit,move:(FavoriteGroups)->Unit){
    val groups=s.groups()
    val folders=groups.items.indices.filter {groups.items[it].folder}
    val current=groups.members[app.id]
    var creating by remember {mutableStateOf(folders.isEmpty())}
    var name by remember {mutableStateOf("")}
    val valid=groups.validName(groups.items.size,name)
    AlertDialog(onDismissRequest=cancel,title={Text("Favorites folder")},text={
        Column(Modifier.verticalScroll(rememberScrollState())){
            if(app.id !in s.pinned)Note("Moving this app also adds it to favorites.")
            folders.forEach {index->
                Action(groups.items[index].name,if(current==index)"Current folder" else ""){
                    move(groups.assign(app.id,index))
                }
            }
            if(current in folders)Action("Move out of folder","Keep in favorites"){move(groups.assign(app.id,0))}
            if(creating){
                OutlinedTextField(name,{name=it.take(32)},singleLine=true,isError=name.isNotBlank() && !valid,
                    label={Text("New folder name")})
                if(name.isNotBlank() && !valid)Note("Choose a unique name.")
            }else TextButton(onClick={creating=true}){Text("New folder")}
        }
    },dismissButton={TextButton(onClick=cancel){Text("Cancel")}},confirmButton={
        if(creating)Button(enabled=valid,onClick={
            move(groups.edit(groups.items.size,FavoriteGroup(name.trim(),true),listOf(app),setOf(app.id)))
        }){Text("Create and move")}
    })
}
