package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class LookOptionsTest {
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
