package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class SearchTest {
    @Test fun visibleNameWinsEvenIfTheMatchingOriginalSortsFirst(){
        val visible=visibleApps(listOf(Entry("clock","Clock"),Entry("second","Timer")),emptySet(),
            mapOf("clock" to "Alarm","second" to "Clock"))
        val results=matching(visible,'?', "clock",emptyList())
        assertEquals(listOf("second","clock"),results.map {it.id})
        assertEquals("second",searchTarget("Clock",results)?.id)
    }

    @Test fun duplicateNamesRequireExplicitChoiceButDistinctPrefixesStillOpen(){
        val apps=listOf(Entry("a","Mail"),Entry("b","Máil"),Entry("c","Mail Plus"))
        for(query in listOf("mail","Mai"))assertNull(searchTarget(query,matching(apps,'?',query,emptyList())))
        val renamed=visibleApps(apps,emptySet(),mapOf("a" to "Alpha","b" to "Beta"))
        assertNull(searchTarget("mail",matching(renamed,'?', "mail",emptyList())))
        assertEquals("a",searchTarget("mai",listOf(apps.first(),apps.last()))?.id)
    }

    @Test fun highlightsReferToDisplayedCharactersIncludingCombiningAccents(){
        fun range(label:String,query:String)=matchRange(label,normalize(label),normalize(query))
        assertEquals(2..6,range("  Cafe\u0301 Club","CAFE"))
        assertEquals(6..9,range("Cafe\u0301 Club","Clüb"))
        assertEquals(2..5,range("MyMáil","mail"))
        assertNull(range("Clock","clokc"))
        assertNull(range("Clock","\u0301"))
    }

    @Test fun keyboardSearchNeedsANonemptyNormalizedQueryAndAResult(){
        val apps=listOf(Entry("a","Alarm"))
        for(q in listOf("","  ","\u0301"," \u0301 \u0300 ")){
            assertNull(searchTarget(q,apps))
        }
        assertNull(searchTarget("clock",emptyList()))
        assertEquals(apps.first(),searchTarget(" alarm ",apps))
    }

    @Test fun exactShownAndOriginalNamesBeatPrefixesEvenAfterRenaming(){
        val apps=listOf(Entry("prefix","Mail Pro"),Entry("original","Mail"),Entry("exact","Inbox"),
            Entry("other","My mail"),Entry("hidden","Mail"))
        val visible=visibleApps(apps,setOf("hidden"),mapOf("prefix" to "A","original" to "Z","exact" to "Máil"))
        val results=matching(visible,'?'," MAIL ",emptyList())
        assertEquals(listOf("exact","original","prefix","other"),results.map { it.id })
        assertEquals("exact",searchTarget(" MAIL ",results)?.id)
    }

    @Test fun typosMatchShownAndOriginalWordPrefixes(){
        val clock=Entry("clock/Main","Réveil Clock")
        val visible=visibleApps(listOf(clock,Entry("hide/Main","Secret")),setOf("hide/Old"),
            mapOf(clock.id to "Alarm","hide/Main" to "Secret alias"))
        for(query in listOf("alram","aalarm","alrm","alorm","clokc","revel","réviel")){
            assertEquals(query,listOf(clock.id),matching(visible,'?',query,emptyList()).map{it.id})
        }
        for(query in listOf("az","secert","x".repeat(100))){
            assertTrue(query,matching(visible,'?',query,emptyList()).isEmpty())
        }
    }

    @Test fun directMatchesTakePriorityOverNearMisses(){
        val apps=listOf("Clock","Clocks","Desk Clock","Click").map{Entry(it,it)}
        assertEquals(listOf("Clock","Clocks","Desk Clock"),matching(apps,'?',"clock",emptyList()).map{it.id})
    }

    @Test fun suggestionsRequireRepeatedLaunchesAndCurrentVisibility(){
        val apps=(1..7).map{Entry("p$it/Main","App $it")}
        val counts=apps.mapIndexed {i,e->e.id to i+1}.toMap()
        val visible=visibleApps(apps.dropLast(1),setOf("p6/Other"),mapOf("p5/Main" to "Five"))
        assertEquals(listOf("Five","App 4","App 3","App 2"),frequentResults(visible,counts).map{it.title})
        assertEquals(listOf("App 7","App 6","App 5","App 4"),frequentResults(apps,counts).map{it.title})
        assertTrue(frequentResults(apps.take(1),counts).isEmpty())
    }

    @Test fun countsAreBoundedAndPrivate(){
        var counts=incrementLaunch(emptyMap(),"frequent")
        counts=incrementLaunch(counts,"frequent")
        repeat(MAX_COUNTED_APPS+1){counts=incrementLaunch(counts,"extra$it")}
        assertEquals(MAX_COUNTED_APPS,counts.size)
        assertEquals(2,counts["frequent"])
        assertTrue("frequentApps" in editorKeys)
        assertFalse("counts" in editorKeys)
        assertTrue(fileAppearanceKeys(0).intersect(setOf("counts","frequentApps")).isEmpty())
    }
}
