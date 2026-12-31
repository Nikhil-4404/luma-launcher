package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class AppearanceRestoreTest {
    @Test fun previewExcludesRetainedFieldsAndLeavesTheDraftIntact(){
        val file=mapOf("swipeDown" to 3,"wall" to 51,"saves" to "1","drawerColumns" to 6)
        assertEquals(mapOf("drawerColumns" to 6),importSelection(file,true,true))
        assertEquals(file-"swipeDown",importSelection(file,false,true))
        assertEquals(setOf("drawerColumns","swipeDown"),importSelection(file,true,false).keys)
        assertEquals(file,importSelection(file,false,false))
        assertTrue("drawerColumns" in editorKeys && "drawerColumns" in fileAppearanceKeys(null))
        assertFalse("weatherPlaceId" in editorKeys || "weatherPlaceId" in fileAppearanceKeys(0))
    }

    @Test fun portableFilesNeverSelectPrivatePhotosOrReplaceLocalIcons(){
        val local=setOf("iconPack","iconChoices","pins","hidden","lockArt","lockSettings","lockHidden","concealEvent")
        val art=setOf("wall","dim","rotate","saves")
        for(id in listOf(null,-2,-3,CROPPED_HOME,PICKED_PHOTO)){
            val keys=fileAppearanceKeys(id)
            assertTrue(keys.intersect(local+art).isEmpty())
            assertTrue("scale" in keys && "fontSpec" in keys)
        }
        for(id in -1..59){
            val keys=fileAppearanceKeys(id)
            assertTrue(keys.intersect(local).isEmpty())
            assertTrue(keys.containsAll(art))
        }
    }
}
