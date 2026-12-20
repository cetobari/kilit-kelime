package com.cagatay.kilitkelime

import android.content.Context
import kotlin.random.Random

class Card(
    val lang: String,
    val isTip: Boolean,
    val title: String,
    val sub: String,
    val body: String,
    val body2: String
) {
    val langLabel: String
        get() = if (lang == "en") "🇬🇧  ENGLISH" else "🇩🇪  DEUTSCH"
}

object Engine {
    private fun p(c: Context) = c.getSharedPreferences("kk", Context.MODE_PRIVATE)

    // "en", "de" veya "both"
    fun mode(c: Context): String = p(c).getString("mode", "both") ?: "both"
    fun setMode(c: Context, m: String) {
        p(c).edit().putString("mode", m).apply()
    }

    fun overlayOn(c: Context): Boolean = p(c).getBoolean("overlay", true)
    fun setOverlay(c: Context, v: Boolean) {
        p(c).edit().putBoolean("overlay", v).apply()
    }

    fun notifOn(c: Context): Boolean = p(c).getBoolean("notif", true)
    fun setNotif(c: Context, v: Boolean) {
        p(c).edit().putBoolean("notif", v).apply()
    }

    fun serviceOn(c: Context): Boolean = p(c).getBoolean("service", true)
    fun setServiceOn(c: Context, v: Boolean) {
        p(c).edit().putBoolean("service", v).apply()
    }

    private fun counter(c: Context): Int {
        val sp = p(c)
        if (!sp.contains("counter")) {
            sp.edit().putInt("counter", Random.nextInt(0, 400)).apply()
        }
        return sp.getInt("counter", 0)
    }

    fun advance(c: Context) {
        p(c).edit().putInt("counter", counter(c) + 1).apply()
    }

    fun current(c: Context): Card {
        val n = counter(c)
        val m = mode(c)
        val lang = when (m) {
            "en" -> "en"
            "de" -> "de"
            else -> if (n % 2 == 0) "en" else "de"
        }
        val idx = if (m == "both") n / 2 else n
        val words = if (lang == "en") Content.enWords else Content.deWords
        val tips = if (lang == "en") Content.enTips else Content.deTips
        return if (idx % 5 == 4) {
            val t = tips[(idx / 5) % tips.size].split("|")
            Card(lang, true, t[0], "💡 İpucu", t[1], "")
        } else {
            val w = words[((idx / 5) * 4 + idx % 5) % words.size].split("|")
            Card(lang, false, w[0], w[1], w[2], w[3])
        }
    }
}
