package com.eren.ytdlpyakalayici

import android.app.Application
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Ayarlar.baslat(this)
        Bildirimler.kanallar(this)
        Indirmeler.baslat(this)
        Motor.baslat(this, scope)
        Handler(Looper.getMainLooper()).postDelayed({ Cerezler.yenile(this) }, 1200)
    }
}
