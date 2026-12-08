package com.ninas.alifba

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class Clip(val surahNo: Int, val ayahNo: Int, val text: String)

// جسر بين الواجهة (Compose) والنشاط الذي يملك الصوت
object Audio {
    var playAyah: (Int, Int, String) -> Unit = { _, _, _ -> }
    var playSurah: (Int) -> Unit = { }
    var downloadSurah: (Int, (Boolean) -> Unit) -> Unit = { _, _ -> }
    var stop: () -> Unit = { }
    var voiceNames: () -> List<String> = { emptyList() }
    var chooseVoice: (Int) -> Unit = { }
    var applyTts: () -> Unit = { }
    var save: () -> Unit = { }
    var ding: () -> Unit = { }
    var curSurah = 0
    var curAyah = 0
    fun playCurrent(text: String) = playAyah(curSurah, curAyah, text)
}

// مشغّل التلاوة: يحمّل كل آية مرة واحدة من الإنترنت ثم يحفظها في الهاتف، وإن فشل يعود للصوت المولَّد
class AyahPlayer(private val ctx: Context, private val fallback: (String) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var token = 0

    private fun nameOf(c: Clip): String = String.format(Locale.US, "%03d%03d.mp3", c.surahNo, c.ayahNo)
    private fun dirOf(reciter: String): File = File(ctx.filesDir, "rec/$reciter")

    fun stop() {
        token++
        release()
    }

    private fun release() {
        try { player?.stop() } catch (e: Exception) { }
        try { player?.release() } catch (e: Exception) { }
        player = null
    }

    fun play(clips: List<Clip>, reciter: String) {
        stop()
        step(clips, 0, reciter, token)
    }

    private fun step(clips: List<Clip>, i: Int, reciter: String, my: Int) {
        if (i >= clips.size || my != token) return
        fileFor(clips[i], reciter) { f ->
            if (my == token) {
                if (f == null) {
                    fallback(clips.drop(i).joinToString("... ") { it.text })
                } else {
                    start(f, my) { step(clips, i + 1, reciter, my) }
                }
            }
        }
    }

    private fun start(f: File, my: Int, done: () -> Unit) {
        release()
        try {
            val p = MediaPlayer()
            p.setDataSource(f.absolutePath)
            p.setOnCompletionListener { if (my == token) done() }
            p.setOnErrorListener { _, _, _ ->
                if (my == token) done()
                true
            }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
            player = p
        } catch (e: Exception) {
            done()
        }
    }

    private fun fileFor(c: Clip, reciter: String, cb: (File?) -> Unit) {
        val f = File(dirOf(reciter), nameOf(c))
        if (f.exists() && f.length() > 1000) {
            cb(f)
            return
        }
        Thread {
            val ok = download(c, reciter)
            handler.post { cb(if (ok) f else null) }
        }.start()
    }

    // يُستدعى من خيط خلفي
    fun download(c: Clip, reciter: String): Boolean {
        try {
            val d = dirOf(reciter)
            d.mkdirs()
            val f = File(d, nameOf(c))
            if (f.exists() && f.length() > 1000) return true
            val conn = URL("https://everyayah.com/data/$reciter/${nameOf(c)}").openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 10000
            if (conn.responseCode != 200) {
                conn.disconnect()
                return false
            }
            val tmp = File(d, nameOf(c) + ".part")
            conn.inputStream.use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
            conn.disconnect()
            return tmp.renameTo(f) && f.length() > 1000
        } catch (e: Exception) {
            return false
        }
    }
}
