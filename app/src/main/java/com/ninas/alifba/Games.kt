package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

class GameTile(val emoji: String, val label: String, val color: Color, val to: Screen)

@Composable
fun GamesScreen(go: (Screen) -> Unit) {
    val tiles = listOf(
        GameTile("🎨", "الأَلْوَان", Teal, Screen.ColorGame),
        GameTile("🔢", "الأَرْقَام", Orange, Screen.NumberGame),
        GameTile("أب", "الحُرُوف", Rose, Screen.LetterQuiz),
        GameTile("🐰", "الكَلِمَات", Green, Screen.WordQuiz),
        GameTile("➕", "الحِسَاب", Blue, Screen.MathGame),
        GameTile("🧩", "رَكِّبِ الكَلِمَة", Teal, Screen.WordBuilder),
        GameTile("👓", "اقْرَأْ وَاخْتَر", Orange, Screen.ReadPick),
        GameTile("🃏", "لُعْبَةُ الذَّاكِرَة", Rose, Screen.MemoryMatch),
        GameTile("🖍️", "تَتَبَّعِ الكَلِمَة", Green, Screen.TraceWord),
        GameTile("🔟", "تَتَبَّعِ الرَّقْم", Blue, Screen.TraceNum),
        GameTile("✏️", "الحَرْفُ بِحَرَكَتِه", Brown, Screen.TraceHaraka),
        GameTile("🔍", "الحَرْفُ النَّاقِص", Plum, Screen.MissingLetter),
        GameTile("👂", "الإِمْلَاء", Teal, Screen.Dictation),
        GameTile("📅", "الأَيَّامُ وَالفُصُول", Blue, Screen.DayGame),
        GameTile("😊", "مَشَاعِرِي", Rose, Screen.FeelGame),
        GameTile("🧠", "اِخْتِبَارُ الفِقْه", Plum, Screen.FiqhGame),
        GameTile("🧠", "أَلْغَاز", Orange, Screen.RiddleGame),
        GameTile("👨‍👩‍👧", "لَعِبٌ مَعَ وَالِدَيَّ", Teal, Screen.FamilyPlay),
        GameTile("👂", "مَنْ هَذَا؟", Rose, Screen.FamilyWho),
        GameTile("🎯", "تَدْرِيبُ أَخْطَائِي", Green, Screen.MistakeReview),
        GameTile("🧠", "تَذَكَّرِ التَّرْتِيب", Teal, Screen.Simon),
        GameTile("🧩", "لُغْزُ الأَرْقَام", Blue, Screen.SlidePuzzle),
        GameTile("📝", "اِخْتِبَارُ البِطَاقَات", Orange, Screen.DeckQuiz),
        GameTile("🎨", "أَلْوَانٌ وَأَشْكَالٌ وَأَحْجَام", Teal, Screen.SortGame)
    )
    MLazyGrid(GridCells.Fixed(UiPrefs.cols(3)), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), memKey = "games") {
        itemsIndexed(tiles) { _, t ->
            Tile(
                t.emoji, t.label, t.color, Modifier.aspectRatio(1f),
                chip = 46.dp, emojiSize = 26.sp, labelSize = 14.sp, radius = 20.dp
            ) { go(t.to) }
        }
    }
}

@Composable
fun NumbersScreen(say: (String) -> Unit) {
    MLazyGrid(GridCells.Fixed(UiPrefs.cols(2)), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(NUMS) { _, n ->
            Column(
                Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White).focusClick { say(n.word) }.padding(12.dp),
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
    val q = "أَيْنَ اللَّوْنُ. ${vow(target.name)}"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("أين اللون ${target.name}؟", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        for (row in opts.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (c in row) {
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).alpha(if (c.name in wrong) 0.25f else 1f)
                            .clip(CircleShape).background(c.color).border(6.dp, if (wrong.size >= 2 && c === target) Green else Color.White, CircleShape)
                            .focusClick {
                                if (c === target) {
                                    win(); say(praise()); round += 1
                                } else {
                                    wrong = wrong + c.name; Mistakes.add('C', target.name); say(retry())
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
                        .clip(RoundedCornerShape(24.dp)).background(Orange).border(if (wrong.size >= 2 && n === target) 7.dp else 0.dp, Green, RoundedCornerShape(24.dp))
                        .focusClick {
                            if (n === target) {
                                win(); say("${n.word}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + n.n; Mistakes.add('N', target.n.toString()); say(retry())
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
    val q = "بِأَيِّ حَرْفٍ تَبْدَأُ كَلِمَةُ. ${vow(target.word)}"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(target.emoji, fontSize = 110.sp)
        Text("بأي حرف تبدأ كلمة «${target.word}»؟", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (l in game.second) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (l.ch in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Rose).border(if (wrong.size >= 2 && l === target) 7.dp else 0.dp, Green, RoundedCornerShape(24.dp))
                        .focusClick {
                            if (l === target) {
                                win(); say("${LETTER_NAMES[l.ch] ?: l.ch}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + l.ch; Mistakes.add('L', target.ch); say(retry())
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

class MathQ(val add: Boolean, val a: Int, val b: Int, val ans: Int, val opts: List<Int>)

fun east(n: Int): String = n.toString() // أرقام لاتينية (الطفلة في إسبانيا تعرفها)

@Composable
fun MathGameScreen(say: (String) -> Unit, win: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    val g = remember(round) {
        val add = (0..1).random() == 0
        val a = if (add) (1..5).random() else (2..10).random()
        val b = if (add) (1..5).random() else (1 until a).random()
        val ans = if (add) a + b else a - b
        val opts = ((1..10).filter { it != ans }.shuffled().take(2) + ans).shuffled()
        MathQ(add, a, b, ans, opts)
    }
    var wrong by remember(round) { mutableStateOf(setOf<Int>()) }
    val q = "كَمْ يُسَاوِي. ${NUMS[g.a - 1].word}. ${if (g.add) "زَائِد" else "نَاقِص"}. ${NUMS[g.b - 1].word}"
    LaunchedEffect(round) { say(q) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("${east(g.a)} ${if (g.add) "+" else "−"} ${east(g.b)} = ؟", fontSize = 56.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { say(q) }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                if (g.add) "🍎".repeat(g.a) + "  ➕  " + "🍎".repeat(g.b) else "🍎".repeat(g.a) + "\n" + "(نَأْخُذُ " + east(g.b) + ")",
                fontSize = 34.sp, textAlign = TextAlign.Center
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (n in g.opts) {
                Box(
                    Modifier.weight(1f).aspectRatio(1f).alpha(if (n in wrong) 0.25f else 1f)
                        .clip(RoundedCornerShape(24.dp)).background(Blue).border(if (wrong.size >= 2 && n == g.ans) 7.dp else 0.dp, Green, RoundedCornerShape(24.dp))
                        .focusClick {
                            if (n == g.ans) {
                                win(); say("${NUMS[n - 1].word}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + n; say(retry())
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(east(n), fontSize = 54.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
