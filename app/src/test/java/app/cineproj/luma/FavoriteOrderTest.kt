package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class FavoriteOrderTest {
    @Test fun movingVisibleFavoritesKeepsUnavailableAndHiddenSlots(){
        val pins=listOf("one","hidden","two","missing","three")
        val visible=listOf("one","two","three")
        assertEquals(listOf("three","hidden","one","missing","two"),reorderPins(pins,visible,2,0))
        assertEquals(listOf("two","hidden","three","missing","one"),reorderPins(pins,visible,0,2))
        assertEquals(pins,reorderPins(pins,visible,1,-1))
    }

    @Test fun filtersOnlyExposeGroupsWithVisibleFavorites(){
        val apps=listOf(Entry("one","One"),Entry("two","Two"),Entry("three","Three"))
        val groups=mapOf("one" to 3,"two" to 1,"three" to 1,"hidden" to 2)
        assertEquals(listOf(0,1,3),visibleGroups(apps,groups))
        assertEquals(listOf(0),visibleGroups(emptyList(),groups))
        assertTrue("pinGroups" !in fileAppearanceKeys(0))
        assertTrue(fileAppearanceKeys(0).containsAll(listOf("pinText","dockOpacity","dockShape")))
    }
}
