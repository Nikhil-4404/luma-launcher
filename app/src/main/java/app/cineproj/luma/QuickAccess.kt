package app.cineproj.luma

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.ceil
import kotlin.math.roundToInt

internal fun Settings.dockOutline():Shape=when(dockShape){
    1->RoundedCornerShape(12.dp)
    2->RectangleShape
    3->CutCornerShape(16.dp)
    else->RoundedCornerShape(30.dp)
}

internal fun visibleGroups(apps:List<Entry>,groups:Map<String,Int>)=
    listOf(0)+apps.mapNotNull {groups[it.id]}.distinct().sorted()

internal fun reorderPins(all:List<String>,visible:List<String>,from:Int,to:Int):List<String>{
    if(from !in visible.indices || to !in visible.indices || from==to)return all
    val ordered=visible.toMutableList().apply {add(to,removeAt(from))}
    val shown=visible.toHashSet()
    var i=0
    return all.map {if(it in shown)ordered[i++] else it}
}

@Composable internal fun FavoriteGroupPicker(label:String,groups:FavoriteGroups,group:Int,options:List<Int>,choose:(Int)->Unit){
    var open by remember {mutableStateOf(false)}
    Box{
        val title=if(group==0 && label.isNotEmpty())"Group" else groups.items[group].name
        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable {open=true}.semantics {
            contentDescription=if(label.isEmpty())"Filter favorites" else "Group for $label"
        },verticalAlignment=Alignment.CenterVertically){
            Column(Modifier.weight(1f)){
                if(label.isNotEmpty())sText(label,size=16)
                sText(title,size=14,color=if(label.isEmpty())Color.White else studioTint())
            }
            Text("▾",color=Color.White)
        }
        DropdownMenu(expanded=open,onDismissRequest={open=false}){
            options.forEach {index->
                val name=if(index==0 && label.isNotEmpty())"No group" else groups.items[index].name
                DropdownMenuItem(text={Text(name)},onClick={choose(index);open=false},
                    trailingIcon=if(groups.items[index].folder)({Text("Folder")}) else null)
            }
        }
    }
}

@Composable private fun Shortcut(host:MainActivity,s:Settings,app:FavoriteTile,side:Dp,labels:Boolean,
                               modifier:Modifier,press:()->Unit,hold:()->Unit){
    val horizontal=s.pinLayout==1 && labels
    val touch=remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed).92f else 1f,
        tween(motionMs(LocalMotion.current,if(pressed)80 else 150)),label="Shortcut")
    val folder=app.folder!=0
    val labelColor=if(folder)null else s.appStyles[app.id]?.color
    val click=modifier.graphicsLayer{scaleX=scale;scaleY=scale}.clip(RoundedCornerShape(16.dp))
        .combinedClickable(interactionSource=touch,indication=LocalIndication.current,onClick=press,
            onClickLabel=if(folder)"Open folder" else null,onLongClick=if(folder)null else hold,
            onLongClickLabel=if(folder)null else "App options")
        .semantics(mergeDescendants=true){if(!labels)contentDescription=app.title}
    @Composable fun title(){
        LumaText(if(s.pinText)app.textLabel else app.title,
            color=labelColor?.let {Color(it)} ?: if(s.appColor!=0)Color(s.appColor) else Color.White,face=LocalFonts.current.apps,
            fontSize=LocalFonts.current.labelSize(if(horizontal)17 else 12).sp,lineHeight=1.18.em,maxLines=1,fit=true,
            overflow=TextOverflow.Ellipsis,textAlign=if(horizontal)TextAlign.Start else TextAlign.Center,
            style=TextStyle(shadow=Shadow(Color.Black,Offset(0f,1f),5f)),
            modifier=Modifier.fillMaxWidth().padding(top=if(horizontal)0.dp else 4.dp,start=2.dp,end=2.dp))
    }
    if(s.pinText)Box(click.padding(horizontal=5.dp),contentAlignment=Alignment.Center){ title() }
    else if(horizontal)Row(click.padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
        FavoriteArt(host,s,app,side)
        Spacer(Modifier.width(14.dp))
        title()
    }else Column(click,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        FavoriteArt(host,s,app,side)
        if(labels)title()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun HomeFavorites(host:MainActivity,apps:List<Entry>,rail:Boolean,
                             launch:(Entry)->Unit,hold:(Entry)->Unit,
                             previewPosition:(()->IntOffset)?=null,s:Settings=host.settings,
                             movable:Boolean=false,onBounds:((Rect)->Unit)?=null) {
    if(apps.isEmpty())return
    val groups=s.groups()
    val options=remember(apps,groups){visibleGroups(apps,groups.members).filterNot {groups.items[it].folder}}
    var selected by remember(options){mutableIntStateOf(0)}
    val shown=remember(apps,groups,selected){groups.tiles(apps,selected)}
    var open by remember(shown,host.epoch){mutableStateOf<FavoriteTile?>(null)}
    open?.let {folder->
        AlertDialog(onDismissRequest={open=null},title={Text(folder.title)},text={
            LazyColumn(Modifier.heightIn(max=425.dp)){
                items(folder.apps,key={it.id}){app->
                    AppItem(host,app,{open=null;launch(app)},{open=null;hold(app)})
                }
            }
        },confirmButton={TextButton(onClick={open=null}){Text("Close")}})
    }
    val groupBar=if(options.size>1)48.dp else 0.dp
    val reserveRail=rail && !s.hideRail
    val previewSpace=if(!host.defaultHome)64.dp else 0.dp
    BoxWithConstraints(Modifier.zIndex(if(rail)0f else 1f).fillMaxSize().windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility
        .union(WindowInsets.navigationBarsIgnoringVisibility).union(WindowInsets.displayCutout))
        .padding(start=if(reserveRail&&s.left)52.dp else 12.dp,end=if(reserveRail&&!s.left)52.dp else 12.dp,
            top=8.dp,bottom=8.dp+previewSpace)){
        fun iconSide(app:FavoriteTile)=(s.appStyles[app.id]?.size ?: s.pinSize).dp
        val side=shown.maxOfOrNull(::iconSide) ?: s.pinSize.dp
        val labels=s.pinLabels || s.pinText
        val itemWidth=when{
            s.pinLayout==1 && labels->minOf(maxWidth,188.dp)
            s.pinText->100.dp+s.dockGap.dp
            else->maxOf(if(labels)78.dp else 48.dp,side+s.dockGap.dp)
        }
        val itemHeight=if(s.pinText)50.dp else maxOf(50.dp,side+(if(labels && s.pinLayout!=1)34.dp else 12.dp))
        val glass=if(s.dockGlass)10.dp else 0.dp
        val columns=when(s.pinLayout){
            1 -> 1
            2 -> minOf(s.pinColumns,((maxWidth-glass*2)/48.dp).toInt().coerceAtLeast(1))
            else -> shown.size
        }
        val rows=ceil(shown.size.toDouble()/columns).toInt()
        val visibleColumns=if(s.pinLayout==0)
            ((maxWidth-glass*2)/itemWidth).toInt().coerceIn(1,columns) else columns
        val width=minOf(maxWidth,maxOf(itemWidth*visibleColumns,if(groupBar>0.dp)144.dp else 0.dp)+glass*2)
        val height=minOf(maxHeight,maxOf(maxHeight*.65f,groupBar+50.dp+glass*2),itemHeight*rows+groupBar+glass*2)
        val freeX=maxWidth-width
        val freeY=maxHeight-height
        // The editor and Home use identical bounds. Only placement changes during slider drags.
        val position=Modifier.offset {
            val p=previewPosition?.invoke() ?: IntOffset(s.pinX,s.favoriteHeight)
            IntOffset((freeX*(p.x/100f)).roundToPx(),(freeY*(p.y/100f)).roundToPx())
        }.size(width,height)
        val bounds=if(onBounds==null)position else position.onGloballyPositioned {onBounds(it.boundsInRoot())}
        val shape=s.dockOutline()
        Box(if(previewPosition==null)bounds else bounds.border(2.dp,studioTint(),shape)){
        if(s.dockGlass)Glass(host,s,Modifier.matchParentSize(),onBounds!=null,shape,s.dockOpacity)
        if(groupBar>0.dp)Box(Modifier.fillMaxWidth().padding(glass).height(groupBar)
            .background(Color.Black.copy(.48f),CircleShape).padding(horizontal=14.dp),contentAlignment=Alignment.Center){
            FavoriteGroupPicker("",groups,selected,options){selected=it}
        }
        val inside=Modifier.fillMaxSize().padding(glass).padding(top=groupBar)
        @Composable fun cell(app:FavoriteTile){
            val iconSize=if(s.pinLayout==2)minOf(iconSide(app),(width-glass*2)/columns-5.dp) else iconSide(app)
            Shortcut(host,s,app,iconSize.coerceAtLeast(16.dp),labels,Modifier.size(itemWidth,itemHeight),
                {if(app.folder==0)launch(app.apps.first()) else if(onBounds==null)open=app},
                {hold(app.apps.first())})
        }
        when(s.pinLayout){
            1->LazyColumn(inside,horizontalAlignment=Alignment.CenterHorizontally){items(shown,key={it.id}){cell(it)}}
            2->LazyVerticalGrid(columns=GridCells.Fixed(columns),modifier=inside){
                items(shown.size,key={shown[it].id}){cell(shown[it])}
            }
            else->{
                val list=rememberLazyListState()
                LazyRow(inside,state=list,horizontalArrangement=Arrangement.Center,
                    flingBehavior=rememberSnapFlingBehavior(list,SnapPosition.Start)){
                    items(shown,key={it.id}){cell(it)}
                }
            }
        }
        if(movable)Box(Modifier.matchParentSize().pointerInput(freeX,freeY,s){
            var x=0f;var y=0f
            detectDragGestures(onDragStart={x=s.pinX/100f;y=s.favoriteHeight/100f;host.tick()}){change,delta->
                change.consume()
                x=moved(x,delta.x,freeX.roundToPx())
                y=moved(y,delta.y,freeY.roundToPx())
                s.pinX=(x*100).roundToInt()
                s.pinY=(y*100).roundToInt()
            }
        })
        }
    }
}

@Composable fun PinOptions(host:MainActivity,active:List<Entry>,go:(Page)->Unit){
    val s=LocalEditor.current ?: host.settings
    val selected=remember(active,s.pins){matching(active,'★',"",s.pinned)}
    Action("Choose apps",if(selected.size==1)"1 favorite" else "${selected.size} favorites"){go(Page.ADD_PINS)}
    FolderSettings(s,selected)
    if(s.homePins){
        Group("Home layout")
        Options(listOf("Horizontal","Vertical","Grid"),s.pinLayout){s.pinLayout=it}
        Options(listOf("Icons","Icons + names","Names"),if(s.pinText)2 else if(s.pinLabels)1 else 0){
            s.pinText=it==2;s.pinLabels=it==1
        }
        if(s.pinLayout==2)Scale("Columns",s.pinColumns,2..6){s.pinColumns=it}
        if(!s.pinText)Scale("Icon size",s.pinSize,24..64," dp"){s.pinSize=it;if(s.iconLink)s.drawerIconSize=it}
        Scale("Spacing",s.dockGap,0..40," dp"){s.dockGap=it}
        Toggle("Glass dock",s.dockGlass){s.dockGlass=it}
        if(s.dockGlass){
            Options(listOf("Round","Soft","Square","Cut"),s.dockShape){s.dockShape=it}
            Scale("Dock opacity",if(s.dockOpacity<0)s.glassAlpha else s.dockOpacity,0..100,"%"){s.dockOpacity=it}
        }
        Options(listOf("Auto","Top","Middle","Bottom"),listOf(-1,5,50,93).indexOf(s.pinY)){
            s.pinY=listOf(-1,5,50,93)[it]
        }
        Note("Auto places favorites opposite the clock. Swipe through longer lists to reach more apps.")
    }
    Group("Favorite order")
    if(selected.isNotEmpty())Note("Drag to reorder. Tap a name to assign a folder or group. A folder takes its first app’s position.")
}

@Composable fun PinPicker(host:MainActivity,active:List<Entry>){
    val s=LocalEditor.current ?: host.settings
    var query by remember {mutableStateOf("")}
    val apps=remember(active,query){matching(active,'?',query,emptyList())}
    val pinned=remember(s.pins){s.pinned}
    Toggle("Show favorites on Home",s.homePins){s.homePins=it}
    OutlinedTextField(query,{query=it},textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),visualTransformation=inputNumbers(),modifier=Modifier.fillMaxWidth().padding(vertical=6.dp),
        singleLine=true,placeholder={LumaText("Find an app")})
    LazyColumn(Modifier.fillMaxWidth()){
        if(apps.isEmpty())item{Note("No matches")}
        items(apps,key={it.id}){app->
            val checked=app.id in pinned
            val toggle={
                s.pins=(if(checked)pinned-app.id else pinned+app.id).joinToString("|")
            }
            AppItem(host,app,toggle,toggle){Checkbox(checked,onCheckedChange=null)}
        }
    }
}
