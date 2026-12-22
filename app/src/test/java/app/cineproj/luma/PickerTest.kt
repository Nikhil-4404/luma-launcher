package app.cineproj.luma

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.*
import org.junit.Test

class PickerTest {
    @Test fun colorRoundTripsFromHex(){
        for(r in 0..255 step 17)for(g in 0..255 step 17)for(b in 0..255 step 17){
            val rgb=0xff000000.toInt() or (r shl 16) or (g shl 8) or b
            assertEquals(rgb,Shade.from(rgb).color().toArgb())
        }
    }
    @Test fun touchClampsAtBordersAndKeepsHue(){
        val blue=Shade.from(0xff0000ff.toInt())
        assertEquals(240f,blue.hue,0.001f)
        assertEquals(0xffffffff.toInt(),blue.at(-.4f,-.1f).color().toArgb())
        assertEquals(0xff000000.toInt(),blue.at(.6f,1.4f).color().toArgb())
        assertEquals(blue,blue.at(0f,1f).at(2f,-1f))
        assertEquals(blue.hue,Shade.from(0xff808080.toInt(),blue.hue).hue,0f)
    }
    @Test fun movingHueFromNeutralCreatesVisibleColor(){
        for(original in listOf(0xff000000,0xffffffff,0xff838383)){
            val green=Shade.from(original.toInt()).withHue(120f).color()
            assertTrue(green.green>green.red && green.green>green.blue)
        }
        assertEquals(Shade(120f,.4f,.7f),Shade(270f,.4f,.7f).withHue(120f))
    }
}
