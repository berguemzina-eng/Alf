package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

// إعداد: هل الطفل بنت أم ولد (يغيّر صيغة المخاطبة فقط)
object Cfg {
    var girl by mutableStateOf(true)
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
    Column(modifier.clip(RoundedCornerShape(32.dp)).background(color).clickable(onClick = onClick).padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 52.sp)
        Text(label, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
