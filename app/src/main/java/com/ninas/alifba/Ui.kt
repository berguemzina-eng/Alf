package com.ninas.alifba

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Teal = Color(0xFF0F5C63)
val Gold = Color(0xFFF4B63F)
val Rose = Color(0xFFE86A92)
val Ivory = Color(0xFFFFF8EC)
val Plum = Color(0xFF4A2C5A)
val Orange = Color(0xFFE08A2E)
val Green = Color(0xFF3E8E5B)
val Blue = Color(0xFF3F7CAC)
val DarkGold = Color(0xFFB8860B)
val Brown = Color(0xFF8E5A3C)
val Slate = Color(0xFF5E6B7D)

// الإعدادات المشتركة (تُحفظ في SharedPreferences عبر Audio.save)
object Cfg {
    var girl by mutableStateOf(true)
    var pitch by mutableFloatStateOf(1.1f)
    var rate by mutableFloatStateOf(0.8f)
    var reciter by mutableStateOf("Minshawy_Teacher_128kbps")
    var useRecitation by mutableStateOf(true)
    var voiceName by mutableStateOf("")
    var cloudKey by mutableStateOf("")
    var cloudRegion by mutableStateOf("westeurope")
    var cloudAccent by mutableStateOf("MA")
}

fun setGender(girl: Boolean) {
    Cfg.girl = girl
    Cfg.pitch = if (girl) 1.1f else 0.85f
    Audio.applyTts()
    Audio.save()
}

fun praise(): String = listOf(
    "مَا شَاءَ اللَّه",
    "الحَمْدُ لِلَّه",
    if (Cfg.girl) "أَحْسَنْتِ، بَارَكَ اللَّهُ فِيكِ" else "أَحْسَنْتَ، بَارَكَ اللَّهُ فِيكَ"
).random()

fun retry(): String = if (Cfg.girl) "حَاوِلِي مَرَّةً أُخْرَى" else "حَاوِلْ مَرَّةً أُخْرَى"
fun listenLabel(): String = if (Cfg.girl) "🔊 اسمعي" else "🔊 استمع"

@Composable
fun Pill(text: String, color: Color = Teal, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(24.dp)).background(color).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(text, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Tile(emoji: String, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(color, color.copy(alpha = 0.72f))))
            .clickable(onClick = onClick).padding(8.dp),
        Arrangement.Center, Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 52.sp)
        Text(label, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

// صورة كبيرة تنبض بلطف
@Composable
fun Bouncy(emoji: String, size: Int) {
    val t = rememberInfiniteTransition(label = "bounce")
    val s by t.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "scale"
    )
    Text(emoji, Modifier.scale(s), fontSize = size.sp)
}

// احتفال بالقصاصات الملوّنة عند كل إجابة صحيحة
@Composable
fun Confetti(trigger: Int) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1400))
        }
    }
    val p = progress.value
    if (p < 1f) {
        Canvas(Modifier.fillMaxSize()) {
            val colors = listOf(Gold, Rose, Teal, Orange, Green, Blue)
            for (k in 0 until 40) {
                val x = size.width * (((k * 37) % 100) / 100f)
                val y = size.height * (p * (0.55f + (k % 5) * 0.12f)) - 30f
                drawCircle(colors[k % colors.size], 8f + (k % 4) * 4f, Offset(x, y))
            }
        }
    }
}
