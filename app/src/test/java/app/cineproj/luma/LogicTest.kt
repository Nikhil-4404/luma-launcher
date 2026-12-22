package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    private val apps=listOf(Entry("a","Éclair"),Entry("b","Mail"),Entry("c","Music"),Entry("d","1Password"))
    @Test fun titleAndIndex(){
        val list=visibleApps(apps,setOf("b"),mapOf("c" to "Áudio"))
        assertEquals(listOf('#','A','E'),list.map{it.initial})
        assertTrue(matching(list,'?',"mail",listOf()).isEmpty())
        assertEquals("c",matching(list,'A',"",listOf()).single().id)
    }
    @Test fun searchAndPins(){
        assertEquals("a",matching(apps,'?',"écl",emptyList()).single().id)
        assertEquals(listOf("c","b"),matching(apps,'★',"",listOf("missing","c","b")).map{it.id})
        assertEquals(2,matching(apps,'M',"",emptyList()).size)
    }
    @Test fun importedPositionsAreSafe(){
        assertEquals(0f,restoredPosition(-1.0))
        assertEquals(.25f,restoredPosition(.25))
        assertEquals(1f,restoredPosition(2.0))
        assertThrows(IllegalArgumentException::class.java) { restoredPosition(Double.NaN) }
        assertThrows(IllegalArgumentException::class.java) { restoredPosition(Double.POSITIVE_INFINITY) }
    }
    @Test fun geometry(){
        assertEquals(10,placed(0f,400,70,10,54))
        assertEquals(276,placed(1f,400,70,10,54))
        assertEquals(320,placed(1f,400,70,10,10))
        assertEquals(10,placed(.5f,60,65,10,10))
        assertEquals(.7f,moved(.7f,8f,0))
        assertEquals(1f,moved(.7f,200f,100))
        assertEquals(0f,moved(.4f,-200f,100))
    }
    @Test fun alphabetBounds(){
        assertEquals(0,indexOfTouch(-10f,520,26))
        assertEquals(25,indexOfTouch(538f,520,26))
        assertEquals(13,indexOfTouch(260f,520,26))
    }
    @Test fun favoritesAndLettersShareOneList(){
        val visible=visibleApps(apps,setOf("c"),mapOf("b" to "Zoo"))
        val book=AppDirectory(visible,listOf("a","c","removed"))
        assertEquals(listOf('★','E','Z','#','?'),book.letters)
        assertEquals(listOf("a","a","b","d"),book.rows.mapNotNull { it.app?.id })
        assertEquals(book.rows.size,book.rows.map { it.id }.distinct().size)
        book.positions.forEach { (letter,start)->
            assertEquals(letter,book.rows[start].group)
            assertNull(book.rows[start].app)
            assertNotNull(book.rows[start+1].app)
        }
    }
    @Test fun emptyFavoritesDoNotBlockApps(){
        val directory=AppDirectory(apps,emptyList())
        assertTrue(directory.rows[1].hint)
        assertEquals('E',directory.rows[2].group)
        assertEquals(listOf('★','?'),AppDirectory(emptyList(),emptyList()).letters)
    }
    @Test fun nineSafeAnchors(){
        assertEquals(9,(0..8).map(::anchor).distinct().size)
        assertEquals(0f to 0f,anchor(0))
        assertEquals(.5f to .5f,anchor(4))
        assertEquals(1f to 1f,anchor(8))
        assertThrows(IllegalArgumentException::class.java){anchor(9)}
    }
    @Test fun largeDirectory(){
        val titles=List(300){ Entry(it.toString(),"App $it") }
        val sections=AppDirectory(titles, listOf("3","6"))
        assertEquals(304,sections.rows.size)
        assertEquals("299",matching(titles,'?',"app 299",emptyList()).single().id)
    }
    @Test fun openingOffsetIsScrollable(){
        val list=AppDirectory(visibleApps(apps,emptySet(),emptyMap()),emptyList(),false)
        assertEquals('E',list.at(0))
        assertEquals('E',list.at(1))
        assertEquals(0,list.jump('★'))
        assertEquals('M', list.at(list.jump('M')))
        assertEquals('#', list.at(list.jump('#')))
        val withPins=AppDirectory(apps,listOf("a"),false)
        assertEquals('★',withPins.at(0))
        assertEquals('E',withPins.at(withPins.jump('E')))
    }
    @Test fun cropCoversLockScreen(){
        for((w,h) in listOf(1440 to 3200,3000 to 600,500 to 1600,900 to 900)){
            for(zoom in listOf(100,125,200))for(p in listOf(0,50,100)){
                val r=coverCrop(w,h,1080,2400,zoom,p,p)
                assertTrue(r.x<=.01f && r.y<=.01f)
                assertTrue(r.x+r.width>=1079.99f && r.y+r.height>=2399.99f)
            }
        }
        assertThrows(IllegalArgumentException::class.java){coverCrop(0,40,100,200,100,50,50)}
    }
    @Test fun retiredShortcutGesturesBecomeOff(){
        for(default in 0..3){
            for(action in 0..3)assertEquals(action,validGesture(action,default))
            assertEquals(3,validGesture(4,default))
        }
        for(action in listOf(5,6,7,-1,8,Int.MIN_VALUE,Int.MAX_VALUE))assertEquals(1,validGesture(action,1))
    }
    @Test fun wallpaperReceiptMustMatchSelectedDestination(){
        assertTrue(wallpaperConfirmed(WallpaperTarget.HOME,7,7,2))
        assertTrue(wallpaperConfirmed(WallpaperTarget.LOCK,7,2,7))
        assertFalse(wallpaperConfirmed(WallpaperTarget.LOCK,7,7,2))
        assertTrue(wallpaperConfirmed(WallpaperTarget.BOTH,7,7,-1))
        assertTrue(wallpaperConfirmed(WallpaperTarget.BOTH,7,7,7))
        assertFalse(wallpaperConfirmed(WallpaperTarget.BOTH,7,7,4))
        assertFalse(wallpaperConfirmed(WallpaperTarget.BOTH,7,7,null))
        assertFalse(wallpaperConfirmed(WallpaperTarget.BOTH,0,0,-1))
        assertFalse(wallpaperConfirmed(WallpaperTarget.PRIVATE,7,7,7))
    }
    @Test fun privateImageSelectionResumesAfterRotation(){
        for(image in listOf(-2,-1,0,55,59)){
            assertEquals(5,wallpaperIndex(image,true,3,setOf("5")))
            assertEquals(image,wallpaperIndex(image,false,4,setOf("5")))
        }
    }
    @Test fun dragTracksDistanceAndReleaseDirection(){
        assertEquals(0f,drawerFraction(-3f,100f))
        assertEquals(.4f,drawerFraction(40f,100f))
        assertEquals(1f,drawerFraction(400f,100f))
        assertFalse(shouldOpen(8f,1100f))
        assertTrue(shouldOpen(21f,790f))
        assertFalse(shouldOpen(40f,0f))
        assertTrue(shouldOpen(43f,0f))
        assertFalse(shouldOpen(84f,-700f))
    }
    @Test fun motionDurationsAreOrdered(){
        assertEquals(listOf(0,70,100,140),(0..3).map{motionMs(it,100)})
        assertEquals(100,motionMs(21,100))
    }
    @Test fun obsoleteArtworkDoesNotSelectUnrelatedPhotos(){
        for(i in 0..59)assertEquals(55,compatibleWall(i,1))
        for(i in 0..11)assertEquals(11,compatibleTheme(i,1))
        assertEquals(-2,compatibleWall(-2,1))
        assertEquals(-3,compatibleWall(-3,1,true))
        assertEquals(-1,compatibleWall(-1,1))
        assertEquals("55",compatibleStars("5|55|58|42|55",1))
        assertEquals("",compatibleStars("8|14",1))
    }
    @Test fun currentPhotoSettingsRoundTrip(){
        for(i in 0..59)assertEquals(i,compatibleWall(i,PHOTO_CATALOG))
        for(i in 0..11)assertEquals(i,compatibleTheme(i,PHOTO_CATALOG))
        assertEquals("7|12|55",compatibleStars("7|12|55|55|60|-1|bad",PHOTO_CATALOG))
        assertEquals(55,compatibleWall(60,PHOTO_CATALOG))
        assertEquals(55,compatibleWall(4,99))
    }
    @Test fun rotation(){
        val saved=setOf("3","1","75","bogus")
        assertEquals(-1,wallpaperIndex(-1,false,4,saved))
        assertEquals(1,wallpaperIndex(-1,true,4,saved))
        assertEquals(3,wallpaperIndex(-1,true,5,saved))
        assertEquals(0,wallpaperIndex(-1,true,60,emptySet()))
    }
}
