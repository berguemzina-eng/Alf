package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// الوضوء والصلاة خطوة بخطوة: تعلّم خطوة خطوة، ثم لعبة ترتيب الخطوات.
// الخطوات هي نفسها بطاقات الوضوء والصلاة الموجودة، فلا يوجد محتوى فقهي جديد.

private class StKind(val title: String, val color: Color, val steps: List<Item>, val pics: List<String>)

private val ST_KINDS: List<StKind> by lazy {
    listOf(
        StKind("الوضوء", Blue, WUDU.drop(1), listOf("💭", "🙌", "💧", "👃", "😊", "💪", "👂", "🦶", "🤲")),
        StKind("الصلاة", Green, SALAH.take(9), SALAH.take(9).map { it.emoji })
    )
}

@Composable
fun StepsScreen(k: Int, say: (String) -> Unit, win: () -> Unit) {
    val kind = ST_KINDS[k.coerceIn(0, ST_KINDS.size - 1)]
    var order by remember(k) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("📖 تعلم", if (!order) kind.color else Slate) { order = false }
            Pill("🧩 رتب", if (order) kind.color else Slate) { order = true }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (order) StOrder(kind, say, win) else StLearn(kind, say)
        }
    }
}

@Composable
private fun StLearn(kind: StKind, say: (String) -> Unit) {
    val n = kind.steps.size
    var i by remember(kind) { mutableIntStateOf(0) }
    val cur = kind.steps[i]
    val speech = "${cur.title}. ${cur.text}"
    LaunchedEffect(i, kind) { say(speech) }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("${i + 1} / $n", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            for (j in 0 until n) {
                Box(
                    Modifier.size(if (j == i) 14.dp else 9.dp).clip(CircleShape)
                        .background(if (j <= i) kind.color else Color(0xFFD9D4E4))
                )
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().glass(28.dp).focusClick { say(speech) }.vScroll().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        ) {
            Text(kind.pics.getOrElse(i) { cur.emoji }, fontSize = 88.sp)
            Text(cur.title, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = kind.color, textAlign = TextAlign.Center)
            Text(cur.text, fontSize = 22.sp, color = Plum, textAlign = TextAlign.Center, lineHeight = 34.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pill("⏮ السابق", Slate) { if (i > 0) i -= 1 }
            Pill(listenLabel(), kind.color) { say(speech) }
            Pill("التالي ⏭", Teal) { if (i < n - 1) i += 1 }
        }
    }
}

@Composable
private fun StOrder(kind: StKind, say: (String) -> Unit, win: () -> Unit) {
    val n = kind.steps.size
    var round by remember(kind) { mutableIntStateOf(0) }
    val shuffled = remember(kind, round) { kind.steps.indices.shuffled() }
    var next by remember(kind, round) { mutableIntStateOf(0) }
    var wrong by remember(kind, round) { mutableIntStateOf(-1) }
    val ask = if (Cfg.girl) "رَتِّبِي الخُطُوَات" else "رَتِّبِ الخُطُوَات"
    LaunchedEffect(kind, round) { say(ask) }
    LaunchedEffect(wrong) {
        if (wrong >= 0) {
            delay(600)
            wrong = -1
        }
    }
    val finished = next >= n
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (finished) {
            Text("🎉", fontSize = 56.sp)
            Pill("🔄 مرة أخرى", kind.color) { round += 1 }
        } else {
            Text("اضغط الخطوات بالترتيب الصحيح", fontSize = 18.sp, color = Muted, textAlign = TextAlign.Center)
        }
        Column(Modifier.weight(1f).fillMaxWidth().vScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (idx in shuffled) {
                val st = kind.steps[idx]
                val done = idx < next
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier.fillMaxWidth().clip(shape)
                        .background(if (done) Color(0xFFDFF3E4) else Color.White)
                        .border(
                            if (idx == wrong) 5.dp else 2.dp,
                            if (idx == wrong) Color(0xFFE53935) else if (done) Green else kind.color,
                            shape
                        )
                        .focusClick(enabled = !done) {
                            if (idx == next) {
                                next += 1
                                Sfx.play("pop")
                                say(st.title)
                                if (next >= n) {
                                    win()
                                    say(praise())
                                }
                            } else {
                                wrong = idx
                                say(retry())
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        if (done) "${idx + 1}.  ${st.title}" else st.title,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum
                    )
                }
            }
        }
    }
}
