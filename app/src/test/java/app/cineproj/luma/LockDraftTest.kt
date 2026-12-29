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
            assertEquals(CROPPED_HOME,lockSourceAfterCrop(CROPPED_HOME,target))
        }
    }
}
