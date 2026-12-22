package app.cineproj.luma

import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import kotlinx.coroutines.launch

// Access belongs to this activity only. Never persist a successful verification.
class DeviceAccess(private val host:MainActivity){
    private var request:CancellationSignal?=null
    var settingsOpen by mutableStateOf(false)
        private set
    var hiddenOpen by mutableStateOf(false)
        private set

    fun leaveHidden(){hiddenOpen=false}
    fun lock(){
        settingsOpen=false
        hiddenOpen=false
    }
    fun cancel(){
        val signal=request
        request=null
        signal?.cancel()
    }
    fun unlock(hidden:Boolean){
        authenticate(if(hidden)"Unlock hidden apps" else "Unlock Luma settings"){
            settingsOpen=true
            hiddenOpen=hidden
        }
    }
    fun change(hidden:Boolean,enabled:Boolean){
        val label=if(hidden)"hidden apps" else "Luma settings"
        authenticate(if(enabled)"Protect $label" else "Remove protection for $label"){
            settingsOpen=true
            if(hidden)host.settings.lockHidden=enabled else host.settings.lockSettings=enabled
        }
    }

    @Suppress("DEPRECATION")
    fun authenticate(title:String,success:()->Unit){
        if(request!=null || !host.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))return
        if(!host.getSystemService(KeyguardManager::class.java).isDeviceSecure){
            host.message("Set a screen lock in Android first, then try again.")
            return
        }
        val signal=CancellationSignal()
        request=signal
        try{
            val builder=BiometricPrompt.Builder(host).setTitle(title)
            if(Build.VERSION.SDK_INT>=30){
                builder.setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL)
            }else builder.setDeviceCredentialAllowed(true)
            builder.build().authenticate(signal,host.mainExecutor,object:BiometricPrompt.AuthenticationCallback(){
                override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                    if(request!==signal)return
                    host.lifecycleScope.launch {
                        host.lifecycle.withResumed {
                            if(request===signal && !host.isFinishing){
                                request=null
                                success()
                            }
                        }
                    }
                }
                override fun onAuthenticationError(errorCode:Int,errString:CharSequence){
                    if(request!==signal)return
                    request=null
                    if(errorCode!=BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode!=BiometricPrompt.BIOMETRIC_ERROR_CANCELED)host.message(errString.toString())
                }
            })
        }catch(_:Exception){
            request=null
            host.message("Android could not verify you. Check your screen lock and try again.")
        }
    }
}

@Composable internal fun SecureWindow(host:MainActivity,enabled:Boolean){
    DisposableEffect(host,enabled){
        val flag=WindowManager.LayoutParams.FLAG_SECURE
        if(enabled)host.window.addFlags(flag)
        onDispose {if(enabled)host.window.clearFlags(flag)}
    }
}
