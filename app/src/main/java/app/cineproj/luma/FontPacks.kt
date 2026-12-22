package app.cineproj.luma

// The IDs are part of the portable appearance file. They stay stable if the
// catalog is sorted differently or additional families are shipped.
enum class Face(val id:String,val title:String){
    SYSTEM("system","System"),
    GOOGLE("googlesans","Google Sans"),
    PIXELIFY("pixelifysans","Pixelify Sans"),
    SILK("silkscreen","Silkscreen"),
    TERMINAL("vt323","VT323"),
    GROTESK("spacegrotesk","Space Grotesk"),
    DISPLAY("dmserifdisplay","DM Serif Display"),
    OUTFIT("outfit","Outfit"),
    OXANIUM("oxanium","Oxanium"),
    PATRICK("patrickhand","Patrick Hand"),
    QUICK("quicksand","Quicksand"),
    JOSEFIN("josefinsans","Josefin Sans"),
    DM_MONO("dmmono","DM Mono"),
    RIGHTEOUS("righteous","Righteous"),
    SPACE("spacemono","Space Mono"),
    AUDIO("audiowide","Audiowide"),
    ABRIL("abrilfatface","Abril Fatface"),
    ALLURA("allura","Allura"),
    BEBAS("bebasneue","Bebas Neue"),
    BLACK("blackopsone","Black Ops One"),
    BUNGEE("bungee","Bungee"),
    INLINE("bungeeinline","Bungee Inline"),
    BRUSH("caveatbrush","Caveat Brush"),
    LOBSTER("lobster","Lobster"),
    MONOTON("monoton","Monoton"),
    PACIFICO("pacifico","Pacifico"),
    POIRET("poiretone","Poiret One"),
    PIXEL("pressstart2p","Press Start 2P"),
    SERIF("serif","Serif"),
    MONO("mono","Monospace")
}

val legacyFaces=listOf(Face.SYSTEM,Face.SERIF,Face.MONO,Face.RIGHTEOUS)

data class FontSet(
    val ui:Face=Face.SYSTEM,
    val clock:Face?=null, // null retains the typeface of the selected clock design
    val apps:Face=Face.SYSTEM,
    val digits:Face?=null, // inherit the surrounding text
    val size:Int=100
){
    fun unify()=copy(clock=ui,apps=ui,digits=ui)
    fun encode()=listOf(ui.id,clock?.id?:"-",apps.id,digits?.id?:"-",size.toString()).joinToString("|")
    val packName:String get()=packs.firstOrNull {it.fonts==copy(size=100)}?.name
        ?: if(this==FontSet())"Default" else "Custom"
    fun labelSize(base:Int)=base*size/100f
    companion object {
        fun decode(code:String,legacy:Int=0):FontSet {
            val fallback=FontSet(apps=legacyFaces.getOrNull(legacy)?:Face.SYSTEM)
            if(code.length !in 1..100)return fallback
            val fields=code.split('|')
            if(fields.size!=5)return fallback
            fun face(i:Int)=Face.entries.firstOrNull{it.id==fields[i]}
            val ui=face(0)?:return fallback
            val apps=face(2)?:return fallback
            val clock=if(fields[1]=="-")null else face(1)?:return fallback
            val digits=if(fields[3]=="-")null else face(3)?:return fallback
            return FontSet(ui,clock,apps,digits,fields[4].toIntOrNull()?.coerceIn(80,130)?:100)
        }
    }
}
data class Pack(val name:String,val fonts:FontSet)
val packs=listOf(
    Pack("Pixel",FontSet(Face.GOOGLE).unify()),
    Pack("Pixel Art",FontSet(Face.PIXELIFY,Face.SILK,Face.PIXELIFY,Face.PIXELIFY)),
    Pack("Vector",FontSet(Face.GROTESK,Face.OXANIUM,Face.GROTESK,Face.OXANIUM)),
    Pack("Linen",FontSet(Face.OUTFIT,Face.DISPLAY,Face.OUTFIT,Face.DISPLAY)),
    Pack("Pebble",FontSet(Face.QUICK,Face.OUTFIT,Face.QUICK,Face.OUTFIT)),
    Pack("Console",FontSet(Face.DM_MONO,Face.TERMINAL,Face.DM_MONO,Face.TERMINAL)),
    Pack("Muse",FontSet(Face.JOSEFIN,Face.JOSEFIN,Face.JOSEFIN,Face.GROTESK)),
    Pack("Sketch",FontSet(Face.OUTFIT,Face.PATRICK,Face.PATRICK,Face.PATRICK)),
    Pack("Orbit",FontSet(Face.RIGHTEOUS,Face.AUDIO,Face.RIGHTEOUS,Face.SPACE)),
    Pack("Novel",FontSet(Face.SYSTEM,Face.ABRIL,Face.SYSTEM,Face.ABRIL)),
    Pack("Arcade",FontSet(Face.SPACE,Face.PIXEL,Face.SPACE,Face.SPACE)),
    Pack("Script",FontSet(Face.SYSTEM,Face.ALLURA,Face.POIRET,Face.RIGHTEOUS))
)

// Use offsets into the original string. A numeric font must not change content,
// accessibility labels, keyboard selection, or an app's search key.
inline fun forEachNumber(text:String, span:(Int,Int)->Unit){
    var i=0
    while(i<text.length){
        if(!text[i].isDigit()){ i++; continue }
        val start=i++
        while(i<text.length){
            val c=text[i]
            if(c.isDigit() || (c in ":.,/" && text.getOrNull(i+1)?.isDigit()==true))i++ else break
        }
        if(i<text.length && text[i] in "°%")i++
        span(start,i)
    }
}
