package com.ninas.alifba

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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

private const val TEST = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ، هَٰذَا صَوْتِي"

fun near(a: Float, b: Float): Boolean = kotlin.math.abs(a - b) < 0.06f

@Composable
fun SettingCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Teal)
        content()
    }
}

@Composable
fun Choice(text: String, selected: Boolean, onClick: () -> Unit) {
    Pill(text, if (selected) Teal else Color(0xFFB8B0A6), onClick)
}

@Composable
fun SettingsScreen(say: (String) -> Unit) {
    val voices = Audio.voiceNames()
    var vIdx by remember { mutableIntStateOf(voices.indexOf(Cfg.voiceName).coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingCard("👧👦 المُعَلِّم") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("👧 بِنْت", Cfg.girl) { setGender(true); say(TEST) }
                Choice("👦 وَلَد", !Cfg.girl) { setGender(false); say(TEST) }
            }
        }
        SettingCard("🎙️ صَوْتُ الهَاتِف") {
            if (voices.isEmpty()) {
                Text("لَمْ أَجِدْ صَوْتًا عَرَبِيًّا. ثَبِّتْهُ مِنْ إِعْدَادَاتِ الهَاتِف ← تَحْوِيلُ النَّصِّ إِلَى كَلَام", fontSize = 16.sp, color = Plum)
            } else {
                Text("الصَّوْتُ ${vIdx + 1} مِنْ ${voices.size}", fontSize = 18.sp, color = Plum)
                Text(voices[vIdx], fontSize = 13.sp, color = Color.Gray)
                Pill("🔄 صَوْتٌ آخَر") {
                    vIdx = (vIdx + 1) % voices.size
                    Audio.chooseVoice(vIdx)
                    say(TEST)
                }
            }
        }
        SettingCard("🎚️ نَبْرَةُ الصَّوْت") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("رَفِيعَة", near(Cfg.pitch, 1.3f)) { Cfg.pitch = 1.3f; Audio.applyTts(); Audio.save(); say(TEST) }
                Choice("مُتَوَسِّطَة", near(Cfg.pitch, 1.1f)) { Cfg.pitch = 1.1f; Audio.applyTts(); Audio.save(); say(TEST) }
                Choice("غَلِيظَة", near(Cfg.pitch, 0.85f)) { Cfg.pitch = 0.85f; Audio.applyTts(); Audio.save(); say(TEST) }
            }
        }
        SettingCard("🐢 سُرْعَةُ الكَلَام") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("بَطِيئَة", near(Cfg.rate, 0.65f)) { Cfg.rate = 0.65f; Audio.applyTts(); Audio.save(); say(TEST) }
                Choice("عَادِيَّة", near(Cfg.rate, 0.8f)) { Cfg.rate = 0.8f; Audio.applyTts(); Audio.save(); say(TEST) }
                Choice("سَرِيعَة", near(Cfg.rate, 1.0f)) { Cfg.rate = 1.0f; Audio.applyTts(); Audio.save(); say(TEST) }
            }
        }
        SettingCard("🧑 صَوْتٌ بَشَرِيٌّ حَقِيقِيّ (اختياري)") {
            var key by remember { mutableStateOf(Cfg.cloudKey) }
            var region by remember { mutableStateOf(Cfg.cloudRegion) }
            Text(
                "لِيَكُونَ كُلُّ الكَلَامِ بِصَوْتٍ بَشَرِيٍّ عَصَبِيٍّ بَدَلَ صَوْتِ الهَاتِف: أَنْشِئْ مَفْتَاحَ Azure Speech المَجَّانِيّ وَالصِقْهُ هُنَا. يُخَزَّنُ كُلُّ مَقْطَعٍ بَعْدَ أَوَّلِ مَرَّة.",
                fontSize = 14.sp, color = Plum
            )
            OutlinedTextField(
                value = key, onValueChange = { key = it; Cfg.cloudKey = it.trim(); Audio.save() },
                label = { Text("Speech key") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = region, onValueChange = { region = it; Cfg.cloudRegion = it.trim(); Audio.save() },
                label = { Text("Region (westeurope / francecentral ...)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("🇲🇦 لَهْجَةٌ مَغْرِبِيَّة", Cfg.cloudAccent == "MA") { Cfg.cloudAccent = "MA"; Audio.save() }
                Choice("فُصْحَى (السُّعُودِيَّة)", Cfg.cloudAccent == "SA") { Cfg.cloudAccent = "SA"; Audio.save() }
            }
            Pill("▶ جَرِّبِ الصَّوْتَ البَشَرِيّ", Green) { say(TEST) }
            Text(if (Cfg.cloudKey.isBlank()) "الحَالَة: غَيْرُ مُفَعَّل (صَوْتُ الهَاتِف)" else "الحَالَة: مُفَعَّلٌ — ${Cloud.voiceName()}", fontSize = 13.sp, color = Color.Gray)
        }
        SettingCard("🎧 التِّلَاوَةُ المُسَجَّلَة") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("مُفَعَّلَة", Cfg.useRecitation) { Cfg.useRecitation = true; Audio.save() }
                Choice("مُعَطَّلَة", !Cfg.useRecitation) { Cfg.useRecitation = false; Audio.save() }
            }
            for (r in RECITERS) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (Cfg.reciter == r.folder) Color(0xFFDFF3E4) else Color(0xFFF6F1E8))
                        .clickable { Cfg.reciter = r.folder; Audio.save() }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(if (Cfg.reciter == r.folder) "✅" else "⚪", fontSize = 18.sp)
                    Text(r.title, fontSize = 17.sp, color = Plum)
                }
            }
            Pill("▶ جَرِّبِ التِّلَاوَة", Green) { Audio.playAyah(0, 1, SURAHS[0].ayahs[1]) }
            Text(
                "تُحَمَّلُ كُلُّ آيَةٍ مِنَ الإِنْتَرْنِت مَرَّةً وَاحِدَة ثُمَّ تُحْفَظُ فِي الهَاتِف، فَتَعْمَلُ بَعْدَهَا بِلَا إِنْتَرْنِت. إِذَا تَعَذَّرَ التَّحْمِيلُ يُقْرَأُ النَّصُّ بِصَوْتِ الهَاتِف.",
                fontSize = 13.sp, color = Color.Gray, textAlign = TextAlign.Center
            )
        }
    }
}
