package app.cineproj.luma

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
        while(parser.eventType!=XmlPullParser.END_DOCUMENT && steps++<250000){
            if(parser.eventType==XmlPullParser.START_TAG && parser.name=="item"){
                val drawable=parser.getAttributeValue(null,"drawable")
                val component=parser.getAttributeValue(null,"component")?.removePrefix("ComponentInfo{")?.removeSuffix("}")
                if(drawable!=null && component!=null && drawable.length<256 && component.length<768){
                    ComponentName.unflattenFromString(component)?.let {put(it.flattenToString(),drawable)}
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
                p.setInput(file,"UTF-8")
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
        return if(id==0)null else res.getDrawable(id,null).toBitmap(108,108)
    }
    @Synchronized fun forget(){last=null;names=emptyMap()}
}
