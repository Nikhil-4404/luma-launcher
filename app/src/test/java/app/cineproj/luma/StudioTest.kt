package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class StudioTest {
    @Test fun allSixStylesHaveValidAssets(){
        assertEquals(listOf("Autumn","Woodland","Graphite","Aurora","Mist","Afterglow"),homeLooks.map{it.title})
        assertEquals(listOf(55,5,36,0,8,45),homeLooks.map{it.wall})
        for(look in homeLooks){
            assertTrue(look.clock in 0..19 && look.size in 55..220)
            assertTrue(look.x in 0f..1f && look.y in 0f..1f)
            assertTrue(look.icons in iconNames.indices && look.iconSize in 24..64)
            assertEquals(look.theme,look.wall/5)
        }
    }
    @Test fun customColorRequiresOpaqueRGB(){
        assertEquals(0xffbfe9cf.toInt(),hexColor("#bfe9cf"))
        assertEquals(0xff203040.toInt(),hexColor(" 203040 "))
        for(input in listOf("","ffffff00","#xx00DD","FFF","-12345"))assertNull(hexColor(input))
    }
    @Test fun suggestedFavoritesStayVisibleAndDistinct(){
        val active=listOf(Entry("clock","Clock"),Entry("chat","Messages"),Entry("phone","Phone"),Entry("cam","Camera"),Entry("other","Utility"))
        val result=suggestedApps(active)
        assertEquals(listOf("phone","chat","cam","clock"),result.map {it.id})
        assertTrue(suggestedApps(emptyList()).isEmpty())
        assertEquals(2,suggestedApps(active.take(2)).size)
    }
    @Test fun editorCommitKeysProtectPrivateData(){
        val sensitive=setOf("wall","pins","lockArt","syncAndroidHome","city","event","linkedHomeId","savedLooks")
        assertTrue((clockKeys+iconKeys+colorKeys).intersect(sensitive).isEmpty())
    }
}
