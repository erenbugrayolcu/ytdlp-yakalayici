package com.eren.ytdlpyakalayici.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.eren.ytdlpyakalayici.Ayarlar
import kotlinx.coroutines.CompletableDeferred

/** "Farklı kaydet" (dosya oluştur) penceresi */
private class DosyaOlustur : ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>) =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.second
            putExtra(Intent.EXTRA_TITLE, input.first)
            Ayarlar.sonKonum.takeIf { it.isNotBlank() }?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(it)) }
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

/** Klasör seçme penceresi */
private class KlasorSec : ActivityResultContract<Unit, Uri?>() {
    override fun createIntent(context: Context, input: Unit) =
        Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            Ayarlar.sonKonum.takeIf { it.isNotBlank() }?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(it)) }
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

class Kaydetci internal constructor(
    private val dosyaAc: (Pair<String, String>) -> Unit,
    private val klasorAc: () -> Unit,
    private val bekleyen: Array<CompletableDeferred<Uri?>?>,
) {
    /** Farklı kaydet penceresi; iptal edilirse null */
    suspend fun dosya(ad: String, mime: String): Uri? {
        val d = CompletableDeferred<Uri?>()
        bekleyen[0] = d
        dosyaAc(ad to mime)
        return d.await()
    }

    suspend fun klasor(): Uri? {
        val d = CompletableDeferred<Uri?>()
        bekleyen[0] = d
        klasorAc()
        return d.await()
    }
}

@Composable
fun rememberKaydetci(context: Context): Kaydetci {
    val bekleyen = remember { arrayOfNulls<CompletableDeferred<Uri?>>(1) }
    val dosya = rememberLauncherForActivityResult(DosyaOlustur()) { uri ->
        if (uri != null) Ayarlar.sonKonum = uri.toString()
        bekleyen[0]?.complete(uri); bekleyen[0] = null
    }
    val klasor = rememberLauncherForActivityResult(KlasorSec()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            Ayarlar.sonKonum = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri)).toString()
        }
        bekleyen[0]?.complete(uri); bekleyen[0] = null
    }
    return remember(dosya, klasor) { Kaydetci({ dosya.launch(it) }, { klasor.launch(Unit) }, bekleyen) }
}
