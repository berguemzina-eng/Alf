package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GamesScreen(go: (Screen) -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Tile("🎨", "لُعْبَةُ الأَلْوَان", Teal, Modifier.weight(1f).fillMaxWidth()) { go(Screen.ColorGame) }
        Tile("🔢", "لُعْبَةُ الأَرْقَام", Orange, Modifier.weight(1f).fillMaxWidth()) { go(Screen.NumberGame) }
        Tile("🔤", "لُعْبَةُ الحُرُوف", Rose, Modifier.weight(1f).fillMaxWidth()) { go(Screen.LetterQuiz) }
        Tile("🐰", "لُعْبَةُ الكَلِمَات", Green, Modifier.weight(1f).fillMaxWidth()) { go(Screen.WordQuiz) }
    }
}

@Composable
fun NumbersScreen(say: (String) -> Unit) {
    LazyVerticalGrid(GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(NUMS) { _, n ->
            Column(
                Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White).clickable { say(n.word) }.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(n.east, fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Orange)
                Text("(${n.n})", fontSize = 16.sp, color = Color.Gray)
                Text(n.word, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Plum)
            }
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
    val q = "أَيْنَ اللَّوْنُ ${vow(target.name)}"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("أين اللون ${target.name}؟", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        for (row in opts.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (c in row) {
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).alpha(if (c.name in wrong) 0.25f else 1f)
                            .clip(CircleShape).background(c.color).border(6.dp, Color.White, CircleShape)
                            .clickable {
                                if (c === target) {
                                    win(); say(praise()); round += 1
                                } else {
                                    wrong = wrong + c.name; say(retry())
                                }
                            }
                    )
                }
            }
        }
    }
}

@Composable
fun NumberGameScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) {
        val t = NUMS.random()
        val emoji = listOf("🍎", "⭐", "🌙", "🐟", "🌹", "🦆").random()
        Triple(t, emoji, ((NUMS - t).shuffled().take(2) + t).shuffled())
    }
    val target = game.first
    var wrong by remember(round) { mutableStateOf(setOf<Int>()) }
    val q = "عُدَّ ثُمَّ اخْتَرِ الرَّقْمَ الصَّحِيح"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("عُدَّ ثم اختر الرقم", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(16.dp), contentAlignment = Alignment.Center) {
            Text(game.second.repeat(target.n), fontSize = 40.sp, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (n in game.third) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (n.n in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Orange)
                        .clickable {
                            if (n === target) {
                                win(); say("${n.word}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + n.n; say(retry())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(n.east, fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun LetterQuizScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round) {
        val t = LETTERS.random()
        t to ((LETTERS - t).shuffled().take(2) + t).shuffled()
    }
    val target = game.first
    var wrong by remember(round) { mutableStateOf(setOf<String>()) }
    val q = "بِأَيِّ حَرْفٍ تَبْدَأُ كَلِمَةُ ${vow(target.word)}"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(target.emoji, fontSize = 110.sp)
        Text("بأي حرف تبدأ كلمة «${target.word}»؟", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (l in game.second) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (l.ch in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Rose)
                        .clickable {
                            if (l === target) {
                                win(); say("${LETTER_NAMES[l.ch] ?: l.ch}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + l.ch; say(retry())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(l.ch, fontSize = 60.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
