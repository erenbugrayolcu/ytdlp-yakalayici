package com.eren.ytdlpyakalayici

import android.annotation.SuppressLint
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.eren.ytdlpyakalayici.ui.Arka
import com.eren.ytdlpyakalayici.ui.Kirmizi
import com.eren.ytdlpyakalayici.ui.Soluk
import com.eren.ytdlpyakalayici.ui.Tema
import com.eren.ytdlpyakalayici.ui.Yazi
import com.eren.ytdlpyakalayici.ui.Yesil
import com.eren.ytdlpyakalayici.ui.Yuzey

/** Uygulama içi tarayıcıda sitelere giriş; çerezler yt-dlp/gallery-dl'ye verilir */
class GirisActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Tema { GirisEkrani(onKapat = { finish() }) } }
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
        Cerezler.yenile(this)
    }
}

@Composable
private fun GirisEkrani(onKapat: () -> Unit) {
    var acikSite by remember { mutableStateOf<String?>(null) }
    var yenile by remember { mutableIntStateOf(0) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxSize().background(Arka).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (acikSite != null) { acikSite = null; yenile++; Cerezler.yenile(ctx) } else onKapat() }) {
                @Suppress("DEPRECATION")
                Icon(Icons.Filled.ArrowBack, "Geri", tint = Yazi)
            }
            Text(
                if (acikSite == null) "Hesaplara giriş" else "Giriş yap, sonra geri dön",
                color = Yazi, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f),
            )
            if (acikSite != null) TextButton(onClick = { acikSite = null; yenile++; Cerezler.yenile(ctx) }) { Text("Bitti", color = Kirmizi) }
        }
        val site = acikSite
        if (site == null) {
            BackHandler { onKapat() }
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Giriş isteyen gönderiler (Instagram, gizli hesaplar, yaş sınırlı videolar) için burada normal şekilde giriş yap. " +
                        "Şifren sadece telefonunda, sitenin kendi sayfasında kalır.",
                    color = Soluk, fontSize = 13.sp,
                )
                Spacer(Modifier.height(14.dp))
                remember(yenile) { Cerezler.SITELER.map { (ad, alan) -> Triple(ad, alan, Cerezler.girisVar(alan)) } }.forEach { (ad, alan, var_) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(Yuzey)
                            .clickable { acikSite = alan }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(ad, color = Yazi, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (var_) {
                            Text("✓ Giriş yapıldı", color = Yesil, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Text("Çıkış", color = Kirmizi, fontSize = 12.sp, modifier = Modifier.clickable { Cerezler.cikisYap(ctx, alan); yenile++ })
                        } else {
                            Text("Giriş yap ›", color = Soluk, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            TarayiciGorunumu("https://www.$site/") { acikSite = null; yenile++; Cerezler.yenile(ctx) }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TarayiciGorunumu(adres: String, onGeri: () -> Unit) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    BackHandler {
        val w = webView
        if (w != null && w.canGoBack()) w.goBack() else onGeri()
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            WebView(c).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.userAgentString = Motor.TARAYICI
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                loadUrl(adres)
                webView = this
            }
        },
    )
}
