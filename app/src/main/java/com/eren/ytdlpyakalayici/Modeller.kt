package com.eren.ytdlpyakalayici

import android.net.Uri

/** yt-dlp'nin bir link için verdiği özet bilgi */
data class Bilgi(
    val baslik: String,
    val yukleyen: String,
    val sure: Double?,
    val canli: Boolean,
    val kapak: String?,
    val yukseklikler: List<Int>,
    val altyazilar: List<AltyaziDili>,
)

data class AltyaziDili(val kod: String, val ad: String, val otomatik: Boolean)

enum class IsTuru(val ad: String, val klasor: String) {
    VIDEO("Video", "Video"),
    SES("Ses", "Ses"),
    FOTO("Fotoğraf", "Foto"),
    ALTYAZI("Altyazı", "Altyazi"),
    TWEET("Tweet", "Tweet"),
}

enum class IsDurum { BEKLIYOR, INIYOR, KAYDEDILIYOR, BITTI, HATA, IPTAL }

/** İndirilen dosyalar nereye gidecek */
sealed class Hedef {
    /** İndirilenler/yt-dlp Yakalayıcı/<tür> */
    data object Varsayilan : Hedef()
    /** Farklı kaydet ile seçilen tek dosya */
    data class Dosya(val uri: Uri) : Hedef()
    /** Seçilen klasör (çok dosyalı işler) */
    data class Klasor(val uri: Uri) : Hedef()
}

/** Kullanıcının panelde seçtikleri: ne, nasıl indirilecek */
data class Istek(
    val url: String,
    val tur: IsTuru,
    val baslik: String = "",
    val kalite: String = "best",
    val baslangic: Double? = null,
    val bitis: Double? = null,
    val playlist: Boolean = false,
    val sesFormat: String = "mp3",
    val sesKalite: String = "320",
    val altyaziDil: String = "",
    val otomatik: Boolean = false,
    val altyaziFormat: String = "srt",
    /** Boşsa gönderinin tamamı gallery-dl ile iner */
    val fotoUrller: List<String> = emptyList(),
    val fotoKalite: String = "orijinal",
    /** Tweet videosu: çerçeve PNG'si, video linki ve videonun PNG içindeki yeri (x, y, w, h) */
    val tweetPng: String? = null,
    val tweetVideoUrl: String? = null,
    val kutu: List<Int>? = null,
    val dosyaAdi: String? = null,
    /** Bitince kaydetmek yerine panoya kopyala */
    val panoya: Boolean = false,
    val hedef: Hedef = Hedef.Varsayilan,
)

/** İndirme listesindeki bir satır */
data class Is(
    val id: String,
    val tur: IsTuru,
    val url: String,
    val baslik: String,
    val durum: IsDurum = IsDurum.BEKLIYOR,
    val yuzde: Float = -1f,
    val mesaj: String = "",
    val dosyalar: List<Uri> = emptyList(),
    val zaman: Long = System.currentTimeMillis(),
) {
    val aktif get() = durum == IsDurum.BEKLIYOR || durum == IsDurum.INIYOR || durum == IsDurum.KAYDEDILIYOR
}

/** Link yardımcıları */
object Linkler {
    private val desen = Regex("""https?://[^\s<>"']+""")

    fun bul(metin: String?): String? = metin?.let { desen.find(it)?.value?.trimEnd('.', ',', ')', '!', '?') }

    fun tweetMi(url: String): Boolean =
        Regex("""^https?://(www\.|mobile\.)?(x|twitter)\.com/[^/]+/status/\d+""").containsMatchIn(url)

    fun tweetId(url: String): String? = Regex("""/status/(\d+)""").find(url)?.groupValues?.get(1)

    fun playlistMi(url: String) = Regex("""[?&]list=""").containsMatchIn(url)

    fun siteAdi(url: String): String {
        val h = runCatching { Uri.parse(url).host ?: "" }.getOrDefault("").removePrefix("www.").removePrefix("m.")
        return when {
            h.contains("youtu") -> "YouTube"
            h.contains("instagram") -> "Instagram"
            h.contains("tiktok") -> "TikTok"
            h == "x.com" || h.contains("twitter") -> "X"
            h.contains("facebook") || h == "fb.watch" -> "Facebook"
            h.contains("reddit") -> "Reddit"
            h.contains("pinterest") || h == "pin.it" -> "Pinterest"
            h.contains("threads") -> "Threads"
            h.contains("twitch") -> "Twitch"
            h.contains("vimeo") -> "Vimeo"
            h.contains("soundcloud") -> "SoundCloud"
            else -> h.substringBeforeLast('.').substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifEmpty { "Diğer" }
        }
    }

    /** Dosya adında sorun çıkaracak karakterleri at */
    fun temizAd(ad: String, yedek: String = "indirme"): String {
        val t = ad.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), "").trim().trimEnd('.')
        return (if (t.length > 120) t.take(120).trim() else t).ifEmpty { yedek }
    }

    fun sureYaz(sn: Double?): String {
        if (sn == null || sn.isNaN()) return "?"
        val t = sn.coerceAtLeast(0.0)
        val s = (t / 3600).toInt()
        val d = ((t % 3600) / 60).toInt()
        val n = t % 60
        val nYazi = if (n % 1 >= 0.05) String.format(java.util.Locale.US, "%04.1f", n) else String.format(java.util.Locale.US, "%02d", n.toInt())
        return if (s > 0) "$s:${d.toString().padStart(2, '0')}:$nYazi" else "$d:$nYazi"
    }
}
