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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// أناشيد قصيرة: أبيات بسيطة مكتوبة للأطفال. السطر الذي يُسمع هو نفسه السطر المضيء،
// فلا يسبق الصوتُ النصَّ أبدًا. تتقدم الطفلة سطرًا سطرًا.

private class NsSong(val emoji: String, val title: String, val color: Color, val lines: List<String>)

private val NS_SONGS = listOf(
    NsSong("🌅", "نَشِيدُ الصَّبَاح", Orange, listOf(
        "أَصْبَحْتُ أَشْكُرُ رَبِّي",
        "وَالحَمْدُ يَمْلَأُ قَلْبِي",
        "اللَّهُ أَعْطَانِي كَثِيرًا",
        "فَأُحِبُّهُ بِكُلِّ حُبِّي"
    )),
    NsSong("💚", "أُمِّي وَأَبِي", Rose, listOf(
        "أُحِبُّ أُمِّي وَأَبِي",
        "هُمَا نُورُ دَرْبِي",
        "أَقُولُ لَهُمَا شُكْرًا",
        "وَأَدْعُو لَهُمَا بِحُبِّي"
    )),
    NsSong("🤝", "نَشِيدُ الصِّدْق", Green, listOf(
        "أَصْدُقُ دَائِمًا يَا رَبِّ",
        "وَالصِّدْقُ يُنِيرُ دَرْبِي",
        "مَنْ صَدَقَ أَحَبَّهُ اللَّه",
        "وَأُحِبُّ اللَّهَ بِقَلْبِي"
    )),
    NsSong("💧", "نَشِيدُ الطَّهَارَة", Blue, listOf(
        "أَتَوَضَّأُ بِاسْمِ رَبِّي",
        "وَالمَاءُ يُنْعِشُ قَلْبِي",
        "الطُّهُورُ شَطْرُ الإِيمَان",
        "فَأُحِبُّ الطُّهْرَ بِقَلْبِي"
    )),
    NsSong("🌟", "نَشِيدُ الشُّكْر", DarkGold, listOf(
        "الحَمْدُ لِلَّهِ رَبِّي",
        "أَعْطَانِي بَيْتِي وَأَهْلِي",
        "وَأَطْعَمَنِي وَسَقَانِي",
        "فَالشُّكْرُ لَهُ فِي قَلْبِي"
    )),
    NsSong("🕋", "نَشِيدُ الصَّلَاة", Teal, listOf(
        "إِذَا سَمِعْتُ الأَذَانَ",
        "أَتَوَضَّأُ وَأُصَلِّي",
        "أَقُولُ اللَّهُ أَكْبَرُ",
        "وَأُنَاجِي رَبِّي"
    ))
)

// نجمة واحدة لكل نشيد في اليوم
private fun nsFirstToday(prefs: SharedPreferences, id: String): Boolean {
    val d = Progress.today()
    val seen = if (prefs.getInt("ns_day", -1) == d) (prefs.getStringSet("ns_set", emptySet()) ?: emptySet()).toMutableSet() else mutableSetOf()
    val first = seen.add(id)
    if (first) prefs.edit().putInt("ns_day", d).putStringSet("ns_set", seen).apply()
    return first
}

@Composable
fun NasheedScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit) {
    var si by remember { mutableIntStateOf(0) }
    var cur by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }
    val song = NS_SONGS[si]
    val n = song.lines.size
    LaunchedEffect(si, cur, done) {
        if (!done) say(song.lines[cur])
    }
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth().hScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, s) in NS_SONGS.withIndex()) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier.clip(shape).background(if (i == si) Color(0xFFFFE08A) else Color.White)
                        .border(if (i == si) 4.dp else 2.dp, if (i == si) Plum else Color.LightGray, shape)
                        .focusClick { si = i; cur = 0; done = false }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text("${s.emoji} ${s.title}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum) }
            }
        }
        if (done) {
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            ) {
                Text("🎉", fontSize = 90.sp)
                Text(song.title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = song.color, textAlign = TextAlign.Center)
                Pill("🔄 مرة أخرى", song.color) { cur = 0; done = false }
            }
        } else {
            Text("${cur + 1} / $n", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Muted)
            Box(
                Modifier.weight(1f).fillMaxWidth().glass(28.dp).focusClick { say(song.lines[cur]) }.padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(song.emoji, fontSize = 64.sp)
                    Text(
                        song.lines[cur], fontSize = 32.sp, fontWeight = FontWeight.Bold, color = song.color,
                        textAlign = TextAlign.Center, lineHeight = 46.sp
                    )
                }
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((j, line) in song.lines.withIndex()) {
                    Text(
                        line, fontSize = 17.sp, textAlign = TextAlign.Center,
                        fontWeight = if (j == cur) FontWeight.Bold else FontWeight.Normal,
                        color = if (j == cur) song.color else Slate,
                        modifier = Modifier.fillMaxWidth().focusClick { cur = j }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                Pill("⏮ السابق", Slate) { if (cur > 0) cur -= 1 }
                Pill(listenLabel(), song.color) { say(song.lines[cur]) }
                Pill(if (cur < n - 1) "التالي ⏭" else "🏁 انتهى", Teal) {
                    if (cur < n - 1) {
                        cur += 1
                    } else {
                        done = true
                        if (nsFirstToday(prefs, "s$si")) win()
                        say(praise())
                    }
                }
            }
        }
    }
}
