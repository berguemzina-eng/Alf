package com.ninas.alifba

import android.content.SharedPreferences

// أوسمة الإتقان: تنال الطفلة وسامًا عند قراءة كل بطاقات القسم، أو فتح كل أقسام الكلمات، أو إكمال الحروف.

object Mastery {
    // أرقام المجموعات في DECKS التي لها وسام
    private val TARGETS = listOf(1, 2, 3, 4, 5, 6, 7, 28, 29, 30, 33, 34, 35, 37, 48, 40, 41, 42)

    private fun seen(prefs: SharedPreferences, key: String): Set<String> =
        prefs.getStringSet(key, emptySet()) ?: emptySet()

    private fun add(prefs: SharedPreferences, key: String, v: String) {
        val cur = seen(prefs, key)
        if (v in cur) return
        val next = HashSet(cur)
        next.add(v)
        prefs.edit().putStringSet(key, next).apply()
    }

    fun markCard(prefs: SharedPreferences, deck: Int, i: Int) {
        if (deck in TARGETS) add(prefs, "dk_seen_$deck", i.toString())
    }

    fun markWordCat(prefs: SharedPreferences, c: Int) = add(prefs, "wc_seen", c.toString())

    fun badges(prefs: SharedPreferences): List<Badge> {
        val list = ArrayList<Badge>()
        list.add(Badge("🔤", "وِسَامُ الحُرُوف", "أَكْمِلْ دُرُوسَ الحُرُوفِ كُلَّهَا", Journey.done(prefs) >= LETTERS.size))
        list.add(Badge("🐰", "وِسَامُ الكَلِمَات", "افْتَحْ كُلَّ أَقْسَامِ الكَلِمَات", seen(prefs, "wc_seen").size >= WORDCATS.size))
        for (d in TARGETS) {
            val deck = DECKS.getOrNull(d) ?: continue
            val got = seen(prefs, "dk_seen_$d").size >= deck.items.size
            list.add(Badge(deck.emoji, "وِسَامُ ${deck.title}", "اقْرَأْ كُلَّ بِطَاقَاتِ ${deck.title}", got))
        }
        return list
    }
}
