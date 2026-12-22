package app.cineproj.luma

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.TypedValue
import android.util.Xml
import androidx.core.graphics.drawable.toBitmap
import org.xmlpull.v1.XmlPullParser

// Only read drawable resources and the appfilter index. No foreign code is loaded.
class PackCatalog(private val context:Context){
    private val pm get()=context.packageManager
    private var last:String?=null
    private var names=emptyMap<String,String>()
    @Suppress("DEPRECATION")
    fun discover():List<Pair<String,String>> {
        return listOf("org.adw.launcher.THEMES","com.novalauncher.THEME","com.teslacoilsw.launcher.THEME",
            "com.gau.go.launcherex.theme", "com.anddoes.launcher.THEME").flatMap {action->
            runCatching {pm.queryIntentActivities(Intent(action),0).map {
                it.activityInfo.packageName to it.loadLabel(pm).toString()
            }}.getOrDefault(emptyList())
        }.distinctBy {it.first}.sortedBy {it.second}
    }
    private fun read(parser:XmlPullParser):Map<String,String> = buildMap {
        var steps=0
        while(parser.eventType!=XmlPullParser.END_DOCUMENT){
            require(++steps<=250000 && parser.depth<=48 && parser.eventType!=XmlPullParser.DOCDECL)
            if(parser.eventType==XmlPullParser.START_TAG && parser.name=="item"){
                val drawable=parser.getAttributeValue(null,"drawable")
                val component=parser.getAttributeValue(null,"component")?.removePrefix("ComponentInfo{")?.removeSuffix("}")
                if(drawable!=null && component!=null && validDrawable(drawable) && component.length in 3..767){
                    val key=ComponentName.unflattenFromString(component)?.flattenToString()
                    if(key!=null){
                        require(size<25000)
                        put(key,drawable)
                    }
                }
            }
            parser.next()
        }
    }
    @Suppress("DiscouragedApi")
    @Synchronized private fun index(pack:String):Map<String,String>{
        if(last==pack)return names
        names=runCatching {
            val res=pm.getResourcesForApplication(pack)
            val id=res.getIdentifier("appfilter","xml",pack)
            if(id!=0)res.getXml(id).use {read(it)}
            else res.assets.open("appfilter.xml").use {file->
                val p=Xml.newPullParser()
                p.setInput(filterXml(file.readLimited(FILTER_BYTES)).reader())
                read(p)
            }
        }.getOrDefault(emptyMap())
        last=pack
        return names
    }
    @Suppress("DiscouragedApi")
    fun icon(key:String):Bitmap?{
        val pack=key.substringBefore('|')
        val target=key.substringAfter('|')
        val name=index(pack)[target] ?:return null
        val res=pm.getResourcesForApplication(pack)
        val id=res.getIdentifier(name,"drawable",pack)
        if(id==0 || res.getResourcePackageName(id)!=pack || res.getResourceTypeName(id)!="drawable")return null
        val value=TypedValue()
        res.getValue(id,value,true)
        val path=value.string?.toString() ?: return null
        if(!path.endsWith(".xml")){
            val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
            BitmapFactory.decodeResource(res,id,bounds)
            if(bounds.outWidth !in 1..2048 || bounds.outHeight !in 1..2048)return null
        }
        return res.getDrawableForDensity(id,android.util.DisplayMetrics.DENSITY_DEFAULT,null)?.toBitmap(108,108)
    }
    @Synchronized fun forget(){last=null;names=emptyMap()}
}
