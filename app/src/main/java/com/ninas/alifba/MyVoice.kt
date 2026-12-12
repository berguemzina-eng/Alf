package com.ninas.alifba

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

// تسجيل تلاوة الطفل والاستماع إليها (يُحفظ التسجيل داخل الهاتف فقط ولا يُرسل إلى أي مكان)
object MyVoice {
    private var ctx: Context? = null
    private var rec: MediaRecorder? = null
    private var player: MediaPlayer? = null

    // يطلب إذن الميكروفون ثم يستدعي الدالة بالنتيجة (يضبطه MainActivity)
    var askMic: ((Boolean) -> Unit) -> Unit = { cb -> cb(false) }

    fun init(c: Context) {
        ctx = c.applicationContext
    }

    private fun fileOf(key: String): File? {
        val c = ctx ?: return null
        return File(File(c.filesDir, "mine${Profiles.active(c)}"), "my_$key.m4a")
    }

    fun has(key: String): Boolean {
        val f = fileOf(key) ?: return false
        return f.exists() && f.length() > 1000
    }

    @Suppress("DEPRECATION")
    private fun newRecorder(c: Context): MediaRecorder =
        if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()

    fun startRecording(key: String): Boolean {
        val c = ctx ?: return false
        val f = fileOf(key) ?: return false
        stopAll()
        return try {
            f.parentFile?.mkdirs()
            val r = newRecorder(c)
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(96000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r
            true
        } catch (e: Exception) {
            try { rec?.release() } catch (x: Exception) { }
            rec = null
            false
        }
    }

    fun stopRecording() {
        val r = rec ?: return
        try { r.stop() } catch (e: Exception) { }
        try { r.release() } catch (e: Exception) { }
        rec = null
    }

    fun play(key: String, onDone: () -> Unit = { }) {
        val f = fileOf(key) ?: return
        if (!f.exists()) return
        stopPlaying()
        try {
            val p = MediaPlayer()
            p.setDataSource(f.absolutePath)
            p.setOnCompletionListener { onDone() }
            p.setOnErrorListener { _, _, _ -> onDone(); true }
            p.setOnPreparedListener { it.start() }
            p.prepareAsync()
            player = p
        } catch (e: Exception) {
            onDone()
        }
    }

    fun delete(key: String) {
        stopAll()
        fileOf(key)?.delete()
    }

    private fun stopPlaying() {
        try { player?.stop() } catch (e: Exception) { }
        try { player?.release() } catch (e: Exception) { }
        player = null
    }

    fun stopAll() {
        stopRecording()
        stopPlaying()
    }
}
