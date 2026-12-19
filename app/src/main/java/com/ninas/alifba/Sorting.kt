package com.ninas.alifba

import android.content.SharedPreferences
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
import kotlinx.coroutines.delay

// ألوان وأشكال وأحجام: لعبة تصنيف بثلاث جولات متناوبة.

// يزيل الحركات من النص المعروض على الشاشة
private fun soPlain(s: String): String = s.replace(Regex("[\u064B-\u0652\u0670]"), "")

private class SoTile(val emoji: String, val group: Int)

private val SO_COLORS = listOf(
    "الأَحْمَر" to listOf("🍎", "🍓", "🍒", "🌹"),
    "الأَصْفَر" to listOf("🍌", "🌻", "🍋", "⭐"),
    "الأَخْضَر" to listOf("🥒", "🐸", "🍏", "🐢"),
    "الأَزْرَق" to listOf("💙", "🔵", "🐳", "🧢")
)

private class SoShape(val emoji: String, val name: String)

private val SO_SHAPES = listOf(
    SoShape("🔴", "الدَّائِرَة"),
    SoShape("🟦", "المُرَبَّع"),
    SoShape("🔺", "المُثَلَّث"),
    SoShape("⭐", "النَّجْمَة"),
    SoShape("❤️", "القَلْب")
)

@Composable
fun SortGameScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    when (round % 3) {
        0 -> SoColorRound(round, say, win) { round += 1 }
        1 -> SoSizeRound(round, say, win) { round += 1 }
        else -> SoShapeRound(round, say, win) { round += 1 }
    }
}

@Composable
private fun SoBox(emoji: String, size: Int, dim: Boolean, good: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier.alpha(if (dim) 0.3f else 1f).clip(shape).background(Color.White)
            .border(if (good) 6.dp else 3.dp, if (good) Green else Gold, shape).focusClick { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(emoji, fontSize = size.sp) }
}

@Composable
private fun SoColorRound(round: Int, say: (String) -> Unit, win: () -> Unit, next: () -> Unit) {
    val game = remember(round) {
        val gi = SO_COLORS.indices.shuffled()
        val target = gi[0]
        val good = SO_COLORS[target].second.shuffled().take(3).map { SoTile(it, target) }
        val bad = gi.drop(1).take(3).map { g -> SoTile(SO_COLORS[g].second.random(), g) }
        target to (good + bad).shuffled()
    }
    val name = SO_COLORS[game.first].first
    var found by remember(round) { mutableStateOf(setOf<String>()) }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    val q = "اِخْتَرْ كُلَّ الأَشْيَاءِ ذَاتِ اللَّوْنِ $name"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختر كل الأشياء ذات اللون ${soPlain(name)}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        for (row in game.second.chunked(2)) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (t in row) {
                    SoBox(t.emoji, 70, t.emoji in wrong, t.emoji in found, {
                        if (t.group == game.first) {
                            if (t.emoji !in found) {
                                found = found + t.emoji
                                Sfx.play("pop")
                                if (found.size == 3) {
                                    win(); say(praise())
                                }
                            }
                        } else {
                            wrong = wrong + t.emoji; say(retry())
                        }
                    }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        if (found.size == 3) Pill("التالي ▶", Green) { next() }
    }
}

@Composable
private fun SoSizeRound(round: Int, say: (String) -> Unit, win: () -> Unit, next: () -> Unit) {
    val game = remember(round) {
        val e = listOf("🐘", "🌳", "🍎", "🐱", "🏠", "⭐", "🐟", "🚗").random()
        val big = listOf(true, false).random()
        val bigFirst = listOf(true, false).random()
        Triple(e, big, bigFirst)
    }
    val word = if (game.second) "الأَكْبَر" else "الأَصْغَر"
    var done by remember(round) { mutableStateOf(false) }
    var wrong by remember(round) { mutableStateOf(-1) }
    val q = "اِخْتَرِ $word"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (game.second) "اختر الأكبر" else "اختر الأصغر", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Plum)
        Pill(listenLabel()) { say(q) }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            for (k in 0..1) {
                val isBig = (k == 0) == game.third
                val correct = isBig == game.second
                SoBox(game.first, if (isBig) 110 else 44, wrong == k, done && correct, {
                    if (correct) {
                        if (!done) {
                            done = true; win(); say(praise())
                        }
                    } else {
                        wrong = k; say(retry())
                    }
                }, Modifier.weight(1f).fillMaxHeight(if (isBig) 1f else 0.5f))
            }
        }
        if (done) Pill("التالي ▶", Green) { next() }
    }
}

@Composable
private fun SoShapeRound(round: Int, say: (String) -> Unit, win: () -> Unit, next: () -> Unit) {
    val game = remember(round) {
        val t = SO_SHAPES.random()
        t to (SO_SHAPES.filter { it !== t }.shuffled().take(2) + t).shuffled()
    }
    val target = game.first
    var done by remember(round) { mutableStateOf(false) }
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    val q = "أَيْنَ ${target.name}؟"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("أين ${soPlain(target.name)}؟", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Plum)
        Pill(listenLabel()) { say(q) }
        for (s in game.second) {
            SoBox(s.emoji, 70, s.emoji in wrong, done && s === target, {
                if (s === target) {
                    if (!done) {
                        done = true; win(); say("${target.name}. ${praise()}")
                    }
                } else {
                    wrong = wrong + s.emoji; say(retry())
                }
            }, Modifier.fillMaxWidth().weight(1f))
        }
        if (done) Pill("التالي ▶", Green) { next() }
    }
}
