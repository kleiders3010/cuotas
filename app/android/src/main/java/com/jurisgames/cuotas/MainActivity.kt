package com.jurisgames.cuotas

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import kotlin.concurrent.thread

/** What the screens need from Android, so the screens stay plain Compose. */
class Env(
    val purchases: Purchases,
    val settings: Settings,
    val version: String,
    /** "Save as": the person picks where; [done] says whether it was written. */
    val saveFile: (name: String, bytes: ByteArray, done: (Boolean) -> Unit) -> Unit,
    /** "Open": the person picks a text file; null when they backed out or it couldn't be read. */
    val openText: (cb: (String?) -> Unit) -> Unit,
    val openLink: (String) -> Unit,
)

class MainActivity : ComponentActivity() {
    private var pendingSave: Pair<ByteArray, (Boolean) -> Unit>? = null
    private var onText: ((String?) -> Unit)? = null
    private lateinit var purchases: Purchases

    /** APP-RULE 226: the bytes waiting for the "Save as" picker, also on disk: Android may close the app meanwhile. */
    private val pendingFile get() = File(filesDir, "pending-save")

    private val saver = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val waiting = pendingSave
        val bytes = waiting?.first ?: pendingFile.takeIf { it.exists() }?.let { runCatching { it.readBytes() }.getOrNull() }
        pendingSave = null
        pendingFile.delete()
        if (uri == null) { waiting?.second?.invoke(false); return@registerForActivityResult }
        val ok = bytes != null && runCatching { contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) } }.isSuccess
        // never an empty file, but never someone's older file either: only one we began writing or an empty one (S4-3)
        if (!ok && (bytes != null || runCatching { contentResolver.openAssetFileDescriptor(uri, "r")!!.use { it.length == 0L } }.getOrDefault(false))) runCatching { android.provider.DocumentsContract.deleteDocument(contentResolver, uri) }
        waiting?.second?.invoke(ok) ?: android.widget.Toast.makeText(this, if (ok) tr("Backup saved") else tr("Couldn't save it"), android.widget.Toast.LENGTH_LONG).show()
    }

    private val opener = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val cb = onText
        onText = null
        if (uri == null) { cb?.invoke(null); return@registerForActivityResult }
        thread(name = "restore-file") {
            val text = runCatching {
                contentResolver.openInputStream(uri)?.use { s ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    while (out.size() <= Purchases.MAX_IMPORT_CHARS) { val n = s.read(buf); if (n < 0) break; out.write(buf, 0, n) }
                    if (out.size() > Purchases.MAX_IMPORT_CHARS) "" else out.toString("UTF-8")
                }
            }.getOrNull()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                if (cb != null) cb(text)
                // APP-RULES 285: the answer came to a fresh start: the restore still happens and says what it did
                else if (text != null) android.widget.Toast.makeText(this, restoredText(purchases.restoreFrom(text)), android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    // APP-RULES 216: the activity keeps running through rotation and dark mode, so the bars' colours are set again here
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        purchases = Purchases.Shared.of(filesDir)
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""
        val env = Env(
            purchases = purchases,
            settings = Settings(File(filesDir, "settings")),
            version = version,
            saveFile = { name, bytes, done -> pendingSave = bytes to done; runCatching { pendingFile.writeBytes(bytes) }; saver.launch(name) },
            openText = { cb -> onText = cb; opener.launch(arrayOf("text/plain", "application/octet-stream")) },
            openLink = { url -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)) } },
        )
        // APP-RULES 284: Back with no step left inside the app sends it to the background instead of finishing it.
        // Added before setContent, so the screens' BackHandlers (added later) still go first.
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { moveTaskToBack(true) }
        })
        setContent { CuotasTheme { CuotasApp(env) } }
    }
}

/** What a restore did, in words (APP-RULES 217: right at 1). */
fun restoredText(n: Int?): String = when (n) {
    null -> tr("That file isn't a Cuotas backup.")
    0 -> tr("Nothing new in that backup.")
    1 -> tr("Restored: 1 purchase added")
    else -> tr("Restored: {n} purchases added", "n" to n)
}
