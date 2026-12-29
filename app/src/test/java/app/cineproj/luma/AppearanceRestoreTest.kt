package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class AppearanceRestoreTest {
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
