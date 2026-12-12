package com.ninas.alifba

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

// يتحقق أن التطبيق يسمّي ملفات الصوت بنفس طريقة tools/make_voice.py
// (القيم المتوقعة محسوبة ببايثون). إن فشل هذا الاختبار فالصوت لن يُسمع.
class VoiceHashTest {
    @Test
    fun hashMatchesPython() {
        assertEquals("a48dde8ccc59284b1f61b1c6619ae46138aad0aa", voiceHash("مَا شَاءَ اللَّه"))
        assertEquals("76c0ac485bc717a6ccbc43d116fa4fd1d2035887", voiceHash("بَاء"))
    }

    @Test
    fun splitMatchesPython() {
        val segs = voiceSegments("أَيْنَ حَرْفُ... بَاء")
        assertEquals(listOf("أَيْنَ حَرْفُ", "بَاء"), segs)
        assertEquals("6d18f6d9dc793ab35ef4fcdad1e47621220dd2ad", voiceHash(segs[0]))

        val s2 = voiceSegments("قَالَ رَسُولُ اللَّهِ ﷺ: لَا تَغْضَب")
        assertEquals(listOf("82cd89b1cbd99d4f3e9e05755e10f055cbbd5bec", "dfc27d84b1312695b3ff53c835a78de11643a27f"), s2.map { voiceHash(it) })

        val s3 = voiceSegments("مَتَى أَتَوَضَّأ؟ قَبْلَ الصَّلَاة.")
        assertEquals(listOf("0dec38fed39cc13dd57e0f8049caa79195f6011a", "4946af058a0ac23bce2cb2e7722ed3c879d475e4"), s3.map { voiceHash(it) })
    }

    // كل جملة في قائمة التسجيل يجب أن تبقى جملة واحدة عند التقسيم
    @Test
    fun phrasesAreSingleSegments() {
        val f = File("src/main/assets/phrases.txt")
        if (!f.exists()) return
        for (line in f.readLines(Charsets.UTF_8)) {
            val t = line.substringAfter('\t').trim()
            if (t.isEmpty()) continue
            assertEquals("جملة: $t", listOf(t), voiceSegments(t))
        }
    }
}
