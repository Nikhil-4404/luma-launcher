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

@Composable fun LookPreview(host:MainActivity,s:Settings,active:List<Entry>,modifier:Modifier,
                            movable:Boolean=false,compact:Boolean=true,expand:Boolean=true,
                            weather:Forecast?=null,failed:Boolean=false){
    var large by remember {mutableStateOf(false)}
    val fonts=remember(s.fontSpec,s.face){s.fonts()}
    val pinned=remember(active,s.pins){matching(active,'★',"",s.pinned)}
    BoxWithConstraints(modifier.clip(RoundedCornerShape(if(compact)25.dp else 18.dp)).background(panel)){
        val fg=s.inkColor(if(s.clockIsDark(PreviewArt(host,s,expandAtEnd=expand)))ink else Color.White)
        val factor=if(compact) 1f else (maxWidth.value/370f).coerceIn(.14f,1.3f)
        val density=LocalDensity.current
        CompositionLocalProvider(LocalFonts provides fonts,LocalDensity provides Density(density.density*factor,if(compact)density.fontScale.coerceAtMost(1.2f) else 1f)){
            BoxWithConstraints(Modifier.fillMaxSize().padding(if(compact)12.dp else 13.dp)){
                val w=constraints.maxWidth
                val h=constraints.maxHeight
                var item by remember {mutableStateOf(IntSize.Zero)}
                val itemSize by rememberUpdatedState(item)
                val extra=if(!movable && compact && s.homePins && pinned.isNotEmpty())65.dp else 0.dp
                val drag=if(!movable)Modifier else Modifier.pointerInput(w,h){
                    detectDragGestures {event,amount->
                        event.consume()
                        s.posX=moved(s.posX,amount.x,w-itemSize.width)
                        s.posY=moved(s.posY,amount.y,h-itemSize.height)
                    }
                }.border(1.dp,Color.White.copy(.67f),RoundedCornerShape(15.dp))
                val selected=Modifier.absoluteOffset {
                    val pad=if(!s.hideRail && !compact)42.dp.roundToPx() else 0
                    val reserve=extra.roundToPx()
                    IntOffset(placed(s.posX,w,item.width,if(s.left)pad else 0,if(!s.left)pad else 0),
                        placed(s.posY,h,item.height,if(s.favoriteHeight<50)reserve else 0,if(s.favoriteHeight>=50)reserve else 0))
                }.heightIn(max=(maxHeight-extra).coerceAtLeast(72.dp)).onSizeChanged {item=it}.then(drag)
                Box(selected.padding(if(movable)8.dp else 2.dp)){
                    val size=(if(compact && !movable)34f else if(compact)49f else 43f)*s.scale/100
                    ClockBlock(host,s,LocalDateTime.now(),if(compact)minOf(size,if(s.style in 12..17)76f else 94f) else size,
                        fg,weather=weather,failed=failed)
                }
                if(!movable && s.homePins && pinned.isNotEmpty()){
                    val n=if(compact && s.pinLayout==1)2 else if(s.pinText && s.pinLayout==0)3 else 4
                    val columns=when(s.pinLayout){1->1;2->s.pinColumns;else->n}
                    val gap=minOf(s.dockGap.dp,if(compact)12.dp else 23.dp)
                    val nameWidth=((maxWidth-20.dp-gap*(columns-1))/columns).coerceIn(24.dp,126.dp)
                    var group by remember {mutableStateOf(IntSize.Zero)}
                    Box(Modifier.onSizeChanged {group=it}.absoluteOffset {
                        IntOffset(placed(s.pinX/100f,w,group.width,0,0),placed(s.favoriteHeight/100f,h,group.height,0,0))
                    }){
                        if(s.dockGlass)Glass(host,s,Modifier.matchParentSize(),true,s.dockOutline(),s.dockOpacity)
                        Column(Modifier.padding(if(s.dockGlass)10.dp else 1.dp),verticalArrangement=Arrangement.spacedBy(if(compact)6.dp else 17.dp)){
                            val groups=s.groups()
                            val tiles=remember(groups,pinned){groups.tiles(pinned,0)}
                            tiles.take(n).chunked(columns).forEach {apps->
                                Row(horizontalArrangement=Arrangement.spacedBy(gap)){
                                    apps.forEach {app->
                                        val style=s.appStyles[app.id]
                                        val side=(style?.size ?: s.pinSize).coerceAtMost(if(compact)44 else 64).dp
                                        val labelColor=style?.color?.let {Color(it)} ?: if(s.appColor!=0)Color(s.appColor) else Color.White
                                        if(s.pinText)LumaText(app.textLabel,Modifier.widthIn(max=nameWidth).padding(vertical=4.dp),
                                            color=labelColor,face=fonts.apps,
                                            fontSize=if(s.pinLayout==1)17.sp else 13.sp,maxLines=1,fit=true)
                                        else if(s.pinLayout==1)Row(verticalAlignment=Alignment.CenterVertically){
                                            FavoriteArt(host,s,app,side)
                                            if(s.pinLabels)LumaText(app.title,Modifier.padding(start=9.dp).widthIn(max=116.dp),color=labelColor,face=fonts.apps,fontSize=16.sp,maxLines=1,fit=true)
                                        }else Column(horizontalAlignment=Alignment.CenterHorizontally){
                                            FavoriteArt(host,s,app,side)
                                            if(s.pinLabels)LumaText(app.title,Modifier.width(side),fontSize=10.sp,maxLines=1,fit=true,color=labelColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if(!compact && !s.hideRail && !movable){
                    val letters=remember(active){active.map{it.initial}.distinct()}
                    Column(Modifier.align(BiasAlignment(if(s.left)-1f else 1f,s.railOffset/50f-1f)),horizontalAlignment=Alignment.CenterHorizontally){
                        for(l in letters.take(26))LumaText(l.toString(),fontSize=s.railSize.sp,lineHeight=s.railHeight.sp,
                            color=if(s.railColor==0)fg else Color(s.railColor))
                    }
                }
            }
        }
        if(expand)Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(37.dp).clip(CircleShape)
            .background(ink.copy(.52f)).clickable {large=true}.semantics {contentDescription="Expand preview"},contentAlignment=Alignment.Center){
            Glyph("full",Modifier.size(19.dp),Color.White)
        }
        if(movable && compact && s.posY<.57f && s.scale<=155 && s.style !in 12..17){
            Row(Modifier.align(Alignment.BottomCenter).padding(bottom=12.dp).background(ink.copy(.7f),CircleShape)
                .padding(horizontal=12.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                Glyph("move",Modifier.size(16.dp),Color.White)
                sText("Drag to position",Modifier.padding(start=6.dp),13)
            }
        }
    }
    if(large){
        val session=if(s===LocalEditor.current)LocalSession.current else null
        val screen=LocalWindowInfo.current.containerSize
        if(screen.width<=0 || screen.height<=0)return
        Dialog(onDismissRequest={large=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            Box(Modifier.fillMaxSize().editTouches(session),contentAlignment=Alignment.Center){
                Box(Modifier.aspectRatio(screen.width.toFloat()/screen.height).clip(RoundedCornerShape(18.dp))){
                    CompositionLocalProvider(LocalFonts provides fonts){
                        HomePreview(host,pinned,active,screen,null,weather,failed,s,movable || session!=null)
                    }
                }
                FilledTonalButton(onClick={large=false},modifier=Modifier.align(Alignment.TopEnd).padding(12.dp)){
                    Text("Done")
                }
            }
        }
    }
}

@Composable fun EditorFrame(title:String,back:()->Unit,apply:()->Unit,preview:@Composable (Modifier)->Unit,
                                  tabs:(@Composable ()->Unit)?=null,content:@Composable ColumnScope.()->Unit){
    StudioTop(title,back,apply)
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=18.dp)){
        val high=maxHeight>=480.dp
        val image=Modifier.fillMaxWidth().height((maxHeight*.34f).coerceIn(160.dp,272.dp))
        Column(Modifier.fillMaxSize()){
            if(high){preview(image);tabs?.invoke()}
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom=24.dp)){
                if(!high){preview(image);tabs?.invoke()}
                content()
            }
        }
    }
}
