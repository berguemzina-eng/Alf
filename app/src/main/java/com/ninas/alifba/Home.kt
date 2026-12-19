package com.ninas.alifba

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.SharedPreferences
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.LocalTextStyle
import kotlinx.coroutines.delay
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private var greeted = false

class HomeTile(val emoji: String, val label: String, val color: Color, val to: Screen)

class HomeSection(val title: String, val tiles: List<HomeTile>)

@Composable
fun HomeScreen(say: (String) -> Unit, prefs: SharedPreferences, stars: Int, go: (Screen) -> Unit) {
    val sections = listOf(
        HomeSection("📖 القُرْآنُ وَدِينِي", listOf(
            HomeTile("📖", "القُرْآنُ الكَرِيم", Teal, Screen.Quran),
            HomeTile("🤲", "الأَدْعِيَة", Color(0xFF2E7D6B), Screen.Cards(1)),
            HomeTile("📚", "قَصَصُ الأَنْبِيَاء", Color(0xFF7B5EA7), Screen.Cards(3)),
            HomeTile("🌟", "أَسْمَاءُ اللَّه", DarkGold, Screen.Cards(2)),
            HomeTile("🕌", "دِينِي الجَمِيل", Plum, Screen.Cards(0)),
            HomeTile("🚿", "الوُضُوء", Color(0xFF2E86AB), Screen.Cards(4)),
            HomeTile("🕋", "الصَّلَاة", Color(0xFF3B6E5F), Screen.Cards(5)),
            HomeTile("📿", "الأَذْكَار", Color(0xFF1F7A8C), Screen.Cards(6)),
            HomeTile("🌸", "أَخْلَاقِي", Rose, Screen.Cards(7)),
            HomeTile("⭐", "قِصَصُ الصَّحَابَة", Color(0xFFB86B00), Screen.Cards(8)),
            HomeTile("🌙", "السِّيرَةُ النَّبَوِيَّة", Color(0xFF16627A), Screen.Cards(9)),
            HomeTile("🛌", "قِصَصُ النَّوْم", Color(0xFF3F3D8F), Screen.Cards(13)),
            HomeTile("🌙", "المُنَاسَبَات", Color(0xFF8E5BB5), Screen.Occasions),
            HomeTile("📿", "المِسْبَحَة", Color(0xFF00897B), Screen.Tasbih),
            HomeTile("💧", "الوُضُوءُ خُطْوَةً خُطْوَة", Color(0xFF2E86AB), Screen.Steps(0)),
            HomeTile("🕋", "الصَّلَاةُ خُطْوَةً خُطْوَة", Color(0xFF3B6E5F), Screen.Steps(1)),
            HomeTile("🎶", "الأَنَاشِيد", Color(0xFFE84393), Screen.Nasheed),
            HomeTile("🙏", "دَفْتَرُ الشُّكْر", Color(0xFFC0703A), Screen.Thanks),
            HomeTile("⏳", "الأَنْبِيَاءُ بِالتَّرْتِيب", Color(0xFF6C5CE7), Screen.Timeline),
            HomeTile("🕋", "أَرْكَانُ الإِسْلَام", Color(0xFF1B7F5C), Screen.Cards(33)),
            HomeTile("🌟", "أَرْكَانُ الإِيمَان", Color(0xFF7B5EA7), Screen.Cards(34)),
            HomeTile("📜", "أَحَادِيثُ جَمِيلَة", Color(0xFFB86B00), Screen.Cards(35)),
            HomeTile("🐘", "حَيَوَانَاتٌ فِي القُرْآن", Color(0xFF2E7D6B), Screen.Cards(36))
        )),
        HomeSection("⚖️ فِقْهِي (المَذْهَبُ المَالِكِيّ)", listOf(
            HomeTile("🧓", "أُصُولُ مَذْهَبِي", Color(0xFF7A4B2A), Screen.Cards(14)),
            HomeTile("💧", "فِقْهُ الطَّهَارَة", Color(0xFF2D9CDB), Screen.Cards(15)),
            HomeTile("🕌", "فِقْهُ الصَّلَاة", Color(0xFF16627A), Screen.Cards(16)),
            HomeTile("🌙", "الصِّيَامُ وَالزَّكَاةُ وَالحَجّ", Color(0xFF8E44AD), Screen.Cards(17)),
            HomeTile("🌸", "آدَابٌ وَأَحْكَام", Color(0xFFD35400), Screen.Cards(18)),
            HomeTile("🚿", "فِقْهُ الغُسْل", Color(0xFF1ABC9C), Screen.Cards(19)),
            HomeTile("🕊️", "أَحْكَامُ الجَنَائِز", Color(0xFF5D6D7E), Screen.Cards(20)),
            HomeTile("🎉", "أَحْكَامُ العِيدَيْن", Color(0xFFE67E22), Screen.Cards(21)),
            HomeTile("🛒", "المُعَامَلَات", Color(0xFF27AE60), Screen.Cards(22)),
            HomeTile("🧠", "اِخْتِبَارُ الفِقْه", Color(0xFF9B59B6), Screen.FiqhGame)
        )),
        HomeSection("📚 أَتَعَلَّم", listOf(
            HomeTile("أب", "الحُرُوف", Rose, Screen.Letters),
            HomeTile("🔢", "الأَرْقَام", Orange, Screen.Numbers),
            HomeTile("🐰", "عَالَمُ الكَلِمَات", Green, Screen.Words),
            HomeTile("🔡", "الحَرَكَات", Color(0xFF6C5CE7), Screen.Harakat),
            HomeTile("✏️", "الرَّسْم", Brown, Screen.Draw),
            HomeTile("📅", "الأَيَّامُ وَالفُصُول", Color(0xFF2D9CDB), Screen.Cards(10)),
            HomeTile("🗓️", "الشُّهُور", Color(0xFF9B51E0), Screen.Cards(11)),
            HomeTile("😊", "مَشَاعِرِي", Color(0xFFE67E22), Screen.Cards(12)),
            HomeTile("🖌️", "التَّلْوِين", Color(0xFFE91E8C), Screen.Coloring),
            HomeTile("🖍️", "تَلْوِينُ الحُرُوفِ وَالأَرْقَام", Color(0xFF8E44AD), Screen.ColoringLetters)
        )),
        HomeSection("🎮 أَلْعَبُ وَأَتَحَدَّى", listOf(
            HomeTile("🎮", "الأَلْعَاب", Blue, Screen.Games),
            HomeTile("🏁", "الاِخْتِبَارُ الشَّامِل", Color(0xFF8E44AD), Screen.FinalQuiz),
            HomeTile("🔁", "مُرَاجَعَةُ اليَوْم", Color(0xFF2F80ED), Screen.Review),
            HomeTile("🎯", "تَدْرِيبُ أَخْطَائِي", Color(0xFF16A085), Screen.MistakeReview),
            HomeTile("👨‍👩‍👧", "عَائِلَتِي", Color(0xFFE84393), Screen.MyFamily),
            HomeTile("✅", "عَادَاتِي", Green, Screen.Habits),
            HomeTile("🎁", "المُلْصَقَات", Color(0xFFD35400), Screen.Stickers)
        ))
    )
    val manners = HomeSection("🌸 أَخْلَاقِي وَآدَابِي", listOf(
        HomeTile("🌸", "أَخْلَاقِي", Rose, Screen.Cards(7)),
        HomeTile("💎", "قِيَمٌ جَمِيلَة", Color(0xFF8E44AD), Screen.Cards(37)),
        HomeTile("🤝", "الجَارُ وَالصَّدِيق", Color(0xFF16A085), Screen.Cards(38)),
        HomeTile("🕌", "آدَابُ المَسْجِد", Color(0xFF3B6E5F), Screen.Cards(39)),
        HomeTile("🤔", "مَاذَا أَفْعَل؟", Color(0xFFD35400), Screen.Choices),
        HomeTile("❓", "لِمَاذَا؟", Color(0xFF2980B9), Screen.Cards(48)),
        HomeTile("💪", "جِسْمِي وَصِحَّتِي", Color(0xFFE74C3C), Screen.Cards(29)),
        HomeTile("🛡️", "سَلَامَتِي", Color(0xFFF39C12), Screen.Cards(30))
    ))
    val language = HomeSection("🗣️ لُغَتِي العَرَبِيَّة", listOf(
        HomeTile("↔️", "الأَضْدَاد", Color(0xFF16A085), Screen.Cards(28)),
        HomeTile("🔢", "المُفْرَدُ وَالمُثَنَّى وَالجَمْع", Color(0xFF2980B9), Screen.Cards(40)),
        HomeTile("👫", "المُذَكَّرُ وَالمُؤَنَّث", Color(0xFFE84393), Screen.Cards(41)),
        HomeTile("🙋", "الضَّمَائِر", Color(0xFF8E44AD), Screen.Cards(42)),
        HomeTile("🏃", "أَفْعَالِي اليَوْمِيَّة", Color(0xFFE67E22), Screen.Cards(43)),
        HomeTile("🔊", "أَصْوَاتُ الحَيَوَانَات", Color(0xFF27AE60), Screen.Cards(44)),
        HomeTile("💬", "جُمَلٌ مُفِيدَة", Color(0xFF6C5CE7), Screen.Cards(45)),
        HomeTile("📍", "أَيْنَ الشَّيْء؟", Color(0xFF3B6E5F), Screen.Cards(46)),
        HomeTile("🥇", "الأَعْدَادُ التَّرْتِيبِيَّة", Color(0xFFD4A017), Screen.Cards(47)),
        HomeTile("🌍", "عَجَائِبُ خَلْقِ اللَّه", Color(0xFF27AE60), Screen.Cards(31)),
        HomeTile("🏙️", "أَمَاكِنُ حَوْلِي", Color(0xFF2980B9), Screen.Cards(32))
    ))
    val age = Age.value
    val little = Age.isLittle()
    val cc = UiPrefs.cols(if (little) 2 else 3)
    val littleSection = HomeSection("🧸 صَغِيرَتِي", listOf(
        HomeTile("أب", "الحُرُوف", Rose, Screen.Letters),
        HomeTile("🔢", "الأَرْقَام", Orange, Screen.Numbers),
        HomeTile("🐰", "عَالَمُ الكَلِمَات", Green, Screen.Words),
        HomeTile("🤲", "الأَدْعِيَة", Color(0xFF2E7D6B), Screen.Cards(1)),
        HomeTile("📖", "القُرْآنُ الكَرِيم", Teal, Screen.Quran),
        HomeTile("✏️", "الرَّسْم", Brown, Screen.Draw),
        HomeTile("🖌️", "التَّلْوِين", Color(0xFFE91E8C), Screen.Coloring),
        HomeTile("🖍️", "تَلْوِينُ الحُرُوفِ وَالأَرْقَام", Color(0xFF8E44AD), Screen.ColoringLetters),
        HomeTile("📿", "المِسْبَحَة", Color(0xFF00897B), Screen.Tasbih),
        HomeTile("🎶", "الأَنَاشِيد", Color(0xFFE84393), Screen.Nasheed),
        HomeTile("👨‍👩‍👧", "عَائِلَتِي", Color(0xFFE84393), Screen.MyFamily),
        HomeTile("😊", "مَشَاعِرِي", Color(0xFFE67E22), Screen.Cards(12)),
        HomeTile("🎮", "الأَلْعَاب", Blue, Screen.Games),
        HomeTile("🛌", "قِصَصُ النَّوْم", Color(0xFF3F3D8F), Screen.Cards(13)),
        HomeTile("🎁", "المُلْصَقَات", Color(0xFFD35400), Screen.Stickers)
    ))
    // المحتوى يكبر مع عمر الطفل: 5 فأقل بسيط، 6 يضيف التعلّم والدين، 7 يضيف القصص، 8 فأكثر كل شيء
    val shown = when {
        little -> listOf(littleSection)
        age == 6 -> listOf(
            HomeSection(sections[0].title, sections[0].tiles.filterIndexed { i, _ -> i != 9 && i != 10 }),
            sections[2], language, manners, sections[3]
        )
        age == 7 -> listOf(sections[0], sections[2], language, manners, sections[3])
        else -> listOf(sections[0], sections[1], sections[2], language, manners, sections[3])
    }
    LaunchedEffect(Unit) {
        if (!greeted) { greeted = true; say("السَّلَامُ عَلَيْكُمْ. بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ") }
    }
    val last = prefs.getInt("last_surah", -1)
    val hadith = remember { HADITHS[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % HADITHS.size] }
    // مناسبة هذه الأيام (رمضان، العيد…) تظهر لافتةً في الرئيسية
    val occasion = remember(Progress.today()) { Occasions.current() }
    MLazyGrid(
        GridCells.Fixed(cc), Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp), memKey = "home"
    ) {
        item(span = { GridItemSpan(cc) }) {
            Box(
                Modifier.fillMaxWidth()
                    .softShadow(10.dp, RoundedCornerShape(22.dp), ambientColor = Teal.copy(alpha = 0.30f), spotColor = Teal.copy(alpha = 0.45f))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2E2A66), Color(0xFF433488), Color(0xFF5B46B0)))).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
            ) {
                IslamicPattern(Modifier.matchParentSize())
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Mascot(Progress.avatar(prefs)) { say(praise()) }
                        Column {
                            Text("السَّلَامُ عَلَيْكُم", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            val hctx = LocalContext.current
                            Text(if (Profiles.names(hctx).size > 1) Profiles.activeName(hctx) else "بِسْمِ اللَّهِ نَبْدَأ", fontSize = 14.sp, color = Color(0xFFFFE9B0))
                        }
                    }
                    Pill(if (Cfg.girl) "👧 بِنْت" else "👦 وَلَد", Plum) { setGender(!Cfg.girl) }
                }
            }
        }
        item(span = { GridItemSpan(cc) }) { HomeStatus(prefs, stars) }
        item(span = { GridItemSpan(cc) }) {
            val jd = Journey.done(prefs)
            Row(
                Modifier.fillMaxWidth().bounceClick { go(Screen.Journey) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF6E57C8), Color(0xFF9B82E0))))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Bouncy("🗺️", 32)
                Column(Modifier.weight(1f)) {
                    Text("رحلتي", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (jd >= LETTERS.size) "أتممت كل الحروف 🏆" else "الحرف التالي: ${LETTERS[jd].ch}  (${jd}/${LETTERS.size})",
                        fontSize = 15.sp, color = Color(0xFFEDE6FA)
                    )
                }
                Text("➜", fontSize = 24.sp, color = Color.White)
            }
        }
        if (last in SURAHS.indices) {
            item(span = { GridItemSpan(cc) }) { ContinueCard(prefs, last) { go(Screen.Memorize(last)) } }
        }
        occasion?.let { dk ->
            item(span = { GridItemSpan(cc) }) {
                Row(
                    Modifier.fillMaxWidth().bounceClick { say(DECKS[dk].title); go(Screen.Cards(dk)) }
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFB8741A), Color(0xFFE0A030))))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Bouncy(DECKS[dk].emoji, 34)
                    Column(Modifier.weight(1f)) {
                        Text(DECKS[dk].title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("مُنَاسَبَةُ هَذِهِ الأَيَّام، اضْغَطْ لِنَتَعَلَّم", fontSize = 15.sp, color = Color(0xFFFFF3D6))
                    }
                    Text("➜", fontSize = 24.sp, color = Color.White)
                }
            }
        }
        if (!little) item(span = { GridItemSpan(cc) }) { DailySurprise(say) }
        item(span = { GridItemSpan(cc) }) {
            Row(
                Modifier.fillMaxWidth().glass(20.dp, Color(0xFFFFF0CC))
                    .focusClick { say("قَالَ رَسُولُ اللَّهِ ﷺ: $hadith") }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Bouncy("🌟", 30)
                Column {
                    Text("حَدِيثُ اليَوْم ﷺ", fontSize = 15.sp, color = DarkGold, fontWeight = FontWeight.Bold)
                    Text(hadith, fontSize = 17.sp, color = Plum, fontWeight = FontWeight.Bold)
                }
            }
        }
        var n = 0
        for (sec in shown) {
            item(span = { GridItemSpan(cc) }) { SectionTitle(sec.title) }
            sec.tiles.forEach { t ->
                val idx = n
                n += 1
                item(span = { GridItemSpan(1) }) {
                    Tile(
                        t.emoji, t.label, t.color,
                        Modifier.aspectRatio(1f).appear(idx),
                        chip = if (little) 68.dp else 46.dp, emojiSize = if (little) 40.sp else 26.sp, labelSize = if (little) 19.sp else 15.sp, radius = 20.dp
                    ) { say(t.label); go(t.to) }
                }
            }
        }
    }
}
