package com.ninas.alifba

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.delay
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// لون النص الفاتح فوق الخلفية الليلية
private val WelcomeCream = Color(0xFFEDE6FA)

// شاشة الترحيب أول مرة: الاسم، بنت أو ولد، الشخصية، رمز الوالدين، ثم نبدأ الرحلة
@Composable
fun WelcomeScreen(prefs: SharedPreferences, say: (String) -> Unit, done: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val meta = remember { Profiles.meta(ctx) }
    val needPin = remember { !meta.contains("pin_h") }
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var avatar by remember { mutableIntStateOf(prefs.getInt("avatar", 0)) }
    val starters = remember { Progress.AVATARS.withIndex().filter { it.value.second <= 1 }.map { it.index } }

    // زر الرجوع في الهاتف يرجع خطوة (ولا يعود إلى خطوة الرمز السري بعد إنشائه)
    BackHandler(step > 0) {
        step = when (step) {
            4, 5 -> 3
            else -> step - 1
        }
    }

    // على التلفاز: نضع التركيز على أول زر حتى يعمل الريموت فورًا
    val focusManager = LocalFocusManager.current
    LaunchedEffect(step) {
        if (UiPrefs.tv) {
            delay(500)
            runCatching { focusManager.moveFocus(FocusDirection.Next) }
        }
    }
    LaunchedEffect(step) {
        when (step) {
            0 -> say("السَّلَامُ عَلَيْكُمْ، أَهْلًا بِكَ فِي أَلِف بَاء. كَمْ عُمْرُ طِفْلِك؟")
            2 -> say("هَلْ أَنْتَ بِنْتٌ أَمْ وَلَد؟")
            3 -> say("اخْتَرْ صَدِيقَكَ فِي الرِّحْلَة")
            5 -> say("هَيَّا نَبْدَأُ الرِّحْلَة")
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
    ) {
        // نقاط الخطوات
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (k in 0..5) {
                Box(Modifier.size(if (k == step) 14.dp else 10.dp).clip(CircleShape).background(if (k <= step) Gold else Color.White.copy(alpha = 0.25f)))
            }
        }
        when (step) {
            0 -> {
                Bouncy("🌙", if (UiPrefs.tv) 56 else 100)
                Text("أهلًا بك في ألف باء", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Gold, textAlign = TextAlign.Center)
                Text("كَمْ عُمْرُ طِفْلِك؟", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = WelcomeCream, textAlign = TextAlign.Center)
                val ages = listOf(Triple("4 فَأَقَلّ", 4, Teal), Triple("5", 5, Rose), Triple("6", 6, Orange), Triple("7", 7, Green), Triple("8 فَأَكْثَر", 8, Blue))
                for (row in ages.chunked(if (UiPrefs.tv) 5 else 3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for ((label, age, col) in row) {
                            Box(
                                Modifier.size(96.dp).bounceClick {
                                    Age.set(prefs, age)
                                    Sfx.play("success")
                                    done(false)
                                }.clip(RoundedCornerShape(26.dp)).background(col),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                Text("بِلَا كِتَابَةِ اسْمٍ، نَدْخُلُ مُبَاشَرَةً", fontSize = 16.sp, color = WelcomeCream, textAlign = TextAlign.Center)
                Pill("📝 إِعْدَادٌ كَامِل (الاسْمُ وَالشَّخْصِيَّة)", Slate) { Sfx.play("pop"); step = 1 }
            }
            1 -> {
                Bouncy("✏️", 80)
                Text("ما اسم طفلك؟", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Gold)
                // الحقل داخل بطاقة بيضاء ليبقى النص والعنوان مقروءين على الخلفية الليلية
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)) {
                    OutlinedTextField(
                        value = name, onValueChange = { if (it.length <= 20) name = it },
                        label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("تخطّي", Slate) { step = 2 }
                    Pill("التالي ➜", Rose) {
                        if (name.isNotBlank()) Profiles.rename(ctx, Profiles.active(ctx), name)
                        Sfx.play("pop")
                        step = 2
                    }
                }
            }
            2 -> {
                Text("بنت أم ولد؟", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Gold)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (girl in listOf(true, false)) {
                        Column(
                            Modifier.size(156.dp).bounceClick {
                                setGender(girl)
                                Audio.save()
                                Sfx.play("pop")
                                step = 3
                            }.clip(RoundedCornerShape(32.dp))
                                .background(if (girl) Rose else Blue),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(if (girl) "👧" else "👦", fontSize = 70.sp)
                            Text(if (girl) "بنت" else "ولد", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
            3 -> {
                Text("اختر صديقك في الرحلة", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Gold, textAlign = TextAlign.Center)
                Bouncy(Progress.AVATARS[avatar].first, 100)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (a in starters) {
                        Box(
                            Modifier.size(84.dp).bounceClick {
                                avatar = a
                                prefs.edit().putInt("avatar", a).apply()
                                Sfx.play("pop")
                            }.clip(CircleShape).background(Color.White)
                                .border(4.dp, if (a == avatar) Gold else Color.Transparent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(Progress.AVATARS[a].first, fontSize = 44.sp)
                        }
                    }
                }
                Text("تفتح شخصيات أخرى كلما ارتفع مستواك ⭐", fontSize = 16.sp, color = WelcomeCream, textAlign = TextAlign.Center)
                Pill("التالي ➜", Rose) { step = if (needPin) 4 else 5 }
            }
            4 -> {
                Text("للوالدين: رمز سري يحمي الإعدادات والمشاركة", fontSize = 18.sp, color = WelcomeCream, textAlign = TextAlign.Center)
                // لوحة الرمز نصوصها داكنة، فنضعها داخل بطاقة فاتحة
                Box(Modifier.fillMaxWidth().height(520.dp).glass(24.dp).padding(8.dp)) {
                    PinGate(meta) { step = 5 }
                }
                Pill("لاحقًا", Slate) { step = 5 }
            }
            else -> {
                Bouncy(Progress.avatar(prefs), 110)
                Text("هيا نبدأ الرحلة! 🗺️", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Gold, textAlign = TextAlign.Center)
                Text("نبدأ بحرف الألف، وكل حرف تتعلمه يفتح الذي بعده", fontSize = 19.sp, color = WelcomeCream, textAlign = TextAlign.Center)
                Pill("ابدأ ➜", Rose) { Sfx.play("success"); done(true) }
                Pill("الصفحة الرئيسية", Slate) { done(false) }
            }
        }
    }
}
