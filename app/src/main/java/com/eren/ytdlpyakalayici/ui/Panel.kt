@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.eren.ytdlpyakalayici.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.eren.ytdlpyakalayici.AltyaziDili
import com.eren.ytdlpyakalayici.Ayarlar
import com.eren.ytdlpyakalayici.Bilgi
import com.eren.ytdlpyakalayici.Hedef
import com.eren.ytdlpyakalayici.Indirmeler
import com.eren.ytdlpyakalayici.IsTuru
import com.eren.ytdlpyakalayici.Istek
import com.eren.ytdlpyakalayici.Kaydet
import com.eren.ytdlpyakalayici.Linkler
import com.eren.ytdlpyakalayici.Paylasim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Masaüstündeki paneli: Video / Ses / Fotoğraf / Altyazı (+ X linkiyse Tweet) sekmeleri.
 * [onBasladi] indirme kuyruğa eklenince çağrılır (paylaş panelinde kapanmak için).
 */
@Composable
fun IndirmePaneli(
    url: String,
    kaydetci: Kaydetci,
    onMesaj: (String) -> Unit,
    onBasladi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as Application
    val model: PanelModel = viewModel(key = url) { PanelModel(app, url) }
    val bilgi by model.bilgi.collectAsStateWithLifecycle()
    val tweetMi = remember(url) { Linkler.tweetMi(url) }
    val sekmeler = remember(url) {
        buildList {
            add(IsTuru.VIDEO); add(IsTuru.SES); add(IsTuru.FOTO); add(IsTuru.ALTYAZI)
            if (tweetMi) add(IsTuru.TWEET)
        }
    }
    var sekme by remember(url) {
        mutableStateOf(
            if (tweetMi) IsTuru.TWEET
            else runCatching { IsTuru.valueOf(Ayarlar.sekme) }.getOrDefault(IsTuru.VIDEO).takeIf { it != IsTuru.TWEET } ?: IsTuru.VIDEO,
        )
    }
    // Videosuz gönderi (Instagram fotoğrafı vs.) ise Fotoğraf sekmesine geç
    LaunchedEffect(bilgi) {
        val b = bilgi
        if (b is Yukleme.Hata && sekme == IsTuru.VIDEO &&
            (b.mesaj.contains("no video", true) || b.mesaj.contains("No video formats", true))
        ) sekme = IsTuru.FOTO
    }

    Column(modifier) {
        BaslikSatiri(bilgi, url)
        Spacer(Modifier.height(10.dp))
        val secili = sekmeler.indexOf(sekme).coerceAtLeast(0)
        TabRow(
            selectedTabIndex = secili,
            containerColor = Yuzey2,
            contentColor = Yazi,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)),
            indicator = { pos ->
                if (secili < pos.size) {
                    TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(pos[secili]), color = Kirmizi)
                }
            },
            divider = {},
        ) {
            sekmeler.forEachIndexed { i, s ->
                Tab(
                    selected = i == secili,
                    onClick = { sekme = s; if (s != IsTuru.TWEET) Ayarlar.sekme = s.name },
                    text = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(sekmeIkonu(s), fontSize = 16.sp)
                            Text(s.ad, fontSize = 11.sp, maxLines = 1)
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        val b = (bilgi as? Yukleme.Hazir)?.veri
        if (bilgi is Yukleme.Hata && sekme in listOf(IsTuru.VIDEO, IsTuru.SES, IsTuru.ALTYAZI)) {
            Text(
                "Bilgi alınamadı: ${(bilgi as Yukleme.Hata).mesaj}\nYine de indirmeyi deneyebilirsin.",
                color = Soluk, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        when (sekme) {
            IsTuru.VIDEO -> VideoSekmesi(url, b, kaydetci, onBasladi)
            IsTuru.SES -> SesSekmesi(url, b, kaydetci, onBasladi)
            IsTuru.FOTO -> FotoSekmesi(model, url, b, kaydetci, onBasladi)
            IsTuru.ALTYAZI -> AltyaziSekmesi(url, bilgi, kaydetci, onBasladi)
            IsTuru.TWEET -> TweetSekmesi(model, url, kaydetci, onMesaj, onBasladi)
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = Yuzey2)
        var sor by remember { mutableStateOf(Ayarlar.konumSor) }
        Row(
            Modifier.fillMaxWidth().clickable { sor = !sor; Ayarlar.konumSor = sor }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("İndirirken konum sor (Farklı kaydet)", color = Yazi, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Switch(checked = sor, onCheckedChange = { sor = it; Ayarlar.konumSor = it })
        }
    }
}

private fun sekmeIkonu(t: IsTuru) = when (t) {
    IsTuru.VIDEO -> "🎬"; IsTuru.SES -> "🎵"; IsTuru.FOTO -> "🖼️"; IsTuru.ALTYAZI -> "💬"; IsTuru.TWEET -> "𝕏"
}

@Composable
private fun BaslikSatiri(bilgi: Yukleme<Bilgi>, url: String) {
    val b = (bilgi as? Yukleme.Hazir)?.veri
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (b?.kapak != null) {
            AsyncImage(
                model = b.kapak, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp, 44.dp).clip(RoundedCornerShape(8.dp)).background(Yuzey2),
            )
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                b?.baslik?.ifBlank { null } ?: "${Linkler.siteAdi(url)} gönderisi",
                color = Yazi, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val alt = if (b != null) {
                listOf(Linkler.siteAdi(url), b.yukleyen, if (b.canli) "CANLI" else b.sure?.let { Linkler.sureYaz(it) } ?: "")
                    .filter { it.isNotBlank() }.joinToString(" · ")
            } else url
            Text(alt, color = Soluk, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (bilgi is Yukleme.Yukleniyor) {
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp), color = Kirmizi, trackColor = Yuzey2)
        Text("Bilgiler alınıyor…", color = Soluk, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

// ---------------------------------------------------------------- ortak parçalar

@Composable
private fun Etiket(yazi: String) {
    Text(yazi.uppercase(), color = Soluk, fontSize = 11.sp, letterSpacing = 0.5.sp, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun Cipler(secenekler: List<Pair<String, String>>, secili: String, onSec: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        secenekler.forEach { (deger, ad) ->
            FilterChip(
                selected = deger == secili,
                onClick = { onSec(deger) },
                label = { Text(ad, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Kirmizi.copy(alpha = 0.18f),
                    selectedLabelColor = Color.White,
                    labelColor = Soluk,
                ),
            )
        }
    }
}

@Composable
private fun Secici(secenekler: List<Pair<String, String>>, secili: String, onSec: (String) -> Unit, bos: String = "—") {
    var acik by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { acik = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp),
            enabled = secenekler.isNotEmpty(),
        ) {
            Text(
                secenekler.firstOrNull { it.first == secili }?.second ?: bos,
                color = Yazi, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Filled.ArrowDropDown, null, tint = Soluk)
        }
        DropdownMenu(expanded = acik, onDismissRequest = { acik = false }) {
            secenekler.forEach { (deger, ad) ->
                DropdownMenuItem(
                    text = { Text(ad) },
                    onClick = { acik = false; onSec(deger) },
                    trailingIcon = { if (deger == secili) Icon(Icons.Filled.Check, null, tint = Kirmizi) },
                )
            }
        }
    }
}

@Composable
private fun AnaButon(yazi: String, etkin: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = etkin, modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Kirmizi),
    ) { Text(yazi, fontWeight = FontWeight.SemiBold) }
}

@Composable
private fun IkinciButon(yazi: String, modifier: Modifier = Modifier.fillMaxWidth(), etkin: Boolean = true, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick, enabled = etkin, modifier = modifier.height(46.dp), shape = RoundedCornerShape(12.dp),
    ) { Text(yazi, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/** Çift tutamaklı saniye çubuğu; seçim tamamıysa null döner */
@Composable
private fun ZamanAraligi(sure: Double?, deger: ClosedFloatingPointRange<Float>?, onDegis: (ClosedFloatingPointRange<Float>) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Yuzey2).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (sure == null || sure <= 0) {
            Text("✂️ Süre bilinmiyor, tamamı iner.", color = Soluk, fontSize = 12.sp)
            return@Column
        }
        val s = sure.toFloat()
        val a = deger ?: (0f..s)
        val tamami = a.start <= 0.05f && a.endInclusive >= s - 0.05f
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "✂️ ${Linkler.sureYaz(a.start.toDouble())} → ${Linkler.sureYaz(a.endInclusive.toDouble())}",
                color = Yazi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
            )
            Text(
                if (tamami) "tamamı" else "${Linkler.sureYaz((a.endInclusive - a.start).toDouble())} kesit",
                color = Soluk, fontSize = 11.sp,
            )
            if (!tamami) {
                Text("↺", color = Kirmizi, fontSize = 18.sp, modifier = Modifier.padding(start = 10.dp).clickable { onDegis(0f..s) })
            }
        }
        RangeSlider(
            value = a, onValueChange = onDegis, valueRange = 0f..s,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Kirmizi, inactiveTrackColor = Color(0xFF34343F)),
        )
    }
}

private fun aralikCoz(sure: Double?, a: ClosedFloatingPointRange<Float>?): Pair<Double?, Double?> {
    if (sure == null || a == null) return null to null
    val bas = a.start.toDouble().takeIf { it > 0.05 }?.let { Math.round(it * 10) / 10.0 }
    val bit = a.endInclusive.toDouble().takeIf { it < sure - 0.05 }?.let { Math.round(it * 10) / 10.0 }
    return bas to bit
}

/** Konum sor açıksa Farklı kaydet / klasör penceresi; iptal edilirse null */
private suspend fun hedefSec(kaydetci: Kaydetci, coklu: Boolean, ad: String, mime: String): Hedef? {
    if (!Ayarlar.konumSor) return Hedef.Varsayilan
    return if (coklu) kaydetci.klasor()?.let { Hedef.Klasor(it) } else kaydetci.dosya(ad, mime)?.let { Hedef.Dosya(it) }
}

// ---------------------------------------------------------------- 🎬 Video

@Composable
private fun VideoSekmesi(url: String, b: Bilgi?, kaydetci: Kaydetci, onBasladi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var kalite by remember { mutableStateOf(Ayarlar.kalite) }
    var aralik by remember(b?.sure) { mutableStateOf<ClosedFloatingPointRange<Float>?>(null) }
    var playlist by remember { mutableStateOf(false) }
    val liste = (b?.yukseklikler?.takeIf { it.isNotEmpty() } ?: listOf(2160, 1440, 1080, 720, 480, 360))
    val secenekler = listOf("best" to "En iyi kalite") + liste.map {
        it.toString() to when {
            it >= 2160 -> "${it}p (4K)"; it >= 1440 -> "${it}p (2K)"; it >= 720 -> "${it}p (HD)"; else -> "${it}p"
        }
    }
    if (secenekler.none { it.first == kalite }) kalite = "best"

    Etiket("Kalite")
    Secici(secenekler, kalite, { kalite = it; Ayarlar.kalite = it })
    Spacer(Modifier.height(12.dp))
    ZamanAraligi(if (b?.canli == true) null else b?.sure, aralik) { aralik = it }
    if (Linkler.playlistMi(url)) {
        Row(Modifier.clickable { playlist = !playlist }, verticalAlignment = Alignment.CenterVertically) {
            Checkbox(playlist, { playlist = it })
            Text("Tüm playlisti indir", color = Yazi, fontSize = 13.sp)
        }
    }
    Spacer(Modifier.height(12.dp))
    AnaButon("🎬  Videoyu indir") {
        scope.launch {
            val (bas, bit) = aralikCoz(b?.sure, aralik)
            val ad = Linkler.temizAd(b?.baslik ?: "video", "video") + ".mp4"
            val hedef = hedefSec(kaydetci, playlist, ad, "video/mp4") ?: return@launch
            Indirmeler.ekle(
                ctx, Istek(url, IsTuru.VIDEO, baslik = b?.baslik ?: "", kalite = kalite, baslangic = bas, bitis = bit, playlist = playlist, hedef = hedef),
            )
            onBasladi()
        }
    }
}

// ---------------------------------------------------------------- 🎵 Ses

@Composable
private fun SesSekmesi(url: String, b: Bilgi?, kaydetci: Kaydetci, onBasladi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(Ayarlar.sesFormat) }
    var kbps by remember { mutableStateOf(Ayarlar.sesKalite) }
    var aralik by remember(b?.sure) { mutableStateOf<ClosedFloatingPointRange<Float>?>(null) }
    val kayipsiz = format == "wav" || format == "flac"

    Etiket("Format")
    Cipler(
        listOf("mp3" to "MP3", "wav" to "WAV", "flac" to "FLAC", "m4a" to "M4A", "opus" to "OPUS"),
        format,
    ) { format = it; Ayarlar.sesFormat = it }
    Spacer(Modifier.height(8.dp))
    if (!kayipsiz) {
        Etiket("Kalite")
        Cipler(listOf("320" to "320 kbps", "256" to "256 kbps", "192" to "192 kbps", "128" to "128 kbps"), kbps) {
            kbps = it; Ayarlar.sesKalite = it
        }
    } else {
        Text("Kayıpsız format, kalite seçmeye gerek yok.", color = Soluk, fontSize = 12.sp)
    }
    Spacer(Modifier.height(12.dp))
    ZamanAraligi(if (b?.canli == true) null else b?.sure, aralik) { aralik = it }
    Spacer(Modifier.height(12.dp))
    AnaButon("🎵  Sesi indir") {
        scope.launch {
            val (bas, bit) = aralikCoz(b?.sure, aralik)
            val ad = Linkler.temizAd(b?.baslik ?: "ses", "ses") + ".$format"
            val hedef = hedefSec(kaydetci, false, ad, Kaydet.mime(ad)) ?: return@launch
            Indirmeler.ekle(
                ctx, Istek(url, IsTuru.SES, baslik = b?.baslik ?: "", sesFormat = format, sesKalite = kbps, baslangic = bas, bitis = bit, hedef = hedef),
            )
            onBasladi()
        }
    }
}

// ---------------------------------------------------------------- 🖼️ Fotoğraf

@Composable
private fun FotoSekmesi(model: PanelModel, url: String, b: Bilgi?, kaydetci: Kaydetci, onBasladi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { model.fotolariYukle() }
    val fotolar by model.fotolar.collectAsStateWithLifecycle()
    var kalite by remember { mutableStateOf(Ayarlar.fotoKalite) }
    val secilmeyen = remember(url) { mutableStateListOf<String>() }

    when (val f = fotolar) {
        is Yukleme.Hazir -> {
            val liste = f.veri
            liste.take(12).chunked(3).forEach { satir ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                    satir.forEach { link ->
                        val secili = link !in secilmeyen
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(Yuzey2)
                                .border(2.dp, if (secili) Kirmizi else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable { if (secili) secilmeyen.add(link) else secilmeyen.remove(link) },
                        ) {
                            AsyncImage(link, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            Box(
                                Modifier.padding(5.dp).size(20.dp).clip(CircleShape)
                                    .background(if (secili) Kirmizi else Color(0x88000000))
                                    .border(2.dp, if (secili) Kirmizi else Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { if (secili) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp)) }
                        }
                    }
                    repeat(3 - satir.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (liste.size > 12) Text("+${liste.size - 12} fotoğraf daha (tamamını indir ile iner)", color = Soluk, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Etiket("Çözünürlük")
            Cipler(listOf("orijinal" to "Orijinal (en yüksek)", "orta" to "Orta (1080px)", "kucuk" to "Küçük (640px)"), kalite) {
                kalite = it; Ayarlar.fotoKalite = it
            }
            Spacer(Modifier.height(12.dp))
            val secilenler = liste.filter { it !in secilmeyen }
            AnaButon(if (secilenler.size > 1) "🖼️  Seçilen ${secilenler.size} fotoğrafı indir" else "🖼️  Seçileni indir", secilenler.isNotEmpty()) {
                scope.launch {
                    val hedef = hedefSec(kaydetci, secilenler.size > 1, "foto.jpg", "image/jpeg") ?: return@launch
                    Indirmeler.ekle(
                        ctx, Istek(url, IsTuru.FOTO, baslik = b?.baslik ?: "${Linkler.siteAdi(url)} fotoğrafı", fotoUrller = secilenler, fotoKalite = kalite, hedef = hedef),
                    )
                    onBasladi()
                }
            }
        }
        is Yukleme.Hata -> {
            Text(f.mesaj, color = Soluk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
        else -> Row(Modifier.padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kirmizi)
            Spacer(Modifier.width(10.dp))
            Text("Fotoğraflar aranıyor…", color = Soluk, fontSize = 13.sp)
        }
    }
    if (fotolar !is Yukleme.Hazir || !Linkler.siteAdi(url).contains("YouTube")) {
        Spacer(Modifier.height(8.dp))
        IkinciButon("📚  Gönderinin tamamını indir (carousel dahil)") {
            scope.launch {
                val hedef = hedefSec(kaydetci, true, "", "") ?: return@launch
                Indirmeler.ekle(ctx, Istek(url, IsTuru.FOTO, baslik = "${Linkler.siteAdi(url)} gönderisi", hedef = hedef))
                onBasladi()
            }
        }
    }
}

// ---------------------------------------------------------------- 💬 Altyazı

@Composable
private fun AltyaziSekmesi(url: String, bilgi: Yukleme<Bilgi>, kaydetci: Kaydetci, onBasladi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var format by remember { mutableStateOf(Ayarlar.altyaziFormat) }
    val b = (bilgi as? Yukleme.Hazir)?.veri
    val diller = remember(b) { siraliDiller(b?.altyazilar.orEmpty()) }
    var dil by remember(b) { mutableStateOf(diller.firstOrNull()) }

    Etiket("Dil")
    when {
        bilgi is Yukleme.Yukleniyor -> Text("Diller yükleniyor…", color = Soluk, fontSize = 13.sp)
        diller.isEmpty() -> Text("Bu videoda altyazı yok.", color = Soluk, fontSize = 13.sp)
        else -> Secici(
            diller.map { anahtar(it) to (if (it.otomatik) "🤖 " else "") + "${it.ad} (${it.kod})" },
            dil?.let { anahtar(it) } ?: "",
            { k -> dil = diller.firstOrNull { anahtar(it) == k } },
        )
    }
    Spacer(Modifier.height(12.dp))
    Etiket("Dosya formatı")
    Cipler(listOf("srt" to "SRT", "vtt" to "VTT", "ass" to "ASS", "lrc" to "LRC (şarkı sözü)"), format) {
        format = it; Ayarlar.altyaziFormat = it
    }
    Text("🤖 = otomatik oluşturulmuş / çeviri", color = Soluk, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    Spacer(Modifier.height(12.dp))
    AnaButon("💬  Altyazıyı indir", dil != null) {
        val d = dil ?: return@AnaButon
        scope.launch {
            val ad = Linkler.temizAd(b?.baslik ?: "altyazi", "altyazi") + ".${d.kod}.$format"
            val hedef = hedefSec(kaydetci, false, ad, Kaydet.mime(ad)) ?: return@launch
            Indirmeler.ekle(
                ctx, Istek(url, IsTuru.ALTYAZI, baslik = b?.baslik ?: "", altyaziDil = d.kod, otomatik = d.otomatik, altyaziFormat = format, hedef = hedef),
            )
            onBasladi()
        }
    }
}

private fun anahtar(d: AltyaziDili) = (if (d.otomatik) "oto:" else "") + d.kod

private fun siraliDiller(l: List<AltyaziDili>): List<AltyaziDili> {
    fun oncelik(k: String) = when {
        k == "tr" || k.startsWith("tr-") -> 0
        k == "en" || k.startsWith("en-") -> 1
        else -> 2
    }
    val elle = l.filter { !it.otomatik }.sortedWith(compareBy({ oncelik(it.kod) }, { it.ad }))
    val oto = l.filter { it.otomatik }.sortedWith(compareBy({ !it.kod.endsWith("-orig") }, { oncelik(it.kod) }, { it.ad }))
    return elle + oto
}

// ---------------------------------------------------------------- 𝕏 Tweet

@Composable
private fun TweetSekmesi(model: PanelModel, url: String, kaydetci: Kaydetci, onMesaj: (String) -> Unit, onBasladi: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { model.tweetYukle() }
    val tw by model.tweet.collectAsStateWithLifecycle()
    var temaAd by remember { mutableStateOf(Ayarlar.tweetTema) }
    val katman = rememberGraphicsLayer()
    var videoYeri by remember { mutableStateOf<Rect?>(null) }
    var mesgul by remember { mutableStateOf(false) }

    Etiket("Tema")
    Cipler(listOf("koyu" to "⚫ Koyu", "lacivert" to "🔵 Lacivert", "acik" to "⚪ Açık"), temaAd) {
        temaAd = it; Ayarlar.tweetTema = it
    }
    Spacer(Modifier.height(10.dp))

    when (val d = tw) {
        is Yukleme.Hazir -> {
            val t = d.veri.tweet
            Box(
                Modifier.fillMaxWidth()
                    .border(1.dp, Yuzey2, RoundedCornerShape(4.dp))
                    .drawWithContent {
                        katman.record { this@drawWithContent.drawContent() }
                        drawLayer(katman)
                    },
            ) {
                TweetKarti(d.veri, TWEET_TEMALARI[temaAd] ?: TWEET_TEMALARI.getValue("koyu"), Modifier.fillMaxWidth()) { videoYeri = it }
            }
            Spacer(Modifier.height(12.dp))
            val ad = "tweet_${t.kullanici}_${t.id}"

            suspend fun yakala(dosya: File): File {
                var bmp = katman.toImageBitmap().asAndroidBitmap()
                if (bmp.config == Bitmap.Config.HARDWARE) bmp = bmp.copy(Bitmap.Config.ARGB_8888, false)
                withContext(Dispatchers.IO) { dosya.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                return dosya
            }

            fun calis(is_: suspend () -> Unit) {
                if (mesgul) return
                mesgul = true
                scope.launch {
                    try { is_() } catch (e: Exception) { onMesaj("Olmadı: ${e.message}") } finally { mesgul = false }
                }
            }

            fun videoGonder(panoya: Boolean) = calis {
                val v = t.video ?: return@calis
                val yer = videoYeri ?: throw Exception("Video alanı bulunamadı")
                val png = yakala(File(ctx.cacheDir, "${ad}_cerceve.png"))
                val hedef = if (panoya) Hedef.Varsayilan else (hedefSec(kaydetci, false, "$ad.mp4", "video/mp4") ?: return@calis)
                Indirmeler.ekle(
                    ctx,
                    Istek(
                        url, IsTuru.TWEET, baslik = "@${t.kullanici} tweeti", tweetPng = png.absolutePath, tweetVideoUrl = v.videoUrl,
                        kutu = listOf(yer.left.toInt(), yer.top.toInt(), yer.width.toInt(), yer.height.toInt()),
                        dosyaAdi = ad, panoya = panoya, hedef = hedef,
                    ),
                )
                onMesaj(if (panoya) "Video hazırlanıyor, bitince panoya kopyalanacak 📋" else "Video hazırlanıyor 🎬")
                onBasladi()
            }

            if (t.video != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { AnaButon("⬇️ Video indir", !mesgul) { videoGonder(false) } }
                    IkinciButon("📋 Video kopyala", Modifier.weight(1f), !mesgul) { videoGonder(true) }
                }
                Spacer(Modifier.height(8.dp))
                Etiket("Sadece görsel olarak (PNG)")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val pngIndir = {
                    calis {
                        val f = yakala(File(Paylasim.paylasKlasoru(ctx), "$ad.png"))
                        val hedef = hedefSec(kaydetci, false, "$ad.png", "image/png") ?: return@calis
                        withContext(Dispatchers.IO) { Kaydet.kaydet(ctx, hedef, listOf(f), IsTuru.TWEET.klasor) }
                        onMesaj("Tweet PNG olarak kaydedildi ✅")
                    }
                }
                val pngKopyala = {
                    calis {
                        val f = yakala(File(Paylasim.paylasKlasoru(ctx), "$ad.png"))
                        Paylasim.panoya(ctx, Paylasim.dosyaUri(ctx, f), "Tweet")
                        onMesaj("Tweet kopyalandı 📋 yapıştırabilirsin")
                    }
                }
                val pngPaylas = {
                    calis {
                        val f = yakala(File(Paylasim.paylasKlasoru(ctx), "$ad.png"))
                        Paylasim.paylas(ctx, Paylasim.dosyaUri(ctx, f), "image/png")
                    }
                }
                if (t.video == null) {
                    Box(Modifier.weight(1f)) { AnaButon("⬇️ İndir", !mesgul) { pngIndir() } }
                } else {
                    IkinciButon("🖼️ PNG indir", Modifier.weight(1f), !mesgul) { pngIndir() }
                }
                IkinciButon("📋 Kopyala", Modifier.weight(1f), !mesgul) { pngKopyala() }
                IkinciButon("↗ Paylaş", Modifier.weight(0.8f), !mesgul) { pngPaylas() }
            }
        }
        is Yukleme.Hata -> Text(d.mesaj, color = Soluk, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
        else -> Row(Modifier.padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Kirmizi)
            Spacer(Modifier.width(10.dp))
            Text("Tweet yükleniyor…", color = Soluk, fontSize = 13.sp)
        }
    }
}
