package com.eren.ytdlpyakalayici

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object Bildirimler {
    const val KANAL_SURUYOR = "suruyor"
    const val KANAL_BITTI = "bitti"
    const val SURUYOR_ID = 1

    fun kanallar(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(KANAL_SURUYOR, "Süren indirmeler", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(KANAL_BITTI, "Biten indirmeler", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun izinVar(c: Context) =
        ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun uygulamayiAc(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun suruyor(c: Context, baslik: String, metin: String, yuzde: Int?): android.app.Notification =
        NotificationCompat.Builder(c, KANAL_SURUYOR)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle(baslik)
            .setContentText(metin)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(uygulamayiAc(c))
            .setProgress(100, yuzde ?: 0, yuzde == null)
            .build()

    fun bitti(c: Context, id: String, baslik: String, metin: String, uri: Uri?) {
        if (!izinVar(c)) return
        val ac = if (uri != null) {
            val i = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, c.contentResolver.getType(uri) ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            PendingIntent.getActivity(c, id.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        } else uygulamayiAc(c)
        val b = NotificationCompat.Builder(c, KANAL_BITTI)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle("Bitti ✅ $baslik")
            .setContentText(metin)
            .setAutoCancel(true)
            .setContentIntent(ac)
            .build()
        runCatching { NotificationManagerCompat.from(c).notify(id.hashCode(), b) }
    }

    fun hata(c: Context, id: String, baslik: String, metin: String) {
        if (!izinVar(c)) return
        val b = NotificationCompat.Builder(c, KANAL_BITTI)
            .setSmallIcon(R.drawable.ic_bildirim)
            .setContentTitle("Olmadı ⚠️ $baslik")
            .setContentText(metin)
            .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
            .setAutoCancel(true)
            .setContentIntent(uygulamayiAc(c))
            .build()
        runCatching { NotificationManagerCompat.from(c).notify(id.hashCode(), b) }
    }
}
