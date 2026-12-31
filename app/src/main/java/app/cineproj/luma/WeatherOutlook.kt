package app.cineproj.luma

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter

private val rainColor=Color(0xff97d5ff)
private fun Int?.reading(unit:String)=this?.let {"$it$unit"} ?: "—"

@Composable private fun ConditionIcon(condition:WeatherCondition?){
    if(condition==null)Spacer(Modifier.size(24.dp))
    else Glyph(condition.glyph,Modifier.size(24.dp).semantics {contentDescription=condition.label},
        if(condition==WeatherCondition.SUN)Color(0xffffd48d) else Color.White)
}

// Credit links never include the selected city or coordinates.
internal enum class WeatherCredit(val caption:String,val label:String,val url:String){
    FORECAST("Weather","Open-Meteo","https://open-meteo.com/"),
    PLACES("Places","GeoNames","https://www.geonames.org/"),
    LICENSE("Licence","CC BY 4.0","https://creativecommons.org/licenses/by/4.0/")
}

@Composable internal fun WeatherLink(host:MainActivity,credit:WeatherCredit,
    homeStyle:TextStyle?=null,editing:Boolean=false){
    val action=if(editing)Modifier else Modifier.clickable(
        role=Role.Button,onClickLabel="Open "+credit.label+" in browser"){
        host.open(Intent(Intent.ACTION_VIEW,Uri.parse(credit.url)))
    }
    Column(action.padding(vertical=if(homeStyle==null)9.dp else 4.dp)){
        if(homeStyle==null)LumaText(credit.caption,color=subtle,fontSize=12.sp)
        LumaText(credit.label+if(editing)"" else " ↗",
            style=homeStyle ?: TextStyle(color=MaterialTheme.colorScheme.primary),
            face=Face.GOOGLE,numbers=null,fontWeight=FontWeight.Medium,
            fontSize=if(homeStyle==null)14.sp else 12.sp,maxLines=1,fit=true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun WeatherCredits(host:MainActivity){
    Column(Modifier.fillMaxWidth().padding(top=10.dp)){
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(20.dp)){
            WeatherCredit.entries.forEach {WeatherLink(host,it)}
        }
        LumaText("Readings are rounded. Icons represent weather codes. Times are local to the city.",
            color=subtle,fontSize=13.sp,lineHeight=18.sp)
    }
}

@Composable internal fun WeatherOutlook(host:MainActivity,forecast:Forecast){
    val accent=MaterialTheme.colorScheme.primary
    val fahrenheit=host.settings.fahrenheit
    val mph=host.settings.windMph
    val unit=if(fahrenheit)"°F" else "°C"
    fun Double?.temperature()=this?.let {displayTemperature(it,fahrenheit)}.reading("°")
    val wind=forecast.wind?.let {displayWind(it,mph)}.reading(if(mph)" mph" else " km/h")
    val time=DateTimeFormatter.ofPattern("HH:mm")
    val day=DateTimeFormatter.ofPattern("EEE d")
    Column(Modifier.fillMaxWidth().padding(top=12.dp)
        .background(Brush.linearGradient(listOf(accent.copy(alpha=.18f),tile)),RoundedCornerShape(22.dp))
        .padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        LumaText(forecast.city,fontWeight=FontWeight.SemiBold,fontSize=19.sp)
        if(forecast.stale)LumaText("Last known conditions · Refresh failed. Luma will retry when visible.",
            color=accent,fontSize=14.sp)
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            LumaText("${displayTemperature(forecast.degrees,fahrenheit)}$unit",Modifier.weight(1f),fontSize=38.sp,fit=true,maxLines=1)
            forecast.condition?.let {
                ConditionIcon(it)
                LumaText(it.label,Modifier.weight(1f),fontSize=15.sp)
            }
        }
        HorizontalDivider(color=Color.White.copy(alpha=.14f))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            LumaText("Humidity  ${forecast.humidity.reading("%")}",Modifier.weight(1f),fontSize=14.sp)
            LumaText("Wind  $wind",Modifier.weight(1f),fontSize=14.sp)
        }
        forecast.observed?.let {
            LumaText("Observed ${it.format(day)} · ${it.format(time)} local time",color=subtle,fontSize=13.sp)
        }
        forecast.refreshed?.let {
            LumaText("Last refreshed ${it.format(time)} local time",color=subtle,fontSize=13.sp)
        }
    }
    WeatherCredits(host)
    Group(if(forecast.stale)"Hourly forecast" else "Next 24 hours")
    Note("Percentages show the chance of rain or snow.")
    key(forecast.city,forecast.observed){
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            items(forecast.hours){hour->
                Column(Modifier.background(tile,RoundedCornerShape(16.dp)).widthIn(min=76.dp)
                    .padding(horizontal=10.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(6.dp)){
                    LumaText(time.format(hour.time),color=subtle,fontSize=13.sp)
                    ConditionIcon(hour.condition)
                    LumaText(hour.degrees.temperature(),fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                    LumaText(hour.probability.reading("%"),color=rainColor,fontSize=13.sp)
                }
            }
        }
    }
    Group("7-day forecast")
    Column(Modifier.fillMaxWidth().background(tile,RoundedCornerShape(20.dp)).padding(horizontal=14.dp,vertical=6.dp)){
        forecast.days.forEachIndexed {i,item->
            if(i>0)HorizontalDivider(color=Color.White.copy(alpha=.08f))
            Row(Modifier.fillMaxWidth().heightIn(min=46.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(6.dp)){
                LumaText(if(i==0)"Today" else item.date.format(day),Modifier.weight(1.5f),fontSize=15.sp,fit=true,maxLines=1)
                ConditionIcon(item.condition)
                LumaText(item.probability.reading("%"),Modifier.weight(1f),color=rainColor,
                    fontSize=14.sp,textAlign=TextAlign.End,fit=true,maxLines=1)
                LumaText(item.low.temperature(),Modifier.weight(1f),color=subtle,
                    fontSize=15.sp,textAlign=TextAlign.End,fit=true,maxLines=1)
                LumaText(item.high.temperature(),Modifier.weight(1f),fontWeight=FontWeight.SemiBold,
                    fontSize=15.sp,textAlign=TextAlign.End,fit=true,maxLines=1)
            }
        }
    }
    Row(verticalAlignment=Alignment.CenterVertically){
        LumaText("Daily chance · Low / High in $unit",Modifier.weight(1f),color=subtle,fontSize=13.sp)
        WeatherLink(host,WeatherCredit.FORECAST)
    }
}
