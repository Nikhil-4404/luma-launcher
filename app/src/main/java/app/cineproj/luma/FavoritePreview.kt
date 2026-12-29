package app.cineproj.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import java.time.LocalDateTime
import kotlin.math.roundToInt

@Composable fun FavoritesPanel(host:MainActivity,active:List<Entry>,go:(Page)->Unit,weather:Forecast?,failed:Boolean){
    val s=LocalEditor.current ?: host.settings
    val pins=remember(active,s.pins){matching(active,'★',"",s.pinned)}
    val previewApps=remember(active,pins){pins.ifEmpty {suggestedApps(active)}}
    val scroll=rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize()){
        val sticky=maxHeight>=408.dp
        val height=(maxHeight*.39f).coerceIn(202.dp,267.dp)
        @Composable fun position(){
            Toggle("Show favorites on Home",s.homePins){s.homePins=it}
            if(s.homePins && previewApps.isNotEmpty()){
                PositionCard(host,previewApps,active,height,weather,failed)
                if(pins.isEmpty())Note("Sample apps shown. Choose apps to put your favorites on Home.")
            }
        }
        Column(Modifier.fillMaxSize()){
            if(sticky)position()
            Column(Modifier.weight(1f).verticalScroll(scroll).padding(bottom=16.dp)){
                if(!sticky)position()
                PinOptions(host,active,go)
                Organize(host,active,Page.PINS,scroll)
            }
        }
    }
}

@Composable private fun PositionCard(host:MainActivity,apps:List<Entry>,active:List<Entry>,height:Dp,
                                     weather:Forecast?,failed:Boolean){
    val s=LocalEditor.current ?: host.settings
    val x=remember(s.pinX){mutableIntStateOf(s.pinX)}
    val y=remember(s.pinY,s.favoriteHeight){mutableIntStateOf(s.favoriteHeight)}
    val placement=remember(x,y){{IntOffset(x.intValue,y.intValue)}}
    val screen=LocalWindowInfo.current.containerSize
    if(screen.width<=0 || screen.height<=0)return
    var expanded by remember {mutableStateOf(false)}
    val ratio=screen.width.toFloat()/screen.height
    Row(Modifier.fillMaxWidth().background(panel,RoundedCornerShape(22.dp)).padding(12.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
        Box(Modifier.fillMaxWidth(.39f).heightIn(max=height-24.dp),contentAlignment=Alignment.Center){
            Box(Modifier.aspectRatio(ratio).clip(RoundedCornerShape(13.dp))){
                HomePreview(host,apps,active,screen,placement,weather,failed,s)
                Box(Modifier.matchParentSize().clickable{expanded=true}.semantics {contentDescription="Expand favorites preview"}){
                    Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp)
                        .background(ink.copy(.65f),RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){
                        Glyph("full",Modifier.size(15.dp),Color.White)
                    }
                }
            }
        }
        Column(Modifier.weight(1f)){
            AxisControl("Horizontal",x){s.pinX=it}
            AxisControl("Vertical",y){s.pinY=it}
            TextButton(onClick={s.pinX=50;s.pinY=-1},contentPadding=PaddingValues(horizontal=5.dp)){
                sText("Reset position",size=14,color=studioTint())
            }
        }
    }
    if(expanded)Dialog(onDismissRequest={expanded=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
        Box(Modifier.fillMaxSize().editTouches(LocalSession.current),contentAlignment=Alignment.Center){
            Box(Modifier.aspectRatio(ratio).clip(RoundedCornerShape(14.dp))){
                HomePreview(host,apps,active,screen,null,weather,failed,s,movable=true)
            }
            FilledTonalButton(onClick={expanded=false},modifier=Modifier.align(Alignment.TopEnd).padding(12.dp)){
                Text("Done")
            }
        }
    }
}

@Composable private fun AxisControl(label:String,state:MutableIntState,commit:(Int)->Unit){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        sText(label,Modifier.weight(1f),14,bold=true)
        sText("${state.intValue}%",size=14,color=studioTint())
    }
    Slider(value=state.intValue.toFloat(),onValueChange={state.intValue=it.roundToInt()},
        valueRange=0f..100f,onValueChangeFinished={commit(state.intValue)},
        modifier=Modifier.fillMaxWidth().semantics {contentDescription="$label position"})
}

// Measure the real dock at window size before scaling, so icon capacity, grid wrapping,
// safe margins and the range of each position slider match the Home screen.
@OptIn(ExperimentalLayoutApi::class)
@Composable fun HomePreview(host:MainActivity,apps:List<Entry>,active:List<Entry>,screen:IntSize,
                            placement:(()->IntOffset)?,weather:Forecast?,failed:Boolean,
                            s:Settings=host.settings,movable:Boolean=false,previewDark:Boolean=false,
                            backdrop:(@Composable ()->Unit)?=null){
    val rail=!s.hideRail
    var clock by remember {mutableStateOf(Rect.Zero)}
    var favorites by remember {mutableStateOf(Rect.Zero)}
    var gear by remember {mutableStateOf(Rect.Zero)}
    val showApps=s.homePins && apps.isNotEmpty()
    val safe=WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.navigationBarsIgnoringVisibility)
        .union(WindowInsets.displayCutout)
    Box(Modifier.fillMaxSize().clearAndSetSemantics{}.layout {measurable,limits->
        val child=measurable.measure(Constraints.fixed(screen.width,screen.height))
        layout(limits.maxWidth,limits.maxHeight){
            child.placeWithLayer(0,0){
                transformOrigin=TransformOrigin(0f,0f)
                scaleX=limits.maxWidth.toFloat()/screen.width
                scaleY=limits.maxHeight.toFloat()/screen.height
            }
        }
    }){
        val dark=if(backdrop==null)s.clockIsDark(PreviewArt(host,s)) else {backdrop();previewDark}
        Box(Modifier.fillMaxSize().padding(safe.asPaddingValues()).consumeWindowInsets(safe)){
            Box(Modifier.zIndex(if(movable)2f else 0f)){
                HomeClock(host,LocalDateTime.now(),null,weather,failed,rail,dark,s.placement(),movable,
                    {s.posX=it.x;s.posY=it.y},{},{},{},preview=true,s=s,onBounds={clock=it}){}
            }
            if(rail)Box(Modifier.align(if(s.left)Alignment.CenterStart else Alignment.CenterEnd)){
                val directory=remember(active,s.pins){AppDirectory(active,s.pinned,includeEmpty=false)}
                Alphabet(host,directory,rememberLazyListState(),false,false,true,dark,{},s){}
            }
            if(showApps)HomeFavorites(host,apps,rail,{},{},placement,s,movable){favorites=it}
            if(s.homeGear){
                SettingsGear(Modifier.align(if(s.left)Alignment.TopEnd else Alignment.TopStart)
                    .padding(12.dp).onGloballyPositioned {gear=it.boundsInRoot()},s.gearSize.dp,s.gearAlpha/100f){}
            }
        }
    }
    if(movable){
        val collision=when{
            showApps && favorites.overlaps(clock)->"Clock and favorites overlap"
            s.homeGear && (gear.overlaps(clock) || showApps && gear.overlaps(favorites))->"Settings gear overlaps another item"
            else -> null
        }
        if(collision!=null)Box(Modifier.fillMaxSize().padding(16.dp),contentAlignment=Alignment.Center){
            sText(collision,Modifier.background(Color(0xff80362c),RoundedCornerShape(16.dp))
                .padding(horizontal=12.dp,vertical=7.dp).semantics {liveRegion=LiveRegionMode.Polite},14)
        }
    }
}
