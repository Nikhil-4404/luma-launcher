package app.cineproj.luma

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val samples=listOf(55,0,10,25)
private val screens=listOf("Home","Apps","Settings")
private enum class Part(val title:String,val inherit:String?=null){
    UI("Interface & alphabet"), CLOCK("Clock","Clock design"),
    APPS("App names & favorites"), NUMBERS("Other numbers","Use text font")
}
private fun FontSet.choice(part:Part)=when(part){
    Part.UI->ui
    Part.CLOCK->clock
    Part.APPS->apps
    Part.NUMBERS->digits
}
private fun FontSet.withFace(part:Part,face:Face?)=when(part){
    Part.UI->copy(ui=face?:Face.SYSTEM)
    Part.CLOCK->copy(clock=face)
    Part.APPS->copy(apps=face?:Face.SYSTEM)
    Part.NUMBERS->copy(digits=face)
}

@Composable fun FontStudio(host:MainActivity,active:List<Entry>,cancel:()->Unit,apply:(FontSet)->Unit){
    val s=host.settings
    var saved by rememberSaveable {mutableStateOf(s.fonts().encode())}
    val draft=remember(saved){FontSet.decode(saved)}
    var screen by rememberSaveable {mutableIntStateOf(0)}
    var wall by rememberSaveable {mutableIntStateOf(s.today().takeUnless{it==-1}?:55)}
    var picker by remember {mutableStateOf<Part?>(null)}
    val accent=MaterialTheme.colorScheme.primary
    val scroll=rememberScrollState()
    val apps=remember(active,s.pins){
        (matching(active,'★',"",s.pinned)+active).distinctBy {it.id}.take(3)
    }
    Column(Modifier.padding(horizontal=18.dp,vertical=10.dp)){
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick=cancel){Icon(Icons.AutoMirrored.Filled.ArrowBack,"Discard changes")}
            Text("Font packs",fontSize=23.sp,fontWeight=FontWeight.SemiBold,
                maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            Button(onClick={apply(draft)},contentPadding=PaddingValues(horizontal=17.dp)){Text("Apply")}
        }
        BoxWithConstraints(Modifier.weight(1f)){
            val compact=maxHeight<410.dp
            @Composable fun preview(){
                Row(Modifier.fillMaxWidth().padding(top=8.dp,bottom=10.dp)
                    .clip(RoundedCornerShape(16.dp)).background(tile).padding(4.dp)){
                    screens.forEachIndexed {i,label->
                        val on=screen==i
                        Box(Modifier.weight(1f).heightIn(min=36.dp).clip(RoundedCornerShape(12.dp))
                            .background(if(on)accent else Color.Transparent)
                            .selectable(selected=on,role=Role.Tab){screen=i},
                            contentAlignment=Alignment.Center){
                            Text(label,color=if(on)ink else Color.White,fontSize=14.sp,maxLines=1)
                        }
                    }
                }
                CompositionLocalProvider(LocalFonts provides draft){
                    FontSample(host,apps,screen,wall)
                }
                Row(Modifier.fillMaxWidth().height(45.dp),verticalAlignment=Alignment.CenterVertically){
                    Text("Preview",fontSize=13.sp,color=subtle,modifier=Modifier.weight(1f))
                    (listOf(s.today()).filter{it!=-1}+samples).distinct().take(4).forEach {id->
                        Box(Modifier.size(40.dp).selectable(wall==id){wall=id}
                            .semantics{contentDescription=themes[id/5].name+" preview background"},
                            contentAlignment=Alignment.Center){
                            Box(Modifier.size(29.dp).clip(CircleShape)
                                .border(if(wall==id)2.dp else 1.dp,if(wall==id)accent else tile,CircleShape)){
                                if(id>=0)Thumb(host,id) else WallpaperPreview(host,id)
                            }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxSize()){
                if(!compact)preview()
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(bottom=15.dp)){
                    if(compact)preview()
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(draft.packName,color=accent,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
                        TextButton(onClick={saved=FontSet().encode()}){Text("Reset")}
                    }
                    packs.chunked(4).forEach { row->
                        Row(Modifier.fillMaxWidth().padding(bottom=7.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                            row.forEach { pack->
                                val on=draft.packName==pack.name
                                val shape=RoundedCornerShape(15.dp)
                                Column(Modifier.weight(1f).clip(shape).background(if(on)accent else tile)
                                    .selectable(on){saved=pack.fonts.copy(size=draft.size).encode()}
                                    .padding(horizontal=3.dp,vertical=9.dp),
                                    horizontalAlignment=Alignment.CenterHorizontally){
                                    val color=if(on)ink else Color.White
                                    Box(Modifier.height(38.dp),contentAlignment=Alignment.Center){
                                        LumaText("09",face=pack.fonts.clock!!,numbers=null,fontSize=27.sp,fit=true,maxLines=1,color=color)
                                    }
                                    LumaText(pack.name,fontSize=13.sp,maxLines=1,fit=true,color=color)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Part.entries.forEach {part->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable {picker=part}.heightIn(min=51.dp).padding(horizontal=4.dp,vertical=6.dp),
                            verticalAlignment=Alignment.CenterVertically){
                            Text(part.title,Modifier.weight(1.1f),fontSize=15.sp,lineHeight=19.sp)
                            Text(draft.choice(part)?.title ?: part.inherit.orEmpty(),Modifier.weight(1f).padding(end=5.dp),
                                color=accent,fontSize=14.sp,lineHeight=18.sp,
                                textAlign=androidx.compose.ui.text.style.TextAlign.End)
                            Icon(Icons.Default.KeyboardArrowDown,null,Modifier.size(18.dp),tint=subtle)
                        }
                    }
                    FilledTonalButton(onClick={saved=draft.unify().encode()},modifier=Modifier.fillMaxWidth()){
                        Text("Use interface font everywhere")
                    }
                    Row(Modifier.fillMaxWidth().padding(top=15.dp)){
                        Text("App name size",Modifier.weight(1f))
                        Text("${draft.size}%",color=accent)
                    }
                    Slider(value=draft.size.toFloat(),onValueChange={
                        saved=draft.copy(size=it.roundToInt()).encode()
                        screen=1
                    },valueRange=80f..130f,steps=9,modifier=Modifier.semantics{contentDescription="App name size"})
                    Note("Size is relative to your app list and favorites. Preview backgrounds stay here. Apply saves your fonts and size. Back discards edits.")
                }
            }
        }
    }
    picker?.let {part->
        ChooseFace(part,draft.choice(part),{picker=null}){face->
            saved=draft.withFace(part,face).encode()
            screen=when(part){Part.UI->2; Part.APPS->1; else->0}
            picker=null
        }
    }
}

@Composable private fun ChooseFace(part:Part,current:Face?,close:()->Unit,select:(Face?)->Unit){
    val choices=if(part.inherit!=null)listOf(null)+Face.entries else Face.entries
    val state=rememberLazyListState(initialFirstVisibleItemIndex=(choices.indexOf(current)-2).coerceAtLeast(0))
    val accent=MaterialTheme.colorScheme.primary
    AlertDialog(onDismissRequest=close,containerColor=ink,title={Text(part.title,fontSize=21.sp)},
        text={
            LazyColumn(state=state,modifier=Modifier.heightIn(max=425.dp)){
                items(choices,key={it?.id?:"inherit"}) {face->
                    val selected=face==current
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if(selected)accent.copy(.12f) else Color.Transparent)
                        .selectable(selected){select(face)}.padding(horizontal=10.dp,vertical=11.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        Column(Modifier.weight(1f)){
                            Text(face?.title?:part.inherit.orEmpty(),color=if(selected)accent else subtle,
                                fontSize=13.sp,lineHeight=17.sp)
                            if(face!=null)LumaText(when(part){
                                Part.CLOCK->"09:41"
                                Part.NUMBERS->"0123456789"
                                Part.APPS->"Calendar"
                                Part.UI->"Aa · Luma"
                            },face=face,fontSize=23.sp,color=Color.White,fit=true,maxLines=1)
                        }
                        if(selected)Icon(Icons.Default.Check,"Selected",tint=accent)
                    }
                }
            }
        },confirmButton={TextButton(onClick=close){Text("Cancel")}})
}

@Composable private fun FontSample(host:MainActivity,apps:List<Entry>,screen:Int,wall:Int){
    val s=host.settings
    val fonts=LocalFonts.current
    val now=remember{LocalDateTime.now()}
    val use24=s.hour==2 || (s.hour==0 && android.text.format.DateFormat.is24HourFormat(host))
    val time=now.format(DateTimeFormatter.ofPattern(if(use24)"HH:mm" else "h:mm"))
    Box(Modifier.fillMaxWidth().height(165.dp).clip(RoundedCornerShape(20.dp)).background(tile)){
        if(wall>=0)Thumb(host,wall) else WallpaperPreview(host,wall)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(Color.Black.copy(.29f),Color.Black.copy(if(screen==2).82f else .55f)))))
        CompositionLocalProvider(LocalContentColor provides Color.White){
            Column(Modifier.fillMaxSize().padding(horizontal=20.dp,vertical=9.dp),
                verticalArrangement=Arrangement.Center){
                when(screen){
                    0->{
                        ClockText(s.style,time,now.dayOfWeek.name.take(3),
                            (42f*s.scale/100f).coerceAtMost(64f),Color.White,Modifier.heightIn(max=94.dp))
                        val date=now.format(DateTimeFormatter.ofPattern("EEE d MMM"))
                        LumaText((if(s.style==18)"$time   " else "")+date+"    ·    24°",
                            fontSize=(.15f*s.detailScale).coerceIn(11f,22f).sp,maxLines=1,fit=true)
                    }
                    1->{
                        if(apps.isEmpty())LumaText("Calendar",face=fonts.apps,fontSize=fonts.labelSize(s.textSize).sp)
                        apps.forEach { app->
                            Row(Modifier.fillMaxWidth().height(47.dp),verticalAlignment=Alignment.CenterVertically){
                                AppArt(host,host.settings,app,29.dp)
                                LumaText(app.title,Modifier.weight(1f).padding(horizontal=12.dp),
                                    face=fonts.apps,fontSize=fonts.labelSize(s.textSize).sp,
                                    maxLines=1,overflow=TextOverflow.Ellipsis)
                                LumaText(app.initial.toString(),fontSize=15.sp)
                            }
                        }
                    }
                    else->{
                        LumaText("Customize",fontSize=23.sp,fontWeight=FontWeight.SemiBold,maxLines=1,fit=true)
                        Spacer(Modifier.height(9.dp))
                        listOf("Clock style" to "${s.scale}%","Themes" to "12","Wallpapers" to "60").forEach{(name,value)->
                            Row(Modifier.fillMaxWidth().height(30.dp),verticalAlignment=Alignment.CenterVertically){
                                LumaText(name,Modifier.weight(1f),fontSize=16.sp,maxLines=1,fit=true)
                                LumaText(value,fontSize=15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
