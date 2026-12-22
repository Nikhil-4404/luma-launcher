package app.cineproj.luma

import androidx.compose.ui.graphics.Color

/** Keep HSV as the source while dragging. Converting through RGB on every event
 * would lose the selected hue at the white and black edges. */
internal data class Shade(val hue:Float,val saturation:Float,val value:Float){
    fun color()=Color.hsv(hue,saturation,value)
    fun at(x:Float,y:Float)=copy(saturation=x.coerceIn(0f,1f),value=1f-y.coerceIn(0f,1f))

    // Give a visible first result when the starting color is achromatic.
    fun withHue(degrees:Float)=if(saturation==0f || value==0f)
        Shade(degrees,.76f,if(value==0f)1f else value)
    else copy(hue=degrees)

    companion object {
        fun from(rgb:Int,previousHue:Float=0f):Shade{
            val r=(rgb ushr 16 and 255).toFloat()
            val g=(rgb ushr 8 and 255).toFloat()
            val b=(rgb and 255).toFloat()
            val hi=maxOf(r,g,b)
            val delta=hi-minOf(r,g,b)
            if(delta==0f)return Shade(previousHue,0f,hi/255f)
            val sector=when(hi){
                r->(g-b)/delta
                g->2f+(b-r)/delta
                else->4f+(r-g)/delta
            }
            return Shade(if(sector<0)(sector+6f)*60f else sector*60f,delta/hi,hi/255f)
        }
    }
}
