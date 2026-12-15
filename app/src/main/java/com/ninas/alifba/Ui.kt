package com.ninas.alifba

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sin

// لوحة «غَيْمَة»: باستيل ناعم وحالِم (الأسماء ثابتة ليتحدّث كل التطبيق)
val Teal = Color(0xFF6E57C8)      // اللون الأساسي: ليلكي
val Gold = Color(0xFFF4B63F)      // النجوم
val Rose = Color(0xFFFF8FB2)      // وردي حلوى
val Ivory = Color(0xFFF7F1FF)     // خلفية فاتحة ليلكية
val Plum = Color(0xFF4A3B63)      // لون النص الداكن
val Orange = Color(0xFFFF9E7A)    // خوخي
val Green = Color(0xFF4FC9A6)     // نعناعي
val Blue = Color(0xFF5C8BD6)      // أزرق لطيف
val DarkGold = Color(0xFFC98A1E)
val Brown = Color(0xFF9A6A48)
val Slate = Color(0xFF8B7FA3)     // رمادي ليلكي للنص الثانوي
val Muted = Color(0xFF6B5E85)     // نص ثانوي أغمق وأوضح من الرمادي العادي

// الإعدادات المشتركة (تُحفظ في SharedPreferences عبر Audio.save)
object Cfg {
    var girl by mutableStateOf(true)
    var pitch by mutableFloatStateOf(1.1f)
    var rate by mutableFloatStateOf(0.8f)
    var reciter by mutableStateOf("Minshawy_Teacher_128kbps")
    var useRecitation by mutableStateOf(true)
    var voiceName by mutableStateOf("")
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

fun retry(): String {
    Sfx.play("wrong", 0.6f)
    return retryText()
}

fun retryText(): String = if (Cfg.girl) "حَاوِلِي مَرَّةً أُخْرَى" else "حَاوِلْ مَرَّةً أُخْرَى"
fun listenLabel(): String = if (Cfg.girl) "🔊 اسمعي" else "🔊 استمع"

// صورة كبيرة تنبض بلطف
@Composable
fun Bouncy(emoji: String, size: Int) {
    val s = if (UiPrefs.reduceMotion) 1f else {
        val t = rememberInfiniteTransition(label = "bounce")
        val v by t.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "scale"
        )
        v
    }
    Text(emoji, Modifier.scale(s), fontSize = size.sp)
}

// احتفال بالقصاصات الملوّنة عند كل إجابة صحيحة
@Composable
fun Confetti(trigger: Int) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0 && !UiPrefs.reduceMotion) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(2200, easing = LinearEasing))
        }
    }
    val p = progress.value
    if (p < 1f) {
        Canvas(Modifier.fillMaxSize()) {
            val colors = listOf(Gold, Rose, Teal, Orange, Green, Blue, Color(0xFFFFD36E))
            // تتلاشى القصاصات في آخر ٢٠٪ من الحركة
            val fade = if (p > 0.8f) (1f - p) / 0.2f else 1f
            for (k in 0 until 60) {
                val delay = (k % 6) * 0.04f
                val t = ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
                val speed = 0.75f + (k % 5) * 0.1f
                val x = size.width * (((k * 37) % 100) / 100f) + sin(t * 6f + k) * 26f
                val y = -30f + size.height * 0.95f * (t * 0.6f + t * t * 0.4f) * speed
                val spin = t * 540f * (if (k % 2 == 0) 1f else -1f) + k * 25f
                val c = colors[k % colors.size].copy(alpha = fade)
                when (k % 3) {
                    0 -> drawCircle(c, 6f + (k % 4) * 3f, Offset(x, y))
                    1 -> rotate(spin, Offset(x, y)) {
                        drawRect(c, Offset(x - 9f, y - 5f), Size(18f, 10f))
                    }
                    else -> rotate(spin, Offset(x, y)) {
                        val r = 11f + (k % 3) * 4f
                        val star = Path().apply {
                            moveTo(x, y - r)
                            lineTo(x + r * 0.28f, y - r * 0.28f)
                            lineTo(x + r, y)
                            lineTo(x + r * 0.28f, y + r * 0.28f)
                            lineTo(x, y + r)
                            lineTo(x - r * 0.28f, y + r * 0.28f)
                            lineTo(x - r, y)
                            lineTo(x - r * 0.28f, y - r * 0.28f)
                            close()
                        }
                        drawPath(star, c)
                    }
                }
            }
        }
    }
}
