package app.cineproj.luma

import android.Manifest
import android.app.role.RoleManager
import android.provider.AlarmClock
import android.util.LruCache
import android.view.HapticFeedbackConstants
import androidx.core.graphics.drawable.toBitmap
import android.content.*
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.*
import android.os.Process
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.runtime.*
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.File
import java.net.URL
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt

// The launcher icon opens an independent preview task. Only Android's Home
// resolution should create the real Home task, including after changing defaults.
class LumaApplication : android.app.Application(){
    val options by lazy { Settings(this) }
    internal var weather by mutableStateOf<WeatherSession?>(null)
        private set
    internal fun setWeather(place:WeatherPlace?){
        require(place==null || place.valid())
        weather?.revoke()
        options.setWeather(place?.name.orEmpty(),place?.id ?: 0)
        weather=if(options.weatherEnabled)WeatherSession(options.city,options.weatherPlaceId,place) else null
    }
    val wallpaperSync by lazy { HomeWallpaperSync(this) }
    var importing by mutableStateOf(false)
    override fun onCreate(){
        super.onCreate()
        if(options.weatherEnabled)weather=WeatherSession(options.city,options.weatherPlaceId)
        // A new process has no pending editor. Sweep imports interrupted by process death.
        temporaryArtwork(filesDir,cacheDir).forEach { it.delete() }
    }
}

class PreviewActivity : MainActivity()

open class MainActivity : ComponentActivity() {
    val access=DeviceAccess(this)
    val preview get()=this is PreviewActivity
    val wallpaperSync get()=(application as LumaApplication).wallpaperSync
    internal fun setWeather(place:WeatherPlace?)=(application as LumaApplication).setWeather(place)
    // Main-thread only. Cached icons stay visible while scrubbing the alphabet.
    internal var iconResumeAt=0L
    val icons=SmallImages<String>(8){id->
        packageManager.getActivityIcon(checkNotNull(ComponentName.unflattenFromString(id))).toBitmap(96,96)
    }
    val packCatalog=PackCatalog(this)
    val packArt=SmallImages<String>(4,packCatalog::icon)
    val thumbnails=SmallImages<Int>(4){id->
        assets.open("thumbs/$id.jpg").use {android.graphics.BitmapFactory.decodeStream(it)}
    }
    internal val credits by lazy {runCatching {readCredits(this)}.getOrDefault(emptyList())}
    private val artLock=Mutex()
    private var artGeneration=0
    private val wallpaperCache=object:LruCache<String,Bitmap>(24*1024*1024) {
        override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount
    }
    fun artVersion(id:Int)=when(id){
        -3 -> settings.lockPhotoVersion
        -2 -> settings.photoVersion
        CROPPED_HOME -> settings.cropVersion
        PICKED_PHOTO -> pendingPhoto
        else -> 0
    }
    fun artKey(id:Int,version:Int)="$id:$version"
    fun cachedArt(id:Int,version:Int)=wallpaperCache.get(artKey(id,version))
    // At most one full-size decode per activity. Recheck after waiting, and
    // never put a stale or canceled photo back after eviction.
    suspend fun art(id:Int,version:Int):Bitmap? {
        val key=artKey(id,version)
        val generation=artGeneration
        return artLock.withLock {
            wallpaperCache.get(key) ?: withContext(Dispatchers.IO){
                runCatching {
                    openArtwork(id).use { android.graphics.BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }?.also {if(generation==artGeneration)wallpaperCache.put(key,it)}
        }
    }
    fun forgetArt(){
        artGeneration++
        wallpaperCache.evictAll()
    }
    fun tick() {
        val effect=when(settings.haptics){
            1 -> HapticFeedbackConstants.TEXT_HANDLE_MOVE
            2 -> HapticFeedbackConstants.CLOCK_TICK
            3 -> HapticFeedbackConstants.VIRTUAL_KEY
            else -> return
        }
        window.decorView.performHapticFeedback(effect)
    }
    lateinit var settings:Settings
    var entries by mutableStateOf<List<Entry>>(emptyList())
    var catalogError by mutableStateOf(false)
    var loaded by mutableStateOf(false)
    val currentPage=mutableStateOf(Page.HOME)
    var epoch by mutableIntStateOf(0)
    var resume by mutableIntStateOf(0)
    var defaultHome by mutableStateOf(false)
    val importing get()=(application as LumaApplication).importing
    private val updates=CatalogUpdates()
    private var catalogJob:Job?=null
    private var listening=false
    private val launcher by lazy { getSystemService(LauncherApps::class.java) }
    private val role by lazy { getSystemService(RoleManager::class.java) }
    private val homeRequest=registerForActivityResult(StartActivityForResult()) { checkHome() }
    private val calendarRequest=registerForActivityResult(RequestPermission()) {
        settings.event=it
        if(!it) message("Calendar access is off")
    }
    val photoFile get()=File(filesDir,"photo.jpg")
    val lockFile get()=File(filesDir,"lock.jpg")
    var pendingPhoto by mutableIntStateOf(0)
        private set
    private var photoGeneration=0
    fun discardPendingPhoto(){
        photoGeneration++
        if(pendingPhoto==0)return
        pendingPhoto=0
        wallpaperSync.discardPickerFile()
        forgetArt()
    }
    private val chooseImage=registerForActivityResult(OpenDocument()){uri -> importPhoto(uri,false)}
    private val chooseLock=registerForActivityResult(OpenDocument()){uri -> importPhoto(uri,true)}
    private var lockSession:LockDraft?=null
    // Verification can temporarily remove the editor from composition while picking a photo.
    internal fun lockDraft()=lockSession ?: LockDraft(this).also { draft->
        lockSession=draft
        lifecycleScope.launch {
            snapshotFlow { currentPage.value }.first { it!=Page.LOCK }
            lockSession=null
        }
    }
    private fun openPicker(launch:()->Unit){
        try {launch()}
        catch(_:ActivityNotFoundException){pickerUnavailable()}
        catch(_:SecurityException){pickerUnavailable()}
    }
    private fun pickerUnavailable(){
        pendingStyle=null
        saveSource=null
        message("File picker unavailable")
    }
    fun importLock()=openPicker{chooseLock.launch(arrayOf("image/*"))}
    private fun importPhoto(uri:Uri?,lock:Boolean){
        if(uri==null || importing || wallpaperSync.busy)return
        if(!lock && currentPage.value!=Page.WALLS)return
        val generation=photoGeneration
        val draft=if(lock)lockSession ?: return else null
        val app=application as LumaApplication
        app.importing=true
        lifecycleScope.launch {
            val result=try {
                withContext(Dispatchers.IO){runCatching {
                    require(validDocument(uri.scheme,uri.authority))
                    val input=File(cacheDir,"import-source.tmp")
                    val output=File(filesDir,"pending.jpg")
                    try{
                        checkNotNull(contentResolver.openInputStream(uri)).use { stream->
                            input.outputStream().use { stream.copyLimitedTo(it,PHOTO_BYTES) }
                        }
                        val photo=ImageDecoder.decodeBitmap(ImageDecoder.createSource(input)){decoder,info,_ ->
                            val size=info.size
                            require(info.mimeType.startsWith("image/") && !info.isAnimated)
                            require(validPhotoSize(size.width,size.height))
                            val factor=minOf(1f,3200f/maxOf(size.width,size.height))
                            decoder.setTargetSize((size.width*factor).roundToInt().coerceAtLeast(1),
                                (size.height*factor).roundToInt().coerceAtLeast(1))
                            decoder.allocator=ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB))
                        }
                        if(lock)return@runCatching photo
                        try{
                            output.outputStream().use {check(photo.compress(Bitmap.CompressFormat.JPEG,95,it))}
                        }finally{photo.recycle()}
                        check(output.renameTo(File(cacheDir,"picked.jpg")))
                        null
                    }finally{
                        input.delete()
                        output.delete()
                    }
                }}
            }finally{
                app.importing=false
                if(!lock && (generation!=photoGeneration || currentPage.value!=Page.WALLS || !isActive)){
                    wallpaperSync.discardPickerFile()
                }
            }
            if(generation!=photoGeneration){
                result.getOrNull()?.recycle()
                return@launch
            }
            result.onSuccess { photo->
                if(photo==null){
                    if(currentPage.value!=Page.WALLS)return@launch
                    forgetArt()
                    pendingPhoto=++photoGeneration
                }else if(draft!=null && draft===lockSession && currentPage.value==Page.LOCK){
                    draft.photo=photo
                    draft.options.lockArt=PENDING_LOCK
                    draft.options.resetLockCrop()
                }else photo.recycle()
            }.onFailure{message("Choose a still image up to 32 MB and 120 MP.")}
        }
    }
    private var pendingStyle:String?=null
    private val writeStyle=registerForActivityResult(CreateDocument("application/json")){uri ->
        val content=pendingStyle
        pendingStyle=null
        if(uri!=null) lifecycleScope.launch {
            if(content==null){message("Preview expired. Please save again.");return@launch}
            val ok=withContext(Dispatchers.IO){ runCatching {
                require(validDocument(uri.scheme,uri.authority))
                checkNotNull(contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use {it.write(content)}
            }.isSuccess }
            message(if(ok)"Appearance saved" else "Could not save file")
        }
    }
    internal var pendingAppearance by mutableStateOf<Map<String,Any>?>(null)
    private val readStyle=registerForActivityResult(OpenDocument()){uri ->
        if(uri!=null) lifecycleScope.launch {
            val request=epoch
            runCatching {
                val text=withContext(Dispatchers.IO){
                    require(validDocument(uri.scheme,uri.authority))
                    checkNotNull(contentResolver.openInputStream(uri)).use { s ->
                        s.readLimited(16384).decodeToString(throwOnInvalidSequence=true)
                    }
                }
                if(request!=epoch || currentPage.value!=Page.HOME)return@launch
                pendingAppearance=settings.readStyleFile(this@MainActivity,text)
                currentPage.value=Page.RESTORE
            }.onFailure { message("Choose a valid Luma appearance file") }
        }
    }
    fun backup(style:Settings){
        pendingStyle=style.export()
        openPicker{writeStyle.launch("Luma-style.json")}
    }
    fun restore()=openPicker{readStyle.launch(arrayOf("application/json","text/plain"))}
    fun importImage()=openPicker{chooseImage.launch(arrayOf("image/*"))}
    fun calendar(enable:Boolean){
        if(!enable || hasCalendar())settings.event=enable
        else calendarRequest.launch(Manifest.permission.READ_CALENDAR)
    }
    fun hasCalendar()=checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
    fun message(text:String)=Toast.makeText(this,text,Toast.LENGTH_SHORT).show()
    fun open(intent:Intent){
        runCatching { startActivity(intent) }.onFailure {message("No available app for this action")}
    }
    fun homeSettings()=open(Intent(AndroidSettings.ACTION_HOME_SETTINGS))
    fun setHome(){
        if(!defaultHome && role.isRoleAvailable(RoleManager.ROLE_HOME)){
            runCatching { homeRequest.launch(role.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
                .onFailure {open(Intent(AndroidSettings.ACTION_HOME_SETTINGS))}
        }else open(Intent(AndroidSettings.ACTION_HOME_SETTINGS))
    }
    private fun checkHome(){
        defaultHome=role.isRoleHeld(RoleManager.ROLE_HOME)
        if(defaultHome && preview && !isFinishing){
            // Let the system establish the Home task instead of leaving preview
            // underneath the next launched app.
            val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            runCatching { startActivity(intent);finish() }.onFailure { message("Press Home to open Luma") }
        }
    }
    fun openVisibleShortcut(intent:Intent):Boolean = runCatching {
        val blocked=settings.blocked.hiddenPackages()
        if(blocked.isNotEmpty()){
            val handlers=packageManager.queryIntentActivities(intent,PackageManager.MATCH_DEFAULT_ONLY)
                .map {it.activityInfo.packageName}
            val preferred=intent.resolveActivity(packageManager)?.packageName
            intent.setPackage(visibleHandler(handlers,preferred,blocked) ?: return@runCatching false)
        }
        startActivity(intent)
        true
    }.getOrDefault(false)
    fun openTime():Boolean {
        fun alarms()=openVisibleShortcut(Intent(AlarmClock.ACTION_SHOW_ALARMS))
        if(settings.timeAction==0 && alarms())return true
        val blocked=settings.blocked.hiddenPackages()
        if(settings.timeAction==3) {
            val chosen=entries.find{it.id==settings.timeTarget && it.packageName !in blocked} ?: return false
            return launchEntry(chosen)
        }
        // SET_ALARM is only queried to identify the installed clock. Never fire it.
        val candidates=listOf(AlarmClock.ACTION_SHOW_ALARMS,AlarmClock.ACTION_SET_ALARM,AlarmClock.ACTION_SHOW_TIMERS)
            .flatMap { action -> packageManager.queryIntentActivities(Intent(action),0).map { it.activityInfo.packageName } }
            .distinct()
        for(pkg in candidates){
            if(pkg in blocked)continue
            val app=entries.firstOrNull { it.packageName==pkg } ?: continue
            if(launchEntry(app))return true
        }
        return settings.timeAction!=0 && alarms()
    }

    private fun openArtwork(id:Int)=applicationContext.openWallpaper(id)
    private var saveSource:Int?=null
    private val saveImage=registerForActivityResult(CreateDocument("image/jpeg")){uri ->
        val source=saveSource
        saveSource=null
        if(uri!=null && source!=null)lifecycleScope.launch {
            val ok=withContext(Dispatchers.IO){
                runCatching {
                    require(validDocument(uri.scheme,uri.authority))
                    openArtwork(source).use { src->
                        checkNotNull(contentResolver.openOutputStream(uri,"wt")).use {src.copyTo(it)}
                    }
                }.isSuccess
            }
            message(if(ok)"Image saved" else "Could not save image")
        }
    }
    fun saveHomeImage(id:Int){
        if(id!=-2 && id!=CROPPED_HOME && id !in 0..59)return
        saveSource=id
        openPicker{saveImage.launch("Luma-Home.jpg")}
    }
    private fun launchEntry(entry:Entry):Boolean {
        val target=ComponentName.unflattenFromString(entry.id)?:return false
        val opened=runCatching { launcher.startMainActivity(target,Process.myUserHandle(),null,null) }.isSuccess
        if(opened)settings.recordLaunch(entry.id)
        return opened
    }
    fun start(entry:Entry,details:Boolean=false){
        if(entry.packageName in settings.blocked.hiddenPackages())return
        val opened=if(!details)launchEntry(entry) else runCatching {
            val target=ComponentName.unflattenFromString(entry.id)?:return
            launcher.startAppDetailsActivity(target,Process.myUserHandle(),null,null)
        }.isSuccess
        if(!opened){message("App unavailable");reload()}
    }
    fun requestUninstall(entry:Entry){
        val pkg=ComponentName.unflattenFromString(entry.id)?.packageName ?: return
        if(!entry.canUninstall || pkg==packageName)return
        runCatching {
            startActivity(Intent(Intent.ACTION_DELETE,Uri.fromParts("package",pkg,null)))
        }.onFailure {
            message("Check Android app info for removal options.")
            start(entry,details=true)
        }
    }
    private fun changed(user:UserHandle,vararg packages:String) {
        if(user!=Process.myUserHandle() || packages.isEmpty())return
        updates.changed(packages)
        scheduleCatalog()
    }
    private val callback=object:LauncherApps.Callback(){
        override fun onPackageRemoved(p:String,u:UserHandle)=changed(u,p)
        override fun onPackageAdded(p:String,u:UserHandle)=changed(u,p)
        override fun onPackageChanged(p:String,u:UserHandle)=changed(u,p)
        override fun onPackagesAvailable(p:Array<out String>,u:UserHandle,replacing:Boolean)=changed(u,*p)
        override fun onPackagesUnavailable(p:Array<out String>,u:UserHandle,replacing:Boolean)=changed(u,*p)
    }
    private fun activities(pkg:String?):List<Entry> =
        launcher.getActivityList(pkg,Process.myUserHandle()).mapNotNull { info->
            val component=info.componentName
            if(component.packageName==packageName)return@mapNotNull null
            val name=runCatching {info.label?.toString()?.trim()}.getOrNull()
            val builtIn=ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
            Entry(component.flattenToString(),name.takeUnless {it.isNullOrBlank()} ?: component.packageName,
                canUninstall=info.applicationInfo.flags and builtIn == 0)
        }
    fun reload(){
        updates.refresh()
        scheduleCatalog()
    }
    private fun scheduleCatalog(){
        if(catalogJob?.isActive==true || !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))return
        catalogJob=lifecycleScope.launch {
            while(updates.pending){
                if(!updates.urgent)delay(120)
                if(!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))break
                val slice=updates.drain(loaded && !catalogError)
                val previous=entries
                val result=withContext(Dispatchers.IO) {
                    runCatching {readCatalog(previous,slice,::activities)}.recoverCatching {error->
                        if(slice==null)throw error
                        readCatalog(previous,null,::activities)
                    }
                }
                if(loaded && (slice==null || settings.iconPack in slice)){
                    withContext(Dispatchers.IO){packCatalog.forget()}
                    packArt.invalidate {true}
                }
                if(loaded)icons.invalidate { slice==null || it.substringBefore('/') in slice }
                result.onSuccess {entries=it}
                catalogError=result.isFailure
                loaded=true
            }
        }
    }
    fun bars(hidden:Boolean,dark:Boolean){
        val controller=WindowCompat.getInsetsController(window,window.decorView)
        controller.systemBarsBehavior=if(settings.systemReveal)
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            else WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
        controller.isAppearanceLightStatusBars=dark
        controller.isAppearanceLightNavigationBars=dark
        if(hidden)controller.hide(WindowInsetsCompat.Type.statusBars())
        else controller.show(WindowInsetsCompat.Type.statusBars())
    }
    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)
        settings=(application as LumaApplication).options
        enableEdgeToEdge()
        // Allocate an alpha-capable surface once. Switching formats after attachment can
        // leave the renderer opaque when the owner selects Show phone wallpaper.
        window.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
        window.isNavigationBarContrastEnforced=false
        // API 35+ enforces edge-to-edge. Older versions may add a contrast scrim.
        if(Build.VERSION.SDK_INT<35) {
            @Suppress("DEPRECATION")
            window.isStatusBarContrastEnforced=false
        }
        if(!preview)settings.welcome=false
        if(preview && settings.welcome)currentPage.value=Page.INTRO
        listening=runCatching {launcher.registerCallback(callback)}.isSuccess
        reload()
        setContent { Luma(this) }
    }
    override fun onNewIntent(intent:Intent){
        super.onNewIntent(intent)
        discardPendingPhoto()
        // Reset navigation before invalidating access. A protected editor must
        // never prompt again just because Android delivered the Home intent.
        currentPage.value=Page.HOME
        pendingAppearance=null
        access.cancel()
        access.lock()
        setIntent(intent)
        epoch++
    }
    @Suppress("DEPRECATION")
    override fun onTrimMemory(level:Int){
        super.onTrimMemory(level)
        if(level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level>=android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND){
            icons.trim()
            packArt.trim()
            thumbnails.trim()
            forgetArt()
        }else if(level==android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN){
            thumbnails.trim()
            forgetArt()
        }
    }
    override fun onResume(){
        super.onResume()
        checkHome()
        if(loaded && (!listening || catalogError) && catalogJob?.isActive!=true)reload()
        else if(updates.pending)scheduleCatalog()
        resume++
    }
    override fun onStop(){
        discardPendingPhoto()
        access.lock()
        super.onStop()
    }
    override fun onDestroy(){
        access.cancel()
        if(listening)runCatching {launcher.unregisterCallback(callback)}
        super.onDestroy()
    }
}

private fun WeatherSession.fetch(url:String):JSONObject{
    val conn=URL(url).openConnection() as HttpsURLConnection
    conn.connectTimeout=7000;conn.readTimeout=8000
    conn.instanceFollowRedirects=false
    return withConnection(conn){
        require(conn.responseCode==200 && conn.contentLengthLong<=WEATHER_BYTES)
        conn.inputStream.use {JSONObject(String(it.readLimited(WEATHER_BYTES),Charsets.UTF_8))}
    }
}
private fun JSONObject.weatherPlace():WeatherPlace? {
    val name=optString("name").trim().take(100)
    val region=listOf("admin2","admin1","country").map {optString(it).trim().take(100)}
        .filter {it.isNotBlank() && it!=name}.distinct().joinToString(", ")
    return WeatherPlace(optInt("id"),name,region,optDouble("latitude"),optDouble("longitude"))
        .takeIf {it.valid()}
}

internal fun WeatherSession.placeById(id:Int)=
    fetch("https://geocoding-api.open-meteo.com/v1/get?id=$id").weatherPlace()

internal fun WeatherSession.findCities():List<WeatherPlace>{
    val matches=fetch("https://geocoding-api.open-meteo.com/v1/search?count=10&name="+Uri.encode(city))
        .optJSONArray("results") ?: return emptyList()
    return (0 until minOf(matches.length(),10)).mapNotNull {i->
        matches.optJSONObject(i)?.weatherPlace()
    }.distinctBy {it.id}
}

internal fun WeatherSession.forecast():Forecast{
    val point=location()
    val lat=point.latitude
    val lon=point.longitude
    val data=fetch("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon"+
        "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code,is_day"+
        "&hourly=temperature_2m,precipitation_probability,weather_code,is_day"+
        "&daily=temperature_2m_min,temperature_2m_max,weather_code,precipitation_probability_max"+
        "&timezone=auto&forecast_days=7")
    return readForecast(point.label,data)
}
