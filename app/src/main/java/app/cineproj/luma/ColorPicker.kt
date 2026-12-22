package app.cineproj.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class ColorTarget(val title:String){
    ACCENT("Accent"),CLOCK("Clock"),ICONS("Icons"),NAMES("App names"),ALPHABET("Alphabet");

    fun selected(s:Settings)=when(this){
        ACCENT->s.accentColor
        CLOCK->s.clockColor
        ICONS->s.iconColor
        NAMES->s.appColor
        ALPHABET->s.railColor
    }
    fun fallback(s:Settings)=when(this){
        ACCENT->s.color()
        CLOCK->if(s.darkText || s.autoText && s.today() in listOf(6,8,12,40,41))ink else Color.White
        ICONS->s.tint()
        NAMES->Color.White
        ALPHABET->if(s.darkText)ink else Color.White
    }
}

val hueColors=(0..6).map{Color.hsv(it*60f,1f,1f)}

@Composable fun ColorPicker(host:MainActivity,s:Settings,target:ColorTarget,selected:Int,
                             close:()->Unit,confirm:(Int)->Unit){
    val original=remember {if(selected==0)target.fallback(s) else Color(selected)}
    var shade by remember {mutableStateOf(Shade.from(original.toArgb()))}
    var code by remember {mutableStateOf(hexLabel(original).drop(1))}
    val valid=hexColor(code)!=null
    val color=shade.color()
    fun update(value:Shade){
        shade=value
        code=hexLabel(value.color()).drop(1)
    }
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)){
        val focus=LocalFocusManager.current
        Surface(Modifier.imePadding().padding(horizontal=14.dp,vertical=12.dp).widthIn(max=422.dp).fillMaxWidth(),
                color=charcoal,contentColor=Color.White,shape=RoundedCornerShape(27.dp)){
            Column(Modifier.padding(horizontal=18.dp,vertical=12.dp)){
                sText(target.title,Modifier.padding(top=4.dp,bottom=12.dp),21,bold=true)
                Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState())){
                    ColorSample(host,s,target,color)
                    Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        Swatch("Current",original,Modifier.weight(1f).clickable{update(Shade.from(original.toArgb()))})
                        Swatch("New",color,Modifier.weight(1f))
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
                        SectionTitle("Hue","${shade.hue.roundToInt()}°")
                        HueSlider(shade.hue){update(shade.withHue(it))}
                        SectionTitle("Shade","Drag to adjust")
                        ShadeField(shade){update(it)}
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(value=code,onValueChange={text->
                        code=text.trim().removePrefix("#")
                        hexColor(code)?.let {shade=Shade.from(it,shade.hue)}
                    },modifier=Modifier.fillMaxWidth(),singleLine=true,isError=!valid,
                        label={Text("Hex color")},prefix={Text("#")},
                        trailingIcon={Box(Modifier.size(26.dp).clip(CircleShape).background(color)
                            .border(1.dp,Color.White.copy(.35f),CircleShape))},
                        keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters,
                            keyboardType=KeyboardType.Ascii,imeAction=ImeAction.Done),
                        keyboardActions=KeyboardActions(onDone={focus.clearFocus()}))
                    if(!valid)Text("Enter six digits using 0–9 and A–F.",color=MaterialTheme.colorScheme.error,fontSize=13.sp)
                    Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.SpaceEvenly){
                        for(hex in listOf("151817","313639","67BCFF","EF704D","A269E8")){
                            val rgb=hexColor(hex)!!
                            Box(Modifier.size(44.dp).clip(CircleShape).clickable {update(Shade.from(rgb,shade.hue))}
                                .semantics {contentDescription="#$hex"}.padding(6.dp)
                                .background(Color(rgb),CircleShape).border(1.dp,Color.White.copy(.23f),CircleShape))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top=8.dp),horizontalArrangement=Arrangement.End,
                    verticalAlignment=Alignment.CenterVertically){
                    TextButton(onClick=close){Text("Cancel")}
                    Spacer(Modifier.width(10.dp))
                    Button(enabled=valid,onClick={hexColor(code)?.let(confirm)}){Text("Use color")}
                }
            }
        }
    }
}

@Composable private fun Swatch(label:String,color:Color,modifier:Modifier){
    Box(modifier.height(39.dp).background(color,RoundedCornerShape(12.dp))
        .border(1.dp,Color.White.copy(.15f),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center){
        sText(label,size=14,color=if(color.luminance()>.18f)Color.Black else Color.White,bold=true)
    }
}

@Composable private fun ColorSample(host:MainActivity,s:Settings,target:ColorTarget,color:Color){
    val fonts=remember(s.fontSpec,s.face){s.fonts()}
    Box(Modifier.fillMaxWidth().height(82.dp).clip(RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){
        PreviewArt(host,s)
        when(target){
            ColorTarget.ACCENT->Box(Modifier.background(safeTint(color),CircleShape).padding(horizontal=20.dp,vertical=7.dp)){
                sText("Apply",size=15,color=ink,bold=true)
            }
            ColorTarget.CLOCK->{
                val now=remember {LocalDateTime.now()}
                val use24=s.hour==2 || s.hour==0 && android.text.format.DateFormat.is24HourFormat(host)
                val time=now.format(DateTimeFormatter.ofPattern(if(use24)"HH:mm" else "h:mm"))
                ClockText(s.style,time,now.dayOfWeek.name.take(3),if(s.style in 12..17)31f else 38f,color,
                    Modifier.padding(4.dp),custom=fonts.clock,twoTone=s.twoTone)
            }
            ColorTarget.ICONS->{
                val sample=remember(s){Settings(host,s)}
                SideEffect {sample.iconColor=color.toArgb()}
                Row(horizontalArrangement=Arrangement.spacedBy(17.dp)){
                    for(app in sampleEntries.take(4))AppArt(host,sample,app,40.dp,if(s.iconMode==0)1 else s.iconMode)
                }
            }
            ColorTarget.NAMES->LumaText("Calendar",color=color,face=fonts.apps,fontSize=22.sp)
            ColorTarget.ALPHABET->LumaText("A   B   C   D   E",color=color,face=fonts.ui,fontSize=19.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun HueSlider(hue:Float,change:(Float)->Unit){
    Slider(value=hue,onValueChange=change,valueRange=0f..360f,
        modifier=Modifier.fillMaxWidth().height(34.dp).semantics{contentDescription="Hue"},
        thumb={Box(Modifier.size(27.dp).background(Color.hsv(hue,1f,1f),CircleShape)
            .border(3.dp,Color.White,CircleShape).border(1.dp,ink,CircleShape))},
        track={Box(Modifier.fillMaxWidth().height(18.dp).background(Brush.horizontalGradient(hueColors),CircleShape))})
}

@Composable private fun ShadeField(shade:Shade,change:(Shade)->Unit){
    val current by rememberUpdatedState(shade)
    val emit by rememberUpdatedState(change)
    val hue=Color.hsv(shade.hue,1f,1f)
    Canvas(Modifier.fillMaxWidth().height(162.dp).clip(RoundedCornerShape(15.dp))
        .semantics {
            contentDescription="Saturation and brightness"
            stateDescription="${(shade.saturation*100).roundToInt()}% saturation, ${(shade.value*100).roundToInt()}% brightness"
            fun step(dx:Float,dy:Float):Boolean{
                change(shade.at(shade.saturation+dx,1f-shade.value+dy))
                return true
            }
            customActions=listOf(CustomAccessibilityAction("More saturated"){step(.05f,0f)},
                CustomAccessibilityAction("Less saturated"){step(-.05f,0f)},
                CustomAccessibilityAction("Brighter"){step(0f,-.05f)},
                CustomAccessibilityAction("Darker"){step(0f,.05f)})
        }
        .pointerInput(Unit){
            awaitEachGesture {
                val down=awaitFirstDown(requireUnconsumed=false)
                fun choose(p:PointerInputChange){
                    p.consume()
                    emit(current.at(p.position.x/size.width,p.position.y/size.height))
                }
                choose(down)
                while(true){
                    val p=awaitPointerEvent().changes.firstOrNull {it.id==down.id} ?: break
                    if(!p.pressed)break
                    choose(p)
                }
            }
        }){
        drawRect(Brush.horizontalGradient(listOf(Color.White,hue)))
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha=0f),Color.Black)))
        val radius=10.dp.toPx().coerceAtMost(size.minDimension/2)
        val center=Offset((shade.saturation*size.width).coerceIn(radius,size.width-radius),
            ((1f-shade.value)*size.height).coerceIn(radius,size.height-radius))
        drawCircle(shade.color(),radius,center)
        drawCircle(Color.Black.copy(.68f),radius,center,style=Stroke(4.dp.toPx()))
        drawCircle(Color.White,radius,center,style=Stroke(2.dp.toPx()))
    }
}
