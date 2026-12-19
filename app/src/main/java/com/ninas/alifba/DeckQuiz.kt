package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// اختبار البطاقات: تسمع الطفلة جملة من بطاقات الدين والأخلاق واللغة، ثم تختار عنوانها الصحيح.

private val DQ_DECKS = listOf(0, 1, 7, 10, 11, 12, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47)

private class DqQ(val deck: Int, val answer: Item, val opts: List<Item>)

@Composable
fun DeckQuizScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val q = remember(round) {
        val d = DQ_DECKS.random()
        val items = DECKS[d].items
        val t = items.random()
        val others = items.filter { it.title != t.title }.shuffled().take(2)
        DqQ(d, t, (others + t).shuffled())
    }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    LaunchedEffect(round) { say(q.answer.text) }
    Column(
        Modifier.fillMaxSize().vScroll(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("🧠 ${DECKS[q.deck].title}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Muted)
        Text(
            q.answer.text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center,
            lineHeight = 36.sp, modifier = Modifier.fillMaxWidth().glass(24.dp).focusClick { say(q.answer.text) }.padding(16.dp)
        )
        Pill(listenLabel()) { say(q.answer.text) }
        for (o in q.opts) {
            val shape = RoundedCornerShape(22.dp)
            val bad = o.title in wrong
            Row(
                Modifier.fillMaxWidth().alpha(if (bad) 0.35f else 1f).clip(shape).background(Color.White)
                    .border(2.dp, Teal, shape)
                    .focusClick(enabled = !bad) {
                        if (o === q.answer) {
                            win()
                            say("${o.title}. ${praise()}")
                            round += 1
                        } else {
                            wrong = wrong + o.title
                            say(retry())
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(o.emoji, fontSize = 32.sp)
                Text(o.title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum)
            }
        }
    }
}
