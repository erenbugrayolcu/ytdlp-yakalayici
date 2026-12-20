package com.eren.ytdlpyakalayici

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import java.io.File

/** İnen dosyaları telefondaki asıl yerlerine taşır */
object Kaydet {
    const val ANA_KLASOR = "yt-dlp Yakalayıcı"

    fun mime(ad: String): String {
        val uzanti = ad.substringAfterLast('.', "").lowercase()
        return when (uzanti) {
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            "ass", "lrc" -> "text/plain"
            "opus" -> "audio/ogg"
            "m4a" -> "audio/mp4"
            "flac" -> "audio/flac"
            "webp" -> "image/webp"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(uzanti) ?: "application/octet-stream"
        }
    }

    /** İndirilenler/yt-dlp Yakalayıcı/<alt klasör> */
    fun varsayilana(c: Context, dosya: File, altKlasor: String): Uri {
        val cr = c.contentResolver
        val cv = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, dosya.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime(dosya.name))
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$ANA_KLASOR/$altKlasor")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv) ?: throw Exception("Dosya oluşturulamadı")
        try {
            cr.openOutputStream(uri)!!.use { o -> dosya.inputStream().use { it.copyTo(o) } }
        } catch (e: Exception) {
            cr.delete(uri, null, null)
            throw e
        }
        cv.clear()
        cv.put(MediaStore.MediaColumns.IS_PENDING, 0)
        cr.update(uri, cv, null, null)
        return uri
    }

    /** Farklı kaydet ile seçilen dosyaya yaz */
    fun dosyaya(c: Context, dosya: File, uri: Uri): Uri {
        c.contentResolver.openOutputStream(uri, "wt")!!.use { o -> dosya.inputStream().use { it.copyTo(o) } }
        return uri
    }

    /** Seçilen klasöre yeni dosya olarak yaz */
    fun klasore(c: Context, dosya: File, agacUri: Uri): Uri {
        val kok = DocumentFile.fromTreeUri(c, agacUri) ?: throw Exception("Klasöre erişilemedi")
        // octet-stream verirsek sağlayıcı dosya adına dokunmaz (uzantıyı biz koyuyoruz)
        val yeni = kok.createFile("application/octet-stream", dosya.name) ?: throw Exception("Klasörde dosya oluşturulamadı")
        c.contentResolver.openOutputStream(yeni.uri, "wt")!!.use { o -> dosya.inputStream().use { it.copyTo(o) } }
        return yeni.uri
    }

    fun kaydet(c: Context, hedef: Hedef, dosyalar: List<File>, altKlasor: String): List<Uri> {
        val sonuc = mutableListOf<Uri>()
        dosyalar.forEachIndexed { i, f ->
            sonuc += when (hedef) {
                is Hedef.Dosya -> if (i == 0) dosyaya(c, f, hedef.uri) else varsayilana(c, f, altKlasor)
                is Hedef.Klasor -> klasore(c, f, hedef.uri)
                Hedef.Varsayilan -> varsayilana(c, f, altKlasor)
            }
        }
        return sonuc
    }
}
