package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class AppearanceRestoreTest {
    @Test fun previewExcludesRetainedFieldsAndLeavesTheDraftIntact(){
        val file=mapOf("swipeDown" to 3,"wall" to 51,"saves" to "1","drawerColumns" to 6)
        assertEquals(mapOf("drawerColumns" to 6),importSelection(file,setOf("Wallpaper","Gestures")))
        assertEquals(file-"swipeDown",importSelection(file,setOf("Gestures")))
        assertEquals(setOf("drawerColumns","swipeDown"),importSelection(file,setOf("Wallpaper")).keys)
        assertEquals(file,importSelection(file,emptySet()))
        assertTrue("drawerColumns" in editorKeys && "drawerColumns" in fileAppearanceKeys(null))
        assertFalse("weatherPlaceId" in editorKeys || "weatherPlaceId" in fileAppearanceKeys(0))
    }

    @Test fun eachPortableFieldHasOneGroupAndLinkedOptionsStayTogether(){
        val keys=fileAppearanceKeys(0)
        for(key in keys)assertNotNull(key,importGroup(key))
        for(group in listOf(keepWallpaper,gestureBindings,setOf("face","fontSpec"),
            setOf("pinSize","drawerIconSize","iconLink","icons","drawerNames","twoLineNames"),
            setOf("dockGlass","glassAlpha","glassBlur","clockGlass"))){
            assertEquals(1,group.map(::importGroup).distinct().size)
        }
        val changes=mapOf("pinSize" to 32,"drawerIconSize" to 32,"iconLink" to true,
            "scale" to 90,"drawerColumns" to 6,"city" to "Private","pins" to "A","hidden" to "B")
        assertEquals(mapOf("drawerColumns" to 6),importSelection(changes,setOf("Icons and labels","Clock")))
    }

    @Test fun previewDisplaysMeaningfulValues(){
        assertEquals("Phone wallpaper",importValue("wall",-1))
        assertEquals("Personal image",importValue("wall",CROPPED_HOME))
        assertEquals("Autumn 1",importValue("wall",55))
        assertEquals("120%",importValue("scale",120))
        assertEquals("48 dp",importValue("pinSize",48))
        assertEquals("Search",importValue("swipeDown",1))
        assertEquals("#1248FE",importValue("iconColor",0xff1248fe.toInt()))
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
