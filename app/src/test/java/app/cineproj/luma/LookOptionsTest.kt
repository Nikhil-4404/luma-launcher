package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class LookOptionsTest {
    @Test fun aDeletedPhotoIsNotAnInstructionToUseThePhoneWallpaper(){
        assertTrue(savedPhoneWallpaper(-1,-1))
        for(source in listOf(null,-2,CROPPED_HOME,55)){
            assertFalse(savedPhoneWallpaper(source,-1))
        }
        assertFalse(savedPhoneWallpaper(-1,55)) // Active wallpaper rotation.
    }

    @Test fun keepingIconsAlsoPreservesSizeLinkSpacingAndLabels(){
        assertTrue(editorKeys.containsAll(retainedIconKeys))
        assertTrue(retainedIconKeys.containsAll(setOf("iconPack","iconChoices","iconLink","drawerIconSize",
            "pinSize","iconGap","dockGap","pinLabels","pinText","drawerNames","twoLineNames","icons")))
        assertTrue(retainedIconKeys.intersect(setOf("pins","pinGroups","pinLayout","pinX","dockGlass","clockGlass")).isEmpty())
    }

    @Test fun savedLooksCanKeepAssignmentsIndependentlyOfLayoutAndPrivateSettings(){
        val favorites=mapOf("pins" to "B|A","pinGroups" to "folders")
        val gestures=mapOf("swipeUp" to 1,"swipeDown" to 0,"swipeLeft" to 10,
            "swipeRight" to 11,"hold" to 2,"doubleTap" to 3)
        val current=favorites+gestures+mapOf("pinLayout" to 2,"homePins" to true,"pinX" to 30,
            "motion" to 1,"hidden" to "C","city" to "Private")
        assertTrue(retainedAssignments(current,false,false).isEmpty())
        assertEquals(favorites,retainedAssignments(current,true,false))
        assertEquals(gestures,retainedAssignments(current,false,true))
        assertEquals(favorites+gestures,retainedAssignments(current,true,true))
        assertTrue(editorKeys.containsAll(favorites.keys+gestures.keys))
        assertTrue(fileAppearanceKeys(0).intersect(favorites.keys).isEmpty())
    }
}
