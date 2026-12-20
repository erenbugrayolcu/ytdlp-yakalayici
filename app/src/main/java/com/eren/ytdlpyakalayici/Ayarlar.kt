package com.eren.ytdlpyakalayici

import android.content.Context
import android.content.SharedPreferences

/** Uygulama ayarları (seçimler hatırlansın diye) */
object Ayarlar {
    private lateinit var sp: SharedPreferences

    fun baslat(c: Context) {
        sp = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    }

    private fun b(ad: String, v: Boolean) = sp.getBoolean(ad, v)
    private fun s(ad: String, v: String) = sp.getString(ad, v) ?: v

    var konumSor: Boolean
        get() = b("konumSor", true)
        set(v) = sp.edit().putBoolean("konumSor", v).apply()

    var kalite: String
        get() = s("kalite", "best")
        set(v) = sp.edit().putString("kalite", v).apply()

    var sesFormat: String
        get() = s("sesFormat", "mp3")
        set(v) = sp.edit().putString("sesFormat", v).apply()

    var sesKalite: String
        get() = s("sesKalite", "320")
        set(v) = sp.edit().putString("sesKalite", v).apply()

    var fotoKalite: String
        get() = s("fotoKalite", "orijinal")
        set(v) = sp.edit().putString("fotoKalite", v).apply()

    var altyaziFormat: String
        get() = s("altyaziFormat", "srt")
        set(v) = sp.edit().putString("altyaziFormat", v).apply()

    var sekme: String
        get() = s("sekme", "VIDEO")
        set(v) = sp.edit().putString("sekme", v).apply()

    var tweetTema: String
        get() = s("tweetTema", "koyu")
        set(v) = sp.edit().putString("tweetTema", v).apply()

    var sonKonum: String
        get() = s("sonKonum", "")
        set(v) = sp.edit().putString("sonKonum", v).apply()

    var sonYtdlpGuncelleme: Long
        get() = sp.getLong("sonYtdlpGuncelleme", 0L)
        set(v) = sp.edit().putLong("sonYtdlpGuncelleme", v).apply()
}
