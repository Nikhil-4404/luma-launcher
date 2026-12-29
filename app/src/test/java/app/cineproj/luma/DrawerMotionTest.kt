package app.cineproj.luma

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DrawerMotionTest {
    @Test fun pullStartsAtCurrentFrameAndReturnsExcessToTheList(){
        val drawer=DrawerReveal()
        drawer.move(.65f)
        drawer.release()
        assertEquals(20f,drawer.pullBy(20f,100f),0f)
        assertEquals(.45f,drawer.progress,.001f)
        assertTrue(drawer.tracking)
        assertEquals(-20f,drawer.pullBy(-46f,100f),0f)
        assertEquals(.65f,drawer.progress,.001f)
        assertFalse(drawer.tracking)
        assertEquals(0f,drawer.pullBy(-30f,100f),0f)
    }

    @Test fun cancelClearsPullAndMotionOffSettlesWithoutAnimation()=runBlocking {
        val drawer=DrawerReveal()
        drawer.settle(true,0)
        drawer.pullBy(150f,100f)
        assertEquals(0f,drawer.progress,0f)
        drawer.release()
        assertEquals(0f,drawer.pull,0f)
        drawer.settle(true,0)
        drawer.pullBy(10f,100f)
        assertEquals(.9f,drawer.progress,.001f)
        drawer.release()
        drawer.settle(false,0)
        assertFalse(drawer.visible)
    }

    @Test fun settleTimeScalesWithDistanceAndMotionSetting(){
        assertEquals(0,settleDuration(0,true,1f))
        assertEquals(245,settleDuration(2,true,1f))
        assertEquals(200,settleDuration(2,false,1f))
        assertEquals(20,settleDuration(2,false,.01f))
        assertTrue(settleDuration(1,true,.4f)<settleDuration(3,true,.4f))
    }
}
