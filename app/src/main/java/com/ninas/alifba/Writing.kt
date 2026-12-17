package com.ninas.alifba

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ================= ألعاب الكتابة: تتبّع بتحقق تلقائي =================

class Guide(val image: ImageBitmap?, val targets: List<Offset>)

// يرسم النص في صورة، ثم يأخذ منها نقاط عيّنات داخل شكل الحروف؛ وعلى الطفل أن يغطيها بالتتبّع
fun buildGuide(text: String, w: Int, h: Int): Guide {
    if (w <= 0 || h <= 0) return Guide(null, emptyList())
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = android.graphics.Color.BLACK
    AppTypeface.tf?.let { p.typeface = it }
    p.isFakeBoldText = true
    p.textAlign = Paint.Align.CENTER
    var size = h * 0.55f
    p.textSize = size
    val maxW = w * 0.88f
    val tw = p.measureText(text)
    if (tw > maxW) {
        size *= maxW / tw
        p.textSize = size
    }
    val fm = p.fontMetrics
    val y = h / 2f - (fm.ascent + fm.descent) / 2f
    c.drawText(text, w / 2f, y, p)
    val pix = IntArray(w * h)
    bmp.getPixels(pix, 0, w, 0, 0, w, h)
    val step = 10
    val t = ArrayList<Offset>()
    var yy = 0
    while (yy < h) {
        var xx = 0
        while (xx < w) {
            if ((pix[yy * w + xx] ushr 24) > 128) t.add(Offset(xx.toFloat(), yy.toFloat()))
            xx += step
        }
        yy += step
    }
    return Guide(bmp.asImageBitmap(), t)
}

const val TRACE_PASS = 0.75f

@Composable
fun TracePad(text: String, onProgress: (Float) -> Unit, onDone: () -> Unit) {
    var box by remember { mutableStateOf(IntSize.Zero) }
    val guide = remember(text, box) { buildGuide(text, box.width, box.height) }
    val covered = remember(guide) { BooleanArray(guide.targets.size) }
    var count by remember(guide) { mutableIntStateOf(0) }
    var lines by remember(guide) { mutableStateOf(listOf<Line>()) }
    var fired by remember(guide) { mutableStateOf(false) }
    val r2 = 34f * 34f
    var padFocused by remember { mutableStateOf(false) }
    var pen by remember { mutableStateOf(false) }
    val padFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    // التلفاز: التركيز على اللوحة تلقائيًا ليرسم الريموت مباشرة (OK ثم الأسهم)
    LaunchedEffect(Unit) {
        if (UiPrefs.tv) { kotlinx.coroutines.delay(1000); runCatching { padFocus.requestFocus() } }
    }
    var penDown by remember { mutableStateOf(false) }
    var cur by remember { mutableStateOf<Offset?>(null) }

    fun mark(p: Offset) {
        var added = 0
        for (k in guide.targets.indices) {
            if (!covered[k]) {
                val d = guide.targets[k] - p
                if (d.x * d.x + d.y * d.y <= r2) {
                    covered[k] = true
                    added += 1
                }
            }
        }
        if (added > 0) {
            count += added
            val frac = count.toFloat() / guide.targets.size.coerceAtLeast(1)
            onProgress(frac)
            if (!fired && frac >= TRACE_PASS) {
                fired = true
                onDone()
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Canvas(
        Modifier.fillMaxSize().onSizeChanged { box = it }
            .penKeys(pen, onToggle = { pen = !pen; penDown = false }) { dx, dy ->
                val c0 = cur ?: Offset(box.width / 2f, box.height / 2f)
                val c = Offset((c0.x + dx).coerceIn(0f, box.width.toFloat()), (c0.y + dy).coerceIn(0f, box.height.toFloat()))
                if (!penDown || lines.isEmpty()) {
                    lines = lines + Line(listOf(c), Rose)
                    penDown = true
                } else {
                    val l = lines.last()
                    lines = lines.dropLast(1) + Line(l.pts + c, l.color)
                }
                cur = c
                mark(c)
            }
            .onFocusChanged { padFocused = it.isFocused; if (!it.isFocused) pen = false }
            .focusRequester(padFocus)
            .focusable()
            .pointerInput(guide) {
            detectDragGestures(
                onDragStart = { o ->
                    lines = lines + Line(listOf(o), Rose)
                    mark(o)
                },
                onDrag = { change, _ ->
                    change.consume()
                    val l = lines.last()
                    lines = lines.dropLast(1) + Line(l.pts + change.position, l.color)
                    mark(change.position)
                }
            )
        }
    ) {
        guide.image?.let { drawImage(it, colorFilter = ColorFilter.tint(Color(0xFFEADFEE))) }
        val shown = count
        if (shown >= 0) {
            for (k in covered.indices) {
                if (covered[k]) drawCircle(Green.copy(alpha = 0.55f), 9f, guide.targets[k])
            }
        }
        for (l in lines) {
            if (l.pts.size == 1) {
                drawCircle(l.color, 14f, l.pts[0])
            } else {
                val path = Path()
                path.moveTo(l.pts[0].x, l.pts[0].y)
                for (q in l.pts.drop(1)) path.lineTo(q.x, q.y)
                drawPath(path, l.color, style = Stroke(width = 28f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        if (padFocused) drawRect(Gold, style = Stroke(6f))
        if (pen) {
            val cc = cur ?: Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color.White, 20f, cc)
            drawCircle(Gold, 20f, cc, style = Stroke(5f))
        }
    }
    if (UiPrefs.tv) {
        Text(
            if (pen) "الأسهم تكتب، وزر OK يوقف القلم" else "اضغط OK ثم حرّك الأسهم لتكتب",
            Modifier.align(Alignment.BottomCenter).padding(8.dp), fontSize = 16.sp, color = Muted, textAlign = TextAlign.Center
        )
    }
    }
}

// إطار مشترك لشاشات التتبّع
@Composable
private fun TraceFrame(
    header: @Composable () -> Unit,
    text: String,
    round: Int,
    listen: () -> Unit,
    skip: () -> Unit,
    onDone: () -> Unit
) {
    var clear by remember(round) { mutableIntStateOf(0) }
    var progress by remember(round, clear) { mutableFloatStateOf(0f) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        header()
        ProgressBar((progress / TRACE_PASS).coerceIn(0f, 1f), Green)
        Box(
            Modifier.fillMaxWidth().weight(1f).glass(32.dp).border(4.dp, Gold, RoundedCornerShape(32.dp))
        ) {
            key(round, clear) {
                TracePad(text, onProgress = { progress = it }, onDone = onDone)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(listenLabel(), onClick = listen)
            Pill("🗑️ مسح") { clear += 1 }
            Pill("⏭ التَّالِي", Slate, skip)
        }
    }
}

@Composable
fun TraceWordScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val w = remember(round) {
        val range = when (Difficulty.level) {
            1 -> 2..3
            2 -> 3..5
            else -> 4..8
        }
        val pool = ALL_WORDS.filter { val p = plainArabic(it.name); p.length in range && !p.contains(' ') }
        pool.ifEmpty { ALL_WORDS.filter { !it.name.contains(' ') } }.random()
    }
    LaunchedEffect(round) { say(w.name) }
    TraceFrame(
        header = { Bouncy(w.emoji, 80) },
        text = plainArabic(w.name),
        round = round,
        listen = { say(w.name) },
        skip = { round += 1 }
    ) {
        Difficulty.right()
        win()
        say("${w.name}. ${praise()}")
        round += 1
    }
}

@Composable
fun TraceNumberScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val n = remember(round) { (1..10).random() }
    val word = NUMS[n - 1].word
    LaunchedEffect(round) { say(word) }
    TraceFrame(
        header = {
            Text("⭐".repeat(n), fontSize = if (n > 6) 26.sp else 34.sp, textAlign = TextAlign.Center)
        },
        text = east(n),
        round = round,
        listen = { say(word) },
        skip = { round += 1 }
    ) {
        win()
        say("$word. ${praise()}")
        round += 1
    }
}

@Composable
fun TraceHarakaScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val t = remember(round) {
        val marks = listOf("\u064E", "\u0650", "\u064F")
        HLETTERS.random().toString() + marks.random()
    }
    LaunchedEffect(round) { say(t) }
    TraceFrame(
        header = { Text("اكْتُبِ الحَرْفَ مَعَ حَرَكَتِه", fontSize = 24.sp, color = Plum, textAlign = TextAlign.Center) },
        text = t,
        round = round,
        listen = { say(t) },
        skip = { round += 1 }
    ) {
        win()
        say(praise())
        round += 1
    }
}

// ================= أكمل الكلمة: الحرف الناقص =================
@Composable
fun MissingLetterScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val q = remember(round) {
        val pool = ALL_WORDS.filter { val p = plainArabic(it.name); p.length in 3..6 && !p.contains(' ') }
        val w = pool.ifEmpty { ALL_WORDS }.random()
        val p = plainArabic(w.name)
        val h = p.indices.random()
        val ans = p[h].toString()
        val opts = (LETTERS.map { it.ch }.filter { it != ans }.shuffled().take(2) + ans).shuffled()
        Triple(w, p to h, opts)
    }
    val w = q.first
    val plain = q.second.first
    val hole = q.second.second
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say(w.name) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
        Bouncy(w.emoji, 90)
        Text("أَيُّ حَرْفٍ نَاقِص؟", fontSize = 26.sp, color = Plum)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (k in plain.indices) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (k == hole) Gold else Color.White).border(3.dp, Gold, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (k == hole) "؟" else plain[k].toString(), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Plum)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (l in q.third) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (l in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Rose)
                        .border(if (wrong.size >= 2 && l == plain[hole].toString()) 7.dp else 0.dp, Green, RoundedCornerShape(24.dp))
                        .bounceClick {
                            if (l == plain[hole].toString()) {
                                win()
                                say("${w.name}. ${praise()}")
                                round += 1
                            } else {
                                wrong = wrong + l
                                say(retry())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(l, fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        Pill(listenLabel()) { say(w.name) }
    }
}

// ================= الإملاء: اسمع واختر الكلمة المكتوبة الصحيحة =================
@Composable
fun DictationScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val g = remember(round) {
        val pool = ALL_WORDS.filter { !it.name.contains(' ') }
        val t = pool.random()
        val others = pool.filter { it.emoji != t.emoji }.shuffled().take(2)
        t to (others + t).shuffled()
    }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say(g.first.name) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
        Text("اسْمَعْ ثُمَّ اخْتَرِ الكَلِمَةَ الصَّحِيحَة", fontSize = 24.sp, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(g.first.name) }
        for (w in g.second) {
            val txt = plainArabic(w.name)
            Box(
                Modifier.fillMaxWidth().alpha(if (txt in wrong) 0.25f else 1f).glass(24.dp)
                    .border(if (wrong.size >= 2 && w.emoji == g.first.emoji) 6.dp else 0.dp, Green, RoundedCornerShape(24.dp))
                    .bounceClick {
                        if (w.emoji == g.first.emoji) {
                            win()
                            say("${g.first.name}. ${praise()}")
                            round += 1
                        } else {
                            wrong = wrong + txt
                            say(retry())
                        }
                    }.padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(txt, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = Teal)
            }
        }
    }
}
