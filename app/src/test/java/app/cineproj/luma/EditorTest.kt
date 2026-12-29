package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class EditorTest {
    @Test fun dragIsOneStepAndNewEditsDropRedo(){
        val history=EditHistory<Int>()
        history.before{10}
        history.before{12}
        assertEquals(10,history.step(24,false))
        assertFalse(history.canUndo)
        assertEquals(24,history.step(10,true))
        history.step(24,false)
        history.before{10}
        assertFalse(history.canRedo)
        assertEquals(10,history.step(80,false))
    }

    @Test fun resetStaysWithinAppearanceAndLeavesPersonalDataAlone(){
        val protected=setOf("pins","pinGroups","hidden","lockSettings","lockHidden","wall","lockArt","city","event","saves","previousLook")
        for(page in Page.entries)for(tab in 0..2){
            val keys=sectionKeys(page,tab)
            assertTrue(editorKeys.containsAll(keys))
            assertTrue(keys.intersect(protected).isEmpty())
        }
        assertTrue("pinGroups" in editorKeys && "drawerGrid" in editorKeys)
        assertFalse("pinGroups" in fileAppearanceKeys(0))
    }
}
