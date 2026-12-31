package app.cineproj.luma

import java.text.Normalizer
import java.util.Locale
import kotlin.math.roundToInt

data class Entry(val id: String, val title: String, val canUninstall:Boolean=false, val originalTitle:String=title) {
    val packageName get()=id.substringBefore('/')
    val key = normalize(title)
    val originalKey=if(originalTitle==title)null else normalize(originalTitle)
    val initial = key.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'
}

private val marks = Regex("\\p{Mn}+")
private fun foldName(text:String) = Normalizer.normalize(text, Normalizer.Form.NFD)
    .replace(marks, "").lowercase(Locale.ROOT)
fun normalize(text: String) = foldName(text.trim())

// Map normalized offsets back to whole displayed characters, including decomposed accents.
internal fun matchRange(title:String,key:String,term:String):IntRange? {
    if(term.isBlank())return null
    val at=key.indexOf(term)
    if(at<0)return null
    val raw=title.trim()
    val leading=title.indexOf(raw)
    if(key.length==raw.length)return leading+at until leading+at+term.length
    val chars=java.text.BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(raw) }
    var start=0
    var offset=0
    var from=0
    while(start<raw.length){
        val end=chars.next()
        val next=offset+foldName(raw.substring(start,end)).length
        if(offset<=at)from=start
        if(next>=at+term.length)return leading+from until leading+end
        offset=next
        start=end
    }
    return null
}

// LauncherApps returns all launchable activities for a package. An empty result
// removes its old activities, while unmodified entries keep their normalized keys.
fun readCatalog(previous:List<Entry>,changed:Set<String>?,lookup:(String?)->List<Entry>):List<Entry>{
    val apps=if(changed==null)lookup(null) else buildList {
        previous.filterTo(this) { it.packageName !in changed }
        changed.forEach { addAll(lookup(it)) }
    }
    return apps.distinctBy {it.id}.sortedBy {it.key}
}

// Older hidden lists contain individual components, including aliases that may have been renamed.
internal fun Set<String>.hiddenPackages()=mapTo(hashSetOf()){it.substringBefore('/')}

internal fun visibleHandler(packages:List<String>,preferred:String?,blocked:Set<String>):String? =
    preferred?.takeIf {it in packages && it !in blocked} ?: packages.firstOrNull {it !in blocked}

fun visibleApps(apps:List<Entry>, hidden:Set<String>, aliases:Map<String,String>):List<Entry>{
    val visible=if(hidden.isEmpty() && aliases.isEmpty()) apps else buildList {
        val blocked=hidden.hiddenPackages()
        for(app in apps)if(app.packageName !in blocked){
            val name=aliases[app.id]
            add(if(name.isNullOrBlank() || name==app.title)app else app.copy(title=name))
        }
    }
    // The catalog is already ordered unless a rename changed the order.
    for(i in 1 until visible.size)if(visible[i-1].key>visible[i].key)return visible.sortedBy {it.key}
    return visible
}

fun matching(apps:List<Entry>, section:Char, query:String, pins:List<String>):List<Entry>{
    return when(section){
        '★' -> {
            if(pins.isEmpty())return emptyList()
            val wanted=LinkedHashMap<String,Entry?>(pins.size)
            for(id in pins)wanted[id]=null
            for(app in apps)if(wanted.containsKey(app.id))wanted[app.id]=app
            wanted.values.filterNotNull()
        }
        '?' -> {
            val q=normalize(query)
            if(q.isBlank())return apps
            val first=ArrayList<Entry>()
            val originals=ArrayList<Entry>()
            val prefixes=ArrayList<Entry>()
            val other=ArrayList<Entry>()
            for(app in apps){
                val shown=app.key.indexOf(q)
                val original=app.originalKey?.indexOf(q) ?: -1
                when {
                    app.key==q -> first.add(app)
                    app.originalKey==q -> originals.add(app)
                    shown==0 || original==0 -> prefixes.add(app)
                    shown>0 || original>0 -> other.add(app)
                }
            }
            if(originals.isNotEmpty())first.addAll(originals)
            if(prefixes.isNotEmpty())first.addAll(prefixes)
            if(other.isNotEmpty())first.addAll(other)
            if(first.isEmpty() && q.length in 3..48)apps.filterTo(first){
                it.key.closePrefix(q) || it.originalKey?.closePrefix(q)==true
            }
            first
        }
        else -> apps.filter { it.initial==section }
    }
}

// At a word start, skip one mistyped, extra, missing or transposed character.
// Avoid allocating an edit-distance matrix on every keystroke.
private fun String.closePrefix(query:String):Boolean {
    for(start in 0..minOf(96,length-query.length+1)){
        if(start>0 && this[start-1].isLetterOrDigit())continue
        var i=0
        while(i<query.length && start+i<length && this[start+i]==query[i])i++
        val p=start+i
        val rest=query.length-i-1
        if(rest<=0 || regionMatches(p+1,query,i+1,rest) || regionMatches(p,query,i+1,rest)
            || regionMatches(p+1,query,i,rest+1)
            || (p+1<length && this[p]==query[i+1] && this[p+1]==query[i] && regionMatches(p+2,query,i+2,rest-1)))return true
    }
    return false
}

internal const val MAX_COUNTED_APPS=128
internal fun incrementLaunch(counts:Map<String,Int>,id:String):Map<String,Int>{
    val next=counts.toMutableMap()
    if(next.size>=MAX_COUNTED_APPS && id !in next)next.remove(next.minBy{it.value}.key)
    next[id]=(next.getOrDefault(id,0)+1).coerceAtMost(9999)
    return next
}

internal fun searchTarget(query:String,results:List<Entry>):Entry? {
    val term=normalize(query)
    if(term.isBlank())return null
    val best=results.firstOrNull() ?: return null
    if(best.key!=term && best.originalKey==term){
        if(results.getOrNull(1)?.originalKey==term)return null
    }else if(results.indices.any {it>0 && results[it].key==best.key})return null
    return best
}

internal fun gridLabelSize(preferred:Float,widthDp:Float)=minOf(preferred,(widthDp/4.2f).coerceAtLeast(11f))

internal fun frequentResults(active:List<Entry>,counts:Map<String,Int>,limit:Int=DRAWER_COLUMNS)=
    active.filter { (counts[it.id] ?: 0)>=2 }.sortedByDescending { counts[it.id] }.take(limit)

const val DRAWER_COLUMNS=4
data class AppRow(val group:Char, val app:Entry?=null, val hint:Boolean=false, val tiles:List<Entry>?=null) {
    val id = "$group:" + (app?.id ?: tiles?.first()?.id ?: if(hint)"hint" else "heading")
}
class AppDirectory(apps:List<Entry>,pins:List<String>,includeEmpty:Boolean=true,grid:Boolean=false,columns:Int=DRAWER_COLUMNS) {
    val columnCount=if(grid)columns.coerceIn(3,6) else DRAWER_COLUMNS
    val positions=linkedMapOf<Char,Int>()
    val favorites=matching(apps,'★',"",pins)
    val rows=buildList {
        fun section(group:Char,entries:List<Entry>){
            positions[group]=size
            add(AppRow(group))
            if(entries.isEmpty())add(AppRow(group,hint=true))
            else if(grid)entries.chunked(columnCount).forEach {add(AppRow(group,tiles=it))}
            else entries.forEach { add(AppRow(group,it)) }
        }
        if(includeEmpty || favorites.isNotEmpty()) section('★',favorites)
        val groups=apps.groupBy { it.initial }
        for(letter in 'A'..'Z')groups[letter]?.let {section(letter,it)}
        groups['#']?.let {section('#',it)}
    }
    val letters=positions.keys.toList()+'?'
    // Drawer item zero is the scrollable space above the first section.
    fun jump(letter:Char)=if(letter=='★')0 else positions[letter]?.plus(1) ?: 0
    fun at(index:Int)=rows.getOrNull((index-1).coerceAtLeast(0))?.group
}

// Action 4 opened the retired shortcuts list. Panel gestures 5–7 used to be swipe-down only.
fun validGesture(value:Int,fallback:Int)=when(value){
    in 0..3, in 10..14 -> value
    4 -> 3
    else -> fallback
}

enum class WallpaperTarget(val label:String) {
    HOME("Home only"), LOCK("Lock only"), BOTH("Both"), PRIVATE("Luma only")
}

// Android can represent a shared wallpaper by a Home ID and no separate lock entry.
fun wallpaperConfirmed(target:WallpaperTarget,receipt:Int,home:Int?,lock:Int?):Boolean {
    if(receipt<=0)return false
    return when(target){
        WallpaperTarget.HOME -> home==receipt
        WallpaperTarget.LOCK -> lock==receipt
        WallpaperTarget.BOTH -> home==receipt && lock!=null && (lock==receipt || lock<0)
        WallpaperTarget.PRIVATE -> false
    }
}

data class Crop(val width:Float,val height:Float,val x:Float,val y:Float)
fun coverCrop(srcW:Int,srcH:Int,w:Int,h:Int,zoom:Int,x:Int,y:Int):Crop {
    require(minOf(srcW,srcH,w,h)>0)
    val factor=maxOf(w.toFloat()/srcW,h.toFloat()/srcH)*zoom.coerceIn(100,200)/100f
    val width=srcW*factor
    val height=srcH*factor
    return Crop(width,height,(w-width)*x.coerceIn(0,100)/100f,(h-height)*y.coerceIn(0,100)/100f)
}

fun anchor(index:Int):Pair<Float,Float> {
    require(index in 0..8)
    return (index%3)*.5f to (index/3)*.5f
}
fun indexOfTouch(y: Float, height: Int, count: Int) =
    ((y / height.coerceAtLeast(1)) * count).toInt().coerceIn(0, (count-1).coerceAtLeast(0))

fun restoredPosition(value: Double): Float {
    require(value.isFinite()) { "Invalid clock position" }
    return value.coerceIn(0.0, 1.0).toFloat()
}

fun placed(fraction: Float, screen: Int, item: Int, start: Int, end: Int): Int =
    start + ((screen-item-start-end).coerceAtLeast(0)*fraction.coerceIn(0f,1f)).roundToInt()

fun moved(previous: Float, delta: Float, available: Int) =
    if (available <= 0) previous else (previous + delta/available).coerceIn(0f,1f)

val rotationIntervals=listOf(1,3,6,12,24,168)
fun rotationSlot(now:java.time.LocalDateTime,hours:Int):Long =
    Math.floorDiv(now.toLocalDate().toEpochDay()*24L+now.hour, if(hours in rotationIntervals)hours.toLong() else 24L)

fun wallpaperIndex(selected: Int, rotate: Boolean, day: Long, saved: Set<String>): Int {
    if (!rotate) return selected
    val ids = saved.mapNotNull { it.toIntOrNull() }.filter { it in 0..59 }.sorted()
    val pool = ids.ifEmpty { (0..59).toList() }
    return pool[Math.floorMod(day, pool.size.toLong()).toInt()]
}

// Durations affect release and navigation only. Touch always maps to the finger.
fun motionMs(motion:Int,normal:Int)=when(motion){
    0 -> 0
    1 -> normal*7/10
    3 -> normal*14/10
    else -> normal
}
fun drawerFraction(pixels:Float,travel:Float)=(pixels/travel.coerceAtLeast(1f)).coerceIn(0f,1f)
fun shouldOpen(distance:Float,velocity:Float):Boolean =
    distance>42f && velocity> -550f || distance>16f && velocity>700f

// A short flick dismisses at the top. Reversing just before release keeps the list open.
fun shouldCloseDrawer(distance:Float,velocity:Float):Boolean =
    distance>=78f && velocity> -550f || distance>20f && velocity>470f

// Catalog 2 keeps Autumn 1 at position 55. All other catalog-1 slots retired.
// Private photos and "show phone wallpaper" are independent of bundled images.
const val CROPPED_HOME=-4
const val PICKED_PHOTO=-5
const val PHOTO_CATALOG=2
const val AUTUMN_WALL=55
fun compatibleWall(id:Int,catalog:Int,lock:Boolean=false):Int=when {
    id==-2 || id==CROPPED_HOME || (lock && id==-3) || (!lock && id==-1) -> id
    catalog==PHOTO_CATALOG && id in 0..59 -> id
    else -> AUTUMN_WALL
}
fun compatibleTheme(id:Int,catalog:Int)=if(catalog==PHOTO_CATALOG && id in 0..11)id else 11
fun compatibleStars(stars:String,catalog:Int)=stars.split('|').mapNotNull {it.toIntOrNull()}
    .filter { it in 0..59 && (it==AUTUMN_WALL || catalog==PHOTO_CATALOG) }.distinct().joinToString("|")
