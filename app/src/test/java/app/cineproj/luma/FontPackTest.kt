package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class FontPackTest {
    @Test fun approvedCombinations(){
        assertEquals(listOf("Orbit","Novel","Arcade","Script"),packs.takeLast(4).map{it.name})
        assertEquals(listOf(
            "righteous|audiowide|righteous|spacemono|100",
            "system|abrilfatface|system|abrilfatface|100",
            "spacemono|pressstart2p|spacemono|spacemono|100",
            "system|allura|poiretone|righteous|100"
        ),packs.takeLast(4).map{it.fonts.encode()})
        for(pack in packs)assertEquals(pack.name,pack.fonts.copy(size=130).packName)
    }
    @Test fun fontCatalogAndPixelVariants(){
        assertEquals(12,packs.size)
        assertEquals(12,packs.map{it.name}.distinct().size)
        for(pack in packs)assertEquals(pack.fonts,FontSet.decode(pack.fonts.encode()))
        assertEquals("googlesans|googlesans|googlesans|googlesans|100",packs.first{it.name=="Pixel"}.fonts.encode())
        assertEquals(Face.PIXELIFY,packs.first{it.name=="Pixel Art"}.fonts.apps)
    }
    @Test fun eachThemeHasValidTypographyAndClock(){
        assertEquals(12,themes.map {it.name}.distinct().size)
        assertEquals("Autumn",themes[AUTUMN_WALL/5].name)
        themes.forEach {
            assertTrue(it.clock in 0..19)
            assertEquals(it.pack,it.typography.packName)
        }
    }
    @Test fun allFacesSurviveRestore(){
        assertEquals(30,Face.entries.map{it.id}.distinct().size)
        for(face in Face.entries){
            val fonts=FontSet(ui=face,size=85).unify()
            assertEquals(face,fonts.clock)
            assertEquals(face,fonts.digits)
            assertEquals(face,fonts.apps)
            assertEquals(85,fonts.size)
            assertEquals(fonts,FontSet.decode(fonts.encode()))
        }
        assertEquals(FontSet(),FontSet.decode(FontSet().encode()))
    }
    @Test fun oldPreferencesAndBadBackups(){
        for((index,face) in legacyFaces.withIndex()){
            val legacy=FontSet(apps=face)
            assertEquals(legacy,FontSet.decode("",index))
            assertEquals(legacy,FontSet.decode("unknown|x|x|x|5",index))
            assertEquals(legacy,FontSet.decode(legacy.encode()))
        }
        assertEquals(FontSet(),FontSet.decode("broken",93))
        assertEquals(80,FontSet.decode("system|-|system|-|-12").size)
        assertEquals(130,FontSet.decode("system|-|system|-|300").size)
    }
    @Test fun numberRunsPreserveTextOffsets(){
        val value="Fri 18 Dec · 09:41:03 · 24° · 3.5% · ०२ · Luma"
        val runs=mutableListOf<String>()
        forEachNumber(value){a,b->runs+=value.substring(a,b)}
        assertEquals(listOf("18","09:41:03","24°","3.5%","०२"),runs)
        forEachNumber("Gallery"){_,_->fail("Unexpected run")}
    }
}
