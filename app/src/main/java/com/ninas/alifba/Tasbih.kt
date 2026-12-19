package com.ninas.alifba

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// المسبحة: تضغط الطفلة على الحلقة فتمتلئ الخرزات واحدة واحدة حتى العدد المطلوب (10 للصغيرة، أو 33 و34 مثل الكبار).

private class Dhikr(val text: String, val full: Int, val color: Color)

private val DHIKRS = listOf(
    Dhikr("سُبْحَانَ اللَّه", 33, Teal),
    Dhikr("الحَمْدُ لِلَّه", 33, Green),
    Dhikr("اللَّهُ أَكْبَر", 34, Orange),
    Dhikr("أَسْتَغْفِرُ اللَّه", 33, Plum)
)

// نجمة واحدة لكل ذكر في اليوم
private fun tsFirstToday(prefs: SharedPreferences, id: String): Boolean {
    val d = Progress.today()
    val seen = if (prefs.getInt("ts_day", -1) == d) (prefs.getStringSet("ts_set", emptySet()) ?: emptySet()).toMutableSet() else mutableSetOf()
    val first = seen.add(id)
    if (first) prefs.edit().putInt("ts_day", d).putStringSet("ts_set", seen).apply()
    return first
}

@Composable
fun TasbihScreen(prefs: SharedPreferences, say: (String) -> Unit, win: () -> Unit) {
    var di by remember { mutableIntStateOf(0) }
    var big by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(0) }
    val d = DHIKRS[di]
    val target = if (big) d.full else 10
    val done = count >= target
    val tap: () -> Unit = {
        if (done) {
            count = 1
            say(d.text)
        } else {
            count += 1
            Sfx.play("pop")
            if (count == 1) say(d.text)
            if (count >= target) {
                say("${d.text}. ${praise()}")
                if (tsFirstToday(prefs, "d$di")) win()
            }
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().hScroll(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, x) in DHIKRS.withIndex()) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier.clip(shape).background(if (i == di) Color(0xFFFFE08A) else Color.White)
                        .border(if (i == di) 4.dp else 2.dp, if (i == di) Plum else Color.LightGray, shape)
                        .focusClick { di = i; count = 0; say(x.text) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) { Text(x.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum) }
            }
        }
        Text(d.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = d.color, textAlign = TextAlign.Center, modifier = Modifier.focusClick { say(d.text) })
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val side = if (maxWidth < maxHeight) maxWidth else maxHeight
            Box(Modifier.size(side).clip(CircleShape).focusClick { tap() }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.4f
                    val br = min(r * 2f * PI.toFloat() / target * 0.36f, r * 0.17f)
                    val c = Offset(size.width / 2f, size.height / 2f)
                    for (i in 0 until target) {
                        val a = (-90f + 360f * i / target) * PI.toFloat() / 180f
                        drawCircle(if (i < count) d.color else Color(0xFFD9D4E4), br, Offset(c.x + r * cos(a), c.y + r * sin(a)))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (done) "🎉" else "$count", fontSize = 72.sp, fontWeight = FontWeight.Bold, color = Plum)
                    Text("$count / $target", fontSize = 20.sp, color = Muted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Pill("↺ من جديد", Slate) { count = 0 }
            Pill(if (big) "العدد: ${d.full}" else "العدد: 10", Blue) { big = !big; count = 0 }
        }
    }
}
