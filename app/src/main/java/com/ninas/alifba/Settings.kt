package com.ninas.alifba

import android.content.SharedPreferences
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val TEST = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ، هَٰذَا صَوْتِي"

fun near(a: Float, b: Float): Boolean = kotlin.math.abs(a - b) < 0.06f

@Composable
fun SettingCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().glass(24.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Teal)
        content()
    }
}

@Composable
fun Choice(text: String, selected: Boolean, onClick: () -> Unit) {
    Pill(text, if (selected) Teal else Slate, onClick)
}

@Composable
fun SettingsScreen(say: (String) -> Unit, prefs: SharedPreferences, openParent: () -> Unit) {
    val voices = Audio.voiceNames()
    var vIdx by remember { mutableIntStateOf(voices.indexOf(Cfg.voiceName).coerceAtLeast(0)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingCard("👧👦 المُعَلِّم") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("👧 بِنْت", Cfg.girl) { setGender(true); say(TEST) }
                Choice("👦 وَلَد", !Cfg.girl) { setGender(false); say(TEST) }
            }
        }
        SettingCard("🔠 حَجْمُ الخَطّ") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("🔠 كَبِير", UiPrefs.bigText) {
                    UiPrefs.bigText = true
                    prefs.edit().putBoolean("bigtext", true).apply()
                }
                Choice("🔤 عَادِي", !UiPrefs.bigText) {
                    UiPrefs.bigText = false
                    prefs.edit().putBoolean("bigtext", false).apply()
                }
            }
            Text("يُكَبِّرُ كُلَّ الكِتَابَةِ فِي التَّطْبِيقِ لِتَكُونَ أَوْضَحَ لِلصِّغَار.", fontSize = 15.sp, color = Color.Gray)
        }
        SettingCard("🐢 حَرَكَةٌ هَادِئَة") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("🐢 هَادِئَة", UiPrefs.reduceMotion) {
                    UiPrefs.reduceMotion = true
                    prefs.edit().putBoolean("reducemotion", true).apply()
                }
                Choice("✨ عَادِيَّة", !UiPrefs.reduceMotion) {
                    UiPrefs.reduceMotion = false
                    prefs.edit().putBoolean("reducemotion", false).apply()
                }
            }
            Text("تُوقِفُ الأَشْكَالَ المُتَحَرِّكَةَ وَالقُصَاصَاتِ لِشَاشَةٍ أَهْدَأَ.", fontSize = 15.sp, color = Color.Gray)
        }
        SettingCard("👁️ رَاحَةُ العَيْن") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("🌙 مُفَعَّل", UiPrefs.comfort) {
                    UiPrefs.comfort = true
                    prefs.edit().putBoolean("comfort", true).apply()
                }
                Choice("☀️ عَادِي", !UiPrefs.comfort) {
                    UiPrefs.comfort = false
                    prefs.edit().putBoolean("comfort", false).apply()
                }
            }
            Text("يُلَوِّنُ الشَّاشَةَ بِدِفْءٍ لَطِيفٍ يُرِيحُ العَيْنَ فِي المَسَاء.", fontSize = 15.sp, color = Color.Gray)
        }
        SettingCard("👨‍👩‍👧 لِلْوَالِدَيْن") {
            Pill("🔐 لَوْحَةُ الوَالِدَيْن", Slate) { openParent() }
        }
        val sctx = LocalContext.current
        var sfx by remember { mutableStateOf(prefs.getBoolean("sfx", true)) }
        var dl by remember { mutableStateOf("") }
        var confirmAll by remember { mutableStateOf(false) }
        SettingCard("🔔 مُؤَثِّرَاتُ الصَّوْت") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("🔔 تَشْغِيل", sfx) { sfx = true; prefs.edit().putBoolean("sfx", true).apply() }
                Choice("🔕 إِيقَاف", !sfx) { sfx = false; prefs.edit().putBoolean("sfx", false).apply() }
            }
        }
        SettingCard("📥 التِّلَاوَةُ بِلَا إِنْتَرْنِت") {
            Text("حَمِّلْ تِلَاوَةَ سُوَرِ الأَطْفَالِ مَرَّةً وَاحِدَةً لِتَعْمَلَ دُونَ إِنْتَرْنِت.", fontSize = 15.sp, color = Plum)
            Pill("📥 حَمِّلْ سُوَرَ الأَطْفَال", Blue) {
                if (Audio.downloading) return@Pill
                dl = "جَارٍ التَّحْمِيل…"
                Audio.downloadMany(KID_IDS, { d, t -> dl = "$d / $t" }) { ok ->
                    dl = if (ok) "اكْتَمَلَ التَّحْمِيل ✅" else "تَعَذَّرَ إِكْمَالُ التَّحْمِيل، تَأَكَّدْ مِنَ الإِنْتَرْنِت"
                    Toast.makeText(sctx, if (ok) "تم التحميل ✅" else "تعذّر التحميل", Toast.LENGTH_SHORT).show()
                }
            }
            Pill(if (confirmAll) "⚠️ اضْغَطْ مَرَّةً أُخْرَى لِلتَّأْكِيد" else "📖 حَمِّلِ المُصْحَفَ كَامِلًا", Plum) {
                if (Audio.downloading) {
                    // تنزيل آخر يعمل الآن
                } else if (!confirmAll) {
                    confirmAll = true
                } else {
                    confirmAll = false
                    dl = "جَارٍ التَّحْمِيل…"
                    Audio.downloadMany(ALL_IDS, { d, t -> dl = "$d / $t" }) { ok ->
                        dl = if (ok) "اكْتَمَلَ تَحْمِيلُ المُصْحَف ✅" else "تَعَذَّرَ إِكْمَالُ التَّحْمِيل، أَعِدِ المُحَاوَلَةَ لِيُكْمِلَ مِنْ حَيْثُ تَوَقَّف"
                    }
                }
            }
            Text("تَحْمِيلُ المُصْحَفِ كَامِلًا يَحْتَاجُ مِسَاحَةً كَبِيرَةً (مِئَاتِ المِيغَابَايْت)، وَالأَفْضَلُ عَلَى شَبَكَةِ وَايْ فَاي.", fontSize = 15.sp, color = Color.Gray)
            val shown = if (dl.isEmpty() && Audio.downloading) "جَارٍ التَّحْمِيل…" else dl
            if (shown.isNotEmpty()) Text(shown, fontSize = 15.sp, color = Teal, fontWeight = FontWeight.Bold)
        }
        SettingCard("🎙️ صَوْتُ الهَاتِف (احْتِيَاطِيّ)") {
            if (voices.isEmpty()) {
                Text("لَمْ أَجِدْ صَوْتًا عَرَبِيًّا. ثَبِّتْهُ مِنْ إِعْدَادَاتِ الهَاتِف ← تَحْوِيلُ النَّصِّ إِلَى كَلَام", fontSize = 16.sp, color = Plum)
            } else {
                Text("الصَّوْتُ ${vIdx + 1} مِنْ ${voices.size}", fontSize = 18.sp, color = Plum)
                Text(voices[vIdx], fontSize = 15.sp, color = Color.Gray)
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
        SettingCard("🧑 صَوْتٌ بَشَرِيٌّ حَقِيقِيّ") {
            Text(
                "كُلُّ الكَلَامِ فِي التَّطْبِيقِ (الحُرُوفُ وَالكَلِمَاتُ وَالأَرْقَامُ وَالأَلْعَابُ) يُقْرَأُ بِصَوْتٍ بَشَرِيٍّ مُسَجَّلٍ دَاخِلَ التَّطْبِيقِ، وَيَعْمَلُ بِلَا إِنْتَرْنِت. اخْتَرْ بِنْت أَوْ وَلَد فِي الأَعْلَى.",
                fontSize = 15.sp, color = Plum
            )
            Pill("▶ جَرِّبِ الصَّوْتَ", Green) { say(TEST) }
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
                fontSize = 15.sp, color = Color.Gray, textAlign = TextAlign.Center
            )
        }
    }
}
