package app.cineproj.luma

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import org.json.JSONArray
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

// Local looks can verify their photo version. A file from another device cannot.
private val portable = setOf("drawerStart","drawerTransparency","homePins","pinLayout","pinX","pinY",
    "pinSize","pinLabels","pinText","pinColumns","dockShape","dockOpacity","detailScale","posX","posY","scale","style","date","hour","hideStatus","hideRail",
    "systemReveal","motion","homeGear","haptics","swipeUp","swipeDown","swipeLeft","swipeRight","doubleTap","hold","autoText",
    "showBattery","showAlarm","showGreeting",
    "delaySeconds","left","theme","wall","rotationHours","dim","darkText","icons","textSize","rowHeight","face","fontSpec","rotate","saves",
    "look","accentColor","clockColor","appColor","railColor","iconColor","iconMode","iconShape","drawerIconSize","iconGap",
    "drawerNames","twoLineNames","drawerGrid","drawerColumns","clockGlass","dockGlass","glassAlpha","glassBlur","clockShadow","dateFormat","dateAlign",
    "twoTone","railSize","railHeight","railOffset","railMarker","railZoom","flatIcons","iconLink","followColors","drawerBlur",
    "dockGap","gearSize","gearAlpha","drawerTools")
internal val keepWallpaper = setOf("wall","rotate","rotationHours","saves","dim")
private val localStyle = setOf("iconPack","iconChoices","pins","pinGroups")
internal val editorKeys = (portable-keepWallpaper)+localStyle+setOf("timeTarget","timeAction","frequentApps")
internal fun fileAppearanceKeys(image:Int?) =
    if(image==null || image < -1)portable-keepWallpaper else portable

class Settings(context: Context,source:Settings?=null) {
    // A draft has the same delegates as the real Home, with no disk writes.
    private val draft=source!=null
    private val options=linkedMapOf<String,Option<*>>()
    private var batch:android.content.SharedPreferences.Editor?=null
    private fun values()=options.mapValues {it.value.read()}
    internal var beforeChange:(()->Unit)?=null
    internal fun snapshot()=editorKeys.associateWith {options.getValue(it).read()}
    internal fun differences(changes:Map<String,Any>)=changes.filter {(key,value)->options.getValue(key).read()!=value}
    internal fun appearanceValue(name:String):Any=options.getValue(name).read()
    internal fun loadDraft(values:Map<String,Any>){
        check(draft)
        values.forEach {(name,value)->options.getValue(name).assign(name,value)}
    }
    internal fun reset(keys:Set<String>){
        check(draft && editorKeys.containsAll(keys))
        loadDraft(keys.associateWith {options.getValue(it).default})
    }
    val prefs = context.getSharedPreferences("home",Context.MODE_PRIVATE)
    init { if(!draft){
        val old=prefs.all
        val migration=lazy {prefs.edit()}
        for((name,fallback) in mapOf("swipeUp" to 0,"swipeDown" to 1,"doubleTap" to 3,"hold" to 2)){
            val action=old[name] as? Int ?: continue
            if(validGesture(action,fallback)!=action)migration.value.putInt(name,validGesture(action,fallback))
        }
        if("rememberRecent" in old)migration.value.remove("rememberRecent")
        if("showWeather" in old)migration.value.remove("showWeather")
        if(migration.isInitialized())migration.value.apply()
        val catalog=old["photoCatalog"] as? Int ?: 1
        if(catalog!=PHOTO_CATALOG){
            // Migrate all indexes and the format marker together before Compose reads them.
            prefs.edit()
                .putInt("wall",compatibleWall(old["wall"] as? Int ?: -1,catalog))
                .putInt("lockArt",compatibleWall(old["lockArt"] as? Int ?: AUTUMN_WALL,catalog,true))
                .putInt("theme",compatibleTheme(old["theme"] as? Int ?: 11,catalog))
                .putString("saves",compatibleStars(old["saves"] as? String ?: "",catalog))
                .putInt("photoCatalog",PHOTO_CATALOG).apply()
        }
    }}
    // One snapshot after migration, released as soon as the delegates are initialized.
    private var initial:Map<String,*> = source?.values() ?: prefs.all
    private inner class Option<T:Any>(val default:T):ReadWriteProperty<Any?,T> {
        private lateinit var state:MutableState<T>
        @Suppress("UNCHECKED_CAST")
        operator fun provideDelegate(owner: Any?, key: KProperty<*>): Option<T> {
            options[key.name]=this
            val old=initial[key.name]
            state=mutableStateOf(if(old!=null && default.javaClass==old.javaClass) old as T else default)
            return this
        }
        fun read():Any=state.value
        @Suppress("UNCHECKED_CAST")
        fun assign(name:String,value:Any){if(value.javaClass==default.javaClass)write(name,value as T)}
        override fun getValue(thisRef:Any?,property:KProperty<*>)=state.value
        override fun setValue(thisRef:Any?,property:KProperty<*>,value:T) {
            write(property.name,value)
        }
        private fun write(name:String,value:T) {
            if(state.value==value && (draft || prefs.contains(name)))return
            beforeChange?.invoke()
            state.value=value
            if(draft)return
            val edit=batch ?: prefs.edit()
            when(value) {
                is Boolean -> edit.putBoolean(name,value)
                is Float -> edit.putFloat(name,value)
                is Int -> edit.putInt(name,value)
                is String -> edit.putString(name,value)
                else -> error("Bad preference")
            }
            if(batch==null)edit.apply()
        }
    }
    var welcome by Option(true)
    var posX by Option(.12f)
    var posY by Option(.30f)
    var scale by Option(100)
    var detailScale by Option(scale)
    // Capture the pre-upgrade date size once, before the time can be resized independently.
    init { if (!draft && !prefs.contains("detailScale")) detailScale=scale }
    var drawerStart by Option(34)
    var drawerTransparency by Option(51)
    var homePins by Option(false)
    var pinLayout by Option(0)
    var pinX by Option(50)
    var pinY by Option(-1)
    val favoriteHeight get()=if(pinY>=0) pinY else if(posY>.5f) 5 else 93
    var pinSize by Option(41)
    var pinLabels by Option(false)
    var pinText by Option(false)
    var dockShape by Option(0)
    var dockOpacity by Option(-1)
    var pinGroups by Option("{}")
    var pinColumns by Option(4)
    var lockArt by Option(AUTUMN_WALL)
    var lockPhotoVersion by Option(0)
    var cropVersion by Option(0)
    var lockDim by Option(10)
    fun resetLockCrop(dim:Int=0){
        lockDim=dim
        lockX=50
        lockY=50
        lockZoom=100
        lockBlur=0
        lockBrightness=0
    }
    var lockBlur by Option(0)
    var lockBrightness by Option(0)
    var lockZoom by Option(100)
    var lockX by Option(50)
    var lockY by Option(50)
    // Never reuse a pre-0.5 link, whose image IDs refer to a retired catalog.
    init {
        val retired=listOf("syncHome","matchOffered","lastAndroidId","syncedSource")
        if(!draft && retired.any(prefs::contains)){
            val edit=prefs.edit()
            retired.forEach { edit.remove(it) }
            edit.apply()
        }
    }
    var motion by Option(2)
    var homeGear by Option(false)
    var style by Option(0)
    var date by Option(true)
    var showBattery by Option(false)
    var showAlarm by Option(false)
    var showGreeting by Option(false)
    var hour by Option(0)
    var event by Option(false)
    var concealEvent by Option(false)
    var lockSettings by Option(false)
    var lockHidden by Option(false)
    var fahrenheit by Option(false)
    var windMph by Option(false)
    var city by Option("")
        private set
    var weatherPlaceId by Option(0)
        private set
    // A legacy city can prefill the form. Only a new submission authorizes a request.
    private var weatherAllowed by Option(false)
    val weatherEnabled get()=weatherAllowed && city.isNotBlank()
    internal fun setWeather(value:String,placeId:Int)=batchUpdate {
        city=value.trim()
        weatherPlaceId=if(city.isEmpty())0 else placeId
        weatherAllowed=city.isNotEmpty()
    }
    var hideStatus by Option(true)
    var hideRail by Option(true)
    var delaySeconds by Option(3)
    var left by Option(false)
    var systemReveal by Option(false)
    var haptics by Option(1)
    var swipeUp by Option(0)
    var swipeDown by Option(1)
    var swipeLeft by Option(3)
    var swipeRight by Option(3)
    var doubleTap by Option(3)
    var hold by Option(2)
    var autoText by Option(!prefs.contains("darkText"))
    var timeAction by Option(0)
    var timeTarget by Option("")
    var theme by Option(11)
    var wall by Option(-1) // -1 system, -2 imported photo
    // These are device-local. A previous selection alone never authorizes a write.
    var syncAndroidHome by Option(true)
    var linkedHomeId by Option(0)
    var linkedArtwork by Option("")
    var rotationReturn by Option("")
    var dim by Option(14)
    var darkText by Option(false)
    var rotate by Option(false)
    var rotationHours by Option(24)
    var photoVersion by Option(0)
    var icons by Option(true)
    var textSize by Option(16)
    var rowHeight by Option(49)
    var face by Option(0)
    var fontSpec by Option("")
    fun fonts()=FontSet.decode(fontSpec,face)
    fun applyFonts(fonts:FontSet){fontSpec=fonts.encode()}
    var pins by Option("")
    var hidden by Option("")
    var saves by Option("")
    var aliases by Option("{}")
    // These personal choices stay on this device, independent of looks and style files.
    private var appStyleJson by Option("{}")
    internal val appStyles by derivedStateOf {
        runCatching {
            val json=JSONObject(appStyleJson)
            json.keys().asSequence().associateWith {id->
                val item=json.optJSONObject(id)
                AppStyle.checked(item?.optInt("size"),item?.optInt("color"))
            }
        }.getOrDefault(emptyMap())
    }
    internal fun setAppStyle(id:String,style:AppStyle){
        val json=JSONObject(appStyleJson)
        if(style==AppStyle())json.remove(id)
        else json.put(id,JSONObject().put("size",style.size).put("color",style.color))
        appStyleJson=json.toString()
    }
    internal fun resetAppAppearance(id:String)=batchUpdate {
        aliases=JSONObject(names()-id).toString()
        setChoice(id,"")
        setAppStyle(id,AppStyle())
    }
    internal fun moveToFolder(id:String,updated:FavoriteGroups)=batchUpdate {
        if(id !in pinned)pins=(pinned+id).joinToString("|")
        pinGroups=updated.encode()
    }
    var look by Option(-1)
    var accentColor by Option(0)
    var clockColor by Option(0)
    var appColor by Option(0)
    var railColor by Option(0)
    var iconColor by Option(0)
    var iconMode by Option(0)
    var iconShape by Option(1)
    var drawerIconSize by Option(33)
    var iconGap by Option(14)
    var drawerNames by Option(true)
    var twoLineNames by Option(false)
    var clockGlass by Option(false)
    var dockGlass by Option(false)
    var glassAlpha by Option(22)
    var glassBlur by Option(18)
    var clockShadow by Option(45)
    var dateFormat by Option(5)
    var dateAlign by Option(0)
    var twoTone by Option(false)
    var railSize by Option(15)
    var railHeight by Option(16)
    var railOffset by Option(50)
    var railMarker by Option(0)
    var railZoom by Option(115)
    var flatIcons by Option(false)
    var iconLink by Option(false)
    var followColors by Option(false)
    var drawerBlur by Option(0)
    var drawerGrid by Option(false)
    var drawerColumns by Option(4)
    var frequentApps by Option(false)
    private var counts by Option("{}")
    internal val launchCounts by derivedStateOf {
        runCatching {
            val json=JSONObject(counts)
            json.keys().asSequence().take(MAX_COUNTED_APPS).associateWith {json.optInt(it,0).coerceIn(0,9999)}
        }.getOrDefault(emptyMap())
    }
    internal fun recordLaunch(id:String){
        if(!draft && frequentApps)counts=JSONObject(incrementLaunch(launchCounts,id)).toString()
    }
    internal fun clearLaunchCounts(){counts="{}"}
    internal fun hideApp(id:String)=batchUpdate {
        hidden=(blocked+id).joinToString("|")
        if(launchCounts.isNotEmpty()){
            val pkg=id.substringBefore('/')
            counts=JSONObject(launchCounts.filterKeys { it.substringBefore('/')!=pkg }).toString()
        }
    }
    var dockGap by Option(14)
    var gearSize by Option(49)
    var gearAlpha by Option(86)
    var drawerTools by Option(0)
    var iconPack by Option("")
    var iconChoices by Option("{}")
    var savedLooks by Option("{}")
    var scheduleMode by Option(0)
    var dayStart by Option(420)
    var nightStart by Option(1140)
    var dayStyle by Option("theme:10")
    var nightStyle by Option("theme:5")
    var scheduleArt by Option(false)
    var lastPeriod by Option("")
    var previousLook by Option("")
    init { initial=emptyMap<String,Any>() }

    private fun batchUpdate(change:()->Unit){
        check(!draft)
        val edit=prefs.edit()
        batch=edit
        try {change()}
        finally {batch=null;edit.apply()}
    }
    fun applyFrom(other:Settings,keys:Set<String>)=batchUpdate {
        check(other.draft)
        keys.forEach {name->options.getValue(name).assign(name,other.options.getValue(name).read())}
        if("frequentApps" in keys && !frequentApps)clearLaunchCounts()
    }
    fun applyLook(other:Settings,keepWall:Boolean){
        applyFrom(other,if(keepWall)(portable-keepWallpaper)+localStyle else portable+localStyle)
    }
    fun color()=if(accentColor==0)themes[theme].accent else Color(accentColor)
    fun settingsColor()=safeTint(color())
    fun tint()=if(iconColor==0)settingsColor() else Color(iconColor)
    fun inkColor(fallback:Color)=if(clockColor!=0)Color(clockColor) else fallback
    val overrides by derivedStateOf {runCatching {
        val obj=JSONObject(iconChoices)
        obj.keys().asSequence().associateWith {obj.optString(it)}
    }.getOrDefault(emptyMap())}
    fun setChoice(id:String,value:String){
        val choices=JSONObject(overrides)
        if(value.isBlank())choices.remove(id) else choices.put(id,value)
        iconChoices=choices.toString()
    }
    val pinned by derivedStateOf {pins.split('|').filter(String::isNotBlank).distinct()}
    val blocked by derivedStateOf {hidden.split('|').filter(String::isNotBlank).toSet()}
    val favorites by derivedStateOf {saves.split('|').filter(String::isNotBlank).toSet()}
    private val appNames by derivedStateOf {
        try {
            val obj=JSONObject(aliases)
            obj.keys().asSequence().associateWith { obj.getString(it) }
        } catch (_:org.json.JSONException) { emptyMap() }
    }
    fun names()=appNames
    fun preset(i:Int,image:Int,paired:Boolean) {
        require(image in i*5..i*5+4)
        val preset=themes[i]
        theme=i
        accentColor=0;followColors=false;look=-1;clockColor=0;twoTone=false
        wall=image
        rotate=false
        style=preset.clock
        if(paired)applyFonts(preset.typography.copy(size=fonts().size))
        darkText=false
        autoText=true
        dim=preset.dim
    }
    fun export(localLook:Boolean=false): String {
        val json=JSONObject().put("luma",1).put("photoCatalog",PHOTO_CATALOG)
        val keys=if(localLook)portable else fileAppearanceKeys(wall)
        values().filterKeys { it in keys }.forEach { (k,v) ->json.put(k,v) }
        return json.toString()
    }
    // Decode into a draft. A partial file can only change the settings it contains.
    internal fun readStyleFile(context:Context,data:String):Map<String,Any> {
        val j=JSONObject(data)
        for(key in portable)if(j.has(key)){
            val value=j.get(key)
            require(when(options.getValue(key).read()){
                is Int -> value is Number && value.toDouble()==value.toInt().toDouble()
                is Float -> value is Number && value.toDouble().isFinite()
                is Boolean -> value is Boolean
                else -> value is String
            })
        }
        val keys=fileAppearanceKeys(if(j.has("wall"))j.getInt("wall") else null).filter {j.has(it)}
        require(keys.isNotEmpty())
        val next=Settings(context,this)
        next.readAppearance(j)
        return keys.associateWith {next.options.getValue(it).read()}
    }
    internal fun readAppearance(j:JSONObject) {
        check(draft)
        require(j.getInt("luma")==1)
        fun num(k:String,default:Int,min:Int,max:Int) = j.optInt(k,default).coerceIn(min,max)
        val x=restoredPosition(j.optDouble("posX",.12))
        val y=restoredPosition(j.optDouble("posY",.30))
        drawerStart=num("drawerStart",34,0,60)
        drawerTransparency=num("drawerTransparency",51,0,100)
        homePins=j.optBoolean("homePins",false)
        pinLayout=num("pinLayout",0,0,2)
        pinX=num("pinX",50,0,100)
        pinY=num("pinY",-1,-1,100)
        pinSize=num("pinSize",41,24,64)
        pinLabels=j.optBoolean("pinLabels",false)
        pinText=j.optBoolean("pinText",false)
        dockShape=num("dockShape",0,0,3)
        dockOpacity=num("dockOpacity",-1,-1,100)
        pinColumns=num("pinColumns",4,2,6)
        posX=x
        posY=y
        scale=num("scale",100,55,220);style=num("style",0,0,19);date=j.optBoolean("date",true)
        detailScale=num("detailScale",scale,55,220)
        hour=num("hour",0,0,2);hideStatus=j.optBoolean("hideStatus",true);hideRail=j.optBoolean("hideRail",true)
        delaySeconds=num("delaySeconds",3,1,10).takeIf { it in listOf(1,3,5,10) }?:3
        systemReveal=j.optBoolean("systemReveal")
        haptics=num("haptics",1,0,3)
        swipeUp=validGesture(j.optInt("swipeUp",0),0)
        swipeDown=validGesture(j.optInt("swipeDown",1),1)
        swipeLeft=validGesture(j.optInt("swipeLeft",3),3)
        swipeRight=validGesture(j.optInt("swipeRight",3),3)
        showBattery=j.optBoolean("showBattery",false)
        showAlarm=j.optBoolean("showAlarm",false)
        showGreeting=j.optBoolean("showGreeting",false)
        motion=num("motion",2,0,3)
        homeGear=j.optBoolean("homeGear",false)
        doubleTap=validGesture(j.optInt("doubleTap",3),3)
        hold=validGesture(j.optInt("hold",2),2)
        autoText=j.optBoolean("autoText",false)
        left=j.optBoolean("left")
        val catalog=j.optInt("photoCatalog",1)
        theme=compatibleTheme(j.optInt("theme",11),catalog)
        wall=compatibleWall(j.optInt("wall",-1),catalog)
        dim=num("dim",14,0,75);darkText=j.optBoolean("darkText");icons=j.optBoolean("icons",true)
        textSize=num("textSize",16,14,26);rowHeight=num("rowHeight",49,48,78)
        face=num("face",0,0,3)
        applyFonts(FontSet.decode(j.optString("fontSpec",""),face))
        look=num("look",-1,-1,5)
        accentColor=j.optInt("accentColor",0).takeIf {it ushr 24==255} ?: 0
        clockColor=j.optInt("clockColor",0).takeIf {it ushr 24==255} ?: 0
        appColor=j.optInt("appColor",0).takeIf {it ushr 24==255} ?: 0
        railColor=j.optInt("railColor",0).takeIf {it ushr 24==255} ?: 0
        iconColor=j.optInt("iconColor",0).takeIf {it ushr 24==255} ?: 0
        iconMode=num("iconMode",0,0,3)
        iconShape=num("iconShape",1,0,4)
        drawerIconSize=num("drawerIconSize",33,24,64)
        iconGap=num("iconGap",14,0,30)
        drawerNames=j.optBoolean("drawerNames",true)
        twoLineNames=j.optBoolean("twoLineNames",false)
        clockGlass=j.optBoolean("clockGlass",false)
        dockGlass=j.optBoolean("dockGlass",false)
        glassAlpha=num("glassAlpha",22,5,85)
        glassBlur=num("glassBlur",18,0,32)
        clockShadow=num("clockShadow",45,0,100)
        dateFormat=num("dateFormat",5,0,5)
        dateAlign=num("dateAlign",0,0,2)
        twoTone=j.optBoolean("twoTone",false)
        railSize=num("railSize",15,10,20)
        railHeight=num("railHeight",16,12,27)
        railOffset=num("railOffset",50,0,100)
        railMarker=num("railMarker",0,0,2)
        railZoom=num("railZoom",115,100,165)
        flatIcons=j.optBoolean("flatIcons",false)
        iconLink=j.optBoolean("iconLink",false)
        followColors=j.optBoolean("followColors",false)
        drawerBlur=num("drawerBlur",0,0,32)
        drawerGrid=j.optBoolean("drawerGrid",false)
        drawerColumns=num("drawerColumns",4,3,6)
        dockGap=num("dockGap",14,0,40)
        gearSize=num("gearSize",49,39,64)
        gearAlpha=num("gearAlpha",86,0,100)
        drawerTools=num("drawerTools",0,0,2)
        rotate=j.optBoolean("rotate")
        rotationHours=j.optInt("rotationHours",24).takeIf {it in rotationIntervals} ?: 24
        saves=compatibleStars(j.optString("saves"),catalog)
    }
}
data class Theme(val name:String,val accent:Color,val clock:Int,val pack:String,val dim:Int=16){
    val typography:FontSet get()=packs.first {it.name==pack}.fonts
}
val themes=listOf(
    Theme("Borealis",Color(0xff87ecd9),1,"Pixel",12),
    Theme("Woodland",Color(0xffb6d5a4),11,"Linen",18),
    Theme("Sea Glass",Color(0xff87d9ed),2,"Pebble",20),
    Theme("Stillwater",Color(0xff98cafb),12,"Muse",20),
    Theme("Badlands",Color(0xffffb082),16,"Vector"),
    Theme("Stardust",Color(0xffc6b5ff),3,"Orbit",10),
    Theme("Cascade",Color(0xffa3e6c8),1,"Sketch",14),
    Theme("City Lines",Color(0xffffb3c7),14,"Pixel Art"),
    Theme("Glacier",Color(0xffcee8ff),13,"Console",22),
    Theme("Afterglow",Color(0xffffcf90),19,"Script",18),
    Theme("Bloom",Color(0xffffb9d3),11,"Novel",16),
    Theme("Autumn",Color(0xffffa16f),10,"Linen",12)
)
