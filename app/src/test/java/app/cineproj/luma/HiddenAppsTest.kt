package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class HiddenAppsTest {
    @Test fun hidingOneAliasAlsoHidesNewActivitiesAndFavorites(){
        val hidden=setOf("clock/OldActivity")
        val apps=listOf(Entry("clock/New","Clock"),Entry("clock/Alias","Timer"),Entry("clock.other/Main","Other"))
        val visible=visibleApps(apps,hidden,mapOf("clock/Alias" to "Renamed"))
        assertEquals(listOf(apps.last()),visible)
        assertTrue(matching(visible,'?',"Renamed",emptyList()).isEmpty())
        assertTrue(AppDirectory(visible,listOf("clock/Alias")).favorites.isEmpty())
    }

    @Test fun shortcutsNeverResolveToHiddenOrMissingHandlers(){
        val hidden=setOf("clock/Main","calendar/Old").hiddenPackages()
        val clocks=listOf("clock","clock.other","desk")
        assertEquals("desk",visibleHandler(clocks,"desk",hidden))
        assertEquals("clock.other",visibleHandler(clocks,"clock",hidden))
        assertEquals("clock.other",visibleHandler(clocks,"removed",hidden))
        assertNull(visibleHandler(listOf("calendar"),"calendar",hidden))
        assertNull(visibleHandler(emptyList(),null,hidden))
    }
}
