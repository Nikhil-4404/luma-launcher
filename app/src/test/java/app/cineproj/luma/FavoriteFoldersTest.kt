package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class FavoriteFoldersTest {
    private val camera=Entry("camera/Main","Camera")
    private val chat=Entry("chat/Main","Chat")
    private val clock=Entry("clock/Main","Clock")
    private val apps=listOf(camera,chat,clock)

    @Test fun customFolderKeepsPinOrderAndNeverShowsHiddenMembers(){
        val old=FavoriteGroups().assign(chat.id,1)
        val groups=old.edit(4,FavoriteGroup("Daily",true),apps,setOf(camera.id,clock.id))
        val tiles=groups.tiles(apps,0)
        assertEquals(listOf("Daily","Chat"),tiles.map {it.title})
        assertEquals(listOf(camera,clock),tiles.first().apps)
        assertEquals(listOf(chat),groups.tiles(apps,1).single().apps)
        assertEquals(listOf(clock),groups.tiles(listOf(clock),0).single().apps)
        assertEquals("Chat",groups.tiles(listOf(chat),0).single().title)
        assertTrue(groups.tiles(emptyList(),0).isEmpty())
    }

    @Test fun editingAndRemovingFoldersPreservesOtherAssignmentsIncludingHiddenApps(){
        val old=FavoriteGroups().assign(camera.id,1).assign(chat.id,1).assign(clock.id,3)
        val renamed=old.edit(1,FavoriteGroup("Focus",true),listOf(chat),emptySet())
        assertEquals("Focus",renamed.tiles(apps,0).first().title)
        assertEquals(1,renamed.members[camera.id])
        assertFalse(chat.id in renamed.members)
        val removed=renamed.remove(1)
        assertEquals(mapOf(clock.id to 2),removed.members)
        assertEquals("Entertainment",removed.items[2].name)
        assertEquals(apps,removed.tiles(apps,0).flatMap {it.apps})
    }

    @Test fun namesAreUniqueAndFolderMembershipIsLocal(){
        val groups=FavoriteGroups()
        assertFalse(groups.validName(4," work "))
        assertFalse(groups.validName(4,"All"))
        assertFalse(groups.validName(4,"Travel\nGames"))
        assertFalse(groups.validName(4," "))
        assertTrue(groups.validName(1,"Work"))
        assertTrue(groups.validName(4,"🎮 Games"))
        assertFalse("pinGroups" in fileAppearanceKeys(0))
    }
}
