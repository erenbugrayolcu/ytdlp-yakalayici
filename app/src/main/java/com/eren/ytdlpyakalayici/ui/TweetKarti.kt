package com.eren.ytdlpyakalayici.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eren.ytdlpyakalayici.TweetMedya

/** X'in koyu / lacivert / açık temaları */
data class TweetTemasi(val arka: Color, val yazi: Color, val soluk: Color, val cizgi: Color)

val TWEET_TEMALARI = mapOf(
    "koyu" to TweetTemasi(Color(0xFF000000), Color(0xFFE7E9EA), Color(0xFF71767B), Color(0xFF2F3336)),
    "lacivert" to TweetTemasi(Color(0xFF15202B), Color(0xFFF7F9F9), Color(0xFF8B98A5), Color(0xFF38444D)),
    "acik" to TweetTemasi(Color(0xFFFFFFFF), Color(0xFF0F1419), Color(0xFF536471), Color(0xFFCFD9DE)),
)

private val Mavi = Color(0xFF1D9BF0)

private fun sayiYaz(n: Long): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale("tr"), "%.1f Mn", n / 1_000_000.0).replace(",0 ", " ")
    n >= 10_000 -> "${n / 1000} B"
    n >= 1_000 -> String.format(java.util.Locale("tr"), "%.1f B", n / 1000.0).replace(",0 ", " ")
    else -> n.toString()
}

/**
 * Tweetin X'teki görünümü (zaman akışı düzeni). Kenarlarda boşluk var.
 * [videoYeri]: ilk videonun kart içindeki yeri (piksel), video birleştirme için.
 */
@Composable
fun TweetKarti(veri: HazirTweet, tema: TweetTemasi, modifier: Modifier = Modifier, videoYeri: (Rect?) -> Unit = {}) {
    val t = veri.tweet
    var kok: LayoutCoordinates? = null
    var video: LayoutCoordinates? = null
    fun bildir() {
        val k = kok; val v = video
        if (k != null && v != null && k.isAttached && v.isAttached) {
            val kb = k.boundsInRoot(); val vb = v.boundsInRoot()
            videoYeri(Rect(vb.left - kb.left, vb.top - kb.top, vb.right - kb.left, vb.bottom - kb.top))
        }
    }
    Column(
        modifier
            .background(tema.arka)
            .onGloballyPositioned { kok = it; bildir() }
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row {
            Box(Modifier.size(40.dp).clip(CircleShape).background(tema.cizgi)) {
                veri.avatar?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        t.ad, color = tema.yazi, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                    )
                    if (t.onayli) {
                        Spacer(Modifier.width(2.dp))
                        Icon(Icons.Filled.Verified, null, tint = Mavi, modifier = Modifier.size(17.dp))
                    }
                    Text(
                        " @${t.kullanici}" + if (t.zaman.isNotEmpty()) " · ${t.zaman}" else "",
                        color = tema.soluk, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (t.metin.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(t.metin, color = tema.yazi, fontSize = 15.sp, lineHeight = 20.sp)
                }
                if (t.medya.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    MedyaIzgarasi(t.medya, veri.medya, tema) { video = it; bildir() }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Eylem(Icons.Outlined.ChatBubbleOutline, if (t.yanit > 0) sayiYaz(t.yanit) else "", tema)
                    Eylem(Icons.Outlined.Repeat, "", tema)
                    Eylem(Icons.Outlined.FavoriteBorder, if (t.begeni > 0) sayiYaz(t.begeni) else "", tema)
                    Eylem(Icons.Outlined.BookmarkBorder, "", tema)
                }
            }
        }
    }
}

@Composable
private fun Eylem(ikon: ImageVector, sayi: String, tema: TweetTemasi) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(ikon, null, tint = tema.soluk, modifier = Modifier.size(18.dp))
        if (sayi.isNotEmpty()) {
            Spacer(Modifier.width(5.dp))
            Text(sayi, color = tema.soluk, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MedyaIzgarasi(medya: List<TweetMedya>, resimler: List<Bitmap?>, tema: TweetTemasi, videoKonum: (LayoutCoordinates) -> Unit) {
    val ilkVideo = medya.indexOfFirst { it.videoUrl != null }
    val sekil = RoundedCornerShape(16.dp)
    val kap = Modifier.fillMaxWidth().clip(sekil).border(1.dp, tema.cizgi, sekil)

    @Composable
    fun Oge(i: Int, m: Modifier) {
        Box(
            m.background(tema.cizgi)
                .then(if (i == ilkVideo) Modifier.onGloballyPositioned(videoKonum) else Modifier),
        ) {
            resimler.getOrNull(i)?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            if (medya[i].videoUrl != null) {
                Box(
                    Modifier.align(Alignment.Center).size(52.dp).clip(CircleShape).background(Mavi),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            }
        }
    }

    val bosluk = 2.dp
    when (medya.size) {
        1 -> {
            val m = medya[0]
            val oran = (m.en.toFloat() / m.boy.coerceAtLeast(1)).coerceIn(0.6f, 2.2f)
            Box(kap.aspectRatio(oran)) { Oge(0, Modifier.fillMaxSize()) }
        }
        2 -> Row(kap.aspectRatio(16f / 9f), horizontalArrangement = Arrangement.spacedBy(bosluk)) {
            Oge(0, Modifier.weight(1f).fillMaxHeight())
            Oge(1, Modifier.weight(1f).fillMaxHeight())
        }
        3 -> Row(kap.aspectRatio(16f / 9f), horizontalArrangement = Arrangement.spacedBy(bosluk)) {
            Oge(0, Modifier.weight(1f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(bosluk)) {
                Oge(1, Modifier.weight(1f).fillMaxWidth())
                Oge(2, Modifier.weight(1f).fillMaxWidth())
            }
        }
        else -> Column(kap.aspectRatio(16f / 9f), verticalArrangement = Arrangement.spacedBy(bosluk)) {
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(bosluk)) {
                Oge(0, Modifier.weight(1f).fillMaxHeight())
                Oge(1, Modifier.weight(1f).fillMaxHeight())
            }
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(bosluk)) {
                Oge(2, Modifier.weight(1f).fillMaxHeight())
                Oge(3, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}
