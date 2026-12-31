package app.cineproj.luma

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.withResumed

@Composable internal fun PrivacyCurtain(host:MainActivity,hidden:Boolean,close:()->Unit){
    val access=host.access
    val page=host.currentPage.value
    val epoch=host.epoch
    LaunchedEffect(page,epoch){
        host.lifecycle.withResumed {
            if(host.currentPage.value==page && host.epoch==epoch)access.unlock(hidden)
        }
    }
    Surface(modifier=Modifier.fillMaxSize(),color=ink){
        Column(Modifier.safeDrawingPadding().padding(30.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
            Group(if(hidden)"Hidden apps locked" else "Luma settings locked")
            Note("Verify with your Android screen lock to continue.")
            Primary("Unlock"){access.unlock(hidden)}
            TextButton(onClick=close){LumaText("Return Home")}
        }
    }
}

@Composable internal fun CalendarPrivacy(s:Settings){
    Toggle("Hide event titles",s.concealEvent){s.concealEvent=it}
    Note(if(s.concealEvent)"Calendar previews show the day or time and “Busy”. Luma skips the event title."
        else "With calendar previews on, Home shows the next event title within seven days.")
}

@Composable internal fun PrivacyPanel(host:MainActivity,close:()->Unit){
    val s=host.settings
    PrivacyPolicyEntry(host)
    Group("Device authentication")
    Note("Use your phone’s screen lock or a supported biometric. Luma receives the result only.")
    Toggle("Lock Luma settings",s.lockSettings){host.access.change(false,it)}
    Toggle("Lock hidden apps",s.lockHidden){host.access.change(true,it)}
    Note("Settings lock again when you leave Luma or return Home. Luma asks each time you open the protected list or hide an app. Apps can still open outside Luma.")
    Group("Calendar")
    CalendarPrivacy(s)
    Group("Wallpaper storage")
    RemovePrivatePhotos(host,null,close)
    Note("Luma asks Android to exclude its data from backups and device transfers. Save appearance exports style settings separately.")
}

@Composable internal fun PrivacyPolicyEntry(host:MainActivity){
    var open by rememberSaveable { mutableStateOf(false) }
    Action("Privacy policy","Read offline · Data use and deletion"){open=true}
    if(!open)return
    val lines=remember(host){
        host.assets.open("PRIVACY.md").bufferedReader().use { it.readLines().filter(String::isNotBlank) }
    }
    Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(color=ink,contentColor=Color.White,shape=RoundedCornerShape(24.dp),
            modifier=Modifier.safeDrawingPadding().padding(12.dp).widthIn(max=580.dp).fillMaxWidth().fillMaxHeight(.94f)){
            Column{
                Row(Modifier.padding(start=20.dp,end=8.dp,top=6.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically){
                    Text(lines.first().removePrefix("# "),Modifier.weight(1f).semantics{heading()},
                        fontSize=20.sp,fontWeight=FontWeight.SemiBold)
                    TextButton(onClick={open=false}){Text("Close")}
                }
                HorizontalDivider(color=tile)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)){
                    SelectionContainer {
                        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
                            for(line in lines.drop(1)){
                                if(line.startsWith("## ")){
                                    Text(line.removePrefix("## "),Modifier.padding(top=8.dp).semantics{heading()},
                                        color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.SemiBold,fontSize=18.sp)
                                }else Text(line,fontSize=16.sp,lineHeight=23.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable internal fun RemovePrivatePhotos(host:MainActivity,source:Int?,close:()->Unit){
    val s=host.settings
    val sync=host.wallpaperSync
    val busy=host.importing || sync.busy
    val copies=remember(s.photoVersion,s.lockPhotoVersion,s.cropVersion,busy,host.pendingPhoto){
        privateArtwork(host.filesDir).keys
    }
    val temporary=remember(busy,host.pendingPhoto){
        !busy && temporaryArtwork(host.filesDir,host.cacheDir).any{it.exists()}
    }
    if(copies.isEmpty() && !temporary){
        if(source==null)Note(if(busy)"Wallpaper in progress…" else "No private wallpaper copies stored.")
        return
    }
    var confirming by remember {mutableStateOf(false)}
    Action("Remove private copies","Choose saved photos and crops to delete from Luma"){
        if(!busy)confirming=true else host.message("Wait for the wallpaper to finish.")
    }
    if(!confirming)return
    var selected by remember(copies){mutableStateOf(copies.filter {
        source==null || it==source || it==CROPPED_HOME
    }.toSet())}
    AlertDialog(onDismissRequest={confirming=false},
        title={LumaText("Remove copies from Luma?")},
        text={
            Column(Modifier.verticalScroll(rememberScrollState())){
                Note("This deletes the selected copies and temporary imports. Original photos, exported files and wallpapers applied to Android stay in place.")
                for(id in copies){
                    val label=when(id){
                        -2 -> "Home photo"
                        -3 -> "Lock screen photo"
                        else -> "Saved Home crop"
                    }
                    Toggle(label,id in selected){selected=if(it)selected+id else selected-id}
                }
                if(s.wall in selected && !s.rotate)Note("Luma will show your current Android Home wallpaper.")
                if(temporary)Note("Temporary imports will also be removed.")
            }
        },
        dismissButton={TextButton(onClick={confirming=false}){LumaText("Cancel")}},
        confirmButton={
            TextButton(enabled=!busy && (selected.isNotEmpty() || temporary),onClick={
                if(!host.importing && !sync.busy){
                    val failed=removeArtwork(host.filesDir,host.cacheDir,selected)
                    val removed=selected-failed
                    if(-2 in removed)s.photoVersion++
                    if(-3 in removed)s.lockPhotoVersion++
                    if(CROPPED_HOME in removed)s.cropVersion++
                    if(s.wall in removed){
                        s.wall=-1
                        if(!s.rotate)sync.disconnect()
                    }
                    if(s.lockArt in removed){
                        s.lockArt=AUTUMN_WALL
                        s.resetLockCrop()
                    }
                    host.discardPendingPhoto()
                    confirming=false
                    host.message(if(failed.isEmpty())"Private copies removed" else "Some copies could not be deleted")
                    close()
                }
            }){LumaText("Remove")}
        })
}
