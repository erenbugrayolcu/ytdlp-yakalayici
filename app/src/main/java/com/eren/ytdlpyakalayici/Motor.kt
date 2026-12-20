package com.eren.ytdlpyakalayici

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

sealed class MotorDurum {
    data object Hazirlaniyor : MotorDurum()
    data object Guncelleniyor : MotorDurum()
    data object Hazir : MotorDurum()
    data class Hata(val mesaj: String) : MotorDurum()
}

/**
 * yt-dlp, gallery-dl ve ffmpeg'i çalıştıran kısım.
 * youtubedl-android kütüphanesi Python'u ve ffmpeg'i uygulamanın içine açar; gallery-dl'yi
 * de aynı Python ile kendimiz çalıştırıyoruz.
 */
object Motor {
    private val _durum = MutableStateFlow<MotorDurum>(MotorDurum.Hazirlaniyor)
    val durum: StateFlow<MotorDurum> = _durum
    private val hazir = CompletableDeferred<Unit>()
    private lateinit var app: Context
    private val surecler = ConcurrentHashMap<String, Process>()

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    const val TARAYICI = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"

    fun baslat(c: Context, scope: CoroutineScope) {
        app = c.applicationContext
        scope.launch(Dispatchers.IO) {
            try {
                YoutubeDL.init(app)
                FFmpeg.init(app)
                galleryDlHazirla()
                // İlk açılışta kütüphanenin içindeki eski yt-dlp'yi hemen güncelle
                if (Ayarlar.sonYtdlpGuncelleme == 0L) ytdlpGuncelle()
                _durum.value = MotorDurum.Hazir
                hazir.complete(Unit)
                if (System.currentTimeMillis() - Ayarlar.sonYtdlpGuncelleme > 24 * 3600_000L) ytdlpGuncelle()
            } catch (e: Throwable) {
                _durum.value = MotorDurum.Hata(e.message ?: e.toString())
                hazir.completeExceptionally(e)
            }
        }
    }

    suspend fun bekle() = hazir.await()

    /** yt-dlp'yi günceller; sonucu yazı olarak döner */
    suspend fun ytdlpGuncelle(): String = withContext(Dispatchers.IO) {
        val onceki = _durum.value
        _durum.value = MotorDurum.Guncelleniyor
        try {
            val sonuc = YoutubeDL.updateYoutubeDL(app, YoutubeDL.UpdateChannel.STABLE)
            Ayarlar.sonYtdlpGuncelleme = System.currentTimeMillis()
            when (sonuc) {
                YoutubeDL.UpdateStatus.DONE -> "yt-dlp güncellendi (${ytdlpSurum()})"
                else -> "yt-dlp zaten güncel (${ytdlpSurum()})"
            }
        } catch (e: Throwable) {
            "Güncellenemedi: ${e.message}"
        } finally {
            _durum.value = if (onceki is MotorDurum.Guncelleniyor || onceki is MotorDurum.Hazirlaniyor) MotorDurum.Hazir else onceki
        }
    }

    fun ytdlpSurum(): String = runCatching { YoutubeDL.versionName(app) ?: YoutubeDL.version(app) }.getOrNull() ?: "?"

    // ------------------------------------------------------------------ ortam
    private val yerelKlasor get() = File(app.applicationInfo.nativeLibraryDir)
    private val paketKlasoru get() = File(app.noBackupFilesDir, "youtubedl-android/packages")
    private val pythonKlasoru get() = File(paketKlasoru, "python")
    private val ffmpegKlasoru get() = File(paketKlasoru, "ffmpeg")
    private val galleryDlKlasoru get() = File(app.filesDir, "gallerydl")
    private val pythonExe get() = File(yerelKlasor, "libpython.so")
    private val ffmpegExe get() = File(yerelKlasor, "libffmpeg.so")

    private fun ortam(pb: ProcessBuilder) {
        pb.environment().apply {
            put("LD_LIBRARY_PATH", "${pythonKlasoru.absolutePath}/usr/lib:${ffmpegKlasoru.absolutePath}/usr/lib")
            put("SSL_CERT_FILE", "${pythonKlasoru.absolutePath}/usr/etc/tls/cert.pem")
            put("PYTHONHOME", "${pythonKlasoru.absolutePath}/usr")
            put("HOME", app.filesDir.absolutePath)
            put("TMPDIR", app.cacheDir.absolutePath)
            put("PYTHONPATH", galleryDlKlasoru.absolutePath)
            put("PYTHONIOENCODING", "utf-8")
        }
    }

    /** gallery-dl (+requests) paketini uygulama sürümü değiştikçe assets'ten aç */
    private fun galleryDlHazirla() {
        val isaret = File(galleryDlKlasoru, ".surum")
        val surum = BuildConfig.VERSION_CODE.toString()
        if (isaret.exists() && isaret.readText() == surum) return
        galleryDlKlasoru.deleteRecursively()
        galleryDlKlasoru.mkdirs()
        app.assets.open("gallerydl.zip").use { giris ->
            ZipInputStream(giris).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val hedef = File(galleryDlKlasoru, e.name)
                    if (!hedef.canonicalPath.startsWith(galleryDlKlasoru.canonicalPath)) continue
                    if (e.isDirectory) hedef.mkdirs() else {
                        hedef.parentFile?.mkdirs()
                        hedef.outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }
        isaret.writeText(surum)
    }

    /** Bir komutu çalıştırır; her satırı bildirir, çıkış kodunu ve son çıktıyı döner */
    private fun calistir(komut: List<String>, isId: String?, satir: (String) -> Unit = {}): Pair<Int, String> {
        val pb = ProcessBuilder(komut).redirectErrorStream(true)
        ortam(pb)
        val p = pb.start()
        if (isId != null) surecler[isId] = p
        val son = ArrayDeque<String>()
        try {
            p.inputStream.bufferedReader().useLines { satirlar ->
                satirlar.forEach { s ->
                    satir(s)
                    son.addLast(s)
                    if (son.size > 40) son.removeFirst()
                }
            }
            return p.waitFor() to son.joinToString("\n")
        } finally {
            if (isId != null) surecler.remove(isId)
        }
    }

    fun iptal(isId: String) {
        runCatching { YoutubeDL.destroyProcessById(isId) }
        surecler.remove(isId)?.destroy()
    }

    private fun hataOzeti(metin: String): String {
        val satirlar = metin.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val h = satirlar.lastOrNull { it.startsWith("ERROR") || it.contains("[error]") } ?: satirlar.lastOrNull() ?: "Bilinmeyen hata"
        return h.removePrefix("ERROR:").trim().take(300)
    }

    // ------------------------------------------------------------------ bilgi
    suspend fun bilgiAl(url: String): Bilgi = withContext(Dispatchers.IO) {
        bekle()
        val r = YoutubeDLRequest(url)
        r.addOption("-J")
        r.addOption("--no-playlist")
        r.addOption("--no-warnings")
        Cerezler.dosya(app)?.let { r.addOption("--cookies", it.absolutePath) }
        val cevap = try {
            YoutubeDL.execute(r)
        } catch (e: Exception) {
            throw Exception(hataOzeti(e.message ?: e.toString()))
        }
        val out = cevap.out
        val bas = out.indexOf('{'); val son = out.lastIndexOf('}')
        if (bas < 0 || son <= bas) throw Exception("Bilgi alınamadı")
        bilgiOzetle(JSONObject(out.substring(bas, son + 1)))
    }

    private fun bilgiOzetle(kok: JSONObject): Bilgi {
        var j = kok
        if (j.optString("_type") == "playlist") {
            val e = j.optJSONArray("entries")
            if (e != null && e.length() > 0) j = e.getJSONObject(0)
        }
        val yukseklikler = sortedSetOf<Int>(compareByDescending { it })
        j.optJSONArray("formats")?.let { f ->
            for (i in 0 until f.length()) {
                val x = f.getJSONObject(i)
                val vc = x.optString("vcodec", "none")
                val h = x.optInt("height", 0)
                if (vc != "none" && h >= 144) yukseklikler.add(h)
            }
        }
        val altyazilar = mutableListOf<AltyaziDili>()
        fun ekle(ad: String, oto: Boolean) {
            val o = j.optJSONObject(ad) ?: return
            for (k in o.keys()) {
                if (k == "live_chat") continue
                val liste = o.optJSONArray(k)
                val isim = liste?.optJSONObject(0)?.optString("name")?.takeIf { it.isNotBlank() } ?: k
                altyazilar.add(AltyaziDili(k, isim, oto))
            }
        }
        ekle("subtitles", false)
        ekle("automatic_captions", true)
        var kapak = j.optString("thumbnail").takeIf { it.isNotBlank() }
        j.optJSONArray("thumbnails")?.let { t ->
            var enIyi = -1L
            for (i in 0 until t.length()) {
                val x = t.getJSONObject(i)
                val alan = x.optLong("width", 0) * x.optLong("height", 0)
                if (x.optString("url").isNotBlank() && alan > enIyi) { enIyi = alan; kapak = x.optString("url") }
            }
        }
        val sure = j.optDouble("duration").takeIf { !it.isNaN() && it > 0 }
        return Bilgi(
            baslik = j.optString("title").ifBlank { kok.optString("title") },
            yukleyen = j.optString("uploader").ifBlank { j.optString("channel") },
            sure = sure,
            canli = j.optBoolean("is_live", false),
            kapak = kapak,
            yukseklikler = yukseklikler.toList(),
            altyazilar = altyazilar,
        )
    }

    // ------------------------------------------------------------------ yt-dlp indirme
    suspend fun ytdlpIndir(istek: Istek, klasor: File, isId: String, ilerleme: (Float, String) -> Unit) = withContext(Dispatchers.IO) {
        bekle()
        val r = YoutubeDLRequest(istek.url)
        r.addOption(if (istek.playlist) "--yes-playlist" else "--no-playlist")
        r.addOption("--no-mtime")
        when (istek.tur) {
            IsTuru.SES -> {
                r.addOption("-x")
                r.addOption("--audio-format", istek.sesFormat)
                val kayipli = istek.sesFormat in listOf("mp3", "m4a", "opus")
                r.addOption("--audio-quality", if (kayipli) "${istek.sesKalite}K" else "0")
            }
            IsTuru.ALTYAZI -> {
                r.addOption("--skip-download")
                r.addOption(if (istek.otomatik) "--write-auto-subs" else "--write-subs")
                r.addOption("--sub-langs", istek.altyaziDil)
                r.addOption("--convert-subs", istek.altyaziFormat)
            }
            else -> {
                val k = istek.kalite.toIntOrNull()
                if (k != null) r.addOption("-S", "res:$k,vcodec:h264,acodec:m4a") else r.addOption("-f", "bv*+ba/b")
                r.addOption("--merge-output-format", "mp4")
            }
        }
        if (istek.baslangic != null || istek.bitis != null) {
            val a = istek.baslangic ?: 0.0
            val b = istek.bitis?.toString() ?: "inf"
            r.addOption("--download-sections", "*$a-$b")
            r.addOption("--force-keyframes-at-cuts")
        }
        Cerezler.dosya(app)?.let { r.addOption("--cookies", it.absolutePath) }
        val sablon = if (istek.playlist) "%(playlist_index)03d - %(title).100B [%(id)s].%(ext)s" else "%(title).120B [%(id)s].%(ext)s"
        r.addOption("-o", File(klasor, sablon).absolutePath)
        try {
            YoutubeDL.execute(r, isId) { yuzde, _, satir -> ilerleme(yuzde, satir) }
        } catch (e: YoutubeDL.CanceledException) {
            throw kotlinx.coroutines.CancellationException("iptal")
        } catch (e: Exception) {
            throw Exception(hataOzeti(e.message ?: e.toString()))
        }
    }

    // ------------------------------------------------------------------ gallery-dl
    /** Gönderideki fotoğrafların doğrudan linkleri (önizleme için) */
    suspend fun fotoLinkleri(url: String): List<String> = withContext(Dispatchers.IO) {
        bekle()
        val komut = mutableListOf(pythonExe.absolutePath, "-m", "gallery_dl", "-g", "--config-ignore")
        Cerezler.dosya(app)?.let { komut += listOf("--cookies", it.absolutePath) }
        komut += listOf("--", url)
        val satirlar = mutableListOf<String>()
        val (kod, cikti) = calistir(komut, null) { s ->
            val t = s.trim().removePrefix("| ")
            if (t.startsWith("http")) satirlar.add(t)
        }
        if (satirlar.isEmpty()) {
            throw Exception(if (kod != 0) hataOzeti(cikti) else "Bu linkte fotoğraf bulamadım.")
        }
        satirlar.distinct()
    }

    suspend fun galleryDlIndir(url: String, klasor: File, isId: String, ilerleme: (Float, String) -> Unit) = withContext(Dispatchers.IO) {
        bekle()
        val komut = mutableListOf(pythonExe.absolutePath, "-m", "gallery_dl", "--config-ignore", "-D", klasor.absolutePath)
        Cerezler.dosya(app)?.let { komut += listOf("--cookies", it.absolutePath) }
        komut += listOf("--", url)
        var sayi = 0
        val (kod, cikti) = calistir(komut, isId) { s ->
            if (s.startsWith(klasor.absolutePath) || s.startsWith("# ")) {
                sayi++
                ilerleme(-1f, "$sayi dosya indi")
            }
        }
        if (kod != 0 && (klasor.listFiles()?.isEmpty() != false)) throw Exception(hataOzeti(cikti))
    }

    /** Seçilen fotoğrafları indirir; orta/küçük seçildiyse küçültür */
    suspend fun resimleriIndir(linkler: List<String>, kalite: String, klasor: File, ilerleme: (Float, String) -> Unit) = withContext(Dispatchers.IO) {
        val enFazla = when (kalite) { "orta" -> 1080; "kucuk" -> 640; else -> 0 }
        linkler.forEachIndexed { i, link ->
            ilerleme(i * 100f / linkler.size, "${i + 1}/${linkler.size}")
            val istek = Request.Builder().url(link).header("User-Agent", TARAYICI).build()
            http.newCall(istek).execute().use { cevap ->
                if (!cevap.isSuccessful) throw Exception("Fotoğraf indirilemedi (${cevap.code})")
                val tip = cevap.header("Content-Type") ?: ""
                var ad = resimAdi(link, tip, i)
                val bayt = cevap.body!!.bytes()
                if (enFazla > 0) {
                    val bmp = BitmapFactory.decodeByteArray(bayt, 0, bayt.size)
                    if (bmp != null && maxOf(bmp.width, bmp.height) > enFazla) {
                        val o = enFazla.toFloat() / maxOf(bmp.width, bmp.height)
                        val kucuk = Bitmap.createScaledBitmap(bmp, (bmp.width * o).toInt(), (bmp.height * o).toInt(), true)
                        ad = ad.substringBeforeLast('.') + ".jpg"
                        File(klasor, ad).outputStream().use { kucuk.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                        return@use
                    }
                }
                File(klasor, ad).writeBytes(bayt)
            }
        }
        ilerleme(100f, "")
    }

    private fun resimAdi(link: String, tip: String, sira: Int): String {
        val u = android.net.Uri.parse(link)
        var ad = (u.lastPathSegment ?: "foto_$sira").substringAfterLast('/')
        val uzanti = when {
            ad.contains('.') -> ""
            u.getQueryParameter("format") != null -> "." + u.getQueryParameter("format")
            tip.contains("png") -> ".png"
            tip.contains("webp") -> ".webp"
            tip.contains("gif") -> ".gif"
            else -> ".jpg"
        }
        ad = Linkler.temizAd(ad + uzanti, "foto_$sira")
        return if (sira > 0) "${ad.substringBeforeLast('.')}_${sira + 1}.${ad.substringAfterLast('.')}" else ad
    }

    // ------------------------------------------------------------------ tweet videosu
    /** Tweet görüntüsünü arka plan yapıp videoyu kendi kutusuna oturtur */
    suspend fun tweetVideosu(istek: Istek, klasor: File, isId: String, ilerleme: (Float, String) -> Unit) = withContext(Dispatchers.IO) {
        bekle()
        val png = File(istek.tweetPng ?: error("Tweet görüntüsü yok"))
        val kutu = istek.kutu ?: error("Video alanı yok")
        val video = File(klasor, "kaynak.mp4")
        ilerleme(-1f, "Video indiriliyor…")
        val r = Request.Builder().url(istek.tweetVideoUrl ?: error("Video linki yok")).header("User-Agent", TARAYICI).build()
        http.newCall(r).execute().use { c ->
            if (!c.isSuccessful) throw Exception("Video indirilemedi (${c.code})")
            video.outputStream().use { c.body!!.byteStream().copyTo(it) }
        }
        ilerleme(-1f, "Tweet çerçevesine oturtuluyor…")
        val opt = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(png.absolutePath, opt)
        val cift = { n: Int -> (n / 2) * 2 }
        val bw = cift(opt.outWidth); val bh = cift(opt.outHeight)
        val vx = cift(kutu[0]); val vy = cift(kutu[1])
        val vw = cift(minOf(kutu[2], bw - vx)); val vh = cift(minOf(kutu[3], bh - vy))
        val cikti = File(klasor, Linkler.temizAd(istek.dosyaAdi ?: "tweet", "tweet") + ".mp4")
        val filtre = "[0:v]scale=$bw:$bh,setsar=1[arka];" +
            "[1:v]scale=$vw:$vh:force_original_aspect_ratio=decrease,pad=$vw:$vh:(ow-iw)/2:(oh-ih)/2:color=black,setsar=1[vid];" +
            "[arka][vid]overlay=$vx:$vy:shortest=1,format=yuv420p[cikis]"
        val komut = listOf(
            ffmpegExe.absolutePath, "-y", "-hide_banner", "-loglevel", "error",
            "-loop", "1", "-framerate", "30", "-i", png.absolutePath, "-i", video.absolutePath,
            "-filter_complex", filtre, "-map", "[cikis]", "-map", "1:a?",
            "-c:v", "libx264", "-preset", "veryfast", "-crf", "20",
            "-c:a", "aac", "-b:a", "160k", "-shortest", "-movflags", "+faststart", cikti.absolutePath,
        )
        val (kod, son) = calistir(komut, isId)
        video.delete()
        if (kod != 0 || !cikti.exists()) throw Exception("Video birleştirilemedi: ${son.lines().lastOrNull { it.isNotBlank() } ?: kod}")
    }
}
