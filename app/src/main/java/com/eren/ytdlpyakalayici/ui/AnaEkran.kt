@file:OptIn(ExperimentalMaterial3Api::class)

package com.eren.ytdlpyakalayici.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eren.ytdlpyakalayici.Ayarlar
import com.eren.ytdlpyakalayici.BuildConfig
import com.eren.ytdlpyakalayici.Guncelleme
import com.eren.ytdlpyakalayici.GirisActivity
import com.eren.ytdlpyakalayici.Indirmeler
import com.eren.ytdlpyakalayici.Is
import com.eren.ytdlpyakalayici.IsDurum
import com.eren.ytdlpyakalayici.IsTuru
import com.eren.ytdlpyakalayici.Linkler
import com.eren.ytdlpyakalayici.Motor
import com.eren.ytdlpyakalayici.MotorDurum
import com.eren.ytdlpyakalayici.Paylasim
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

fun panodakiLink(c: Context): String? {
    val cm = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = cm.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return Linkler.bul(clip.getItemAt(0).coerceToText(c)?.toString())
}

@Composable
fun AnaEkran(gelenLink: StateFlow<String?>, panoTetik: StateFlow<Int>) {
    val ctx = LocalContext.current
    val kaydetci = rememberKaydetci(ctx)
    val motor by Motor.durum.collectAsStateWithLifecycle()
    val isler by Indirmeler.isler.collectAsStateWithLifecycle()
    val disLink by gelenLink.collectAsStateWithLifecycle()
    val tetik by panoTetik.collectAsStateWithLifecycle()
    var metin by remember { mutableStateOf("") }
    var url by remember { mutableStateOf<String?>(null) }
    var panoOnerisi by remember { mutableStateOf<String?>(null) }
    var ayarlarAcik by remember { mutableStateOf(false) }
    var yeniSurum by remember { mutableStateOf<Guncelleme.Surum?>(null) }
    val mesaj = { m: String -> Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show() }

    LaunchedEffect(disLink) { disLink?.let { metin = it; url = it } }
    // Uygulamaya dönünce panoda yeni bir link varsa öner
    LaunchedEffect(tetik) {
        val l = runCatching { panodakiLink(ctx) }.getOrNull()
        panoOnerisi = if (l != null && l != url) l else null
    }
    LaunchedEffect(Unit) { yeniSurum = Guncelleme.kontrol() }

    Column(Modifier.fillMaxSize().background(Arka).statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("yt-dlp Yakalayıcı", color = Yazi, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = { ayarlarAcik = true }) { Icon(Icons.Filled.Settings, "Ayarlar", tint = Soluk) }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = metin,
                    onValueChange = { metin = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Linki buraya yapıştır", color = Soluk) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { Linkler.bul(metin)?.let { url = it } ?: mesaj("Geçerli bir link yok") }),
                    trailingIcon = {
                        if (metin.isNotEmpty()) {
                            IconButton(onClick = { metin = ""; url = null }) { Icon(Icons.Filled.Close, "Temizle", tint = Soluk) }
                        } else {
                            IconButton(onClick = {
                                val l = panodakiLink(ctx)
                                if (l != null) { metin = l; url = l; panoOnerisi = null } else mesaj("Panoda link yok kanka")
                            }) { Icon(Icons.Filled.ContentPaste, "Yapıştır", tint = Kirmizi) }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Kirmizi, unfocusedBorderColor = Yuzey2,
                        focusedContainerColor = Yuzey, unfocusedContainerColor = Yuzey, cursorColor = Kirmizi,
                    ),
                )
                val oneri = panoOnerisi
                if (oneri != null && url == null) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Kirmizi.copy(alpha = 0.14f))
                            .clickable { metin = oneri; url = oneri; panoOnerisi = null }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.ContentPaste, null, tint = Kirmizi, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Panodaki linki kullan", color = Yazi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(oneri, color = Soluk, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item { MotorDurumu(motor) }

            yeniSurum?.let { s ->
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color2)
                            .clickable { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.apkUrl.ifBlank { s.sayfa }))) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("🎉", fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Yeni sürüm var: ${s.ad}", color = Yazi, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("İndirip kurmak için dokun", color = Soluk, fontSize = 12.sp)
                        }
                    }
                }
            }

            val u = url
            if (u != null) {
                item(key = "panel-$u") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Yuzey),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        IndirmePaneli(
                            url = u, kaydetci = kaydetci, onMesaj = mesaj,
                            onBasladi = { mesaj("İndirme başladı 🚀") },
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            } else if (isler.isEmpty()) {
                item { NasilKullanilir() }
            }

            if (isler.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("İndirmeler", color = Yazi, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        if (isler.any { !it.aktif }) TextButton(onClick = { Indirmeler.bitenleriTemizle() }) { Text("Temizle", color = Soluk) }
                    }
                }
                items(isler, key = { it.id }) { IsSatiri(it) }
            }
        }
    }

    if (ayarlarAcik) AyarlarSayfasi { ayarlarAcik = false }
}

private val Color2 = androidx.compose.ui.graphics.Color(0xFF1E3A2B)

@Composable
private fun MotorDurumu(d: MotorDurum) {
    val (yazi, donuyor) = when (d) {
        MotorDurum.Hazirlaniyor -> "İlk açılış: indirme motoru hazırlanıyor (bir kerelik, ~30 sn)…" to true
        MotorDurum.Guncelleniyor -> "yt-dlp güncelleniyor…" to true
        is MotorDurum.Hata -> "Motor başlatılamadı: ${d.mesaj}" to false
        MotorDurum.Hazir -> return
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Yuzey).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (donuyor) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Kirmizi)
        Spacer(Modifier.width(10.dp))
        Text(yazi, color = if (d is MotorDurum.Hata) HataRengi else Soluk, fontSize = 12.sp)
    }
}

@Composable
private fun NasilKullanilir() {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Yuzey).padding(16.dp)) {
        Text("Nasıl kullanılır?", color = Yazi, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        listOf(
            "📤  Instagram, X, YouTube, TikTok'ta **Paylaş** → **yt-dlp ile indir**'e dokun. Panel alttan açılır.",
            "📋  Ya da linki kopyala, buraya gel: panodaki linki kendisi önerir.",
            "🎬🎵🖼️💬  Sekmeden ne istediğini seç, indir. Bitince bildirim gelir.",
            "🔐  Instagram/X gibi siteler için Ayarlar → Hesaplara giriş yap.",
        ).forEach {
            Text(it.replace("**", ""), color = Soluk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp))
        }
    }
}

@Composable
private fun IsSatiri(i: Is) {
    val ctx = LocalContext.current
    val ikon = when (i.tur) { IsTuru.VIDEO -> "🎬"; IsTuru.SES -> "🎵"; IsTuru.FOTO -> "🖼️"; IsTuru.ALTYAZI -> "💬"; IsTuru.TWEET -> "𝕏" }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Yuzey).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ikon, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(i.baslik, color = Yazi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val renk = when (i.durum) { IsDurum.HATA -> HataRengi; IsDurum.BITTI -> Yesil; else -> Soluk }
                val durum = when (i.durum) {
                    IsDurum.BEKLIYOR -> "Sırada…"
                    IsDurum.INIYOR -> i.mesaj.ifBlank { "İniyor…" }
                    IsDurum.KAYDEDILIYOR -> "Kaydediliyor…"
                    IsDurum.BITTI -> "✅ ${i.mesaj}"
                    IsDurum.HATA -> "⚠️ ${i.mesaj}"
                    IsDurum.IPTAL -> "İptal edildi"
                }
                Text(durum, color = renk, fontSize = 12.sp, maxLines = if (i.durum == IsDurum.HATA) 4 else 1, overflow = TextOverflow.Ellipsis)
            }
            when {
                i.aktif -> IconButton(onClick = { Indirmeler.iptal(i.id) }) { Icon(Icons.Filled.Close, "İptal", tint = Soluk) }
                i.durum == IsDurum.BITTI && i.dosyalar.isNotEmpty() -> {
                    val uri = i.dosyalar.first()
                    IconButton(onClick = { Paylasim.ac(ctx, uri, null) }) { Icon(Icons.Filled.OpenInNew, "Aç", tint = Soluk) }
                    IconButton(onClick = { Paylasim.paylas(ctx, uri, Paylasim.mime(ctx, uri)) }) { Icon(Icons.Filled.Share, "Paylaş", tint = Soluk) }
                }
                else -> IconButton(onClick = { Indirmeler.sil(i.id) }) { Icon(Icons.Filled.Delete, "Sil", tint = Soluk) }
            }
        }
        if (i.aktif) {
            Spacer(Modifier.height(8.dp))
            if (i.yuzde in 0f..100f) {
                LinearProgressIndicator(
                    progress = { i.yuzde / 100f }, modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = Kirmizi, trackColor = Yuzey2,
                )
            } else {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp), color = Kirmizi, trackColor = Yuzey2)
            }
        }
    }
}

// ---------------------------------------------------------------- Ayarlar

@Composable
fun AyarlarSayfasi(kapat: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sor by remember { mutableStateOf(Ayarlar.konumSor) }
    var ytdlpYazi by remember { mutableStateOf("Sürüm: ${Motor.ytdlpSurum()}") }
    var guncelleniyor by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = kapat, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Yuzey) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Ayarlar", color = Yazi, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(14.dp))

            Row(Modifier.fillMaxWidth().clickable { sor = !sor; Ayarlar.konumSor = sor }, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("İndirirken konum sor", color = Yazi, fontSize = 14.sp)
                    Text(
                        if (sor) "Her indirmede Farklı kaydet penceresi açılır" else "Hepsi İndirilenler/yt-dlp Yakalayıcı klasörüne gider",
                        color = Soluk, fontSize = 12.sp,
                    )
                }
                Switch(sor, { sor = it; Ayarlar.konumSor = it })
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Yuzey2)

            AyarSatiri("🔐  Hesaplara giriş yap", "Instagram, X, TikTok… giriş isteyen gönderiler için") {
                ctx.startActivity(Intent(ctx, GirisActivity::class.java))
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Yuzey2)

            AyarSatiri("⬆️  yt-dlp'yi güncelle", if (guncelleniyor) "Güncelleniyor…" else ytdlpYazi) {
                if (guncelleniyor) return@AyarSatiri
                guncelleniyor = true
                scope.launch { ytdlpYazi = Motor.ytdlpGuncelle(); guncelleniyor = false }
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Yuzey2)

            val depo = BuildConfig.GITHUB_DEPO
            AyarSatiri("ℹ️  Uygulama sürümü ${BuildConfig.VERSION_NAME}", if (depo.isNotBlank()) "GitHub: $depo" else "") {
                if (depo.isNotBlank()) ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$depo/releases")))
            }
        }
    }
}

@Composable
private fun AyarSatiri(baslik: String, alt: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp)) {
        Text(baslik, color = Yazi, fontSize = 14.sp)
        if (alt.isNotBlank()) Text(alt, color = Soluk, fontSize = 12.sp)
    }
}
