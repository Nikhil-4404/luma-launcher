package app.cineproj.luma

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PrivacyTest {
    @Test fun rotationNeedsTheOriginalHomeGrantAndExactPhotoVersion(){
        for(source in listOf("photo/2","crop/6","catalog/2/55")){
            assertFalse(rotationCanWrite(true,false,source,"",""))
            assertTrue(rotationCanWrite(true,true,source,source,""))
            // A match on the bundled slide does not authorize the underlying image.
            assertFalse(rotationCanWrite(false,true,source,"catalog/2/3",""))
            assertFalse(rotationCanWrite(false,true,source,"catalog/2/3",source+"0"))
            assertFalse(rotationCanWrite(false,false,source,"catalog/2/3",source))
            assertTrue(rotationCanWrite(false,true,source,"catalog/2/3",source))
        }
    }

    @Test fun stylesAndEditorsCannotChangeNetworkOrWallpaperPermission(){
        val local=setOf("city","showWeather","weatherAllowed","rotationReturn","syncAndroidHome","linkedArtwork","linkedHomeId")
        val keys=editorKeys+clockKeys+scheduledKeys+fileAppearanceKeys(0)+fileAppearanceKeys(-2)
        assertTrue(keys.intersect(local).isEmpty())
    }

    @Test fun onlyProviderDocumentsAreAccepted(){
        assertTrue(validDocument("content","com.android.providers.media.documents"))
        assertFalse(validDocument("content",""))
        assertFalse(validDocument("content",null))
        assertFalse(validDocument("file","local"))
        assertFalse(validDocument("https","example.org"))
    }
    @get:Rule val temp=TemporaryFolder()

    @Test fun exactLimitAllowedAndOneExtraRejected(){
        val body=ByteArray(WEATHER_BYTES){ it.toByte() }
        assertArrayEquals(body,body.inputStream().readLimited(WEATHER_BYTES))
        val out=ByteArrayOutputStream()
        assertThrows(IllegalArgumentException::class.java){
            (body+1.toByte()).inputStream().copyLimitedTo(out,WEATHER_BYTES)
        }
        assertEquals(WEATHER_BYTES,out.size())
    }

    @Test fun shortReadsCannotBypassCap(){
        val input=object:InputStream(){
            override fun read()=0
            override fun read(buffer:ByteArray,off:Int,len:Int)=minOf(13,len)
        }
        assertThrows(IllegalArgumentException::class.java){input.readLimited(1024)}
    }

    @Test fun photoGeometryCheckedBeforeDecoding(){
        assertTrue(validPhotoSize(12000,10000))
        assertFalse(validPhotoSize(12000,10001))
        assertFalse(validPhotoSize(Int.MAX_VALUE,Int.MAX_VALUE))
        assertFalse(validPhotoSize(1,32769))
        assertFalse(validPhotoSize(0,420))
    }

    @Test fun iconEntriesAcceptOnlyLocalNames(){
        assertTrue(validDrawable("app_email2"))
        listOf("", "a".repeat(129), "pack:drawable/icon", "@drawable/icon", "../item", "123")
            .forEach {assertFalse(validDrawable(it))}
        assertEquals("<resources/>",filterXml("<resources/>".toByteArray()))
        assertThrows(IllegalArgumentException::class.java){filterXml("<!DOCTYPE resources>".toByteArray())}
    }

    @Test fun hiddenTitlesNeverRequested(){
        assertEquals(listOf("begin","allDay","end"),eventColumns(true).toList())
        assertEquals(listOf("begin","allDay","end","title"),eventColumns(false).toList())
    }

    @Test fun orphanCropAndTemporaryFilesAreRemovable(){
        val files=temp.newFolder("files")
        val cache=temp.newFolder("cache")
        val unrelated=File(files,"other.jpg").apply { writeText("keep") }
        val crop=File(files,"home-crop.jpg").apply { writeText("crop") }
        val staged=temporaryArtwork(files,cache)
        staged.forEach {it.writeText("temporary")}
        assertEquals(setOf(CROPPED_HOME),privateArtwork(files).keys)
        assertTrue(removeArtwork(files,cache,setOf(CROPPED_HOME)).isEmpty())
        assertFalse(crop.exists())
        assertTrue(staged.none {it.exists()})
        assertTrue(unrelated.exists())
    }

    @Test fun cleanupRespectsSelection(){
        val files=temp.newFolder("files")
        val cache=temp.newFolder("cache")
        listOf("photo.jpg","lock.jpg","home-crop.jpg").forEach { File(files,it).writeText("photo") }
        assertTrue(removeArtwork(files,cache,setOf(-2,CROPPED_HOME)).isEmpty())
        assertEquals(setOf(-3),privateArtwork(files).keys)
        assertTrue(removeArtwork(files,cache,setOf(-3)).isEmpty())
        assertTrue(privateArtwork(files).isEmpty())
    }
}
