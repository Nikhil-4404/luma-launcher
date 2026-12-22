package app.cineproj.luma

// Accessed on the main thread. Draining one batch leaves events arriving during
// the background lookup queued for the next pass.
class CatalogUpdates {
    private val packages=linkedSetOf<String>()
    private var full=false
    val pending get()=full || packages.isNotEmpty()
    val urgent get()=full

    fun refresh(){full=true}
    fun changed(names:Array<out String>){packages.addAll(names)}
    fun drain(hasCatalog:Boolean):Set<String>? {
        check(pending)
        val slice=if(full || !hasCatalog || packages.size>8)null else packages.toSet()
        full=false
        packages.clear()
        return slice
    }
}
