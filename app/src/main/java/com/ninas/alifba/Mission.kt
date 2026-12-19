package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

// مهمة اليوم: ثلاثة أنواع من الأنشطة تتغير كل يوم. تكفي زيارة كل نوع مرة، وعند إتمام الثلاثة تأتي نجمة هدية.

private val MS_CATS = listOf(
    "🕌" to "شيء من ديني",
    "🎮" to "لعبة",
    "🔤" to "حروف وكلمات",
    "🖌️" to "تلوين",
    "📖" to "القرآن",
    "📿" to "ذكر الله"
)

object Mission {
    fun catOf(s: Screen): Int? = when (s) {
        is Screen.Cards -> if (s.deck == 6) 5 else 0
        is Screen.Card -> if (s.deck == 6) 5 else 0
        is Screen.Steps, is Screen.Choices, is Screen.Nasheed, is Screen.Occasions -> 0
        is Screen.Tasbih -> 5
        is Screen.Quran, is Screen.Surah, is Screen.Memorize, is Screen.SurahQuiz -> 4
        is Screen.Coloring, is Screen.ColoringLetters -> 3
        is Screen.Letters, is Screen.Trace, is Screen.Lesson, is Screen.Words, is Screen.WordCat, is Screen.Journey,
        is Screen.TraceWord, is Screen.TraceNum, is Screen.TraceHaraka, is Screen.Harakat, is Screen.Numbers -> 2
        is Screen.ColorGame, is Screen.NumberGame, is Screen.LetterQuiz, is Screen.WordQuiz, is Screen.MathGame,
        is Screen.WordBuilder, is Screen.ReadPick, is Screen.MemoryMatch, is Screen.MissingLetter, is Screen.Dictation,
        is Screen.DayGame, is Screen.FeelGame, is Screen.FiqhGame, is Screen.FamilyPlay, is Screen.RiddleGame,
        is Screen.Simon, is Screen.SlidePuzzle, is Screen.MistakeReview, is Screen.FamilyWho -> 1
        else -> null
    }

    // أنواع اليوم الثلاثة
    fun today(): List<Int> = MS_CATS.indices.toList().shuffled(Random(Progress.today())).take(3)

    private fun seen(prefs: SharedPreferences): Set<String> =
        if (prefs.getInt("ms_day", -1) == Progress.today()) (prefs.getStringSet("ms_seen", emptySet()) ?: emptySet()) else emptySet()

    fun isDone(prefs: SharedPreferences, cat: Int): Boolean = cat.toString() in seen(prefs)

    // تُسجَّل زيارة الشاشة. تُرجع true مرة واحدة في اليوم عند إتمام المهام الثلاث
    fun visit(prefs: SharedPreferences, s: Screen): Boolean {
        val c = catOf(s) ?: return false
        val day = Progress.today()
        if (c !in today()) return false
        val cur = seen(prefs).toMutableSet()
        if (!cur.add(c.toString())) return false
        prefs.edit().putInt("ms_day", day).putStringSet("ms_seen", cur).apply()
        if (today().all { it.toString() in cur } && prefs.getInt("ms_claimed", -1) != day) {
            prefs.edit().putInt("ms_claimed", day).apply()
            return true
        }
        return false
    }
}

@Composable
fun MissionCard(prefs: SharedPreferences) {
    val cats = Mission.today()
    val done = cats.count { Mission.isDone(prefs, it) }
    Column(
        Modifier.fillMaxWidth().glass(22.dp, androidx.compose.ui.graphics.Color(0xFFEAF6FF)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("🎯 مهمة اليوم", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum)
            Text(if (done == 3) "🎁 مبروك" else "$done / 3", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Muted)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (c in cats) {
                val ok = Mission.isDone(prefs, c)
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(if (ok) "✅" else MS_CATS[c].first, fontSize = 30.sp)
                    Text(MS_CATS[c].second, fontSize = 13.sp, color = if (ok) Green else Plum, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
