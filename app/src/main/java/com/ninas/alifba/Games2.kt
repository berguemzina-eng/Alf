package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

// صعوبة تتكيّف مع أداء الطفل: ٣ إجابات صحيحة متتالية ترفعها، وخطآن متتاليان يخفضانها
object Difficulty {
    var level by mutableIntStateOf(1)
    private var good = 0
    private var bad = 0

    fun right() {
        bad = 0
        good += 1
        if (good >= 3 && level < 3) {
            level += 1
            good = 0
        }
    }

    fun wrong() {
        good = 0
        bad += 1
        if (bad >= 2 && level > 1) {
            level -= 1
            bad = 0
        }
    }
}

fun plainArabic(s: String): String = s.filter { it !in '\u064B'..'\u0652' && it != '\u0670' }

// لعبة تركيب الكلمات: يرتّب الطفل الحروف المبعثرة ليكوّن اسم الصورة
@Composable
fun WordBuilderScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val w = remember(round) {
        val range = when (Difficulty.level) {
            1 -> 2..3
            2 -> 3..4
            else -> 4..6
        }
        val pool = ALL_WORDS.filter { val p = plainArabic(it.name); p.length in range && !p.contains(' ') }
        pool.ifEmpty { ALL_WORDS.filter { !it.name.contains(' ') } }.random()
    }
    val plain = remember(round) { plainArabic(w.name) }
    val tiles = remember(round) { plain.toList().shuffled() }
    var used by remember(round) { mutableStateOf(listOf<Int>()) }
    LaunchedEffect(round) { say(w.name) }
    val built = used.map { tiles[it] }.joinToString("")
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Bouncy(w.emoji, 90)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (k in plain.indices) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).border(3.dp, Gold, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(built.getOrNull(k)?.toString() ?: "", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Plum)
                }
            }
        }
        for (row in tiles.indices.toList().chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (idx in row) {
                    val taken = idx in used
                    Box(
                        Modifier.size(70.dp).alpha(if (taken) 0.25f else 1f).clip(RoundedCornerShape(18.dp)).background(Rose)
                            .clickable(enabled = !taken) {
                                val nu = used + idx
                                used = nu
                                if (nu.size == tiles.size) {
                                    val s = nu.map { tiles[it] }.joinToString("")
                                    if (s == plain) {
                                        Difficulty.right()
                                        win()
                                        say("${w.name}. ${praise()}")
                                        round += 1
                                    } else {
                                        Difficulty.wrong()
                                        say(retry())
                                        used = emptyList()
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(tiles[idx].toString(), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(listenLabel()) { say(w.name) }
            Pill("↩️ تَرَاجُع", Slate) { used = used.dropLast(1) }
        }
    }
}

// لعبة القراءة: يقرأ الطفل الكلمة المكتوبة ثم يختار صورتها
@Composable
fun ReadPickScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) {
        val t = ALL_WORDS.random()
        val others = ALL_WORDS.filter { it.emoji != t.emoji }.shuffled().take(Difficulty.level)
        t to (others + t).shuffled()
    }
    val target = game.first
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) {
        Text("اقْرَأِ الكَلِمَةَ ثُمَّ اخْتَرِ صُورَتَهَا", fontSize = 20.sp, color = Plum, textAlign = TextAlign.Center)
        Text(target.name, fontSize = 60.sp, fontWeight = FontWeight.Bold, color = Teal, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (w in game.second) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (w.emoji in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Color.White)
                        .border(if (wrong.size >= 2 && w.emoji == target.emoji) 7.dp else 3.dp, if (wrong.size >= 2 && w.emoji == target.emoji) Green else Gold, RoundedCornerShape(24.dp))
                        .clickable {
                            if (w.emoji == target.emoji) {
                                Difficulty.right()
                                win()
                                say("${target.name}. ${praise()}")
                                round += 1
                            } else {
                                wrong = wrong + w.emoji
                                Difficulty.wrong()
                                say(retry())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(w.emoji, fontSize = 52.sp)
                }
            }
        }
        Pill(listenLabel()) { say(target.name) }
    }
}

class MCard(val pair: Int, val text: String, val isEmoji: Boolean)

// لعبة الذاكرة: اقلب بطاقتين وطابق الصورة مع كلمتها
@Composable
fun MemoryMatchScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val pairs = remember(round) {
        when (Difficulty.level) {
            1 -> 3
            2 -> 4
            else -> 6
        }
    }
    val cards = remember(round) {
        val list = ArrayList<MCard>()
        ALL_WORDS.shuffled().take(pairs).forEachIndexed { k, w ->
            list.add(MCard(k, w.emoji, true))
            list.add(MCard(k, w.name, false))
        }
        list.shuffled()
    }
    var open by remember(round) { mutableStateOf(listOf<Int>()) }
    var matched by remember(round) { mutableStateOf(setOf<Int>()) }
    var moves by remember(round) { mutableIntStateOf(0) }
    LaunchedEffect(open) {
        if (open.size == 2) {
            val a = cards[open[0]]
            val b = cards[open[1]]
            if (a.pair == b.pair) {
                matched = matched + a.pair
                say(if (a.isEmoji) b.text else a.text)
                open = emptyList()
            } else {
                Difficulty.wrong()
                delay(900)
                open = emptyList()
            }
        }
    }
    val finished = matched.size == pairs
    LaunchedEffect(finished) {
        if (finished) {
            Difficulty.right()
            win()
            say(praise())
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("حَرَكَات: $moves  •  " + "⭐".repeat(Difficulty.level), fontSize = 16.sp, color = Color.Gray)
        if (finished) {
            Text("🎉", fontSize = 70.sp)
            Pill("🔄 لُعْبَةٌ جَدِيدَة", Green) { round += 1 }
        } else {
            for (row in cards.indices.toList().chunked(3)) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    for (idx in row) {
                        val c = cards[idx]
                        val up = idx in open || c.pair in matched
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                                .background(if (c.pair in matched) Color(0xFFDFF3E4) else if (up) Color.White else Teal)
                                .clickable(enabled = !up && open.size < 2) {
                                    open = open + idx
                                    moves += 1
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (up) {
                                Text(c.text, fontSize = if (c.isEmoji) 44.sp else 20.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                            } else {
                                Text("❓", fontSize = 34.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
