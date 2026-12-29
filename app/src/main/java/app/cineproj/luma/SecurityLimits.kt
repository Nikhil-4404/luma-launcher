package app.cineproj.luma

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

internal const val WEATHER_BYTES=256*1024
internal const val PHOTO_BYTES=32*1024*1024
internal const val FILTER_BYTES=4*1024*1024

internal fun validDocument(scheme:String?,authority:String?)=scheme=="content" && !authority.isNullOrBlank()

// Count actual bytes, including when a provider omits the size or HTTP uses gzip.
internal fun InputStream.copyLimitedTo(out:OutputStream,limit:Int){
    val buffer=ByteArray(8192)
    var left=limit
    while(true){
        val n=read(buffer,0,minOf(left+1,buffer.size))
        if(n<0)return
        require(n in 1..left){"Invalid or oversized input"}
        out.write(buffer,0,n)
        left-=n
    }
}

internal fun InputStream.readLimited(limit:Int):ByteArray =
    ByteArrayOutputStream().also { copyLimitedTo(it,limit) }.toByteArray()

internal fun validPhotoSize(width:Int,height:Int)=
    width in 1..32768 && height in 1..32768 && width.toLong()*height<=120_000_000L

private val drawableName=Regex("[a-zA-Z_][a-zA-Z0-9_]{0,127}")
internal fun validDrawable(name:String)=drawableName.matches(name)

internal fun filterXml(bytes:ByteArray):String{
    val xml=bytes.decodeToString(throwOnInvalidSequence=true)
    require(!xml.contains("<!DOCTYPE",ignoreCase=true))
    return xml
}

internal fun eventColumns(conceal:Boolean)=
    if(conceal)arrayOf("begin","allDay","end") else arrayOf("begin","allDay","end","title")
