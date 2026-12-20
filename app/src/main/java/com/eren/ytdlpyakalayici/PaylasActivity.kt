package com.eren.ytdlpyakalayici

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eren.ytdlpyakalayici.ui.IndirmePaneli
import com.eren.ytdlpyakalayici.ui.Soluk
import com.eren.ytdlpyakalayici.ui.Tema
import com.eren.ytdlpyakalayici.ui.Yuzey
import com.eren.ytdlpyakalayici.ui.rememberKaydetci
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Başka uygulamada "Paylaş → yt-dlp ile indir" deyince alttan açılan panel */
class PaylasActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val url = Linkler.bul(intent?.getStringExtra(Intent.EXTRA_TEXT))
        if (url == null) {
            Toast.makeText(this, "Paylaşılan şeyde link bulamadım kanka", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContent {
            Tema {
                val ctx = LocalContext.current
                val kaydetci = rememberKaydetci(ctx)
                val durum = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val scope = rememberCoroutineScope()
                val mesaj = { m: String -> Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show() }
                ModalBottomSheet(onDismissRequest = { finish() }, sheetState = durum, containerColor = Yuzey) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp).padding(bottom = 16.dp).navigationBarsPadding(),
                    ) {
                        IndirmePaneli(
                            url = url, kaydetci = kaydetci, onMesaj = mesaj,
                            onBasladi = {
                                mesaj("İndirme başladı 🚀 Bitince bildirim gelir")
                                scope.launch { delay(250); durum.hide(); finish() }
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("İndirmeleri görmek için uygulamayı aç", color = Soluk, fontSize = 11.sp)
                    }
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
