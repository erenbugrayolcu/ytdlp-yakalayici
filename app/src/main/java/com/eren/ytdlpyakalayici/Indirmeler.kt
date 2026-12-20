package com.eren.ytdlpyakalayici

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** İndirme kuyruğu: aynı anda en fazla 2 iş */
object Indirmeler {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val kilit = Semaphore(2)
    private val isler0 = MutableStateFlow<List<Is>>(emptyList())
    val isler: StateFlow<List<Is>> = isler0
    private val gorevler = ConcurrentHashMap<String, Job>()
    private lateinit var app: Context

    fun baslat(c: Context) {
        app = c.applicationContext
        yukle()
    }

    fun ekle(c: Context, istek: Istek): String {
        val id = UUID.randomUUID().toString().take(12)
        val baslik = istek.baslik.ifBlank { istek.dosyaAdi ?: istek.url }
        isler0.update { listOf(Is(id, istek.tur, istek.url, baslik)) + it }
        runCatching { ContextCompat.startForegroundService(c, Intent(c, IndirmeServisi::class.java)) }
        gorevler[id] = scope.launch {
            kilit.withPermit { calistir(id, istek) }
            gorevler.remove(id)
        }
        return id
    }

    fun iptal(id: String) {
        Motor.iptal(id)
        gorevler.remove(id)?.cancel()
        degistir(id) { it.copy(durum = IsDurum.IPTAL, mesaj = "İptal edildi") }
    }

    fun sil(id: String) {
        if (isler0.value.firstOrNull { it.id == id }?.aktif == true) iptal(id)
        isler0.update { l -> l.filterNot { it.id == id } }
        kaydet()
    }

    fun bitenleriTemizle() {
        isler0.update { l -> l.filter { it.aktif } }
        kaydet()
    }

    private fun degistir(id: String, f: (Is) -> Is) {
        isler0.update { l -> l.map { if (it.id == id) f(it) else it } }
    }

    private suspend fun calistir(id: String, istek: Istek) {
        val gecici = File(app.cacheDir, "indir/$id").apply { deleteRecursively(); mkdirs() }
        var temizle = true
        try {
            degistir(id) { it.copy(durum = IsDurum.INIYOR, mesaj = "Başlıyor…") }
            Motor.bekle()
            val ilerleme = { yuzde: Float, satir: String ->
                degistir(id) { it.copy(yuzde = yuzde, mesaj = satirOzeti(satir, it.mesaj)) }
            }
            when (istek.tur) {
                IsTuru.VIDEO, IsTuru.SES, IsTuru.ALTYAZI -> Motor.ytdlpIndir(istek, gecici, id, ilerleme)
                IsTuru.FOTO ->
                    if (istek.fotoUrller.isNotEmpty()) Motor.resimleriIndir(istek.fotoUrller, istek.fotoKalite, gecici, ilerleme)
                    else Motor.galleryDlIndir(istek.url, gecici, id, ilerleme)
                IsTuru.TWEET -> Motor.tweetVideosu(istek, gecici, id, ilerleme)
            }
            val dosyalar = gecici.walkTopDown()
                .filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") && !it.name.startsWith(".") }
                .sortedBy { it.name }
                .toList()
            if (dosyalar.isEmpty()) throw Exception("Hiç dosya inmedi")
            degistir(id) { it.copy(durum = IsDurum.KAYDEDILIYOR, yuzde = -1f, mesaj = "Kaydediliyor…") }

            val uriler: List<Uri>
            if (istek.panoya) {
                // Panoya: dosyayı paylaşım klasörüne taşı, panoya koy
                val hedef = File(Paylasim.paylasKlasoru(app), dosyalar.first().name)
                dosyalar.first().copyTo(hedef, overwrite = true)
                val uri = Paylasim.dosyaUri(app, hedef)
                withContext(Dispatchers.Main) { Paylasim.panoya(app, uri) }
                uriler = listOf(uri)
            } else {
                uriler = Kaydet.kaydet(app, istek.hedef, dosyalar, istek.tur.klasor)
            }
            val baslik = if (dosyalar.size == 1) dosyalar.first().name else "${dosyalar.size} dosya"
            val mesaj = when {
                istek.panoya -> "Panoya kopyalandı, yapıştırabilirsin"
                istek.hedef is Hedef.Varsayilan -> "İndirilenler/${Kaydet.ANA_KLASOR}/${istek.tur.klasor}"
                else -> "Seçtiğin yere kaydedildi"
            }
            degistir(id) { it.copy(durum = IsDurum.BITTI, yuzde = 100f, baslik = baslik, mesaj = mesaj, dosyalar = uriler) }
            Bildirimler.bitti(app, id, baslik, mesaj, uriler.firstOrNull())
        } catch (e: CancellationException) {
            degistir(id) { it.copy(durum = IsDurum.IPTAL, mesaj = "İptal edildi") }
        } catch (e: Throwable) {
            val m = e.message ?: e.toString()
            degistir(id) { it.copy(durum = IsDurum.HATA, mesaj = m) }
            Bildirimler.hata(app, id, isler0.value.firstOrNull { it.id == id }?.baslik ?: "İndirme", m)
        } finally {
            if (temizle) gecici.deleteRecursively()
            istek.tweetPng?.let { File(it).delete() }
            kaydet()
        }
    }

    /** yt-dlp satırlarından okunaklı kısa durum */
    private fun satirOzeti(satir: String, eski: String): String {
        val s = satir.trim()
        if (s.isEmpty()) return eski
        Regex("""\[download\]\s+([\d.]+%.*)""").find(s)?.let { return it.groupValues[1].replace(Regex("""\s+"""), " ").take(60) }
        return when {
            s.startsWith("[Merger]") -> "Ses ve görüntü birleştiriliyor…"
            s.startsWith("[ExtractAudio]") -> "Ses dönüştürülüyor…"
            s.startsWith("[FixupM3u8]") || s.startsWith("[Fixup") -> "Düzeltiliyor…"
            s.startsWith("[SubtitlesConvertor]") -> "Altyazı dönüştürülüyor…"
            s.startsWith("[info]") && s.contains("Downloading") -> "Hazırlanıyor…"
            s.contains("dosya indi") || s.endsWith("…") || s.contains('/') && s.length < 12 -> s
            else -> eski
        }
    }

    // ------------------------------------------------------------------ geçmiş
    private fun dosya() = File(app.filesDir, "gecmis.json")

    private fun kaydet() {
        runCatching {
            val a = JSONArray()
            isler0.value.filter { !it.aktif }.take(60).forEach { i ->
                a.put(JSONObject().apply {
                    put("id", i.id); put("tur", i.tur.name); put("url", i.url); put("baslik", i.baslik)
                    put("durum", i.durum.name); put("mesaj", i.mesaj); put("zaman", i.zaman)
                    put("dosyalar", JSONArray(i.dosyalar.map { it.toString() }))
                })
            }
            dosya().writeText(a.toString())
        }
    }

    private fun yukle() {
        runCatching {
            val f = dosya()
            if (!f.exists()) return
            val a = JSONArray(f.readText())
            val liste = (0 until a.length()).map { k ->
                val o = a.getJSONObject(k)
                val d = o.optJSONArray("dosyalar") ?: JSONArray()
                Is(
                    id = o.getString("id"), tur = IsTuru.valueOf(o.getString("tur")), url = o.optString("url"),
                    baslik = o.optString("baslik"), durum = IsDurum.valueOf(o.getString("durum")),
                    yuzde = 100f, mesaj = o.optString("mesaj"),
                    dosyalar = (0 until d.length()).map { Uri.parse(d.getString(it)) }, zaman = o.optLong("zaman"),
                )
            }
            isler0.value = liste
        }
    }
}
