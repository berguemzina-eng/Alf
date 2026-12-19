package com.ninas.alifba

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.security.MessageDigest

private fun pinHash(p: String): String =
    MessageDigest.getInstance("SHA-256").digest(("alifba:" + p).toByteArray(Charsets.UTF_8)).joinToString("") { b -> "%02x".format(b) }

@Composable
private fun PinKey(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(74.dp).clip(RoundedCornerShape(37.dp)).background(Color.White)
            .border(3.dp, Gold, RoundedCornerShape(37.dp)).focusClick { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Plum)
    }
}

@Composable
private fun PinPad(onDone: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) { k -> Text(if (k < pin.length) "●" else "○", fontSize = 34.sp, color = Teal) }
        }
        for (row in listOf("123", "456", "789")) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (c in row) {
                    PinKey(c.toString()) {
                        if (pin.length < 4) {
                            pin += c
                            if (pin.length == 4) onDone(pin)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.size(74.dp))
            PinKey("0") {
                if (pin.length < 4) {
                    pin += "0"
                    if (pin.length == 4) onDone(pin)
                }
            }
            PinKey("⌫") { if (pin.isNotEmpty()) pin = pin.dropLast(1) }
        }
    }
}

@Composable
fun PinGate(prefs: SharedPreferences, onOk: () -> Unit) {
    val has = prefs.contains("pin_h")
    var first by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf("") }
    var reset by remember { mutableIntStateOf(0) }
    val title = when {
        has -> "أَدْخِلِ الرَّمْزَ السِّرِّيّ"
        first == null -> "أَنْشِئْ رَمْزًا سِرِّيًّا مِنْ 4 أَرْقَام"
        else -> "أَعِدْ إِدْخَالَ الرَّمْزِ لِلتَّأْكِيد"
    }
    Column(
        Modifier.fillMaxSize().vScroll(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        Text("🔐", fontSize = 60.sp)
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        if (msg.isNotEmpty()) Text(msg, fontSize = 16.sp, color = Rose, textAlign = TextAlign.Center)
        key(reset) {
            PinPad { pin ->
                if (has) {
                    if (pinHash(pin) == prefs.getString("pin_h", "")) onOk() else { msg = "الرَّمْزُ غَيْرُ صَحِيح"; reset += 1 }
                } else if (first == null) {
                    first = pin
                    msg = ""
                    reset += 1
                } else if (first == pin) {
                    prefs.edit().putString("pin_h", pinHash(pin)).apply()
                    onOk()
                } else {
                    first = null
                    msg = "الرَّمْزَانِ غَيْرُ مُتَطَابِقَيْن، حَاوِلْ مِنَ البِدَايَة"
                    reset += 1
                }
            }
        }
    }
}

private val DAY_NAMES = listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")

@Composable
private fun ParentDashboard(prefs: SharedPreferences, stars: Int, onRecord: () -> Unit, onChangePin: () -> Unit) {
    val ctx = LocalContext.current
    val today = Progress.today()
    val days = (6 downTo 0).map { today - it }
    val vals = days.map { prefs.getInt("dl_$it", 0) }
    val maxV = maxOf(1, vals.maxOrNull() ?: 1)
    val mem = Progress.memorizedList(prefs)
    val due = Progress.due(prefs)
    var remOn by remember { mutableStateOf(Reminder.enabled(ctx)) }
    var remH by remember { mutableIntStateOf(Reminder.hour(ctx)) }

    Column(Modifier.fillMaxSize().vScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatBox("🔥", "${Progress.streak(prefs)}", "أَيَّامٌ مُتَتَالِيَة", Modifier.weight(1f))
            StatBox("⭐", "$stars", "نُجُوم", Modifier.weight(1f))
            StatBox("📖", "${mem.size}", "سُوَرٌ مَحْفُوظَة", Modifier.weight(1f))
            StatBox("🔁", "${due.size}", "مُرَاجَعَاتُ اليَوْم", Modifier.weight(1f))
        }
        SettingCard("🗺️ تقرير رحلة الحروف") {
            val jd = Journey.done(prefs)
            Text("تعلّم ${jd} حرفًا من ${LETTERS.size}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Plum)
            ProgressBar(jd.toFloat() / LETTERS.size, Green)
            val weakList = LETTERS.indices.filter { Journey.misses(prefs, it) > 0 }
                .sortedByDescending { Journey.misses(prefs, it) }.take(6)
            if (weakList.isEmpty()) {
                Text("لا توجد حروف صعبة حتى الآن 👍", fontSize = 15.sp, color = Color.Gray)
            } else {
                Text("حروف تحتاج مراجعة: " + weakList.joinToString("  ") { LETTERS[it].ch }, fontSize = 18.sp, color = Rose, fontWeight = FontWeight.Bold)
                Text("زر «مراجعة الحروف» في رحلتي يسأل عنها أولًا.", fontSize = 15.sp, color = Color.Gray)
            }
        }
        SettingCard("🎯 الهَدَفُ اليَوْمِيّ") {
            Text("كَمْ إِنْجَازًا يُتِمُّهُ الطِّفْلُ كُلَّ يَوْمٍ لِيَفْتَحَ صُنْدُوقَ المُفَاجَأَة؟", fontSize = 15.sp, color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (g in listOf(3, 5, 8, 10)) {
                    Pill("$g", if (Progress.DAILY_GOAL == g) Teal else Slate) {
                        Progress.DAILY_GOAL = g
                        prefs.edit().putInt("daily_goal", g).apply()
                    }
                }
            }
            Text("الهَدَفُ الحَالِيّ: ${Progress.DAILY_GOAL}", fontSize = 15.sp, color = Color.Gray)
        }
        SettingCard("🧸 عُمْرُ الطِّفْل") {
            Text("يَكْبُرُ المُحْتَوَى مَعَ الطِّفْلِ تِلْقَائِيًّا كُلَّ سَنَة. حَتَّى 5 سَنَوَات: أَقْسَامٌ بَسِيطَةٌ بِأَزْرَارٍ كَبِيرَة. 6: يُضَافُ التَّعَلُّمُ وَالدِّين. 7: تُضَافُ القِصَص. 8 فَأَكْثَر: كُلُّ شَيْءٍ مَعَ الفِقْه. لَا يُحْذَفُ شَيْء.", fontSize = 15.sp, color = Color.Gray)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((lab, a) in listOf("4" to 4, "5" to 5, "6" to 6, "7" to 7, "8+" to 8)) {
                    val on = if (a == 4) Age.value in 1..4 else if (a == 8) Age.value >= 8 else Age.value == a
                    Pill(lab, if (on) Teal else Slate) { Age.set(prefs, a) }
                }
            }
            Pill("📚 كُلُّ الأَقْسَام", if (Age.value == 0) Teal else Slate) { Age.set(prefs, 0) }
            Text(if (Age.value == 0) "العُمْرُ: غَيْرُ مُحَدَّد" else "العُمْرُ الحَالِيّ: ${Age.value}", fontSize = 15.sp, color = Color.Gray)
        }
        SettingCard("📤 تَقْرِيرُ الأُسْبُوع") {
            Text("أَرْسِلْ مُلَخَّصَ هَذَا الأُسْبُوعِ بِرِسَالَةٍ لِنَفْسِكَ أَوْ لِلْعَائِلَة.", fontSize = 15.sp, color = Color.Gray)
            Pill("📤 شَارِكِ التَّقْرِير", Blue) {
                val kid = Profiles.names(ctx).getOrNull(Profiles.active(ctx)) ?: ""
                val total = vals.sum()
                val activeDays = vals.count { it > 0 }
                val sb = StringBuilder()
                sb.append("📊 تقرير الأسبوع في تطبيق ألف باء").append(if (kid.isNotEmpty()) " — $kid" else "").append("\n\n")
                sb.append("⭐ نجوم هذا الأسبوع: $total\n")
                sb.append("📅 أيام النشاط: $activeDays من 7\n")
                sb.append("🔥 أيام متتالية: ${Progress.streak(prefs)}\n")
                sb.append("🗺️ الحروف المتعلَّمة: ${Journey.done(prefs)} من ${LETTERS.size}\n")
                sb.append("📖 سور محفوظة: ${mem.size}\n")
                if (mem.isNotEmpty()) sb.append(mem.joinToString("، ") { surahLabel(SURAHS[it]) }).append("\n")
                val weak = LETTERS.indices.filter { Journey.misses(prefs, it) > 0 }
                    .sortedByDescending { Journey.misses(prefs, it) }.take(6)
                if (weak.isNotEmpty()) sb.append("🔁 حروف تحتاج مراجعة: ").append(weak.joinToString(" ") { LETTERS[it].ch }).append("\n")
                val i = Intent(Intent.ACTION_SEND)
                i.type = "text/plain"
                i.putExtra(Intent.EXTRA_TEXT, sb.toString())
                ctx.startActivity(Intent.createChooser(i, "تقرير الأسبوع"))
            }
        }
        SettingCard("🎙️ صوت حقيقي") {
            Text("سجّل جمل التطبيق بصوتك ليسمعها طفلك بصوت أمه أو أبيه بدل الصوت الآلي.", fontSize = 15.sp, color = Color.Gray)
            Pill("🎙️ سجّل صوتك (${VoiceBank.recCount})", Rose) { onRecord() }
        }
        SettingCard("📊 نَشَاطُ آخِرِ 7 أَيَّام (نُجُوم)") {
            Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                for (k in days.indices) {
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text("${vals[k]}", fontSize = 15.sp, color = Color.Gray)
                        Box(
                            Modifier.fillMaxWidth().height((8 + 70 * vals[k] / maxV).dp)
                                .clip(RoundedCornerShape(8.dp)).background(if (days[k] == today) Orange else Teal)
                        )
                        Text(DAY_NAMES[(days[k] + 4) % 7], fontSize = 13.sp, color = Plum, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        SettingCard("📖 المَحْفُوظَات") {
            if (mem.isEmpty()) {
                Text("لَمْ يُتِمَّ حِفْظَ سُورَةٍ بَعْد", fontSize = 16.sp, color = Color.Gray)
            } else {
                Text(mem.joinToString("، ") { surahLabel(SURAHS[it]) }, fontSize = 16.sp, lineHeight = 26.sp, color = Plum)
            }
            if (due.isNotEmpty()) {
                Text("🔁 تَحْتَاجُ مُرَاجَعَةً اليَوْم: " + due.joinToString("، ") { surahLabel(SURAHS[it]) }, fontSize = 15.sp, lineHeight = 24.sp, color = Orange)
            }
        }
        SettingCard("✅ عَادَاتُ اليَوْم") {
            Text("${Progress.habitsDone(prefs).size} مِنْ ${Progress.HABITS.size}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Green)
            ProgressBar(Progress.habitsDone(prefs).size.toFloat() / Progress.HABITS.size, Green)
        }
        SettingCard("🔔 التَّذْكِيرُ اليَوْمِيّ") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Choice("🔔 مُفَعَّل", remOn) {
                    Reminder.askNotif { ok ->
                        if (ok) {
                            Reminder.setEnabled(ctx, true)
                            remOn = true
                        } else {
                            Toast.makeText(ctx, "فعّل إذن الإشعارات للتطبيق من إعدادات الهاتف", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                Choice("🔕 مُعَطَّل", !remOn) {
                    Reminder.setEnabled(ctx, false)
                    remOn = false
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((h, label) in listOf(8 to "8 صَبَاحًا", 16 to "4 عَصْرًا", 18 to "6 مَسَاءً", 20 to "8 مَسَاءً")) {
                    Choice(label, remH == h) {
                        Reminder.setHour(ctx, h)
                        remH = h
                    }
                }
            }
            Text("لَا يَظْهَرُ التَّذْكِيرُ إِنْ فَتَحَ الطِّفْلُ التَّطْبِيقَ فِي ذَلِكَ اليَوْم.", fontSize = 15.sp, color = Color.Gray)
        }
        var lim by remember { mutableIntStateOf(ScreenTime.limitMin(ctx)) }
        SettingCard("⏱️ وَقْتُ اللَّعِبِ اليَوْمِيّ") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((m, label) in listOf(0 to "بِلَا حَدّ", 15 to "15 د", 30 to "30 د")) {
                    Choice(label, lim == m) { ScreenTime.setLimit(ctx, m); lim = m }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((m, label) in listOf(45 to "45 د", 60 to "60 د", 90 to "90 د")) {
                    Choice(label, lim == m) { ScreenTime.setLimit(ctx, m); lim = m }
                }
            }
            Text("اسْتَخْدَمَ التَّطْبِيقَ اليَوْمَ: ${ScreenTime.usedSec(prefs) / 60} دَقِيقَة", fontSize = 15.sp, color = Plum)
            Text("عِنْدَ انْتِهَاءِ الوَقْتِ تَظْهَرُ شَاشَةُ رَاحَةٍ، وَيُمْكِنُ لِلْوَالِدَيْنِ زِيَادَةُ 15 دَقِيقَةً بِالرَّمْزِ السِّرِّيّ.", fontSize = 15.sp, color = Color.Gray)
        }
        var names by remember { mutableStateOf(Profiles.names(ctx)) }
        var newName by remember { mutableStateOf("") }
        val act = Profiles.active(ctx)
        SettingCard("👧👦 الأَطْفَال") {
            for ((i, n) in names.withIndex()) {
                Choice((if (i == act) "✅ " else "") + n, i == act) {
                    if (i != act) {
                        Profiles.switchTo(ctx, i)
                        (ctx as? Activity)?.recreate()
                    }
                }
            }
            if (names.size < Profiles.MAX) {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("اسْمُ الطِّفْلِ الجَدِيد") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Pill("➕ أَضِفْ طِفْلًا", Green) {
                    if (Profiles.add(ctx, newName)) {
                        names = Profiles.names(ctx)
                        newName = ""
                    } else {
                        Toast.makeText(ctx, "اكتب اسمًا أولًا", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        var code by remember { mutableStateOf("") }
        SettingCard("💾 نُسْخَةٌ احْتِيَاطِيَّة") {
            Text("احْفَظْ تَقَدُّمَ الطِّفْلِ الحَالِيِّ وَأَرْسِلْهُ لِنَفْسِكَ، وَاسْتَرْجِعْهُ عِنْدَ تَغْيِيرِ الهَاتِف.", fontSize = 15.sp, color = Color.Gray)
            Pill("📤 شَارِكِ النُّسْخَة", Blue) {
                val i = Intent(Intent.ACTION_SEND)
                i.type = "text/plain"
                i.putExtra(Intent.EXTRA_TEXT, Backup.export(prefs))
                ctx.startActivity(Intent.createChooser(i, "نسخة احتياطية"))
            }
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("الصق رمز النسخة هنا") }, modifier = Modifier.fillMaxWidth())
            Pill("📥 اسْتَرْجِعْ", Orange) {
                if (Backup.restore(prefs, code)) {
                    Toast.makeText(ctx, "تم الاسترجاع ✅", Toast.LENGTH_SHORT).show()
                    (ctx as? Activity)?.recreate()
                } else {
                    Toast.makeText(ctx, "الرمز غير صحيح", Toast.LENGTH_LONG).show()
                }
            }
        }
        if (Kiosk.isOwner(ctx)) {
            var kk by remember { mutableIntStateOf(0) }
            val locked = remember(kk) { Kiosk.isOn(ctx) }
            SettingCard("🔒 الجهاز المخصص") {
                Text(if (locked) "القفل مفعّل: لا يمكن تثبيت تطبيقات أو الخروج من هذا التطبيق." else "وضع الصيانة: القفل مفتوح الآن. لا تنس تفعيله بعد الانتهاء.", fontSize = 15.sp, color = Color.Gray)
                if (locked) {
                    Pill("🔓 وضع الصيانة (لتحديث التطبيق)", Orange) {
                        (ctx as? Activity)?.let { Kiosk.release(it) }
                        kk += 1
                    }
                } else {
                    Pill("🔒 فعّل القفل", Green) {
                        (ctx as? Activity)?.let {
                            Kiosk.setup(it)
                            Kiosk.apply(it)
                        }
                        kk += 1
                    }
                    Pill("⚠️ إلغاء الجهاز المخصص نهائيًا", Rose) {
                        (ctx as? Activity)?.let { Kiosk.removeOwner(it) }
                        kk += 1
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Pill("🔄 تَغْيِيرُ الرَّمْز", Slate) { onChangePin() }
        }
    }
}

@Composable
fun ParentScreen(prefs: SharedPreferences, stars: Int) {
    val ctx = LocalContext.current
    val meta = remember { Profiles.meta(ctx) }
    // ترحيل الرمز القديم إلى الملف العام (الرمز واحد لكل الأطفال)
    if (!meta.contains("pin_h") && prefs.contains("pin_h")) {
        meta.edit().putString("pin_h", prefs.getString("pin_h", "")).apply()
    }
    var unlocked by remember { mutableStateOf(false) }
    var recordPage by remember { mutableStateOf(false) }
    if (!unlocked) {
        PinGate(meta) { unlocked = true }
    } else if (recordPage) {
        BackHandler { ParentRecorder.stopAll(); recordPage = false }
        ParentVoiceScreen { recordPage = false }
    } else {
        ParentDashboard(prefs, stars, onRecord = { recordPage = true }) {
            meta.edit().remove("pin_h").apply()
            prefs.edit().remove("pin_h").apply()
            unlocked = false
        }
    }
}

// شاشة الراحة عند انتهاء وقت اللعب اليومي
@Composable
fun LockOverlay(prefs: SharedPreferences) {
    val ctx = LocalContext.current
    val meta = remember { Profiles.meta(ctx) }
    var askPin by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    var reset by remember { mutableIntStateOf(0) }
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF5B46B0), Color(0xFFB85E97))))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        IslamicPattern(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp).vScroll(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Text("🌙", fontSize = 72.sp)
            Text("انْتَهَى وَقْتُ اللَّعِبِ اليَوْم", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
            Text("أَحْسَنْتَ! نَرْتَاحُ الآنَ وَنَلْتَقِي غَدًا بِإِذْنِ اللَّه", fontSize = 18.sp, color = Color(0xFFFFE9B0), textAlign = TextAlign.Center)
            if (!askPin) {
                Pill("🔐 لِلْوَالِدَيْن", Plum) {
                    if (!meta.contains("pin_h")) ScreenTime.grantExtra(ctx, prefs, 15) else askPin = true
                }
            } else {
                Text("أَدْخِلْ رَمْزَ الوَالِدَيْنِ لِزِيَادَةِ 15 دَقِيقَة", fontSize = 17.sp, color = Color.White, textAlign = TextAlign.Center)
                if (msg.isNotEmpty()) Text(msg, fontSize = 15.sp, color = Color(0xFFFFB4B4))
                key(reset) {
                    PinPad { pin ->
                        if (pinHash(pin) == meta.getString("pin_h", "")) {
                            ScreenTime.grantExtra(ctx, prefs, 15)
                        } else {
                            msg = "الرَّمْزُ غَيْرُ صَحِيح"
                            reset += 1
                        }
                    }
                }
            }
        }
    }
}
