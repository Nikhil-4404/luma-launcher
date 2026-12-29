package app.cineproj.luma

import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class WallpaperEditorTest {
    @Test fun rotationKeepsDailySequenceAndChangesAtLocalBoundaries(){
        val now=LocalDateTime.of(2026,12,29,23,59)
        assertEquals(now.toLocalDate().toEpochDay(),rotationSlot(now,24))
        for(hours in listOf(1,3,6,12,24)){
            assertEquals(rotationSlot(now,hours)+1,rotationSlot(now.plusMinutes(1),hours))
        }
        assertEquals(rotationSlot(now,168)+1,rotationSlot(now.plusDays(7),168))
        assertEquals(rotationSlot(now,24),rotationSlot(now,0))
    }

    @Test fun pinchKeepsTheFocalPointAndPanCannotLeaveBlankEdges(){
        assertEquals(25,cropAxis(0f,100f,100,2f,25f,0f))
        assertEquals(40,cropAxis(-50f,200f,100,1f,50f,10f))
        assertEquals(0,cropAxis(-50f,200f,100,1f,50f,300f))
        assertEquals(100,cropAxis(-50f,200f,100,1f,50f,-300f))
        assertEquals(50,cropAxis(0f,100f,100,1f,0f,100f))
    }

    @Test fun blurPreservesUniformColorsAndSpreadsOnlyThroughTheImage(){
        val red=0xffff0000.toInt()
        val blue=0xff0000ff.toInt()
        val picture=intArrayOf(red,blue,blue,red,blue,blue)
        val tmp=IntArray(picture.size)
        blurPass(picture,tmp,3,2,1)
        blurPass(tmp,picture,2,3,1)
        assertArrayEquals(intArrayOf(0xffaa0055.toInt(),0xff5500aa.toInt(),blue),picture.copyOf(3))
        assertArrayEquals(picture.copyOf(3),picture.copyOfRange(3,6))
        blurPass(intArrayOf(blue),tmp,1,1,24)
        assertEquals(blue,tmp[0])
    }
}
