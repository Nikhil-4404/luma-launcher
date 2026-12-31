package app.cineproj.luma

import androidx.compose.ui.graphics.*
import org.json.JSONObject

data class HomeLook(val title:String,val wall:Int,val theme:Int,val clock:Int,val size:Int,
                    val x:Float,val y:Float,val icons:Int,val iconSize:Int,val tint:Long,val face:Face?)
val homeLooks=listOf(
    HomeLook("Autumn",55,11,1,165,.075f,.24f,0,44,0xffffc08c,null),
    HomeLook("Woodland",5,1,0,157,.065f,.275f,1,52,0xffbfe9cf,Face.GOOGLE),
    HomeLook("Graphite",36,7,16,220,.075f,.105f,2,26,0xffc7cdcf,null),
    HomeLook("Aurora",0,0,7,112,.5f,.17f,3,38,0xffceffc1,Face.PIXEL),
    HomeLook("Mist",8,1,11,188,.5f,.135f,2,30,0xffd2e2c8,Face.DISPLAY),
    HomeLook("Afterglow",45,9,0,137,.5f,.16f,1,46,0xffffdcd6,Face.GOOGLE)
)

fun safeTint(color:Color):Color {
    if(color.luminance()>=.42f)return color
    return lerp(color,Color.White,.68f)
}
fun readable(color:Color)=if(color.luminance()>.36f) Color(0xff10241d) else Color.White
fun hexColor(input:String):Int?=input.trim().removePrefix("#").takeIf {it.length==6 && it.all {c->c.digitToIntOrNull(16)!=null}}
    ?.toIntOrNull(16)?.or(0xff000000.toInt())
fun hexLabel(c:Color)="#%06X".format(c.toArgb() and 0xffffff)

val clockKeys=setOf("style","scale","detailScale","posX","posY","date","hour","dateFormat","dateAlign",
    "showBattery","showAlarm","showGreeting",
    "clockColor","autoText","darkText","twoTone","clockGlass","glassBlur","glassAlpha","clockShadow","fontSpec")
internal val retainedIconKeys=setOf("iconMode","iconShape","iconColor","drawerIconSize","drawerNames","iconChoices","iconPack",
    "icons","pinSize","iconLink","flatIcons","iconGap","dockGap","twoLineNames","pinLabels","pinText")
val iconKeys=retainedIconKeys-setOf("pinLabels","pinText")+setOf("dockGlass","glassBlur","glassAlpha")
val colorKeys=setOf("accentColor","clockColor","iconColor","appColor","railColor","followColors","autoText")
internal val gestureBindings=setOf("swipeUp","swipeDown","swipeLeft","swipeRight","hold","doubleTap")
val iconNames=listOf("Original","Tonal","Outline","Pixel")
val shapes=listOf("Circle","Squircle","Rounded","Square","Leaf")
val datePatterns=listOf("EEE, d MMM","EEEE, d MMMM","EEE  /  dd MMM","EEEE  ·  d MMMM","dd.MM.yyyy","EEE d MMM")

fun Settings.selectLook(index:Int,active:List<Entry>){
    val spec=homeLooks[index]
    look=index;theme=spec.theme;wall=spec.wall;dim=listOf(0,12,6,4,0,0)[index];rotate=false
    accentColor=spec.tint.toInt();followColors=false
    style=spec.clock;scale=spec.size;posX=spec.x;posY=spec.y
    twoTone=index==2
    clockColor=when(index){3->0xffe1ffd7.toInt();4->0xff253029.toInt();else->Color.White.toArgb()}
    darkText=index==4;autoText=false;date=true;dateAlign=if(index in 3..4)1 else 0
    detailScale=when(index){2,4->100;3->135;else->118}
    dateFormat=when(index){2->2;3->0;4->3;5->1;else->0}
    clockShadow=if(index==4)0 else 40
    val ui=when(index){2->Face.DM_MONO;3->Face.PIXELIFY;4->Face.OUTFIT;else->Face.GOOGLE}
    applyFonts(FontSet(ui,spec.face,if(index==3)ui else Face.GOOGLE))
    homeGear=false;hideStatus=true;hideRail=index!=2;left=false;railSize=13;railHeight=18;railOffset=53
    icons=true;drawerNames=true;drawerIconSize=33;iconLink=false;iconMode=spec.icons;iconShape=if(index==5)0 else 1
    iconPack="";iconChoices="{}";iconColor=if(index==2 || index==4)Color.White.toArgb() else 0
    appColor=0;railColor=0;flatIcons=index==2 || index==4
    homePins=index!=0;pinLayout=if(index==2)1 else 0;pinLabels=index==2
    pinX=if(index==2)6 else 50;pinY=if(index==2)88 else 92;pinSize=spec.iconSize
    dockGap=when(index){4->32;3->28;else->20}
    pinText=false;dockShape=0;dockOpacity=-1
    clockGlass=index==5;dockGlass=index==5;glassAlpha=22;glassBlur=20
    if(homePins && pinned.isEmpty())pins=suggestedApps(active).joinToString("|"){it.id}
}

fun suggestedApps(apps:List<Entry>):List<Entry>{
    val top=listOf("Phone","Chat","Music","Camera").mapNotNull {name->apps.firstOrNull {glyphFor(it)==name}}
    return (top+apps).distinctBy {it.id}.take(4)
}

fun Settings.looksJson()=runCatching {JSONObject(savedLooks)}.getOrElse {JSONObject()}
internal fun retainedAssignments(current:Map<String,Any>,keepFavorites:Boolean,keepGestures:Boolean)=
    current.filterKeys {key->
        (keepFavorites && (key=="pins" || key=="pinGroups")) || (keepGestures && key in gestureBindings)
    }

internal fun Settings.keepAssignmentsFrom(current:Settings,keepFavorites:Boolean,keepGestures:Boolean){
    if(keepFavorites || keepGestures)loadDraft(retainedAssignments(current.snapshot(),keepFavorites,keepGestures))
}

// A deleted or superseded private image also decodes to -1. Only an explicit -1 means phone wallpaper.
internal fun savedPhoneWallpaper(source:Int?,displayed:Int)=source==-1 && displayed==-1

fun Settings.localLook()=JSONObject(export(localLook=true)).put("iconChoices",iconChoices).put("iconPack",iconPack)
    .put("pins",pins).put("pinGroups",pinGroups).put("imageVersion",if(wall==-2)photoVersion else cropVersion)
fun Settings.rememberPrevious(){previousLook=localLook().toString()}
fun Settings.rememberLook(name:String,source:Settings=this){
    savedLooks=looksJson().put(name,source.localLook()).toString()
}
fun Settings.loadLocalLook(item:JSONObject){
    val image=item.optInt("wall",-1)
    readAppearance(item)
    pins=item.optString("pins")
    pinGroups=item.optString("pinGroups","{}")
    iconChoices=item.optString("iconChoices","{}")
    iconPack=item.optString("iconPack")
    if(image==-2 || image==CROPPED_HOME){
        val version=if(image==-2)photoVersion else cropVersion
        wall=if(item.optInt("imageVersion",-1)==version)image else -1
    }
}
