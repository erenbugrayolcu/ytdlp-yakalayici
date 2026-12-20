package com.eren.ytdlpyakalayici

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** İndirme sürerken uygulama kapatılsa bile devam etsin diye ön plan servisi */
class IndirmeServisi : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        ServiceCompat.startForeground(
            this, Bildirimler.SURUYOR_ID,
            Bildirimler.suruyor(this, "İndirme hazırlanıyor", "", null),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        scope.launch {
            Indirmeler.isler.collectLatest { liste ->
                val aktif = liste.filter { it.aktif }
                if (aktif.isEmpty()) {
                    ServiceCompat.stopForeground(this@IndirmeServisi, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collectLatest
                }
                val ilk = aktif.first()
                val baslik = if (aktif.size > 1) "${aktif.size} indirme sürüyor" else ilk.baslik
                val yuzde = ilk.yuzde.takeIf { it in 0f..100f }?.toInt()
                runCatching {
                    NotificationManagerCompat.from(this@IndirmeServisi)
                        .notify(Bildirimler.SURUYOR_ID, Bildirimler.suruyor(this@IndirmeServisi, baslik, ilk.mesaj, yuzde))
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
