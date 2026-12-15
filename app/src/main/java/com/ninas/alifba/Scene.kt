package com.ninas.alifba

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.sin

// خلفيات مرسومة لمشاهد القصص (بحر، صحراء، ليل، جبال، بستان، مدينة، سماء) بلا أي وجوه
enum class SceneKind { SEA, DESERT, NIGHT, MOUNTAIN, GARDEN, TOWN, SKY }

private val SEA = setOf("🌊", "🚢", "🐋", "🏝️", "🧺", "🌧️", "🕊️")
private val DESERT = setOf("🏜️", "🐪", "💧", "💦", "🏃‍♀️", "🥵", "🐫", "🏃", "🚶", "👣", "🐘", "🛑", "🐑")
private val NIGHT = setOf("🌙", "✨", "🌑", "🕯️", "☁️", "🌟", "⭐", "🌅")
private val MOUNTAIN = setOf("⛰️", "🔥", "❄️", "🪨", "🌄", "🌪️", "⚡", "🕳️", "🐍")
private val GARDEN = setOf("🌳", "🌴", "🌿", "🌸", "🍃", "🌾", "🐜", "🐦", "🌍", "🎉", "🐱")
private val TOWN = setOf("🏠", "🏰", "🏛️", "🕋", "🕌", "🏪", "🏙️", "👑", "🏡", "🧱", "🚪", "📖", "📚", "🗿")

fun sceneOf(art: String): SceneKind = when (art) {
    in SEA -> SceneKind.SEA
    in DESERT -> SceneKind.DESERT
    in NIGHT -> SceneKind.NIGHT
    in MOUNTAIN -> SceneKind.MOUNTAIN
    in GARDEN -> SceneKind.GARDEN
    in TOWN -> SceneKind.TOWN
    else -> SceneKind.SKY
}

@Composable
fun SceneBackdrop(kind: SceneKind, modifier: Modifier) {
    val phase = if (UiPrefs.reduceMotion) 0.3f else {
        val t = rememberInfiniteTransition(label = "scene")
        val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart), label = "phase")
        v
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val night = kind == SceneKind.NIGHT
        // السماء
        val sky = when (kind) {
            SceneKind.NIGHT -> listOf(Color(0xFF1B2A4A), Color(0xFF3B4C7A))
            SceneKind.DESERT -> listOf(Color(0xFFFFD58A), Color(0xFFFFF1D0))
            SceneKind.SEA -> listOf(Color(0xFF8FD3F4), Color(0xFFE0F6FF))
            else -> listOf(Color(0xFFA8E0F0), Color(0xFFFFF8EC))
        }
        drawRect(Brush.verticalGradient(sky))
        // الشمس أو القمر والنجوم
        if (night) {
            for (k in 0 until 18) {
                val x = ((k * 97) % 100) / 100f * w
                val y = ((k * 53) % 55) / 100f * h
                val tw = 0.5f + 0.5f * sin((phase * 2 * PI + k).toFloat())
                drawCircle(Color.White.copy(alpha = 0.4f + 0.5f * tw), radius = 2.5f + (k % 3), center = Offset(x, y))
            }
            drawCircle(Color(0xFFFFF3C4), radius = h * 0.11f, center = Offset(w * 0.82f, h * 0.2f))
            drawCircle(sky[0], radius = h * 0.10f, center = Offset(w * 0.86f, h * 0.17f))
        } else {
            drawCircle(Color(0x55FFE08A), radius = h * 0.17f, center = Offset(w * 0.82f, h * 0.2f))
            drawCircle(Color(0xFFFFD25A), radius = h * 0.11f, center = Offset(w * 0.82f, h * 0.2f))
            // غيمة تتحرك
            val cx = (phase * 1.3f % 1.3f - 0.15f) * w
            for ((dx, r) in listOf(0f to 0.06f, 0.06f to 0.08f, 0.13f to 0.055f)) {
                drawCircle(Color.White.copy(alpha = 0.85f), radius = h * r, center = Offset(cx + dx * w, h * 0.22f))
            }
        }
        // الأرض حسب المشهد
        when (kind) {
            SceneKind.SEA -> {
                for (layer in 0..2) {
                    val base = h * (0.62f + layer * 0.12f)
                    val p = Path()
                    p.moveTo(0f, h)
                    var x = 0f
                    while (x <= w + 10f) {
                        val y = base + sin((x / w * 4 * PI + phase * 2 * PI + layer).toFloat()) * h * 0.025f
                        p.lineTo(x, y)
                        x += 10f
                    }
                    p.lineTo(w, h)
                    p.close()
                    drawPath(p, listOf(Color(0xFF5BB8E0), Color(0xFF3A93C8), Color(0xFF2273A8))[layer])
                }
            }
            SceneKind.DESERT -> {
                hill(w, h, 0.62f, 0.10f, Color(0xFFF0C27B), 0.3f)
                hill(w, h, 0.72f, 0.08f, Color(0xFFE3A857), 0.75f)
            }
            SceneKind.MOUNTAIN -> {
                val p = Path()
                p.moveTo(0f, h)
                p.lineTo(w * 0.05f, h * 0.7f); p.lineTo(w * 0.3f, h * 0.3f); p.lineTo(w * 0.52f, h * 0.65f)
                p.lineTo(w * 0.72f, h * 0.38f); p.lineTo(w, h * 0.72f); p.lineTo(w, h); p.close()
                drawPath(p, Color(0xFF8C7B6B))
                hill(w, h, 0.82f, 0.05f, Color(0xFF6E9E5B), 0.5f)
            }
            SceneKind.GARDEN -> {
                hill(w, h, 0.66f, 0.07f, Color(0xFF8BCB74), 0.35f)
                hill(w, h, 0.78f, 0.06f, Color(0xFF5FA85A), 0.7f)
            }
            SceneKind.TOWN -> {
                val ground = h * 0.78f
                val houses = listOf(0.04f to 0.2f, 0.27f to 0.3f, 0.6f to 0.22f, 0.8f to 0.16f)
                for ((k, hs) in houses.withIndex()) {
                    val hh = h * hs.second
                    drawRect(
                        listOf(Color(0xFFF3E1C0), Color(0xFFEAD3A8), Color(0xFFF6E8CF), Color(0xFFE7CFA0))[k],
                        topLeft = Offset(w * hs.first, ground - hh), size = Size(w * 0.16f, hh)
                    )
                }
                drawRect(Color(0xFFD9B98A), topLeft = Offset(0f, ground), size = Size(w, h - ground))
            }
            SceneKind.NIGHT -> hill(w, h, 0.8f, 0.05f, Color(0xFF2B3A5E), 0.5f)
            SceneKind.SKY -> hill(w, h, 0.8f, 0.05f, Color(0xFFB7DDA0), 0.5f)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.hill(w: Float, h: Float, base: Float, amp: Float, color: Color, peak: Float) {
    val p = Path()
    p.moveTo(0f, h)
    var x = 0f
    while (x <= w + 10f) {
        val d = (x / w - peak)
        val y = h * base - h * amp * kotlin.math.exp(-d * d * 8f) - h * amp * 0.3f * sin((x / w * 3 * PI).toFloat())
        p.lineTo(x, y)
        x += 10f
    }
    p.lineTo(w, h)
    p.close()
    drawPath(p, color)
}
