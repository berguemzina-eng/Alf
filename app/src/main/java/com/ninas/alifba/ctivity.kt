package com.ninas.alifba

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

val Teal = Color(0xFF0F5C63)
val Gold = Color(0xFFF4B63F)
val Rose = Color(0xFFE86A92)
val Ivory = Color(0xFFFFF8EC)
val Plum = Color(0xFF4A2C5A)
val Orange = Color(0xFFE08A2E)

class Letter(val ch: String, val word: String, val emoji: String)
class Col(val name: String, val color: Color)
class Item(val emoji: String, val title: String, val text: String)

val LETTERS = listOf(
    Letter("ا", "أسد", "🦁"), Letter("ب", "بطة", "🦆"), Letter("ت", "تفاحة", "🍎"), Letter("ث", "ثعلب", "🦊"),
    Letter("ج", "جمل", "🐪"), Letter("ح", "حصان", "🐴"), Letter("خ", "خروف", "🐑"), Letter("د", "دجاجة", "🐔"),
    Letter("ذ", "ذرة", "🌽"), Letter("ر", "ريشة", "🪶"), Letter("ز", "زرافة", "🦒"), Letter("س", "سمكة", "🐟"),
    Letter("ش", "شمس", "☀️"), Letter("ص", "صقر", "🦅"), Letter("ض", "ضفدع", "🐸"), Letter("ط", "طائرة", "✈️"),
    Letter("ظ", "ظرف", "✉️"), Letter("ع", "عنب", "🍇"), Letter("غ", "غيمة", "☁️"), Letter("ف", "فيل", "🐘"),
    Letter("ق", "قمر", "🌕"), Letter("ك", "كتاب", "📖"), Letter("ل", "ليمون", "🍋"), Letter("م", "موزة", "🍌"),
    Letter("ن", "نجمة", "⭐"), Letter("ه", "هلال", "🌙"), Letter("و", "وردة", "🌹"), Letter("ي", "يد", "✋")
)
val COLORS = listOf(
    Col("أحمر", Color(0xFFE53935)), Col("أزرق", Color(0xFF1E88E5)), Col("أخضر", Color(0xFF43A047)),
    Col("أصفر", Color(0xFFFDD835)), Col("برتقالي", Color(0xFFFB8C00)), Col("وردي", Color(0xFFEC407A)),
    Col("بنفسجي", Color(0xFF8E24AA)), Col("بني", Color(0xFF6D4C41)), Col("أسود", Color(0xFF212121)),
    Col("أبيض", Color(0xFFFFFFFF))
)
val ISLAM = listOf(
    Item("☝️", "الشهادتان", "أشهد أن لا إله إلا الله وأن محمدًا رسول الله"),
    Item("🕌", "الصلاة", "نصلّي خمس مرات في اليوم"),
    Item("🤲", "الزكاة", "نعطي الفقراء من مالنا"),
    Item("🌙", "الصوم", "نصوم في شهر رمضان"),
    Item("🕋", "الحج", "نزور الكعبة في مكة المكرمة"),
    Item("🍽️", "بسم الله", "نقولها قبل الأكل"),
    Item("😋", "الحمد لله", "نقولها بعد الأكل وعندما نفرح"),
    Item("👋", "السلام عليكم", "نحيّي بها الناس"),
    Item("🤍", "إن شاء الله", "نقولها عندما نخطّط لشيء")
)

sealed interface Screen {
    data object Home : Screen
    data object Letters : Screen
    data class Trace(val i: Int) : Screen
    data object ColorGame : Screen
    data object Islam : Screen
    data class IslamCard(val i: Int) : Screen
    data object Draw : Screen
}

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    private fun speak(t: String) {
        if (!ready) { pending = t; return }
        tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "u")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                var r = tts?.setLanguage(Locale("ar", "SA")) ?: TextToSpeech.ERROR
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    r = tts?.setLanguage(Locale("ar")) ?: TextToSpeech.ERROR
                }
                if (r < 0) {
                    runOnUiThread {
                        Toast.makeText(this, "ثبّتي صوت اللغة العربية من إعدادات الهاتف: تحويل النص إلى كلام", Toast.LENGTH_LONG).show()
                    }
                }
                tts?.setSpeechRate(0.85f)
                ready = true
                pending?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "u"); pending = null }
            }
        }
        val prefs = getSharedPreferences("alifba", Context.MODE_PRIVATE)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    App({ t -> speak(t) }, prefs)
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun App(say: (String) -> Unit, prefs: SharedPreferences) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var stars by remember { mutableIntStateOf(prefs.getInt("stars", 0)) }
    val win: () -> Unit = {
        stars += 1
        prefs.edit().putInt("stars", stars).apply()
    }
    val back: () -> Unit = {
        screen = when (screen) {
            is Screen.Trace -> Screen.Letters
            is Screen.IslamCard -> Screen.Islam
            else -> Screen.Home
        }
    }
    BackHandler(screen != Screen.Home) { back() }
    val title = when (val s = screen) {
        is Screen.Home -> "ألف باء"
        is Screen.Letters -> "الحروف"
        is Screen.Trace -> "ارسمي الحرف"
        is Screen.ColorGame -> "الألوان"
        is Screen.Islam -> "ديني الجميل"
        is Screen.IslamCard -> ISLAM[s.i].title
        is Screen.Draw -> "الرسم الحر"
    }
    Column(Modifier.fillMaxSize().background(Ivory).padding(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            if (screen != Screen.Home) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Teal).clickable { back() }, contentAlignment = Alignment.Center) {
                    Text("➜", color = Color.White, fontSize = 24.sp)
                }
            } else Spacer(Modifier.size(48.dp))
            Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text("⭐ $stars", Modifier.clip(RoundedCornerShape(20.dp)).background(Gold).padding(horizontal = 14.dp, vertical = 8.dp), fontSize = 18.sp, color = Plum)
        }
        when (val s = screen) {
            is Screen.Home -> HomeScreen(say) { screen = it }
            is Screen.Letters -> LettersScreen { screen = Screen.Trace(it) }
            is Screen.Trace -> TraceScreen(s.i, say, win) { screen = Screen.Trace(it) }
            is Screen.ColorGame -> ColorGameScreen(say, win)
            is Screen.Islam -> IslamScreen { screen = Screen.IslamCard(it) }
            is Screen.IslamCard -> IslamCardScreen(s.i, say, win) { screen = Screen.Islam }
            is Screen.Draw -> DrawScreen()
        }
    }
}

@Composable
fun Pill(text: String, color: Color = Teal, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(24.dp)).background(color).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Tile(emoji: String, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(32.dp)).background(color).clickable(onClick = onClick).padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 56.sp)
        Text(label, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HomeScreen(say: (String) -> Unit, go: (Screen) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Tile("🔤", "الحروف", Rose, Modifier.weight(1f).fillMaxHeight()) { say("الحروف"); go(Screen.Letters) }
            Tile("🎨", "الألوان", Teal, Modifier.weight(1f).fillMaxHeight()) { say("الألوان"); go(Screen.ColorGame) }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Tile("🕌", "ديني الجميل", Plum, Modifier.weight(1f).fillMaxHeight()) { say("ديني الجميل"); go(Screen.Islam) }
            Tile("✏️", "الرسم الحر", Orange, Modifier.weight(1f).fillMaxHeight()) { say("الرسم الحر"); go(Screen.Draw) }
        }
    }
}

@Composable
fun LettersScreen(open: (Int) -> Unit) {
    LazyVerticalGrid(GridCells.Fixed(4), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(LETTERS) { i, l ->
            Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(Color.White).clickable { open(i) }, contentAlignment = Alignment.Center) {
                Text(l.ch, fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Teal)
            }
        }
    }
}

class Line(val pts: List<Offset>, val color: Color)

@Composable
fun DrawPad(color: Color) {
    var lines by remember { mutableStateOf(listOf<Line>()) }
    val current by rememberUpdatedState(color)
    Canvas(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { o -> lines = lines + Line(listOf(o), current) },
                onDrag = { change, _ ->
                    change.consume()
                    val l = lines.last()
                    lines = lines.dropLast(1) + Line(l.pts + change.position, l.color)
                }
            )
        }
    ) {
        for (l in lines) {
            if (l.pts.size == 1) {
                drawCircle(l.color, 14f, l.pts[0])
            } else {
                val p = Path()
                p.moveTo(l.pts[0].x, l.pts[0].y)
                for (q in l.pts.drop(1)) p.lineTo(q.x, q.y)
                drawPath(p, l.color, style = Stroke(width = 28f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun TraceScreen(i: Int, say: (String) -> Unit, win: () -> Unit, go: (Int) -> Unit) {
    val l = LETTERS[i]
    var clear by remember(i) { mutableIntStateOf(0) }
    LaunchedEffect(i) { say("${l.ch}... ${l.word}") }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth(0.92f).aspectRatio(1f).clip(RoundedCornerShape(32.dp)).background(Color.White).border(4.dp, Gold, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(l.ch, fontSize = 240.sp, color = Color(0xFFEADFEE))
            key(clear) { DrawPad(Rose) }
        }
        Text("${l.emoji} ${l.ch} من ${l.word}", Modifier.padding(12.dp), fontSize = 28.sp, color = Plum, textAlign = TextAlign.Center)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("🔊 اسمعي") { say("${l.ch}... ${l.word}") }
            Pill("🗑️ مسح") { clear += 1 }
            Pill("✅ أحسنتِ", Rose) { win(); say("أحسنتِ"); go((i + 1) % LETTERS.size) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("السابق") { go((i + LETTERS.size - 1) % LETTERS.size) }
            Pill("التالي") { go((i + 1) % LETTERS.size) }
        }
    }
}

@Composable
fun ColorGameScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) {
        val t = COLORS.random()
        t to ((COLORS - t).shuffled().take(3) + t).shuffled()
    }
    val target = game.first
    val opts = game.second
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say("أين اللون ${target.name}") }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("أين اللون ${target.name}؟", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill("🔊 اسمعي") { say("أين اللون ${target.name}") }
        for (row in opts.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (c in row) {
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).alpha(if (c.name in wrong) 0.25f else 1f)
                            .clip(CircleShape).background(c.color).border(6.dp, Color.White, CircleShape)
                            .clickable {
                                if (c === target) {
                                    win(); say("أحسنتِ"); round += 1
                                } else {
                                    wrong = wrong + c.name; say("حاولي مرة أخرى")
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun IslamScreen(open: (Int) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(ISLAM) { i, it ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).clickable { open(i) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(it.emoji, fontSize = 40.sp)
                Text(it.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
            }
        }
    }
}

@Composable
fun IslamCardScreen(i: Int, say: (String) -> Unit, win: () -> Unit, done: () -> Unit) {
    val c = ISLAM[i]
    LaunchedEffect(i) { say("${c.title}... ${c.text}") }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c.emoji, Modifier.padding(vertical = 20.dp), fontSize = 110.sp)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.White).border(3.dp, Color(0xFF7CC6A4), RoundedCornerShape(28.dp)).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(c.title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Teal)
            Text(c.text, Modifier.padding(top = 6.dp), fontSize = 21.sp, color = Plum, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("🔊 اسمعي") { say("${c.title}... ${c.text}") }
            Pill("⭐ فهمت", Rose) { win(); done() }
        }
    }
}

@Composable
fun DrawScreen() {
    var color by remember { mutableStateOf(COLORS[5].color) }
    var clear by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(32.dp)).background(Color.White).border(4.dp, Gold, RoundedCornerShape(32.dp))) {
            key(clear) { DrawPad(color) }
        }
        for (row in COLORS.chunked(5)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in row) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(c.color).border(if (c.color == color) 5.dp else 2.dp, if (c.color == color) Plum else Color.LightGray, CircleShape).clickable { color = c.color })
                }
            }
        }
        Pill("🗑️ مسح") { clear += 1 }
    }
}
