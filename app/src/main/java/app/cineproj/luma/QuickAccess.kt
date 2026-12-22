package app.cineproj.luma

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlin.math.ceil

@Composable private fun Shortcut(host:MainActivity,app:Entry,side:Dp,labels:Boolean,
                               modifier:Modifier,press:()->Unit,hold:()->Unit){
    val s=host.settings
    val horizontal=s.pinLayout==1 && labels
    val touch=remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed).92f else 1f,
        tween(motionMs(LocalMotion.current,if(pressed)80 else 150)),label="Shortcut")
    val click=modifier.graphicsLayer{scaleX=scale;scaleY=scale}.clip(RoundedCornerShape(16.dp))
        .combinedClickable(interactionSource=touch,indication=LocalIndication.current,onClick=press,
            onLongClick=hold,onLongClickLabel="App options")
        .semantics(mergeDescendants=true){if(!labels)contentDescription=app.title}
    @Composable fun title(){
        LumaText(app.title,color=if(s.appColor!=0)Color(s.appColor) else Color.White,face=LocalFonts.current.apps,
            fontSize=LocalFonts.current.labelSize(if(horizontal)17 else 12).sp,lineHeight=1.18.em,maxLines=1,fit=true,
            overflow=TextOverflow.Ellipsis,textAlign=if(horizontal)TextAlign.Start else TextAlign.Center,
            style=TextStyle(shadow=Shadow(Color.Black,Offset(0f,1f),5f)),
            modifier=Modifier.fillMaxWidth().padding(top=if(horizontal)0.dp else 4.dp,start=2.dp,end=2.dp))
    }
    if(horizontal)Row(click.padding(horizontal=6.dp),verticalAlignment=Alignment.CenterVertically){
        AppArt(host,s,app,side)
        Spacer(Modifier.width(14.dp))
        title()
    }else Column(click,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        AppArt(host,s,app,side)
        if(labels)title()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun HomeFavorites(host:MainActivity,apps:List<Entry>,rail:Boolean,
                             launch:(Entry)->Unit,hold:(Entry)->Unit,
                             previewPosition:(()->IntOffset)?=null) {
    if(apps.isEmpty())return
    val s=host.settings
    val previewSpace=if(!host.defaultHome)64.dp else 0.dp
    BoxWithConstraints(Modifier.zIndex(if(rail)0f else 1f).fillMaxSize().windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility
        .union(WindowInsets.navigationBarsIgnoringVisibility).union(WindowInsets.displayCutout))
        .padding(start=if(rail&&s.left)52.dp else 12.dp,end=if(rail&&!s.left)52.dp else 12.dp,
            top=8.dp,bottom=8.dp+previewSpace)){
        val side=s.pinSize.dp
        val itemWidth=if(s.pinLayout==1 && s.pinLabels)minOf(maxWidth,188.dp) else maxOf(if(s.pinLabels)78.dp else 48.dp,side+s.dockGap.dp)
        val itemHeight=maxOf(50.dp,side+(if(s.pinLabels && s.pinLayout!=1)34.dp else 12.dp))
        val columns=when(s.pinLayout){
            1 -> 1
            2 -> minOf(s.pinColumns,(maxWidth/48.dp).toInt().coerceAtLeast(1))
            else -> apps.size
        }
        val rows=ceil(apps.size.toDouble()/columns).toInt()
        val glass=if(s.dockGlass)10.dp else 0.dp
        val visibleColumns=if(s.pinLayout==0)
            ((maxWidth-glass*2)/itemWidth).toInt().coerceIn(1,columns) else columns
        val width=minOf(maxWidth,itemWidth*visibleColumns+glass*2)
        val height=minOf(maxHeight*.65f,itemHeight*rows+glass*2)
        val freeX=maxWidth-width
        val freeY=maxHeight-height
        // The editor and Home use identical bounds. Only placement changes during slider drags.
        val position=Modifier.offset {
            val p=previewPosition?.invoke() ?: IntOffset(s.pinX,s.favoriteHeight)
            IntOffset((freeX*(p.x/100f)).roundToPx(),(freeY*(p.y/100f)).roundToPx())
        }.size(width,height)
        Box(if(previewPosition==null)position else position.border(2.dp,studioTint(),RoundedCornerShape(17.dp))){
        if(s.dockGlass)Glass(host,s,Modifier.matchParentSize(),previewPosition!=null)
        val inside=Modifier.fillMaxSize().padding(glass)
        @Composable fun cell(app:Entry){
            val iconSize=if(s.pinLayout==2)minOf(side,(width-glass*2)/columns-5.dp) else side
            Shortcut(host,app,iconSize.coerceAtLeast(16.dp),s.pinLabels,Modifier.size(itemWidth,itemHeight),
                {launch(app)},{hold(app)})
        }
        when(s.pinLayout){
            1->LazyColumn(inside){items(apps,key={it.id}){cell(it)}}
            2->LazyVerticalGrid(columns=GridCells.Fixed(columns),modifier=inside){
                items(apps.size,key={apps[it].id}){cell(apps[it])}
            }
            else->{
                val list=rememberLazyListState()
                LazyRow(inside,state=list,flingBehavior=rememberSnapFlingBehavior(list,SnapPosition.Start)){
                    items(apps,key={it.id}){cell(it)}
                }
            }
        }
        }
    }
}

@Composable fun PinOptions(host:MainActivity,active:List<Entry>,go:(Page)->Unit){
    val s=host.settings
    val selected=remember(active,s.pins){matching(active,'★',"",s.pinned)}
    Action("Choose apps",if(selected.size==1)"1 favorite" else "${selected.size} favorites"){go(Page.ADD_PINS)}
    if(s.homePins){
        Group("Home layout")
        Options(listOf("Horizontal","Vertical","Grid"),s.pinLayout){s.pinLayout=it}
        Toggle("Show names",s.pinLabels){s.pinLabels=it}
        if(s.pinLayout==2)Scale("Columns",s.pinColumns,2..6){s.pinColumns=it}
        Scale("Icon size",s.pinSize,24..64," dp"){s.pinSize=it;if(s.iconLink)s.drawerIconSize=it}
        Scale("Spacing",s.dockGap,0..40," dp"){s.dockGap=it}
        Toggle("Glass dock",s.dockGlass){s.dockGlass=it}
        Options(listOf("Auto","Top","Middle","Bottom"),listOf(-1,5,50,93).indexOf(s.pinY)){
            s.pinY=listOf(-1,5,50,93)[it]
        }
        Note("Auto places favorites opposite the clock. Swipe through longer lists to reach more apps.")
    }
    Group("Favorite order")
}

@Composable fun PinPicker(host:MainActivity,active:List<Entry>){
    val s=host.settings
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
