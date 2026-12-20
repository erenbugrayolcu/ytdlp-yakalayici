package com.eren.ytdlpyakalayici

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.eren.ytdlpyakalayici.ui.AnaEkran
import com.eren.ytdlpyakalayici.ui.Tema
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val gelenLink = MutableStateFlow<String?>(null)
    private val panoTetik = MutableStateFlow(0)

    private val bildirimIzni = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        linkiAl(intent)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            bildirimIzni.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { Tema { AnaEkran(gelenLink, panoTetik) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        linkiAl(intent)
    }

    private fun linkiAl(i: Intent?) {
        val l = Linkler.bul(i?.getStringExtra(Intent.EXTRA_TEXT) ?: i?.dataString)
        if (l != null) gelenLink.value = l
    }

    // Android panoyu sadece uygulama öndeyken okumaya izin veriyor
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) panoTetik.value++
    }
}
