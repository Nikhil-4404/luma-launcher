package app.cineproj.luma

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import kotlin.math.roundToInt
import kotlin.math.sqrt

val LocalMotion=staticCompositionLocalOf { 2 }

internal fun settleDuration(motion:Int,open:Boolean,distance:Float)=
    (motionMs(motion,if(open)245 else 200)*sqrt(distance.coerceIn(0f,1f))).roundToInt()

@Stable
class DrawerReveal {
    var progress by mutableFloatStateOf(0f)
        private set
    var tracking by mutableStateOf(false)
        private set
    var releases by mutableIntStateOf(0)
        private set
    val visible by derivedStateOf {progress>0f}
    var pull=0f
        private set
    private var origin=0f

    // A downward pull can interrupt an opening animation partway through.
    fun pullBy(delta:Float,travel:Float):Float{
        if(pull==0f){
            if(delta<=0f)return 0f
            origin=progress
        }
        val consumed=maxOf(delta,-pull)
        pull=(pull+consumed).coerceAtMost(travel)
        move(origin-drawerFraction(pull,travel))
        if(pull==0f)release()
        return consumed
    }
    fun move(fraction:Float){
        tracking=true
        progress=fraction.coerceIn(0f,1f)
    }
    fun release(){
        pull=0f
        if(tracking){tracking=false;releases++}
    }
    suspend fun settle(open:Boolean,motion:Int){
        if(tracking)return
        val end=if(open)1f else 0f
        if(progress==end)return
        val duration=settleDuration(motion,open,kotlin.math.abs(end-progress))
        if(duration==0){progress=end;return}
        val easing=if(progress==0f || progress==1f)FastOutSlowInEasing else LinearOutSlowInEasing
        val release=releases
        animate(progress,end,animationSpec=tween(duration,easing=easing)){p,_->
            if(!tracking && release==releases)progress=p
        }
    }
}
