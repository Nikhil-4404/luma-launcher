package app.cineproj.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import org.json.JSONArray
import org.json.JSONObject

internal data class FavoriteGroup(val name:String,val folder:Boolean=false)
internal data class FavoriteTile(val title:String,val apps:List<Entry>,val folder:Int=0){
    val id get()=if(folder==0)apps.first().id else "folder:$folder"
    val textLabel get()=if(folder==0)title else "$title ›"
}

// Group 0 is always All. Old installations only have component-to-number mappings.
internal data class FavoriteGroups(
    val items:List<FavoriteGroup> = listOf("All","Work","Social","Entertainment").map {FavoriteGroup(it)},
    val members:Map<String,Int> = emptyMap()
){
    fun validName(id:Int,name:String)=name.isNotBlank() && name.length<=32 && name.none {it.isISOControl()} &&
        items.indices.none {it!=id && items[it].name.equals(name.trim(),ignoreCase=true)}

    fun assign(app:String,id:Int)=copy(members=if(id==0)members-app else members+(app to id))

    fun edit(id:Int,group:FavoriteGroup,visible:List<Entry>,checked:Set<String>):FavoriteGroups{
        val updated=items.toMutableList()
        if(id==items.size)updated.add(group) else updated[id]=group
        val changes=members.toMutableMap()
        for(app in visible){
            if(app.id in checked)changes[app.id]=id
            else if(changes[app.id]==id)changes.remove(app.id)
        }
        return FavoriteGroups(updated,changes)
    }

    fun remove(id:Int)=FavoriteGroups(items.filterIndexed {i,_->i!=id},
        members.filterValues {it!=id}.mapValues {(_,v)->if(v>id)v-1 else v})

    // Build from visible pins only so a hidden app never appears in a folder or its thumbnail.
    fun tiles(apps:List<Entry>,filter:Int):List<FavoriteTile>{
        val shown=if(filter==0)apps else apps.filter {members[it.id]==filter}
        return shown.groupBy {app->
            val id=members[app.id] ?: 0
            if(items[id].folder)id else app.id
        }.map { (key,entries)->
            if(key is Int)FavoriteTile(items[key].name,entries,key)
            else FavoriteTile(entries.first().title,entries)
        }
    }

    fun encode():String{
        val names=JSONArray()
        for(group in items.drop(1))names.put(JSONObject().put("name",group.name).put("folder",group.folder))
        return JSONObject(members).put("_groups",names).toString()
    }
}

@Composable internal fun Settings.groups():FavoriteGroups=remember(pinGroups){
    runCatching {
        val json=JSONObject(pinGroups)
        val items=json.optJSONArray("_groups")?.let {array->
            listOf(FavoriteGroup("All"))+List(array.length()){i->
                val item=array.getJSONObject(i)
                FavoriteGroup(item.getString("name"),item.optBoolean("folder"))
            }
        } ?: FavoriteGroups().items
        val members=json.keys().asSequence().filter {it!="_groups"}
            .associateWith {json.optInt(it,0)}.filterValues {it in 1..items.lastIndex}
        FavoriteGroups(items,members)
    }.getOrElse {FavoriteGroups()}
}

@Composable internal fun FolderSettings(s:Settings,apps:List<Entry>){
    val groups=s.groups()
    val history=LocalSession.current.history
    var editing by remember {mutableStateOf<Int?>(null)}
    Action("Folders & groups","Create folders, rename groups or move favorites"){editing=0}
    val id=editing ?: return
    fun save(updated:FavoriteGroups){
        history.separate()
        s.pinGroups=updated.encode()
        editing=0
    }
    if(id==0){
        AlertDialog(onDismissRequest={editing=null},title={Text("Folders & groups")},
            text={
                LazyColumn(Modifier.heightIn(max=425.dp)){
                    item {Primary("Create folder"){editing=groups.items.size}}
                    items(groups.items.size-1){index->
                        val group=groups.items[index+1]
                        val count=apps.count {groups.members[it.id]==index+1}
                        val type=if(group.folder)"Folder" else "Group filter"
                        Action(group.name,"$type · $count"){editing=index+1}
                    }
                }
            },confirmButton={TextButton(onClick={editing=null}){Text("Done")}})
        return
    }
    val original=groups.items.getOrNull(id)
    var name by remember {mutableStateOf(original?.name.orEmpty())}
    var folder by remember {mutableStateOf(original?.folder ?: true)}
    var checked by remember {mutableStateOf(groups.members.filterValues {it==id}.keys.toSet())}
    var confirm by remember {mutableStateOf(false)}
    val valid=groups.validName(id,name)
    if(confirm){
        AlertDialog(onDismissRequest={confirm=false},title={Text("Remove ${original?.name}?")},
            text={Text("The apps will stay in your favorites.")},
            confirmButton={TextButton(onClick={save(groups.remove(id))}){Text("Remove")}},
            dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
        return
    }
    AlertDialog(onDismissRequest={editing=0},title={Text(if(original==null)"New folder" else if(original.folder)"Edit folder" else "Edit group")},
        text={
            LazyColumn(Modifier.heightIn(max=425.dp)){
                item {
                    OutlinedTextField(name,{if(it.length<=32)name=it},Modifier.fillMaxWidth(),
                        textStyle=TextStyle(fontFamily=LocalFonts.current.ui.family),
                        singleLine=true,label={Text("Name")},isError=name.isNotBlank() && !valid)
                    if(name.isNotBlank() && !valid)Note("Choose a unique name.")
                    Toggle("Show as folder",folder){folder=it}
                    Note(if(apps.isEmpty())"Use Choose apps to add favorites first."
                        else if(folder)"Select favorites to move here. Empty folders stay off Home."
                        else "Select favorites for this filter on Home.")
                }
                items(apps,key={it.id}){app->
                    val active=app.id in checked
                    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(active,role=Role.Checkbox){
                        checked=if(it)checked+app.id else checked-app.id
                    },verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            sText(app.title)
                            val previous=groups.members[app.id]
                            if(previous!=null && previous!=id)sText("From "+groups.items[previous].name,size=13,color=muted)
                        }
                        Checkbox(active,onCheckedChange=null)
                    }
                }
                if(original!=null)item {
                    TextButton(onClick={confirm=true}){Text(if(original.folder)"Remove folder" else "Remove group")}
                }
            }
        },confirmButton={Button(enabled=valid,onClick={
            save(groups.edit(id,FavoriteGroup(name.trim(),folder),apps,checked))
        }){Text("Save")}},dismissButton={TextButton(onClick={editing=0}){Text("Cancel")}})
}

@Composable internal fun FavoriteArt(host:MainActivity,s:Settings,app:FavoriteTile,side:Dp){
    if(app.folder==0){
        AppArt(host,s,app.apps.first(),side)
        return
    }
    val shape=RoundedCornerShape(27)
    Box(Modifier.size(side).clip(shape).background(panel.copy(.9f)).border(1.dp,s.tint().copy(.6f),shape)){
        app.apps.take(4).forEachIndexed {i,entry->
            Box(Modifier.align(BiasAlignment(if(i%2==0)-.37f else .37f,if(i<2)-.37f else .37f))){
                AppArt(host,s,entry,side*.36f)
            }
        }
    }
}
