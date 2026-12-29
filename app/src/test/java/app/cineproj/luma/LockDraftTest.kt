package app.cineproj.luma

import org.junit.Assert.*
import org.junit.Test

class LockDraftTest {
    @Test fun onlyLockDestinationsCommitTheDraftSource(){
        assertNull(lockSourceAfterCrop(PENDING_LOCK,WallpaperTarget.HOME))
        assertNull(lockSourceAfterCrop(PENDING_LOCK,WallpaperTarget.PRIVATE))
        for(target in listOf(WallpaperTarget.LOCK,WallpaperTarget.BOTH)){
            assertEquals(-3,lockSourceAfterCrop(PENDING_LOCK,target))
            assertEquals(AUTUMN_WALL,lockSourceAfterCrop(AUTUMN_WALL,target))
            assertEquals(-3,lockSourceAfterCrop(CROPPED_HOME,target))
            assertEquals(PICKED_PHOTO,lockCopy(PICKED_PHOTO,target,true,12))
            assertEquals(-2,lockCopy(-2,target,false,12))
            assertNull(lockCopy(-3,target,true,12))
        }
    }

    @Test fun replacingAnOlderSharedSourceKeepsLockIndependent(){
        assertEquals(-2,lockCopy(PICKED_PHOTO,WallpaperTarget.HOME,false,-2))
        assertEquals(CROPPED_HOME,lockCopy(55,WallpaperTarget.PRIVATE,true,CROPPED_HOME))
        assertNull(lockCopy(55,WallpaperTarget.HOME,false,-2))
    }
}
