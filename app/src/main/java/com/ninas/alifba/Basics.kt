package com.ninas.alifba

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LettersScreen(open: (Int) -> Unit) {
    MLazyGrid(GridCells.Fixed(UiPrefs.cols(4)), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), memKey = "letters") {
        itemsIndexed(LETTERS) { i, l ->
            Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(Color.White).focusClick { open(i) }, contentAlignment = Alignment.Center) {
                Text(l.ch, fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Teal)
            }
        }
    }
}

class Line(val pts: List<Offset>, val color: Color)

@Composable
fun DrawPad(color: Color) {
    var lines by remember { mutableStateOf(listOf<Line>()) }
    val current by rememberUpdatedState(color)
    var size0 by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    var padFocused by remember { mutableStateOf(false) }
    var pen by remember { mutableStateOf(false) }
    val padFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    // التلفاز: التركيز على اللوحة تلقائيًا ليرسم الريموت مباشرة (OK ثم الأسهم)
    LaunchedEffect(Unit) {
        if (UiPrefs.tv) { kotlinx.coroutines.delay(1000); runCatching { padFocus.requestFocus() } }
    }
    var penDown by remember { mutableStateOf(false) }
    var cur by remember { mutableStateOf<Offset?>(null) }
    Box(Modifier.fillMaxSize()) {
    Canvas(
        Modifier.fillMaxSize().onSizeChanged { size0 = it }
            .penKeys(pen, onToggle = { pen = !pen; penDown = false }) { dx, dy ->
                val c0 = cur ?: Offset(size0.width / 2f, size0.height / 2f)
                val c = Offset((c0.x + dx).coerceIn(0f, size0.width.toFloat()), (c0.y + dy).coerceIn(0f, size0.height.toFloat()))
                if (!penDown || lines.isEmpty()) {
                    lines = lines + Line(listOf(c), current)
                    penDown = true
                } else {
                    val l = lines.last()
                    lines = lines.dropLast(1) + Line(l.pts + c, l.color)
                }
                cur = c
            }
            .onFocusChanged { padFocused = it.isFocused; if (!it.isFocused) pen = false }
            .focusRequester(padFocus)
            .focusable()
            .pointerInput(Unit) {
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
        if (padFocused) drawRect(Gold, style = Stroke(6f))
        if (pen) {
            val cc = cur ?: Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color.White, 20f, cc)
            drawCircle(current, 14f, cc)
            drawCircle(Gold, 20f, cc, style = Stroke(5f))
        }
    }
    if (UiPrefs.tv) {
        Text(
            if (pen) "الأسهم ترسم، وزر OK يوقف القلم" else "اضغط OK ثم حرّك الأسهم لترسم",
            Modifier.align(Alignment.BottomCenter).padding(8.dp), fontSize = 16.sp, color = Muted, textAlign = TextAlign.Center
        )
    }
    }
}

@Composable
fun TraceScreen(i: Int, say: (String) -> Unit, win: () -> Unit, go: (Int) -> Unit) {
    val l = LETTERS[i]
    var clear by remember(i) { mutableIntStateOf(0) }
    var progress by remember(i, clear) { mutableFloatStateOf(0f) }
    var done by remember(i) { mutableStateOf(false) }
    LaunchedEffect(i) { say(letterSpeech(l)) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(0.92f).padding(bottom = 8.dp)) {
            ProgressBar((progress / TRACE_PASS).coerceIn(0f, 1f), Green)
        }
        Box(
            Modifier.padSquare().clip(RoundedCornerShape(32.dp)).background(Color.White).border(4.dp, Gold, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            key(clear) {
                TracePad(l.ch, onProgress = { progress = it }) {
                    if (!done) {
                        done = true
                        win()
                        say(praise())
                    }
                }
            }
        }
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Bouncy(l.emoji, 60)
            Text("${l.ch} من ${vow(l.word)}", fontSize = 28.sp, color = Plum, textAlign = TextAlign.Center)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(listenLabel()) { say(letterSpeech(l)) }
            Pill("🗑️ مسح") { clear += 1 }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("السابق", Slate) { go((i + LETTERS.size - 1) % LETTERS.size) }
            Pill("التَّالِي ➜", Rose) { go((i + 1) % LETTERS.size) }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (c in row) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(c.color).border(if (c.color == color) 5.dp else 2.dp, if (c.color == color) Plum else Color.LightGray, CircleShape).focusClick { color = c.color })
                }
            }
        }
        Pill("🗑️ مسح") { clear += 1 }
    }
}
