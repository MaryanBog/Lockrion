package com.lockrion.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

private val Night = Color(0xFF080B10)
private val Panel = Color(0xFF10151C)
private val Ice = Color(0xFF45EBD1)
private val Soft = Color(0xFFA8BBD3)
private val Frame = RoundedCornerShape(15.dp)
private val Hex = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        return Outline.Generic(Path().apply {
            moveTo(w*.5f,0f); lineTo(w,h*.25f); lineTo(w,h*.75f)
            lineTo(w*.5f,h); lineTo(0f,h*.75f); lineTo(0f,h*.25f); close()
        })
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colors=darkColors(primary=Ice, background=Night, surface=Panel)) {
                Studio()
            }
        }
    }
}

@Composable
private fun Studio() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("studio",0) }
    var ru by remember { mutableStateOf(prefs.getBoolean("ru",Locale.getDefault().language=="ru")) }
    var stars by remember { mutableStateOf(prefs.getStringSet("saved",emptySet()).orEmpty().toSet()) }
    var read by remember { mutableStateOf(prefs.getStringSet("read",emptySet()).orEmpty().toSet()) }
    var page by rememberSaveable { mutableStateOf(0) }
    var detail by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    val all = remember(ru) { projects(ru) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var feed by remember { mutableStateOf(journal(false) to journal(true)) }
    var failed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var refresh by remember { mutableStateOf(0) }
    val entries = if(ru) feed.second else feed.first
    LaunchedEffect(page,refresh) {
        if(refresh==0) {
            val cached = withContext(Dispatchers.IO) {
                runCatching { parseFeed(prefs.getString("journal_cache","").orEmpty()) }.getOrNull()
            }
            if(cached!=null) feed=cached
        }
        if(page==1) {
            loading=true
            failed=false
            try {
                val (raw,parsed)=withContext(Dispatchers.IO) {
                    val raw=downloadFeed()
                    raw to parseFeed(raw)
                }
                feed=parsed
                prefs.edit().putString("journal_cache",raw).apply()
            } catch(e:CancellationException) {
                throw e
            } catch(_:Exception) {
                failed=true
            } finally {
                loading=false
            }
        }
    }
    val current = all.find { it.id==detail }
    fun t(en:String, r:String) = if (ru) r else en
    fun save(id:String) {
        stars = toggle(stars,id)
        if(stars.isEmpty()) favorites=false
        prefs.edit().putStringSet("saved",stars).apply()
    }
    fun open(url:String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))
        } catch (_:android.content.ActivityNotFoundException) {
            Toast.makeText(context,t("No compatible app found","Нет приложения для открытия ссылки"),Toast.LENGTH_LONG).show()
        }
    }
    fun mark(entry:Entry) {
        read=toggle(read,entry.key)
        prefs.edit().putStringSet("read",read).apply()
    }
    if(settings) AlertDialog(
        onDismissRequest={settings=false},
        title={Title(t("Settings","Настройки"))},
        text={
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Caption(t("LANGUAGE","ЯЗЫК"))
                listOf("English","Русский").forEachIndexed { index,language ->
                    val selected=ru==(index==1)
                    Row(Modifier.fillMaxWidth().selectable(selected,role=Role.RadioButton,onClick={
                        ru=index==1
                        prefs.edit().putBoolean("ru",ru).apply()
                    }).heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected,onClick=null,colors=RadioButtonDefaults.colors(selectedColor=Ice))
                        Spacer(Modifier.width(14.dp))
                        Text(language,color=Color.White)
                    }
                }
                Divider(color=Soft.copy(alpha=.2f))
                TextButton(
                    onClick={open("https://lockrion.com/privacy.html")},
                    modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)
                ) {
                    Text(t("Privacy Policy","Политика конфиденциальности"),
                        modifier=Modifier.weight(1f),color=Ice)
                    Spacer(Modifier.width(8.dp))
                    Text("↗",color=Ice,fontSize=18.sp)
                }
            }
        },
        confirmButton={TextButton(onClick={settings=false}) { Text(t("Done","Готово")) }}
    )
    BackHandler(enabled=detail.isNotEmpty() || page!=0 || favorites) {
        when {
            detail.isNotEmpty() -> detail=""
            page!=0 -> page=0
            else -> favorites=false
        }
    }
    val positions=listOf(rememberScrollState(),rememberScrollState(),rememberScrollState(),rememberScrollState())
    val unread=entries.count { it.key !in read }
    Column(Modifier.fillMaxSize().background(Night).honeycomb().statusBarsPadding().navigationBarsPadding(),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max=640.dp).fillMaxWidth().padding(16.dp,4.dp),
            verticalAlignment=Alignment.CenterVertically) {
            if (current!=null) {
                TextButton(onClick={detail=""}) { Text(t("← Back","← Назад")) }
            } else {
                Text("LOCKRION",fontSize=22.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=2.sp,color=Color.White)
            }
            Spacer(Modifier.weight(1f))
            if (page==0 && current==null && stars.isNotEmpty()) {
                TextButton(onClick={favorites=!favorites}) {
                    Text(if(favorites) t("All","Все") else t("★ Saved","★ Избранное"),fontSize=13.sp)
                }
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick={settings=true}) {
                Text("⚙",fontSize=26.sp,color=Ice,modifier=Modifier.semantics {
                    contentDescription=t("Settings","Настройки")
                })
            }
        }
        val scroll = if (current==null) positions[page] else key(detail) { rememberScrollState() }
        Column(Modifier.weight(1f).widthIn(max=640.dp).fillMaxWidth().verticalScroll(scroll)
            .padding(start=14.dp,end=14.dp,top=4.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            when {
                current!=null -> {
                    if(current.packageName==null) Banner()
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Emblem(current.id)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Heading(current.name)
                            Caption(if(current.packageName==null) "WINDOWS" else "ANDROID")
                        }

                    }
                    TextButton(onClick={save(current.id)}) {
                        Text(if(current.id in stars) t("★ Remove from saved","★ Убрать из избранного")
                            else t("☆ Save project","☆ В избранное"))
                    }
                    Body(current.description)
                    Button(onClick={open(current.link)},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=Frame) {
                        Text(if(current.packageName==null) t("Windows beta on itch.io ↗","Бета для Windows на itch.io ↗")
                             else t("View on Google Play ↗","Открыть в Google Play ↗"),fontWeight=FontWeight.Bold)
                    }
                    if(current.packageName==null) {
                        listOf(R.drawable.sector to t("Sector map","Карта сектора"),
                            R.drawable.battle to t("Tactical battle","Тактический бой")).forEach { (img,label) ->
                            Caption(label)
                            Image(painterResource(img),label,Modifier.fillMaxWidth().aspectRatio(16f/9).clip(Frame))
                        }
                    }
                    entries.filter { it.project==current.id }.forEach { entry ->
                        Block { Caption(entry.date); Title(entry.title); Body(entry.body) }
                    }
                }
                page==0 -> {
                    val items=visible(all,stars,favorites)
                    if(favorites) Heading(t("Saved","Избранное"))
                    if(items.isEmpty()) Body(t("Open a project and tap its star to save it here.","Открой проект и нажми на звезду, чтобы добавить его сюда."))
                    items.forEach { p ->
                        Row(Modifier.fillMaxWidth().clip(Frame)
                            .background(Brush.horizontalGradient(listOf(Color(0xFF10333E),Panel)))
                            .border(1.dp,Ice.copy(alpha=.45f),Frame).clickable { detail=p.id }
                            .padding(16.dp),verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                            Emblem(p.id,86.dp)
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Caption(if(p.packageName==null) "WINDOWS" else "ANDROID")
                                Title(p.name.uppercase())
                                Body(p.tagline)
                            }
                        }
                    }
                }
                page==1 -> {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { Heading(t("Studio journal","Дневник студии")) }
                        IconButton(enabled=!loading,onClick={refresh++}) {
                            if(loading) CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
                            else Text("↻",fontSize=26.sp,color=Ice,modifier=Modifier.semantics {
                                contentDescription=t("Refresh","Обновить")
                            })
                        }
                    }
                    if(failed) Body(t("Could not refresh. Showing offline entries.",
                        "Не удалось обновить журнал. Показаны сохранённые записи."))
                    entries.forEach { entry ->
                        val seen=entry.key in read
                        Block {
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                if(!seen) {
                                    Box(Modifier.size(9.dp).background(Ice,Hex))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Caption(all.first { it.id==entry.project }.name+"   /   "+entry.date)
                            }
                            Title(entry.title)
                            val storeUrl = "https://play.google.com/store/apps/details?id=com.hullhaven.skirmish"
                            if (entry.project == "skirmish" && entry.body.endsWith(storeUrl)) {
                                Body(entry.body.removeSuffix(storeUrl).trimEnd())
                                TextButton(onClick = { open(storeUrl) }) {
                                    Text(t("Download on Google Play ↗", "Скачать в Google Play ↗"), color = Ice)
                                }
                            } else {
                                Body(entry.body)
                            }
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Text(t("View project →","К проекту →"),color=Ice,
                                    modifier=Modifier.weight(1f).clickable {
                                        if(!seen) mark(entry)
                                        detail=entry.project
                                    }.heightIn(min=48.dp).wrapContentHeight())
                                TextButton(onClick={mark(entry)}) {
                                    Text(if(seen) t("Undo read","Не прочитано") else t("Mark read","Прочитано"),color=Soft)
                                }
                            }
                        }
                    }
                }
                page==2 -> {
                    Heading(t("Investments","Инвестиции"))
                    Column(Modifier.fillMaxWidth().clip(Frame)
                        .background(Brush.linearGradient(listOf(Color(0xFF113A3C),Panel)))
                        .border(1.dp,Ice.copy(alpha=.32f),Frame).padding(20.dp),
                        verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Caption(t("COMPANY","КОМПАНИЯ"))
                        Heading("Flexion Labs Inc.")
                        Body(t("Delaware, USA  ·  2026","Делавэр, США  ·  2026"))
                        Divider(color=Soft.copy(alpha=.2f))
                        Body(t("Delaware file number  10504612","Регистрационный номер  10504612"))
                        Body(t("Founder  ·  Maryan Bogdanov","Основатель  ·  Maryan Bogdanov"))
                    }
                    Block {
                        Title(t("Wefunder reservations","Заявки на Wefunder"))
                        Body(t("On Wefunder, you can indicate how much you might invest in Flexion Labs Inc., starting at \$100. A reservation creates no obligation or commitment of any kind.",
                            "На Wefunder можно указать, какую сумму вы готовы вложить в Flexion Labs Inc. Минимальная сумма заявки — 100 долларов США. Заявка ни к чему не обязывает."))
                        Body(t("We are not asking for money or anything else of value and will not accept it if sent. We can accept offers to buy securities or receive any payment only after we file Form C with the SEC and only through Wefunder.",
                            "Мы не запрашиваем деньги или другие ценности и не примем их, если вы их отправите. Принимать предложения о покупке ценных бумаг и оплату мы сможем только после подачи формы C в SEC и только через Wefunder."))
                        Button(onClick={open("https://wefunder.com/lockrion")},
                            modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=Frame) {
                            Text(t("View on Wefunder ↗","Открыть Wefunder ↗"),fontWeight=FontWeight.Bold)
                        }
                    }
                    Block {
                        Title(t("Share purchases","Покупка акций"))
                        Body(t("The app does not accept investment orders or payments.",
                            "Приложение не принимает заявки на инвестиции и платежи."))
                        Body(t("Buying the app supports the studio. It gives you access to the project catalog and journal, without any ownership in Flexion Labs Inc.",
                            "Покупая приложение, вы поддерживаете студию и получаете доступ к каталогу и дневнику. Покупка приложения не даёт доли в Flexion Labs Inc."))
                    }
                    Button(onClick={open("mailto:support@lockrion.com?subject=Flexion%20Labs%20Inc.%20-%20Investor%20relations")},
                        modifier=Modifier.fillMaxWidth().heightIn(min=52.dp),shape=Frame) {
                        Text(t("Ask about the company ↗","Задать вопрос о компании ↗"),fontWeight=FontWeight.Bold)
                    }
                }
                else -> {
                    Heading(t("Studio","Студия"))
                    Block {
                        Image(painterResource(R.drawable.lockrion),"Lockrion",
                            Modifier.fillMaxWidth().height(132.dp).clip(Frame).background(Color(0xFF0B0E15)),
                            contentScale=ContentScale.FillHeight)
                        Title(t("Independent development","Независимая разработка"))
                        Body(t("We make Hullhaven, a turn-based strategy game for Windows, and four Android apps. Thank you for supporting Lockrion.",
                            "Мы создаём пошаговую стратегию Hullhaven для Windows и четыре приложения для Android. Спасибо за поддержку Lockrion."))
                    }
                    Block {
                        listOf("lockrion.com" to "https://lockrion.com/",
                            "support@lockrion.com" to "mailto:support@lockrion.com?subject=Lockrion").forEach { (name,url) ->
                            Row(Modifier.fillMaxWidth().clickable { open(url) }.heightIn(min=48.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Text(name,Modifier.weight(1f),color=Color.White)
                                Text("↗",color=Ice,fontSize=20.sp)
                            }
                        }
                    }
                    Caption(t("SOCIAL MEDIA","СОЦСЕТИ"))
                    val social = listOf(
                        "YouTube" to "https://www.youtube.com/@Lockrion",
                        "TikTok" to "https://www.tiktok.com/@lockrion",
                        "Instagram" to "https://www.instagram.com/lockrion/",
                        "X (Twitter)" to "https://x.com/Lockrion",
                        "Threads" to "https://www.threads.com/@lockrion",
                        "LinkedIn" to "https://www.linkedin.com/in/maryan-bogdanov-26b627450/"
                    )
                    social.chunked(2).forEach { links ->
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            links.forEach { (label,url) ->
                                Row(Modifier.weight(1f).clip(Frame).background(Panel)
                                    .clickable { open(url) }.heightIn(min=50.dp).padding(horizontal=14.dp),
                                    verticalAlignment=Alignment.CenterVertically) {
                                    Text(label,Modifier.weight(1f),color=Color.White,fontSize=15.sp)
                                    Text("↗",color=Ice,fontSize=18.sp)
                                }
                            }
                        }
                    }
                    Body(t("Saved projects, language and reading progress stay on this device. The journal refreshes from lockrion.com when opened.",
                        "Избранное, язык и отметки о прочтении хранятся на устройстве. При открытии дневник обновляется с lockrion.com."))
                }
            }
        }
        if(current==null) {
            Divider(color=Soft.copy(alpha=.12f))
            Row(Modifier.fillMaxWidth().background(Color(0xFF080B10))) {
                listOf(t("Projects","Проекты"), t("Journal","Дневник"),
                    t("Investments","Инвестиции"),t("Studio","Студия")).forEachIndexed { i,label ->
                    val tint=if(page==i) Ice else Soft
                    Column(Modifier.weight(1f).selectable(page==i,role=Role.Tab,onClick={page=i})
                        .padding(vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box {
                            TabIcon(i,tint)
                            if(i==1 && unread>0) Box(Modifier.offset(20.dp,(-2).dp).size(8.dp).background(Ice,Hex))
                        }
                        Text(label,color=tint,fontSize=12.sp,textAlign=TextAlign.Center,
                            modifier=Modifier.padding(top=5.dp))
                    }
                }
            }
        }
    }
}

@Composable private fun Banner() {
    Image(painterResource(R.drawable.hullhaven),"Hullhaven",Modifier.fillMaxWidth().aspectRatio(16f/9).clip(Frame),contentScale=ContentScale.Crop)
}
@Composable private fun Emblem(id:String, edge:Dp=54.dp) {
    val icon=when(id) {
        "hullhaven" -> R.drawable.hullhaven_icon
        "corekit" -> R.drawable.corekit
        "cleankit" -> R.drawable.cleankit
        "onlysex" -> R.drawable.onlysex
        else -> R.drawable.skirmish
    }
    Image(painterResource(icon),null,Modifier.size(edge).clip(RoundedCornerShape(14.dp)))
}
@Composable private fun Block(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxWidth().clip(Frame).background(Panel).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(9.dp),content=content)
}
@Composable private fun Heading(s:String) { Text(s,color=Color.White,fontSize=27.sp,fontWeight=FontWeight.Bold) }
@Composable private fun Title(s:String) { Text(s,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.SemiBold) }
@Composable private fun Caption(s:String) { Text(s,color=Ice,fontSize=12.sp,letterSpacing=1.sp) }
@Composable private fun Body(s:String) { Text(s,color=Soft,fontSize=15.sp,lineHeight=22.sp) }

private fun Modifier.honeycomb() = drawBehind {
    val r = 30.dp.toPx()
    val h = r * 0.8660254f
    val mesh = Path()
    var col = 0
    var x = 0f
    while (x <= size.width + r) {
        var y = if (col % 2 == 0) 0f else -h
        while (y <= size.height + h) {
            mesh.moveTo(x-r,y)
            mesh.lineTo(x-r/2,y-h)
            mesh.lineTo(x+r/2,y-h)
            mesh.lineTo(x+r,y)
            y += 2*h
        }
        col++
        x += 1.5f*r
    }
    drawPath(mesh,Color(0xFF101922),style=androidx.compose.ui.graphics.drawscope.Stroke(0.8.dp.toPx()))
}

@Composable
private fun TabIcon(index:Int, tint:Color) {
    Canvas(Modifier.size(23.dp)) {
        val u=size.width/24f
        val pen=Stroke(width=1.8f*u,cap=StrokeCap.Round,join=StrokeJoin.Round)
        fun line(vararg points:Int) {
            val path=Path()
            path.moveTo(points[0]*u,points[1]*u)
            for(i in 2 until points.size step 2) path.lineTo(points[i]*u,points[i+1]*u)
            drawPath(path,tint,style=pen)
        }
        when(index) {
            0 -> for(x in listOf(3,14)) for(y in listOf(3,14)) {
                line(x,y,x+7,y,x+7,y+7,x,y+7,x,y)
            }
            1 -> {
                line(4,3,20,3,20,21,4,21,4,3)
                line(8,8,16,8)
                line(8,12,16,12)
                line(8,16,13,16)
            }
            2 -> {
                line(2,9,12,3,22,9,2,9)
                for(x in listOf(5,12,19)) line(x,12,x,18)
                line(2,21,22,21)
            }
            else -> {
                line(12,2,21,7,21,17,12,22,3,17,3,7,12,2)
                drawCircle(tint,3.5f*u,Offset(12*u,12*u),style=pen)
            }
        }
    }
}
