package app.cineproj.luma

import androidx.compose.animation.core.*
import androidx.compose.runtime.*

val LocalMotion=staticCompositionLocalOf { 2 }

@Stable
class DrawerReveal {
    var progress by mutableFloatStateOf(0f)
        private set
    var tracking by mutableStateOf(false)
        private set
    var releases by mutableIntStateOf(0)
        private set
    val visible by derivedStateOf {progress>0f}
    fun move(fraction:Float){
        tracking=true
        progress=fraction.coerceIn(0f,1f)
    }
    fun release(){if(tracking){tracking=false;releases++}}
    suspend fun settle(open:Boolean,motion:Int){
        if(tracking)return
        val end=if(open)1f else 0f
        if(progress==end)return
        val time=motionMs(motion,if(open)245 else 200)
        if(time==0){progress=end;return}
        val duration=(time*(.45f+.55f*kotlin.math.abs(end-progress))).toInt()
        animate(progress,end,animationSpec=tween(duration,easing=FastOutSlowInEasing)){p,_->
            if(!tracking)progress=p
        }
    }
}
