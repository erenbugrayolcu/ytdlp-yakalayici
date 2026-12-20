package com.eren.ytdlpyakalayici

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor

data class TweetMedya(
    val tur: String, // photo | video | animated_gif
    val resim: String,
    val en: Int,
    val boy: Int,
    val videoUrl: String?,
)

data class Tweet(
    val id: String,
    val ad: String,
    val kullanici: String,
    val avatar: String,
    val onayli: Boolean,
    val metin: AnnotatedString,
    val zaman: String,
    val yanit: Long,
    val begeni: Long,
    val medya: List<TweetMedya>,
) {
    val video get() = medya.firstOrNull { it.videoUrl != null }
}

/**
 * Tweet bilgisini X'in herkese açık yerleştirme (embed) servisinden alır; giriş gerekmez.
 * (Siteye gömülen tweetler de buradan beslenir.)
 */
object TweetVerisi {
    private val MAVI = Color(0xFF1D9BF0)

    suspend fun getir(id: String): Tweet = withContext(Dispatchers.IO) {
        val url = "https://cdn.syndication.twimg.com/tweet-result?id=$id&lang=tr&token=${belirtec(id)}"
        val r = Request.Builder().url(url).header("User-Agent", Motor.TARAYICI).build()
        val metin = Motor.http.newCall(r).execute().use { c ->
            if (c.code == 404) throw Exception("Tweet bulunamadı (silinmiş ya da gizli hesap olabilir)")
            if (!c.isSuccessful) throw Exception("Tweet alınamadı (${c.code})")
            c.body!!.string()
        }
        if (metin.isBlank() || metin == "{}") throw Exception("Tweet alınamadı (gizli hesap ya da yaş sınırı olabilir)")
        coz(JSONObject(metin))
    }

    private fun coz(j: JSONObject): Tweet {
        if (j.optString("__typename") == "TweetTombstone") throw Exception("Bu tweet görüntülenemiyor")
        val u = j.getJSONObject("user")
        val medya = mutableListOf<TweetMedya>()
        j.optJSONArray("mediaDetails")?.let { a ->
            for (i in 0 until a.length()) {
                val m = a.getJSONObject(i)
                val tur = m.optString("type")
                val bilgi = m.optJSONObject("original_info")
                var video: String? = null
                if (tur == "video" || tur == "animated_gif") {
                    var enIyi = -1
                    val v = m.optJSONObject("video_info")?.optJSONArray("variants")
                    if (v != null) for (k in 0 until v.length()) {
                        val x = v.getJSONObject(k)
                        if (x.optString("content_type") != "video/mp4") continue
                        val br = x.optInt("bitrate", 0)
                        if (br > enIyi) { enIyi = br; video = x.optString("url") }
                    }
                }
                medya += TweetMedya(tur, m.optString("media_url_https"), bilgi?.optInt("width") ?: 1, bilgi?.optInt("height") ?: 1, video)
            }
        }
        return Tweet(
            id = j.optString("id_str"),
            ad = u.optString("name"),
            kullanici = u.optString("screen_name"),
            avatar = u.optString("profile_image_url_https").replace("_normal.", "_400x400."),
            onayli = u.optBoolean("is_blue_verified") || u.optBoolean("verified"),
            metin = metinOlustur(j),
            zaman = zamanYaz(j.optString("created_at")),
            yanit = j.optLong("conversation_count", 0),
            begeni = j.optLong("favorite_count", 0),
            medya = medya,
        )
    }

    /** Linkleri, etiketleri ve bahsetmeleri X gibi maviye boyar; t.co linklerini düzgün adresle değiştirir */
    private fun metinOlustur(j: JSONObject): AnnotatedString {
        val ham = j.optString("text")
        val kp = ham.codePoints().toArray()
        val aralik = j.optJSONArray("display_text_range")
        val bas = aralik?.optInt(0) ?: 0
        val son = (aralik?.optInt(1) ?: kp.size).coerceAtMost(kp.size)
        data class Varlik(val bas: Int, val son: Int, val yazi: String)
        val varliklar = mutableListOf<Varlik>()
        val e = j.optJSONObject("entities")
        fun topla(ad: String, yazi: (JSONObject) -> String) {
            val a = e?.optJSONArray(ad) ?: return
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val ind = o.optJSONArray("indices") ?: continue
                varliklar += Varlik(ind.getInt(0), ind.getInt(1), yazi(o))
            }
        }
        topla("urls") { it.optString("display_url").ifBlank { it.optString("url") } }
        topla("hashtags") { "#" + it.optString("text") }
        topla("user_mentions") { "@" + it.optString("screen_name") }
        topla("symbols") { "$" + it.optString("text") }
        varliklar.sortBy { it.bas }
        fun parca(a: Int, b: Int) = if (b > a) String(kp, a, b - a) else ""
        fun coz(s: String) = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        return buildAnnotatedString {
            var i = bas
            for (v in varliklar) {
                if (v.bas < i || v.bas >= son) continue
                append(coz(parca(i, v.bas)))
                withStyle(SpanStyle(color = MAVI)) { append(v.yazi) }
                i = v.son.coerceAtMost(son)
            }
            append(coz(parca(i, son)).trimEnd())
        }
    }

    private fun zamanYaz(s: String): String = runCatching {
        val t = Instant.parse(s)
        val fark = Duration.between(t, Instant.now())
        val tr = Locale("tr")
        val yerel = t.atZone(ZoneId.systemDefault())
        when {
            fark.toMinutes() < 1 -> "${fark.seconds.coerceAtLeast(1)}sn"
            fark.toHours() < 1 -> "${fark.toMinutes()}dk"
            fark.toDays() < 1 -> "${fark.toHours()}sa"
            yerel.year == java.time.LocalDate.now().year -> yerel.format(DateTimeFormatter.ofPattern("d MMM", tr))
            else -> yerel.format(DateTimeFormatter.ofPattern("d MMM yyyy", tr))
        }
    }.getOrDefault("")

    /** X'in istediği belirteç: JavaScript'teki ((id / 1e15) * π).toString(36), sıfırlar ve nokta atılmış */
    fun belirtec(id: String): String {
        val deger = (id.toDouble() / 1e15) * Math.PI
        return jsToString36(deger).replace(Regex("(0+|\\.)"), "")
    }

    /** V8'in DoubleToRadixCString algoritmasının 36 tabanı için birebir karşılığı */
    private fun jsToString36(girdi: Double): String {
        val taban = 36
        val rakamlar = "0123456789abcdefghijklmnopqrstuvwxyz"
        var deger = girdi
        val negatif = deger < 0
        if (negatif) deger = -deger
        var tam = floor(deger)
        var kesir = deger - tam
        var delta = 0.5 * (Math.nextUp(deger) - deger)
        delta = maxOf(Math.nextUp(0.0), delta)
        val kesirKismi = StringBuilder()
        if (kesir >= delta) {
            do {
                kesir *= taban
                delta *= taban
                val rakam = kesir.toInt()
                kesirKismi.append(rakamlar[rakam])
                kesir -= rakam
                if (kesir > 0.5 || (kesir == 0.5 && (rakam and 1) == 1)) {
                    if (kesir + delta > 1) {
                        // yukarı yuvarla
                        while (true) {
                            if (kesirKismi.isEmpty()) { tam += 1; break }
                            val c = kesirKismi[kesirKismi.length - 1]
                            kesirKismi.setLength(kesirKismi.length - 1)
                            val r = rakamlar.indexOf(c)
                            if (r + 1 < taban) { kesirKismi.append(rakamlar[r + 1]); break }
                        }
                        break
                    }
                }
            } while (kesir >= delta)
        }
        val tamKismi = StringBuilder()
        do {
            val kalan = tam % taban
            tamKismi.insert(0, rakamlar[kalan.toInt()])
            tam = (tam - kalan) / taban
        } while (tam > 0)
        val sonuc = (if (negatif) "-" else "") + tamKismi + (if (kesirKismi.isNotEmpty()) ".$kesirKismi" else "")
        return sonuc
    }
}
