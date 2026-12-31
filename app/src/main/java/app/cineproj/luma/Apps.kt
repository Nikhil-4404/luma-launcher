package app.cineproj.luma

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource

@Composable fun WallpaperPreview(host:MainActivity,id:Int){
    val version=host.artVersion(id)
    val bitmap by key(id,version){produceState(host.cachedArt(id,version)){if(value==null)value=host.art(id,version)}}
    Box(Modifier.fillMaxSize().background(ink)){
        bitmap?.let {Image(it.asImageBitmap(),null,contentScale=ContentScale.Crop,modifier=Modifier.fillMaxSize())}
    }
}

@Composable fun Alphabet(
    host:MainActivity, directory:AppDirectory, state:LazyListState, browsing:Boolean, search:Boolean,
    shown:Boolean, dark:Boolean, reveal:()->Unit, s:Settings=host.settings, change:(Char)->Unit
){
    val letters=directory.letters
    val current by remember(directory,browsing,search){
        derivedStateOf {
            when {
                !browsing -> null
                search -> '?'
                else -> directory.at(state.firstVisibleItemIndex)
            }
        }
    }
    var finger by remember(letters) { mutableIntStateOf(-1) }
    var pointer by remember(letters) { mutableFloatStateOf(0f) }
    val update by rememberUpdatedState(change)
    val visible by rememberUpdatedState(shown)
    val accent=MaterialTheme.colorScheme.primary
    val fg=if(s.railColor!=0)Color(s.railColor) else if(dark&&!browsing)ink else Color.White
    val density=LocalDensity.current
    val speed=LocalMotion.current
    val target=if(shown || finger>=0)1f else 0f
    val opacity=if(speed==0)null else animateFloatAsState(target,tween(motionMs(speed,150)),label="Index")
    val fading by remember(opacity){derivedStateOf{(opacity?.value ?: 0f)>0f}}
    val direction=if(s.left)1 else -1
    BoxWithConstraints(Modifier.width(48.dp).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
        .padding(vertical=12.dp),contentAlignment=BiasAlignment(0f,s.railOffset/50f-1f)){
        val height=minOf(maxHeight,maxOf(letters.size*s.railHeight,220).dp)
        val unit=height/letters.size
        // A narrow invisible edge can start a scrub. Never jump on a hidden tap.
        Column(Modifier.height(height).width(48.dp)
            .graphicsLayer{alpha=opacity?.value ?: target}
            .pointerInput(letters){
                awaitEachGesture {
                    val down=awaitFirstDown(requireUnconsumed=false)
                    val initiallyShown=visible
                    down.consume()
                    var last=-1
                    fun jump(y:Float) {
                        pointer=y.coerceIn(0f,size.height.toFloat())
                        val pos=indexOfTouch(y,size.height,letters.size)
                        if(pos==last)return
                        finger=pos
                        if(last>=0)host.iconResumeAt=android.os.SystemClock.uptimeMillis()+65L
                        last=pos
                        host.tick()
                        if(letters[pos]!='?')update(letters[pos])
                    }
                    try {
                        if(initiallyShown)jump(down.position.y) else reveal()
                        val released=drag(down.id){
                            it.consume()
                            if(initiallyShown || last>=0 || abs(it.position.y-down.position.y)>viewConfiguration.touchSlop)
                                jump(it.position.y)
                        }
                        if(released && letters.getOrNull(last)=='?')update('?')
                    }finally { finger=-1;host.iconResumeAt=0L }
                }
            }){
            // Keep just the touch area once the rail fades out.
            if(target==0f && !fading)return@Column
            val font=with(density){minOf(s.railSize.dp,unit*.88f).toSp()}
            letters.forEachIndexed { index,l ->
                val active=if(finger>=0)index==finger else current==l
                val near=finger>=0 && abs(finger-index)==1
                val zoom=if(active)s.railZoom/100f else if(near)1.06f else 1f
                val growth=if(speed==0)null else animateFloatAsState(zoom,tween(motionMs(speed,110)),label="Initial")
                Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer{
                    scaleX=growth?.value ?: zoom
                    scaleY=scaleX
                    translationX=direction*(scaleX-1f)*38.dp.toPx()
                }
                    .semantics {
                        if(shown){
                            contentDescription=when(l){'★'->"Favorites";'?'->"Search";else->l.toString()}
                            selected=active
                            onClick {update(l);true}
                        }else hideFromAccessibility()
                    },contentAlignment=Alignment.Center) {
                    val color=if(active && s.railMarker==0)ink else if(active)accent else fg
                    if(active && s.railMarker==0)Box(Modifier.size(minOf(unit,23.dp)).background(accent,CircleShape))
                    if(active && s.railMarker==1)Box(Modifier.offset(x=(direction*15).dp).size(5.dp).background(accent,CircleShape))
                    if(l=='?')Icon(Icons.Default.Search,null,tint=color,modifier=Modifier.size(minOf(18.dp,unit)))
                    else LumaText(l.toString(),fit=true,color=color,fontWeight=FontWeight.SemiBold,fontSize=font,
                        lineHeight=font,maxLines=1,style=TextStyle(shadow=Shadow(Color.Black.copy(.32f),Offset.Zero,4f)))
                }
            }
        }
        if(finger>=0){
            val letter=letters[finger]
            Box(Modifier.requiredSize(64.dp).offset {
                val half=height.roundToPx()/2
                IntOffset(direction*65.dp.roundToPx(),(pointer.roundToInt()-half).coerceIn(-half,half)+((height.roundToPx()-64.dp.roundToPx())*(.5f-s.railOffset/100f)).roundToInt())
            }.shadow(8.dp,CircleShape).background(accent,CircleShape),contentAlignment=Alignment.Center){
                if(letter=='?')Icon(Icons.Default.Search,"Search",tint=ink,modifier=Modifier.size(29.dp))
                else LumaText(letter.toString(),maxLines=1,fit=true,fontSize=32.sp,color=ink,fontWeight=FontWeight.Bold)
            }
        }
    }
}

private val appShape=RoundedCornerShape(16.dp)
private val rowTextStyle=TextStyle(shadow=Shadow(Color.Black.copy(.72f),Offset(1f,2f),6f))

@Composable private fun AppHeading(label:String){
    LumaText(label,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold,style=rowTextStyle,
        modifier=Modifier.fillMaxWidth().padding(start=8.dp,top=9.dp,bottom=4.dp).semantics { heading() })
}

@Composable fun AppItem(host:MainActivity,entry:Entry,press:()->Unit,hold:()->Unit,inDrawer:Boolean=false,
                        s:Settings=host.settings,cellWidth:Dp=0.dp,term:String="",ambiguous:String?=null,
                        extra:@Composable ()->Unit={}){
    val fonts=LocalFonts.current
    val speed=LocalMotion.current
    val touch=if(speed==0)null else remember { MutableInteractionSource() }
    val scale=if(touch==null)null else {
        val pressed by touch.collectIsPressedAsState()
        animateFloatAsState(if(pressed).965f else 1f,tween(motionMs(speed,if(pressed)85 else 145)),label="Press")
    }
    val duplicate=entry.key==ambiguous
    val showName=s.drawerNames || !s.icons || !inDrawer || duplicate
    val cell=Modifier.fillMaxWidth().heightIn(min=s.rowHeight.dp).graphicsLayer{
        scaleX=scale?.value ?: 1f;scaleY=scaleX;shape=appShape;clip=true
    }
        .combinedClickable(interactionSource=touch,indication=LocalIndication.current,onClick=press,
            onLongClickLabel="App options",onLongClick=hold)
        .semantics {if(!showName)contentDescription=entry.title}
    val appStyle=if(inDrawer)s.appStyles[entry.id] else null
    val iconSize=(appStyle?.size ?: s.drawerIconSize).dp
    val color=appStyle?.color?.let {Color(it)} ?: if(inDrawer && s.appColor!=0)Color(s.appColor) else Color.Unspecified
    @Composable fun name(grid:Boolean){
        val lines=if(inDrawer && s.twoLineNames)2 else 1
        val preferred=fonts.labelSize(s.textSize)
        val size=if(grid)gridLabelSize(preferred,cellWidth.value) else preferred
        val align=if(grid)TextAlign.Center else TextAlign.Start
        val hit=remember(entry,term){matchRange(entry.title,entry.key,term)}
        LumaText(entry.title,Modifier.fillMaxWidth(),fontSize=size.sp,color=color,face=fonts.apps,
            style=rowTextStyle,textAlign=align,maxLines=lines,minLines=if(grid)lines else 1,match=hit,
            fit=grid && s.drawerColumns<=DRAWER_COLUMNS,overflow=TextOverflow.Ellipsis)
        val original=entry.originalKey
        val detail=when {
            duplicate -> entry.packageName
            term.isNotBlank() && original!=null && (term in original || hit==null) -> entry.originalTitle
            else -> return
        }
        val subHit=remember(entry,term,detail){if(duplicate)null else matchRange(detail,original.orEmpty(),term)}
        LumaText(detail,Modifier.fillMaxWidth(),fontSize=minOf(size,13f).sp,color=Color.White.copy(.8f),
            textAlign=align,style=rowTextStyle,match=subHit,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
    if(inDrawer && s.drawerGrid){
        Column(cell.padding(horizontal=2.dp,vertical=7.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(5.dp,Alignment.CenterVertically)){
            if(s.icons)Box(Modifier.widthIn(max=iconSize).aspectRatio(1f)){
                AppArt(host,s,entry,iconSize)
            }
            if(showName)name(true)
        }
        return
    }
    Row(cell.padding(horizontal=8.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically){
        if(s.icons){
            AppArt(host,s,entry,iconSize)
            Spacer(Modifier.width(s.iconGap.dp))
        }
        if(showName)Column(Modifier.weight(1f)){name(false)}
        else Spacer(Modifier.weight(1f))
        extra()
    }
}

@Composable private fun GridLine(host:MainActivity,s:Settings,apps:List<Entry>,columns:Int,launch:(Entry)->Unit,hold:(Entry)->Unit,
                                cellWidth:Dp,term:String="",ambiguous:String?=null){
    Row(Modifier.fillMaxWidth()){
        for(app in apps)key(app.id){
            Box(Modifier.weight(1f)){AppItem(host,app,{launch(app)},{hold(app)},true,s,cellWidth,term,ambiguous)}
        }
        if(apps.size<columns)Spacer(Modifier.weight((columns-apps.size).toFloat()))
    }
}

@Composable fun Drawer(
    host:MainActivity,active:List<Entry>,directory:AppDirectory,scroll:LazyListState,searching:Boolean,
    reveal:DrawerReveal,travel:Float,
    query:String,search:(String)->Unit,openSearch:()->Unit,close:()->Unit,
    launch:(Entry)->Unit,hold:(Entry)->Unit,menu:()->Unit,s:Settings=host.settings,preview:Boolean=false,compact:Boolean=false
){
    val columns=directory.columnCount
    val frequent=if(searching && query.isBlank() && s.frequentApps){
        val counts=s.launchCounts
        remember(active,counts,columns){frequentResults(active,counts,columns)}
    }else emptyList()
    val results=remember(active,query,searching,frequent){
        when {
            !searching -> emptyList()
            frequent.isNotEmpty() -> active.filterNot {it in frequent}
            else -> matching(active,'?',query,emptyList())
        }
    }
    val density=LocalDensity.current
    val resultRows=remember(results,s.drawerGrid,columns){if(s.drawerGrid)results.chunked(columns) else emptyList()}
    val term=remember(query,searching){if(searching)normalize(query) else ""}
    val target=remember(term,results){searchTarget(query,results)}
    val ambiguous=if(term.isNotBlank() && target==null)results.firstOrNull()?.key else null
    val closeNow by rememberUpdatedState(close)
    val drag=remember(scroll,density,travel,reveal){
        object:NestedScrollConnection {
            override fun onPreScroll(available:Offset,source:NestedScrollSource):Offset {
                if(source!=NestedScrollSource.UserInput || available.y>=0 || reveal.pull<=0)return Offset.Zero
                return Offset(0f,reveal.pullBy(available.y,travel))
            }
            override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource):Offset {
                if(source!=NestedScrollSource.UserInput || available.y<=0 || scroll.canScrollBackward)return Offset.Zero
                return Offset(0f,reveal.pullBy(available.y,travel))
            }
            override suspend fun onPreFling(available:Velocity):Velocity {
                if(reveal.pull<=0f)return Velocity.Zero
                val dismiss=shouldCloseDrawer(reveal.pull/density.density,available.y/density.density)
                reveal.release()
                if(dismiss)closeNow()
                return if(available.y<0f && !dismiss)Velocity.Zero else available
            }
        }
    }
    val focus=remember {FocusRequester()}
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()){
            if(searching) Row(Modifier.fillMaxWidth().padding(start=if(s.left)49.dp else 4.dp,
                end=if(s.left)4.dp else 49.dp,top=4.dp),verticalAlignment=Alignment.CenterVertically){
                IconButton(onClick=close){Icon(Icons.Default.Close,"Close apps")}
                OutlinedTextField(query,search,textStyle=LocalTextStyle.current.copy(fontFamily=LocalFonts.current.ui.family),visualTransformation=inputNumbers(),placeholder={LumaText("Search apps")},modifier=Modifier.weight(1f).focusRequester(focus),
                    shape=RoundedCornerShape(24.dp),singleLine=true,
                    trailingIcon=if(query.isEmpty())null else {{
                        IconButton(onClick={search("");focus.requestFocus()}){Icon(Icons.Default.Close,"Clear search")}
                    }},
                    keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                    keyboardActions=KeyboardActions(onSearch={
                        if(target!=null)launch(target)
                        else if(ambiguous!=null)host.message("Several apps match. Tap one to open it.")
                    }))
                LaunchedEffect(Unit){focus.requestFocus()}
                IconButton(onClick=menu){ Icon(Icons.Default.Settings,"Luma settings") }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()){
                // Extra trailing room lets even the final letter align with the top.
                val trailing=if(searching)12.dp else (maxHeight-100.dp).coerceAtLeast(0.dp)
                val opening=maxHeight * (s.drawerStart/100f)
                val inset=if(searching || s.drawerGrid)12.dp else 31.dp
                val cellWidth=(maxWidth-55.dp-inset)/columns
                val gestures=if(preview)Modifier else Modifier.nestedScroll(drag)
                    .pointerInput(Unit){detectTapGestures { closeNow() }}
                LazyColumn(Modifier.fillMaxSize().then(gestures),state=scroll,
                    overscrollEffect=null,contentPadding=PaddingValues(bottom=trailing,
                        start=if(s.left)55.dp else inset,end=if(s.left)inset else 55.dp)){
                    if(!searching)item(key="opening",contentType="opening"){
                        Spacer(Modifier.fillMaxWidth().height(opening))
                    }
                    when {
                        preview && active.isEmpty() -> item { Note("No visible apps") }
                        !host.loaded -> item { CircularProgressIndicator(Modifier.padding(20.dp)) }
                        host.catalogError && active.isEmpty() -> item { TextButton(onClick=host::reload){LumaText("Couldn't read apps · Retry")} }
                        searching && results.isEmpty() && frequent.isEmpty() -> item {Note("No matches")}
                        searching -> {
                            if(frequent.isNotEmpty()){
                                item("frequentTitle"){AppHeading("Frequently used")}
                                if(s.drawerGrid)item("frequentRow"){GridLine(host,s,frequent,columns,launch,hold,cellWidth)}
                                else items(frequent,key={it.id}){ app->AppItem(host,app,{launch(app)},{hold(app)},true,s) }
                                if(results.isNotEmpty())item("otherTitle"){AppHeading("More apps")}
                            }
                            if(s.drawerGrid)items(resultRows,key={it.first().id}){GridLine(host,s,it,columns,launch,hold,cellWidth,term,ambiguous)}
                            else items(results,key={it.id}){ app->AppItem(host,app,{launch(app)},{hold(app)},true,s,term=term,ambiguous=ambiguous) }
                        }
                        directory.rows.isEmpty()->item{Note("No visible apps")}
                        else -> items(directory.rows,key={it.id},contentType={if(it.app!=null || it.tiles!=null)"app" else "heading"}) { row ->
                            val app=row.app
                            if(row.tiles!=null)GridLine(host,s,row.tiles,columns,launch,hold,cellWidth)
                            else if(app!=null)AppItem(host,app,{launch(app)},{hold(app)},true,s)
                            else if(row.hint)Note("Hold an app to add a favorite.")
                            else AppHeading(if(row.group=='★')"Favorites" else row.group.toString())
                        }
                    }
                    if(!preview && host.catalogError && active.isNotEmpty())item(key="retry"){
                        TextButton(onClick=host::reload){LumaText("Refresh failed · Retry")}
                    }
                }
            }
        if(!searching){
            // Give the buttons a separate row so they never cover a tile during a scroll.
            val at=if(s.drawerTools==2)Alignment.CenterHorizontally else if(s.left)Alignment.Start else Alignment.End
            val position=Modifier.align(at).padding(horizontal=52.dp,vertical=if(compact)3.dp else 8.dp)
            val side=s.gearSize.dp * (if(compact).63f else 1f)
            val gap=if(compact)4.dp else 8.dp
            @Composable fun tools(){
                SettingsGear(side=side,alpha=s.gearAlpha/100f){menu()}
                Box(Modifier.size(side).clip(CircleShape).background(Color(0xff17232b).copy(s.gearAlpha/100f))
                    .combinedClickable(onClick=openSearch,onLongClick=menu,onLongClickLabel="Customize"),
                    contentAlignment=Alignment.Center){
                    Icon(Icons.Default.Search,"Search apps",tint=Color.White.copy(.93f))
                }
            }
            if(s.drawerTools==0)Column(position,verticalArrangement=Arrangement.spacedBy(gap)){tools()}
            else Row(position,horizontalArrangement=Arrangement.spacedBy(gap)){tools()}
        }
    }
}

@Composable fun SettingsGear(modifier:Modifier=Modifier,side:Dp=49.dp,alpha:Float=.86f,onClick:()->Unit){
    IconButton(onClick=onClick,modifier=modifier.size(side)
        .background(Color(0xff17232b).copy(alpha),CircleShape)){
        Icon(Icons.Default.Settings,"Luma settings",tint=Color.White.copy(.93f))
    }
}
