package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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

// لعبتان جديدتان: «تَذَكَّرِ التَّرْتِيب» (ذاكرة تتابع) و«لُغْزُ الأَرْقَام» (قطع منزلقة).

private val PZ_PADS = listOf(
    "🌙" to Color(0xFF5C8BD6),
    "⭐" to Color(0xFFE0A21B),
    "🕌" to Color(0xFF4FC9A6),
    "🌸" to Color(0xFFE76F9C)
)

@Composable
fun SimonScreen(say: (String) -> Unit, win: () -> Unit) {
    val target = 3 + Difficulty.level
    var game by remember { mutableIntStateOf(0) }
    val seq = remember(game) { mutableStateListOf<Int>() }
    var replay by remember(game) { mutableIntStateOf(0) }
    var phase by remember(game) { mutableIntStateOf(0) } // 0 تعرض، 1 دور الطفلة، 2 انتهت
    var lit by remember(game) { mutableIntStateOf(-1) }
    var tapLit by remember(game) { mutableIntStateOf(-1) }
    var pos by remember(game) { mutableIntStateOf(0) }
    LaunchedEffect(game, replay) {
        phase = 0
        if (seq.isEmpty()) {
            seq.add((0..3).random())
            seq.add((0..3).random())
        }
        delay(600)
        for (s in seq.toList()) {
            lit = s
            Sfx.play("pop")
            delay(550)
            lit = -1
            delay(250)
        }
        pos = 0
        phase = 1
    }
    LaunchedEffect(tapLit) {
        if (tapLit >= 0) {
            delay(250)
            tapLit = -1
        }
    }
    val tap: (Int) -> Unit = { p ->
        tapLit = p
        Sfx.play("pop")
        if (p == seq[pos]) {
            pos += 1
            if (pos == seq.size) {
                phase = 0
                if (seq.size >= target) {
                    phase = 2
                    Difficulty.right()
                    win()
                    say(praise())
                } else {
                    seq.add((0..3).random())
                    replay += 1
                }
            }
        } else {
            phase = 0
            Difficulty.wrong()
            say(retry())
            replay += 1
        }
    }
    val status = when (phase) {
        0 -> if (Cfg.girl) "👀 انْظُرِي" else "👀 انْظُرْ"
        1 -> if (Cfg.girl) "👆 دَوْرُكِ" else "👆 دَوْرُكَ"
        else -> "🎉"
    }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(status, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Plum)
        Text("${seq.size} / $target", fontSize = 18.sp, color = Muted, fontWeight = FontWeight.Bold)
        if (phase == 2) {
            Text("🎉", fontSize = 90.sp)
            Pill("🔄 لُعْبَةٌ جَدِيدَة", Green) { game += 1 }
        } else {
            for (row in listOf(listOf(0, 1), listOf(2, 3))) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (p in row) {
                        val on = lit == p || tapLit == p
                        val shape = RoundedCornerShape(28.dp)
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(shape)
                                .background(PZ_PADS[p].second.copy(alpha = if (on) 1f else 0.5f))
                                .border(if (on) 8.dp else 2.dp, if (on) Color.White else PZ_PADS[p].second, shape)
                                .focusClick(enabled = phase == 1) { tap(p) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(PZ_PADS[p].first, fontSize = if (on) 64.sp else 48.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun pzNeighbors(e: Int): List<Int> {
    val r = e / 3
    val c = e % 3
    val out = ArrayList<Int>()
    if (r > 0) out.add(e - 3)
    if (r < 2) out.add(e + 3)
    if (c > 0) out.add(e - 1)
    if (c < 2) out.add(e + 1)
    return out
}

private fun pzSolved(t: List<Int>): Boolean = t.indices.all { t[it] == (it + 1) % 9 }

// نبدأ من الوضع المرتّب ونحرّك القطع حركات عشوائية صحيحة، فيكون اللغز قابلًا للحل دائمًا
private fun pzMake(level: Int): List<Int> {
    val steps = when (level) {
        1 -> 8
        2 -> 24
        else -> 50
    }
    var t: List<Int> = List(9) { (it + 1) % 9 }
    do {
        val m = t.toMutableList()
        var e = m.indexOf(0)
        var prev = -1
        repeat(steps) {
            val options = pzNeighbors(e).filter { it != prev }
            val n = options.random()
            m[e] = m[n]
            m[n] = 0
            prev = e
            e = n
        }
        t = m
    } while (pzSolved(t))
    return t
}

private val PZ_TILE_COLORS = listOf(
    Color(0xFFE76F9C), Color(0xFF5C8BD6), Color(0xFF4FC9A6), Color(0xFFE0A21B),
    Color(0xFF8E6BD1), Color(0xFFFF9E7A), Color(0xFF3FA7A0), Color(0xFFC2579C)
)

@Composable
fun SlidePuzzleScreen(say: (String) -> Unit, win: () -> Unit) {
    var game by remember { mutableIntStateOf(0) }
    val tiles = remember(game) { mutableStateListOf<Int>().also { it.addAll(pzMake(Difficulty.level)) } }
    var moves by remember(game) { mutableIntStateOf(0) }
    val solved = pzSolved(tiles)
    LaunchedEffect(game) { say(if (Cfg.girl) "رَتِّبِي الأَرْقَام" else "رَتِّبِ الأَرْقَام") }
    LaunchedEffect(solved) {
        if (solved) {
            Difficulty.right()
            win()
            say(praise())
        }
    }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(if (solved) "🎉" else "رتب الأرقام من 1 إلى 8", fontSize = if (solved) 56.sp else 20.sp, color = Muted, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("حركات: $moves", fontSize = 18.sp, color = Muted)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val side = if (maxWidth < maxHeight) maxWidth else maxHeight
            Column(Modifier.size(side), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until 3) {
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until 3) {
                            val i = r * 3 + c
                            val v = tiles[i]
                            val shape = RoundedCornerShape(18.dp)
                            if (v == 0) {
                                Box(Modifier.weight(1f).fillMaxHeight().clip(shape).background(Color(0x22000000)))
                            } else {
                                Box(
                                    Modifier.weight(1f).fillMaxHeight().clip(shape)
                                        .background(PZ_TILE_COLORS[(v - 1) % PZ_TILE_COLORS.size])
                                        .focusClick(enabled = !solved) {
                                            val e = tiles.indexOf(0)
                                            if (i in pzNeighbors(e)) {
                                                tiles[e] = v
                                                tiles[i] = 0
                                                moves += 1
                                                Sfx.play("pop")
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$v", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
        Pill("🔀 خَلْطٌ جَدِيد", Teal) { game += 1 }
    }
}
