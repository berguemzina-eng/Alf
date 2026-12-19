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

// دفتر الشكر: تختار الطفلة ما تشكر الله عليه اليوم. نجمة واحدة في اليوم، ويُحسب عدد الأيام.

private class ThItem(val emoji: String, val label: String, val speech: String)

private val TH_ITEMS = listOf(
    ThItem("👨‍👩‍👧", "أمي وأبي", "أُمِّي وَأَبِي"),
    ThItem("🏠", "بيتي", "بَيْتِي"),
    ThItem("🍞", "طعامي", "طَعَامِي"),
    ThItem("💪", "صحتي", "صِحَّتِي"),
    ThItem("🧒", "أصدقائي", "أَصْدِقَائِي"),
    ThItem("🏫", "مدرستي", "مَدْرَسَتِي"),
    ThItem("🛌", "نومي الهادئ", "نَوْمِي الهَادِئ"),
    ThItem("💧", "الماء", "المَاء"),
    ThItem("☀️", "الشمس", "الشَّمْس"),
    ThItem("🐑", "الحيوانات", "الحَيَوَانَات"),
    ThItem("📖", "القرآن", "القُرْآن"),
    ThItem("🕌", "الإسلام", "الإِسْلَام")
)

private fun thToday(prefs: SharedPreferences): MutableSet<String> {
    val d = Progress.today()
    return if (prefs.getInt("th_day", -1) == d) (prefs.getStringSet("th_set", emptySet()) ?: emptySet()).toMutableSet() else mutableSetOf()
}

@Composable
fun ThanksScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit) {
    var chosen by remember { mutableStateOf(thToday(prefs).toSet()) }
    var days by remember { mutableIntStateOf(prefs.getInt("th_days", 0)) }
    val toggle: (Int) -> Unit = { i ->
        val id = i.toString()
        val cur = thToday(prefs)
        if (id in cur) cur.remove(id) else cur.add(id)
        val newDay = cur.isNotEmpty() && prefs.getInt("th_cday", -1) != Progress.today()
        val e = prefs.edit().putInt("th_day", Progress.today()).putStringSet("th_set", cur)
        if (newDay) {
            days += 1
            e.putInt("th_days", days).putInt("th_cday", Progress.today())
        }
        e.apply()
        chosen = cur.toSet()
        if (id in cur) {
            Sfx.play("pop")
            say("الحَمْدُ لِلَّهِ عَلَى ${TH_ITEMS[i].speech}")
            if (newDay) win()
        }
    }
    Column(Modifier.fillMaxSize().vScroll(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ماذا أشكر الله عليه اليوم؟", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Text("اضغط على ما تحب أن تشكر الله عليه", fontSize = 16.sp, color = Muted, textAlign = TextAlign.Center)
        for (row in TH_ITEMS.indices.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in row) {
                    val on = i.toString() in chosen
                    val shape = RoundedCornerShape(22.dp)
                    Column(
                        Modifier.weight(1f).clip(shape).background(if (on) Color(0xFFFFE08A) else Color.White)
                            .border(if (on) 5.dp else 2.dp, if (on) Green else Color.LightGray, shape)
                            .focusClick { toggle(i) }.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(TH_ITEMS[i].emoji, fontSize = 40.sp)
                        Text(TH_ITEMS[i].label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                    }
                }
                for (k in row.size until 3) Spacer(Modifier.weight(1f))
            }
        }
        Text(if (chosen.isEmpty()) "اختر شيئًا تشكر الله عليه" else "الحمد لله 🌟", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Green)
        Text("شكرت الله في $days يوم", fontSize = 16.sp, color = Muted)
    }
}
