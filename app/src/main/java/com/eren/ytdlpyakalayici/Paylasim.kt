package com.eren.ytdlpyakalayici

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Panoya kopyalama, paylaşma, açma */
object Paylasim {
    fun paylasKlasoru(c: Context) = File(c.cacheDir, "paylas").apply { mkdirs() }

    fun dosyaUri(c: Context, f: File): Uri = FileProvider.getUriForFile(c, "${c.packageName}.dosyalar", f)

    /** Dosyayı panoya koyar (WhatsApp, Telegram vs.'ye yapıştırmak için) */
    fun panoya(c: Context, uri: Uri, etiket: String = "yt-dlp Yakalayıcı") {
        val cm = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newUri(c.contentResolver, etiket, uri))
    }

    fun paylas(c: Context, uri: Uri, mime: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        c.startActivity(Intent.createChooser(i, "Paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun ac(c: Context, uri: Uri, mime: String?) {
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime ?: c.contentResolver.getType(uri) ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { c.startActivity(i) }
    }

    fun mime(c: Context, uri: Uri): String = c.contentResolver.getType(uri) ?: "*/*"
}
