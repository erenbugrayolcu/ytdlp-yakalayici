package com.eren.ytdlpyakalayici

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/** GitHub'da uygulamanın yeni sürümü var mı */
object Guncelleme {
    data class Surum(val ad: String, val numara: Int, val apkUrl: String, val sayfa: String)

    suspend fun kontrol(): Surum? = withContext(Dispatchers.IO) {
        val depo = BuildConfig.GITHUB_DEPO
        if (depo.isBlank()) return@withContext null
        runCatching {
            val r = Request.Builder().url("https://api.github.com/repos/$depo/releases/latest")
                .header("Accept", "application/vnd.github+json").build()
            Motor.http.newCall(r).execute().use { c ->
                if (!c.isSuccessful) return@withContext null
                val j = JSONObject(c.body!!.string())
                val etiket = j.optString("tag_name")
                val numara = etiket.substringAfterLast('.').toIntOrNull() ?: return@withContext null
                if (numara <= BuildConfig.VERSION_CODE) return@withContext null
                val varliklar = j.optJSONArray("assets")
                var apk = ""
                if (varliklar != null) for (i in 0 until varliklar.length()) {
                    val a = varliklar.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk")) apk = a.optString("browser_download_url")
                }
                Surum(etiket.removePrefix("v"), numara, apk, j.optString("html_url"))
            }
        }.getOrNull()
    }
}
