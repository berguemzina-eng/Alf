package com.ninas.alifba

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// عائلتي: صور أفراد العائلة مع تسجيل صوت كل واحد منهم، وتُحفظ داخل الجهاز فقط ولا تُرسل إلى أي مكان.
// الصور في مجلد التطبيق الخاص، والأسماء في إعدادات الطفل الحالي، والأصوات عبر MyVoice (المفتاح fam + رقم الفرد).
object Family {
    class Member(val id: Int, val name: String)

    const val MAX = 8
    private var ctx: Context? = null
    private var prefs: SharedPreferences? = null

    var members by mutableStateOf(listOf<Member>())
        private set

    // يتغير عند تبديل صورة، ليُعاد تحميلها في الشاشة
    var stamp by mutableIntStateOf(0)
        private set

    fun init(c: Context, p: SharedPreferences) {
        ctx = c.applicationContext
        prefs = p
        members = load()
    }

    fun voiceKey(id: Int): String = "fam$id"

    private fun photoFile(id: Int): File? {
        val c = ctx ?: return null
        return File(File(c.filesDir, "mine${Profiles.active(c)}"), "fam_$id.jpg")
    }

    private fun load(): List<Member> = parse(prefs?.getString("fam_list", "") ?: "")

    private fun parse(raw: String): List<Member> {
        val out = mutableListOf<Member>()
        for (line in raw.split('\n')) {
            val cut = line.indexOf('|')
            if (cut <= 0) continue
            val id = line.substring(0, cut).toIntOrNull() ?: continue
            val name = line.substring(cut + 1)
            if (name.isNotBlank() && id in 0 until MAX) out.add(Member(id, name))
        }
        return out
    }

    private fun save(l: List<Member>) {
        prefs?.edit()?.putString("fam_list", l.joinToString("\n") { "${it.id}|${it.name}" })?.apply()
        members = l
    }

    // يضيف فردًا ويعيد رقمه، أو null إذا لا مكان أو الاسم فارغ
    fun add(name: String): Int? {
        val clean = name.replace('|', ' ').replace('\n', ' ').trim().take(20)
        if (clean.isEmpty()) return null
        val used = members.map { it.id }.toSet()
        val id = (0 until MAX).firstOrNull { it !in used } ?: return null
        save(members + Member(id, clean))
        return id
    }

    fun remove(id: Int) {
        MyVoice.delete(voiceKey(id))
        photoFile(id)?.delete()
        stamp += 1
        save(members.filter { it.id != id })
    }

    // ملف zip واحد فيه الأسماء والصور والأصوات، لإرساله إلى جهاز آخر (التلفاز مثلًا)
    fun exportZip(): File? {
        val c = ctx ?: return null
        if (members.isEmpty()) return null
        return try {
            val dir = File(c.cacheDir, "share")
            dir.mkdirs()
            val f = File(dir, "alifba_family.zip")
            ZipOutputStream(f.outputStream().buffered()).use { z ->
                z.putNextEntry(ZipEntry("names.txt"))
                z.write(members.joinToString("\n") { "${it.id}|${it.name}" }.toByteArray(Charsets.UTF_8))
                z.closeEntry()
                for (m in members) {
                    val p = photoFile(m.id)
                    if (p != null && p.exists()) {
                        z.putNextEntry(ZipEntry("photo_${m.id}.jpg"))
                        p.inputStream().use { it.copyTo(z) }
                        z.closeEntry()
                    }
                    val key = voiceKey(m.id)
                    val v = MyVoice.fileOf(key)
                    if (v != null && MyVoice.has(key)) {
                        z.putNextEntry(ZipEntry("voice_${m.id}.m4a"))
                        v.inputStream().use { it.copyTo(z) }
                        z.closeEntry()
                    }
                }
            }
            f
        } catch (e: Exception) {
            null
        }
    }

    fun shareZip(c: Context): Boolean {
        val f = exportZip() ?: return false
        return try {
            val uri = FileProvider.getUriForFile(c, c.packageName + ".fileprovider", f)
            val i = Intent(Intent.ACTION_SEND)
            i.type = "application/zip"
            i.putExtra(Intent.EXTRA_STREAM, uri)
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            c.startActivity(Intent.createChooser(i, "إرسال العائلة"))
            true
        } catch (e: Exception) {
            false
        }
    }

    // يستورد ملف العائلة ويستبدل به العائلة الحالية؛ يقبل أسماء الملفات المعروفة فقط
    fun importZip(uri: Uri): Boolean {
        val c = ctx ?: return false
        return try {
            var names: String? = null
            val photos = HashMap<Int, ByteArray>()
            val voices = HashMap<Int, ByteArray>()
            val input = c.contentResolver.openInputStream(uri) ?: return false
            ZipInputStream(input.buffered()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    val bytes = z.readBytes()
                    if (bytes.size > 12_000_000) continue
                    val n = e.name
                    if (n == "names.txt") names = bytes.toString(Charsets.UTF_8)
                    else if (Regex("photo_[0-7]\\.jpg").matches(n)) photos[n[6].digitToInt()] = bytes
                    else if (Regex("voice_[0-7]\\.m4a").matches(n)) voices[n[6].digitToInt()] = bytes
                }
            }
            val list = parse(names ?: return false)
            if (list.isEmpty()) return false
            for (m in members) {
                MyVoice.delete(voiceKey(m.id))
                photoFile(m.id)?.delete()
            }
            for (m in list) {
                photos[m.id]?.let { b -> photoFile(m.id)?.let { f -> f.parentFile?.mkdirs(); f.writeBytes(b) } }
                voices[m.id]?.let { b -> MyVoice.fileOf(voiceKey(m.id))?.let { f -> f.parentFile?.mkdirs(); f.writeBytes(b) } }
            }
            stamp += 1
            save(list)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun bitmap(id: Int): ImageBitmap? {
        val f = photoFile(id) ?: return null
        if (!f.exists()) return null
        return try { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() } catch (e: Exception) { null }
    }

    // يقصّ الصورة مربعة من الوسط (مع تصحيح الدوران) ويصغّرها إلى 400 بكسل كحد أقصى
    fun savePhoto(id: Int, uri: Uri): Boolean {
        val c = ctx ?: return false
        val f = photoFile(id) ?: return false
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return false
            // اتجاه الصورة من بياناتها؛ إن تعذّر قراءته نتركها كما هي
            val deg: Float = try {
                c.contentResolver.openInputStream(uri)?.use { s ->
                    when (ExifInterface(s).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            } catch (e: Exception) {
                0f
            }
            val m = Matrix().apply { postRotate(deg) }
            val rot = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            val side = minOf(rot.width, rot.height)
            val sq = Bitmap.createBitmap(rot, (rot.width - side) / 2, (rot.height - side) / 2, side, side)
            val target = minOf(side, 400)
            val out = Bitmap.createScaledBitmap(sq, target, target, true)
            f.parentFile?.mkdirs()
            f.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            stamp += 1
            true
        } catch (e: Exception) {
            false
        }
    }
}

@Composable
private fun FamPhoto(m: Family.Member, modifier: Modifier) {
    val stamp = Family.stamp
    val bmp = remember(m.id, stamp) { Family.bitmap(m.id) }
    Box(modifier.clip(CircleShape).background(Color(0xFFEDE6FA)), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text("👤", fontSize = 44.sp)
        }
    }
}

@Composable
fun MyFamilyScreen(say: (String) -> Unit, go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val ms = Family.members
    var edit by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var recId by remember { mutableIntStateOf(-1) }
    var pickFor by remember { mutableIntStateOf(-1) }
    var pending by remember { mutableStateOf<Uri?>(null) }
    var newName by remember { mutableStateOf("") }
    var confirmDel by remember { mutableIntStateOf(-1) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            if (pickFor >= 0) {
                if (!Family.savePhoto(pickFor, uri)) Toast.makeText(ctx, "تعذّر قراءة الصورة", Toast.LENGTH_SHORT).show()
            } else {
                pending = uri
            }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val ok = Family.importZip(uri)
            Toast.makeText(ctx, if (ok) "تم استيراد العائلة ✅" else "الملف غير صالح", Toast.LENGTH_LONG).show()
            tick += 1
        }
    }
    val openPicker: () -> Unit = {
        try {
            picker.launch("image/*")
        } catch (e: Exception) {
            Toast.makeText(ctx, "لا يوجد تطبيق للصور في هذا الجهاز", Toast.LENGTH_LONG).show()
        }
    }
    DisposableEffect(Unit) { onDispose { MyVoice.stopRecording() } }
    val play: (Family.Member) -> Unit = { m ->
        Audio.stop()
        if (MyVoice.has(Family.voiceKey(m.id))) MyVoice.play(Family.voiceKey(m.id)) else say(m.name)
    }
    val cols = UiPrefs.cols(2)
    Column(Modifier.fillMaxSize().vScroll(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (ms.isEmpty()) {
            Text("👨‍👩‍👧", fontSize = 80.sp)
            Text("هنا صور عائلتك. اطلب من والديك إضافتها من زر «للوالدين»", fontSize = 18.sp, color = Plum, textAlign = TextAlign.Center)
        } else {
            Text("اضغط على الصورة لتسمع صوتها", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
            for (row in ms.chunked(cols)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (m in row) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Column(
                                Modifier.fillMaxWidth().glass(22.dp).focusClick { play(m) }.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                FamPhoto(m, Modifier.fillMaxWidth(0.8f).aspectRatio(1f))
                                Text(m.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                            }
                            if (edit) {
                                val key = Family.voiceKey(m.id)
                                val has = remember(m.id, tick) { MyVoice.has(key) }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Pill(if (recId == m.id) "⏹ أوقف" else "🎙️ سجّل", if (recId == m.id) Rose else Orange) {
                                        if (recId == m.id) {
                                            MyVoice.stopRecording()
                                            recId = -1
                                            tick += 1
                                        } else {
                                            Audio.stop()
                                            MyVoice.askMic { ok ->
                                                if (ok) {
                                                    if (MyVoice.startRecording(key)) {
                                                        recId = m.id
                                                    } else {
                                                        Toast.makeText(ctx, "تعذّر بدء التسجيل", Toast.LENGTH_SHORT).show()
                                                    }
                                                } else {
                                                    Toast.makeText(ctx, "نحتاج إذن الميكروفون للتسجيل", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    }
                                    if (has && recId != m.id) Pill("▶", Blue) { play(m) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Pill("📷", Teal) { pickFor = m.id; openPicker() }
                                    if (confirmDel == m.id) {
                                        Pill("✔ احذف", Rose) { Family.remove(m.id); confirmDel = -1; tick += 1 }
                                    } else {
                                        Pill("🗑", Slate) { confirmDel = m.id }
                                    }
                                }
                            }
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            if (ms.size >= 2) Pill("🎮 من هذا؟", Green) { go(Screen.FamilyWho) }
            Pill(if (edit) "✔ تم" else "⚙️ للوالدين", Slate) {
                edit = !edit
                confirmDel = -1
                if (!edit) { MyVoice.stopRecording(); recId = -1 }
            }
        }
        if (edit) {
            Column(
                Modifier.fillMaxWidth().glass(22.dp).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("إضافة فرد جديد", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum)
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it.take(20) },
                    label = { Text("الاسم، مثل: ماما") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(if (pending == null) "📷 اختر صورة" else "✅ تم اختيار الصورة", Blue) { pickFor = -1; openPicker() }
                    Pill("➕ أضف", Green) {
                        if (newName.isBlank()) {
                            Toast.makeText(ctx, "اكتب الاسم أولًا", Toast.LENGTH_SHORT).show()
                        } else {
                            val id = Family.add(newName)
                            if (id == null) {
                                Toast.makeText(ctx, "الحد الأقصى ${Family.MAX} أفراد", Toast.LENGTH_SHORT).show()
                            } else {
                                pending?.let { Family.savePhoto(id, it) }
                                newName = ""
                                pending = null
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("📤 إرسال العائلة", Blue) {
                        if (!Family.shareZip(ctx)) Toast.makeText(ctx, "لا توجد عائلة لإرسالها", Toast.LENGTH_SHORT).show()
                    }
                    Pill("📥 استيراد", Teal) {
                        try {
                            importer.launch("*/*")
                        } catch (e: Exception) {
                            Toast.makeText(ctx, "لا يوجد تطبيق للملفات في هذا الجهاز", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                Text(
                    "بعد الإضافة اضغط «سجّل» تحت الصورة ليقول صاحبها كلمة. الصور والتسجيلات تبقى في هذا الجهاز فقط ولا تُرسَل إلى أي مكان.",
                    fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center
                )
            }
        }
    }
}

// من هذا؟ تسمع الطفلة صوت أحد أفراد العائلة (أو اسمه إن لم يُسجَّل صوته) وتختار صورته
@Composable
fun FamilyWhoScreen(say: (String) -> Unit, win: () -> Unit) {
    val ms = Family.members
    if (ms.size < 2) {
        Column(
            Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text("👨‍👩‍👧", fontSize = 80.sp)
            Text("تحتاج اللعبة فردين على الأقل في «عائلتي». اطلب من والديك إضافتهما.", fontSize = 18.sp, color = Plum, textAlign = TextAlign.Center)
        }
        return
    }
    var round by remember { mutableIntStateOf(0) }
    val game = remember(round, ms) {
        val t = ms.random()
        t to ((ms - t).shuffled().take(2) + t).shuffled()
    }
    var wrong by remember(round) { mutableStateOf(setOf<Int>()) }
    val ask: () -> Unit = {
        val k = Family.voiceKey(game.first.id)
        Audio.stop()
        if (MyVoice.has(k)) MyVoice.play(k) else say("أَيْنَ. ${game.first.name}")
    }
    LaunchedEffect(round) { ask() }
    Column(Modifier.fillMaxSize().vScroll(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("👂", fontSize = 70.sp)
        Text("من هذا؟", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
        Pill(listenLabel()) { ask() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (m in game.second) {
                val hint = wrong.size >= 2 && m.id == game.first.id
                val shape = RoundedCornerShape(22.dp)
                Column(
                    Modifier.weight(1f).alpha(if (m.id in wrong) 0.25f else 1f).clip(shape).background(Color.White)
                        .border(if (hint) 6.dp else 2.dp, if (hint) Green else Gold, shape)
                        .focusClick {
                            if (m.id == game.first.id) {
                                win(); say("${m.name}. ${praise()}"); round += 1
                            } else {
                                wrong = wrong + m.id; say(retry())
                            }
                        }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FamPhoto(m, Modifier.fillMaxWidth().aspectRatio(1f))
                    Text(m.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Plum, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
