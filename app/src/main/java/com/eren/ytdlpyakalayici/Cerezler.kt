package com.eren.ytdlpyakalayici

import android.content.Context
import android.webkit.CookieManager
import java.io.File

/**
 * Uygulama içi tarayıcıda (Hesaplara giriş) açılan oturumların çerezleri.
 * yt-dlp ve gallery-dl'ye Netscape formatında dosya olarak verilir; böylece
 * Instagram/X gibi giriş isteyen siteler de çalışır.
 */
object Cerezler {
    val SITELER = listOf(
        "Instagram" to "instagram.com",
        "X / Twitter" to "x.com",
        "TikTok" to "tiktok.com",
        "Facebook" to "facebook.com",
        "Reddit" to "reddit.com",
        "Pinterest" to "pinterest.com",
        "Threads" to "threads.net",
    )
    private val EK_ALANLAR = listOf("twitter.com", "threads.com")

    private fun dosyaYolu(c: Context) = File(c.filesDir, "cerezler.txt")

    /** Ana iş parçacığında çağrılmalı (CookieManager) */
    fun yenile(c: Context) {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
        val sb = StringBuilder("# Netscape HTTP Cookie File\n")
        var sayi = 0
        val bitis = System.currentTimeMillis() / 1000 + 365L * 24 * 3600
        for (alan in SITELER.map { it.second } + EK_ALANLAR) {
            val metin = cm.getCookie("https://www.$alan") ?: continue
            for (parca in metin.split(";")) {
                val i = parca.indexOf('=')
                if (i <= 0) continue
                val ad = parca.substring(0, i).trim()
                val deger = parca.substring(i + 1).trim()
                if (ad.isEmpty()) continue
                sb.append(".$alan\tTRUE\t/\tTRUE\t$bitis\t$ad\t$deger\n")
                sayi++
            }
        }
        val f = dosyaYolu(c)
        if (sayi > 0) f.writeText(sb.toString()) else f.delete()
    }

    fun dosya(c: Context): File? = dosyaYolu(c).takeIf { it.exists() && it.length() > 40 }

    /** O sitede oturum açık mı (kabaca: çerez var mı) */
    fun girisVar(alan: String): Boolean {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return false
        val m = cm.getCookie("https://www.$alan") ?: return false
        val anahtar = when (alan) {
            "instagram.com" -> "sessionid"
            "x.com" -> "auth_token"
            "tiktok.com" -> "sessionid"
            "facebook.com" -> "c_user"
            "reddit.com" -> "reddit_session"
            "pinterest.com" -> "_auth"
            "threads.net" -> "sessionid"
            else -> ""
        }
        return if (anahtar.isEmpty()) m.isNotBlank() else m.split(";").any { it.trim().startsWith("$anahtar=") }
    }

    fun cikisYap(c: Context, alan: String) {
        val cm = CookieManager.getInstance()
        val metin = cm.getCookie("https://www.$alan") ?: return
        for (parca in metin.split(";")) {
            val ad = parca.substringBefore('=').trim()
            if (ad.isEmpty()) continue
            cm.setCookie("https://www.$alan", "$ad=; Max-Age=0; Domain=.$alan; Path=/")
            cm.setCookie("https://www.$alan", "$ad=; Max-Age=0; Path=/")
        }
        cm.flush()
        yenile(c)
    }
}
