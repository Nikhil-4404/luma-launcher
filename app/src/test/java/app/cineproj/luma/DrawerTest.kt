package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class DrawerTest {
    @Test fun gridTypeAdaptsToAvailableTileWidthAndRespectsTheChosenSize(){
        assertEquals(11f,gridLabelSize(18f,36f),.01f)
        assertEquals(14f,gridLabelSize(14f,100f),.01f)
        assertTrue(gridLabelSize(18f,49f)<gridLabelSize(18f,73f))
    }

    @Test fun changingGridColumnsPreservesLetterJumpsFavoritesAndSuggestionOrder(){
        val apps=List(8){Entry("a$it","App $it")}+Entry("b","Browser")
        val counts=apps.associate {it.id to 2}
        val pins=apps.map {it.id}.reversed()
        for(columns in 3..6){
            val grid=AppDirectory(apps,pins,grid=true,columns=columns)
            assertEquals(columns,grid.columnCount)
            assertEquals(pins.chunked(columns),grid.rows.filter {it.group=='★'}
                .mapNotNull {row->row.tiles?.map {it.id}})
            assertEquals(apps,grid.rows.filter {it.group!='★'}.flatMap {it.tiles.orEmpty()})
            assertEquals('B',grid.at(grid.jump('B')))
            assertEquals(apps.take(columns),frequentResults(apps,counts,grid.columnCount))
        }
        assertEquals(4,AppDirectory(apps,pins,grid=false,columns=6).columnCount)
    }

    @Test fun searchesBothNamesOnceWithoutRevealingHiddenApps(){
        val clock=Entry("clock/Main","RÉVEIL")
        val apps=listOf(clock,Entry("other/Main","A reveil app"),Entry("hidden/Main","Reveil secret"))
        val visible=visibleApps(apps,setOf("hidden/Other"),mapOf(clock.id to "Wake reveil","hidden/Main" to "Wake secret"))
        fun search(q:String)=matching(visible,'?',q,emptyList()).map {it.title}
        assertEquals(listOf("Wake reveil","A reveil app"),search("réveil"))
        assertEquals(listOf("Wake reveil"),search("wake"))
        assertEquals('W',visible.last().initial)
        val renamed=visibleApps(listOf(clock),emptySet(),mapOf(clock.id to "Alarm"))
        assertEquals("Alarm",matching(renamed,'?',"reveil",emptyList()).single().title)
    }

    @Test fun gridJumpsToLetterHeadingsWithoutLosingRowsOrFavorites(){
        val apps=List(7){ Entry("a$it","App $it") }+Entry("b","Browser")+Entry("p","1Password")
        val pins=listOf("a4","b","a4","missing")
        val grid=AppDirectory(apps,pins,includeEmpty=false,grid=true)
        assertEquals(listOf('★','A','B','#','?'),grid.letters)
        assertEquals(listOf(2,4,3,1,1),grid.rows.mapNotNull{it.tiles?.size})
        assertEquals(listOf("a4","b"),grid.rows[1].tiles?.map{it.id})
        assertEquals(apps,grid.rows.filter {it.group!='★'}.flatMap {it.tiles.orEmpty()})
        assertEquals(grid.rows.size,grid.rows.map {it.id}.distinct().size)
        for(letter in grid.positions.keys)assertEquals(letter,grid.at(grid.jump(letter)))
        assertTrue(AppDirectory(emptyList(),emptyList(),false,true).rows.isEmpty())
    }

    @Test fun reversingADismissalKeepsTheDrawerOpen(){
        assertFalse(shouldCloseDrawer(95f,-750f))
        assertFalse(shouldCloseDrawer(15f,900f))
        assertTrue(shouldCloseDrawer(80f,0f))
        assertTrue(shouldCloseDrawer(34f,720f))
    }
}
