package app.cineproj.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import java.time.LocalDateTime
import kotlin.math.roundToInt

@Composable fun FavoritesPanel(host:MainActivity,active:List<Entry>,go:(Page)->Unit,weather:Forecast?,failed:Boolean){
    val s=host.settings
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
                Organize(host,active,Page.PINS)
            }
        }
    }
}

@Composable private fun PositionCard(host:MainActivity,apps:List<Entry>,active:List<Entry>,height:Dp,
                                     weather:Forecast?,failed:Boolean){
    val s=host.settings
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
                FavoriteScene(host,apps,active,screen,placement,weather,failed)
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
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
            Box(Modifier.aspectRatio(ratio).clip(RoundedCornerShape(14.dp))){
                FavoriteScene(host,apps,active,screen,placement,weather,failed)
                Box(Modifier.matchParentSize().clickable{expanded=false}.semantics {contentDescription="Close favorites preview"}){
                    sText("Tap to close",Modifier.align(Alignment.TopCenter).padding(8.dp)
                        .background(ink.copy(.85f),RoundedCornerShape(20.dp)).padding(horizontal=14.dp,vertical=8.dp),14)
                }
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
@Composable private fun FavoriteScene(host:MainActivity,apps:List<Entry>,active:List<Entry>,screen:IntSize,
                                      placement:()->IntOffset,weather:Forecast?,failed:Boolean){
    val s=host.settings
    val rail=!s.hideRail
    val safe=WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.navigationBarsIgnoringVisibility)
        .union(WindowInsets.displayCutout)
    val dark=if(s.autoText)s.today() in listOf(6,8,12,40,41) else s.darkText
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
        PreviewArt(host,s)
        Box(Modifier.fillMaxSize().padding(safe.asPaddingValues()).consumeWindowInsets(safe)){
            HomeClock(host,LocalDateTime.now(),null,weather,failed,rail,dark,s.placement(),false,
                {},{},{},{},preview=true){}
            if(rail){
                val letters=remember(active){active.map{it.initial}.distinct()}
                Column(Modifier.align(BiasAlignment(if(s.left)-1f else 1f,s.railOffset/50f-1f)).width(48.dp),
                    horizontalAlignment=Alignment.CenterHorizontally){
                    for(letter in letters.take(26))LumaText(letter.toString(),fontSize=s.railSize.sp,lineHeight=s.railHeight.sp,
                        color=if(s.railColor!=0)Color(s.railColor) else if(dark)ink else Color.White)
                }
            }
            HomeFavorites(host,apps,rail,{},{},placement)
        }
    }
}
