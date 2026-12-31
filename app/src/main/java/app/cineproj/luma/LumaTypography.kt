package app.cineproj.luma

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

val LocalFonts=compositionLocalOf { FontSet() }

// Reuse these FontFamily values for every app row, preview and clock.
private val families=Face.entries.associateWith { face->
    when(face){
        Face.SYSTEM->FontFamily.Default
        Face.SERIF->FontFamily.Serif
        Face.MONO->FontFamily.Monospace
        else->FontFamily(Font(when(face){
            Face.GOOGLE->R.font.googlesans
            Face.PIXELIFY->R.font.pixelifysans
            Face.SILK->R.font.silkscreen
            Face.TERMINAL->R.font.vt323
            Face.GROTESK->R.font.spacegrotesk
            Face.DISPLAY->R.font.dmserifdisplay
            Face.OUTFIT->R.font.outfit
            Face.OXANIUM->R.font.oxanium
            Face.PATRICK->R.font.patrickhand
            Face.QUICK->R.font.quicksand
            Face.JOSEFIN->R.font.josefinsans
            Face.DM_MONO->R.font.dmmono
            Face.RIGHTEOUS->R.font.righteous
            Face.SPACE->R.font.spacemono
            Face.AUDIO->R.font.audiowide
            Face.ABRIL->R.font.abrilfatface
            Face.ALLURA->R.font.allura
            Face.BEBAS->R.font.bebasneue
            Face.BLACK->R.font.blackopsone
            Face.BUNGEE->R.font.bungee
            Face.INLINE->R.font.bungeeinline
            Face.BRUSH->R.font.caveatbrush
            Face.LOBSTER->R.font.lobster
            Face.MONOTON->R.font.monoton
            Face.PACIFICO->R.font.pacifico
            Face.POIRET->R.font.poiretone
            Face.PIXEL->R.font.pressstart2p
            else->error("Unknown bundled font")
        }))
    }
}
val Face.family:FontFamily get()=families.getValue(this)

private fun withNumbers(source:AnnotatedString,digits:Face):AnnotatedString {
    if(source.text.none{it.isDigit()})return source
    val style=SpanStyle(fontFamily=digits.family)
    return buildAnnotatedString {
        append(source)
        forEachNumber(source.text){start,end-> addStyle(style,start,end)}
    }
}
@Composable fun inputNumbers():VisualTransformation {
    val numbers=LocalFonts.current.digits?:return VisualTransformation.None
    return remember(numbers){
        VisualTransformation { source -> TransformedText(withNumbers(source,numbers),OffsetMapping.Identity) }
    }
}

@Composable fun LumaText(
    text:String,modifier:Modifier=Modifier,color:Color=Color.Unspecified,
    fontSize:TextUnit=TextUnit.Unspecified,fontWeight:FontWeight?=null,
    face:Face=LocalFonts.current.ui,lineHeight:TextUnit=TextUnit.Unspecified,
    textAlign:TextAlign?=null,overflow:TextOverflow=TextOverflow.Clip,
    maxLines:Int=Int.MAX_VALUE,style:TextStyle=LocalTextStyle.current,
    fit:Boolean=false,numbers:Face?=LocalFonts.current.digits,
    match:IntRange?=null,minLines:Int=1
){
    val size=if(fontSize.isSpecified)fontSize else style.fontSize
    // Broad display faces need a little more room in menus and small buttons.
    val wide=face==Face.SILK || face==Face.PIXEL || face==Face.MONOTON || face==Face.INLINE
    val shrink=wide && maxLines!=1 && size.isSp && size.value>13f
    val display=if(shrink)(size.value*.84f).coerceAtLeast(13f).sp else fontSize
    val auto=if(fit && size.isSp && size.value>10f)
        TextAutoSize.StepBased(minFontSize=10.sp,maxFontSize=size,stepSize=1.sp) else null
    val value=remember(text,numbers,face,match){
        val raw=if(match==null)AnnotatedString(text) else buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(background=Color(0xffffdf91),color=Color(0xff231a06)),match.first,match.last+1)
        }
        if(numbers==null || numbers==face)raw else withNumbers(raw,numbers)
    }
    Text(value,modifier=modifier,color=color,fontSize=display,fontWeight=fontWeight,
        fontFamily=face.family,lineHeight=lineHeight,textAlign=textAlign,overflow=overflow,
        minLines=minLines,maxLines=maxLines,style=style,autoSize=auto)
}
