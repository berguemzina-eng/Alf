package com.ninas.alifba

import java.security.MessageDigest

// قاعدة تقسيم النص وتسمية ملفات الصوت. يجب أن تطابق tools/make_voice.py تمامًا
// (يتحقق من ذلك الاختبار VoiceHashTest عند كل بناء)
private val VOICE_SPLIT = Regex("\\s*(?:\\.\\.\\.|\\.|:|؟|\\?)\\s*")

fun voiceSegments(text: String): List<String> =
    text.split(VOICE_SPLIT).map { it.trim() }.filter { it.isNotEmpty() }

fun voiceHash(seg: String): String {
    val h = MessageDigest.getInstance("SHA-1").digest(seg.toByteArray(Charsets.UTF_8))
    return h.joinToString("") { b -> "%02x".format(b) }
}
