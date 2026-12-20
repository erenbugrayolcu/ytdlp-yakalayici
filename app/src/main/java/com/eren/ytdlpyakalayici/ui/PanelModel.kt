package com.eren.ytdlpyakalayici.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.eren.ytdlpyakalayici.Bilgi
import com.eren.ytdlpyakalayici.Linkler
import com.eren.ytdlpyakalayici.Motor
import com.eren.ytdlpyakalayici.Tweet
import com.eren.ytdlpyakalayici.TweetVerisi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed class Yukleme<out T> {
    data object Yok : Yukleme<Nothing>()
    data object Yukleniyor : Yukleme<Nothing>()
    data class Hazir<T>(val veri: T) : Yukleme<T>()
    data class Hata(val mesaj: String) : Yukleme<Nothing>()
}

/** Tweet + kartta gösterilecek resimler (yakalamada eksik çıkmasın diye önceden yüklenir) */
data class HazirTweet(val tweet: Tweet, val avatar: Bitmap?, val medya: List<Bitmap?>)

class PanelModel(private val app: Application, val url: String) : ViewModel() {
    private val bilgi0 = MutableStateFlow<Yukleme<Bilgi>>(Yukleme.Yukleniyor)
    val bilgi: StateFlow<Yukleme<Bilgi>> = bilgi0
    private val fotolar0 = MutableStateFlow<Yukleme<List<String>>>(Yukleme.Yok)
    val fotolar: StateFlow<Yukleme<List<String>>> = fotolar0
    private val tweet0 = MutableStateFlow<Yukleme<HazirTweet>>(Yukleme.Yok)
    val tweet: StateFlow<Yukleme<HazirTweet>> = tweet0

    init {
        viewModelScope.launch {
            bilgi0.value = try {
                Yukleme.Hazir(Motor.bilgiAl(url))
            } catch (e: Exception) {
                Yukleme.Hata(e.message ?: "Bilgi alınamadı")
            }
        }
        if (Linkler.tweetMi(url)) tweetYukle()
    }

    fun fotolariYukle() {
        if (fotolar0.value is Yukleme.Yukleniyor || fotolar0.value is Yukleme.Hazir) return
        fotolar0.value = Yukleme.Yukleniyor
        viewModelScope.launch {
            fotolar0.value = try {
                Yukleme.Hazir(Motor.fotoLinkleri(url))
            } catch (e: Exception) {
                // gallery-dl'nin desteklemediği sitelerde (YouTube vs.) kapak resmi
                val kapak = (bilgi0.value as? Yukleme.Hazir)?.veri?.kapak
                if (kapak != null) Yukleme.Hazir(listOf(kapak)) else Yukleme.Hata(e.message ?: "Fotoğraf bulunamadı")
            }
        }
    }

    fun tweetYukle() {
        if (tweet0.value is Yukleme.Yukleniyor || tweet0.value is Yukleme.Hazir) return
        val id = Linkler.tweetId(url) ?: return
        tweet0.value = Yukleme.Yukleniyor
        viewModelScope.launch {
            tweet0.value = try {
                val t = TweetVerisi.getir(id)
                val avatar = async { resim(t.avatar) }
                val medya = t.medya.map { m -> async { resim(m.resim + if (m.resim.contains('?')) "" else "?name=large") } }
                Yukleme.Hazir(HazirTweet(t, avatar.await(), medya.awaitAll()))
            } catch (e: Exception) {
                Yukleme.Hata(e.message ?: "Tweet alınamadı")
            }
        }
    }

    private suspend fun resim(url: String): Bitmap? = runCatching {
        val r = ImageRequest.Builder(app).data(url).allowHardware(false).build()
        (app.imageLoader.execute(r) as? SuccessResult)?.drawable?.toBitmap()
    }.getOrNull()
}
