package app.cineproj.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.*

val LocalEditor=compositionLocalOf<Settings?>{null}
internal val LocalSession=staticCompositionLocalOf<EditSession>{ error("Outside Customize") }
internal val Page.editable get()=when(this){
    Page.MENU,Page.CLOCK,Page.DRAWER,Page.ART,Page.PALETTE,Page.PINS,Page.ADD_PINS,
    Page.FONTS,Page.TIME_ACTION,Page.TIME_PICKER -> true
    else -> false
}

private val drawerKeys=setOf("drawerStart","drawerTransparency","drawerBlur","drawerGrid","drawerTools",
    "drawerNames","textSize","rowHeight","left","hideRail","delaySeconds","railColor","railOffset","appColor",
    "railSize","railHeight","railZoom","railMarker","gearSize","gearAlpha","homeGear","icons")
private val favoriteKeys=setOf("homePins","pinLayout","pinX","pinY","pinSize","pinLabels","pinText",
    "pinColumns","dockGap","dockGlass","dockShape","dockOpacity")
private val gestureKeys=setOf("swipeUp","swipeDown","swipeLeft","swipeRight","hold","doubleTap","motion","haptics","systemReveal","hideStatus")
internal fun sectionKeys(page:Page,tab:Int)=when(page){
    Page.CLOCK->clockKeys
    Page.PINS->favoriteKeys
    Page.ART->iconKeys
    Page.PALETTE->colorKeys
    Page.FONTS->setOf("fontSpec","face")
    Page.DRAWER->drawerKeys
    Page.TIME_ACTION->setOf("timeTarget","timeAction")
    Page.MENU->when(tab){2->gestureKeys;1->drawerKeys+favoriteKeys;else->colorKeys+clockKeys+iconKeys}
    else->emptySet()
}

// Each touch starts one undo step, including a drag or a choice that changes several fields.
internal class EditHistory<T> {
    private val past=ArrayDeque<T>()
    private val future=ArrayDeque<T>()
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    private var recording=false
    fun separate(){recording=false}
    fun before(snapshot:()->T){
        if(recording)return
        if(past.size==30)past.removeFirst()
        past.addLast(snapshot())
        future.clear()
        canUndo=true
        canRedo=false
        recording=true
    }
    fun step(current:T,redo:Boolean):T {
        val source=if(redo)future else past
        if(source.isEmpty())return current
        (if(redo)past else future).addLast(current)
        val item=source.removeLast()
        separate()
        canUndo=past.isNotEmpty()
        canRedo=future.isNotEmpty()
        return item
    }
}

internal class EditSession(host:MainActivity){
    private val live=host.settings
    val draft=Settings(host,live)
    private val initial=draft.snapshot()
    val history=EditHistory<Map<String,Any>>()
    val path=ArrayDeque<Page>()
    var hubTab by mutableIntStateOf(0)
    var clockTab by mutableIntStateOf(0)
    var leave by mutableStateOf<(() -> Unit)?>(null)
    private var replaying=false
    init {draft.beforeChange={if(!replaying)history.before(draft::snapshot)}}
    fun step(redo:Boolean){
        replaying=true
        try{draft.loadDraft(history.step(draft.snapshot(),redo))}finally{replaying=false}
    }
    fun apply(){
        val changed=draft.snapshot().filter {initial[it.key]!=it.value}.keys
        if(changed.isEmpty())return
        live.rememberPrevious()
        live.applyFrom(draft,changed)
    }
    fun finish(action:()->Unit){
        if(initial==draft.snapshot())action() else leave=action
    }
}

internal fun Modifier.editTouches(session:EditSession?)=if(session==null)this else pointerInput(session){
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
        session.history.separate()
    }
}

@Composable internal fun EditorBar(page:Page,session:EditSession){
    val history=session.history
    val keys=sectionKeys(page,session.hubTab)
    var confirm by remember {mutableStateOf(false)}
    HorizontalDivider(color=panel)
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),horizontalArrangement=Arrangement.SpaceEvenly){
        TextButton(enabled=history.canUndo,onClick={session.step(false)}){Text("Undo")}
        TextButton(enabled=history.canRedo,onClick={session.step(true)}){Text("Redo")}
        if(keys.isNotEmpty())TextButton(onClick={confirm=true}){Text("Reset section")}
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Reset this section?")},
        text={Text("Return these controls to their defaults in your preview. You can undo this change.")},
        confirmButton={TextButton(onClick={
            history.separate()
            session.draft.reset(keys)
            if(session.draft.iconLink)session.draft.drawerIconSize=session.draft.pinSize
            confirm=false
        }){Text("Reset")}},dismissButton={TextButton(onClick={confirm=false}){Text("Cancel")}})
}

@Composable internal fun ConfirmEdits(session:EditSession){
    val action=session.leave ?: return
    AlertDialog(onDismissRequest={session.leave=null},title={Text("Apply your changes?")},
        text={Text("Your edits are still in Preview. Apply them to Home or discard them before leaving.")},
        confirmButton={Button(onClick={session.leave=null;session.apply();action()}){Text("Apply")}},
        dismissButton={
            TextButton(onClick={session.leave=null}){Text("Keep editing")}
            TextButton(onClick={session.leave=null;action()}){Text("Discard")}
        })
}
