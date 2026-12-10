package com.ninas.alifba

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
    var progress by remember(i, clear) { mutableFloatStateOf(0f) }
    var done by remember(i) { mutableStateOf(false) }
    LaunchedEffect(i) { say(letterSpeech(l)) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(0.92f).padding(bottom = 8.dp)) {
            ProgressBar((progress / TRACE_PASS).coerceIn(0f, 1f), Green)
        }
        Box(
            Modifier.fillMaxWidth(0.92f).aspectRatio(1f).clip(RoundedCornerShape(32.dp)).background(Color.White).border(4.dp, Gold, RoundedCornerShape(32.dp)),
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
            Pill("التَّالِي ➜", Rose) { go((i + 1) % LETTERS.size) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("السابق") { go((i + LETTERS.size - 1) % LETTERS.size) }
            Pill("التالي") { go((i + 1) % LETTERS.size) }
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
