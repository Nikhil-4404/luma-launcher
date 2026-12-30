package app.cineproj.luma

import java.io.File

internal const val PENDING_LOCK=-6

internal fun rotationCanWrite(enabling:Boolean,linked:Boolean,source:String,current:String,approved:String)=
    linked && source.isNotEmpty() && source==(if(enabling)current else approved)

internal fun lockSourceAfterCrop(id:Int,target:WallpaperTarget):Int?=when(target){
    WallpaperTarget.HOME,WallpaperTarget.PRIVATE -> null
    WallpaperTarget.LOCK,WallpaperTarget.BOTH -> if(id< -1)-3 else id
}

// Preserve the editor source when a Home slot shared by an older build is about to be replaced.
internal fun lockCopy(id:Int,target:WallpaperTarget,rendered:Boolean,old:Int):Int?=when{
    target==WallpaperTarget.BOTH || target==WallpaperTarget.LOCK -> id.takeIf {it< -1 && it!=-3}
    old==CROPPED_HOME && rendered -> old
    old==-2 && id==PICKED_PHOTO -> old
    else -> null
}

internal fun temporaryArtwork(files:File,cache:File)=listOf(
    File(files,"pending.jpg"),File(files,"lock-pending.jpg"),
    File(cache,"import-source.tmp"),File(cache,"picked.jpg"),File(cache,"wallpaper-crop.jpg")
)

internal fun privateArtwork(files:File)=mapOf(
    -2 to File(files,"photo.jpg"),
    -3 to File(files,"lock.jpg"),
    CROPPED_HOME to File(files,"home-crop.jpg")
).filterValues {it.exists()}

// Only these fixed, app-private paths are eligible. Never follow a URI or an exported file.
internal fun removeArtwork(files:File,cache:File,selected:Set<Int>):Set<Int>{
    val targets=privateArtwork(files).filterKeys {it in selected}
    val remaining=targets.filterValues { !it.delete() && it.exists() }.keys.toMutableSet()
    for(temp in temporaryArtwork(files,cache)){
        if(temp.exists() && !temp.delete())remaining.add(PICKED_PHOTO)
    }
    return remaining
}
