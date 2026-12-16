package com.karim_eg.apkInstaller

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Share-sheet action that lets the user save a package file to a location they choose. */
class SaveSharedFileActivity : ComponentActivity() {
    private var stagedFile: File? = null
    private var suggestedName = "app.apk"
    private var savePickerLaunched = false

    private val createDocument = registerForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { target ->
        val source = stagedFile
        if (target == null || source == null) {
            source?.delete()
            stagedFile = null
            finish()
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openOutputStream(target, "w")?.use { output ->
                        source.inputStream().buffered().use { input -> input.copyTo(output) }
                    } ?: error("Could not open the selected destination")
                }.isSuccess
            }
            source.delete()
            stagedFile = null
            Toast.makeText(
                this@SaveSharedFileActivity,
                if (saved) R.string.shared_file_saved else R.string.shared_file_save_failed,
                Toast.LENGTH_SHORT,
            ).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showPreparingState()
        stagedFile = savedInstanceState?.getString(KEY_STAGED_FILE)?.let(::File)
        suggestedName = savedInstanceState?.getString(KEY_SUGGESTED_NAME) ?: suggestedName
        savePickerLaunched = savedInstanceState?.getBoolean(KEY_PICKER_LAUNCHED) ?: false

        if (savedInstanceState == null || !savePickerLaunched) {
            stagedFile?.delete()
            stagedFile = null
            savePickerLaunched = false
            stageIncomingFile()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        stagedFile?.let { outState.putString(KEY_STAGED_FILE, it.absolutePath) }
        outState.putString(KEY_SUGGESTED_NAME, suggestedName)
        outState.putBoolean(KEY_PICKER_LAUNCHED, savePickerLaunched)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (!isChangingConfigurations && !savePickerLaunched) stagedFile?.delete()
        super.onDestroy()
    }

    private fun stageIncomingFile() {
        val sourceUri = sharedUri(intent)
        if (sourceUri == null) {
            finish()
            return
        }
        lifecycleScope.launch {
            val staged = withContext(Dispatchers.IO) {
                runCatching {
                    suggestedName = displayName(sourceUri)
                    val directory = File(cacheDir, "shared-save").apply { mkdirs() }
                    val copy = File.createTempFile("shared-", ".tmp", directory)
                    val input = contentResolver.openInputStream(sourceUri)
                        ?: error("The shared file is no longer available")
                    input.use { stream -> copy.outputStream().buffered().use { stream.copyTo(it) } }
                    copy
                }
            }.getOrElse {
                Toast.makeText(this@SaveSharedFileActivity, R.string.shared_file_save_failed, Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            stagedFile = staged
            savePickerLaunched = true
            createDocument.launch(suggestedName)
        }
    }

    private fun displayName(uri: Uri): String {
        val found = runCatching {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null }
        }.getOrNull()
        val candidate = found ?: uri.lastPathSegment?.substringAfterLast('/') ?: "app.apk"
        return File(candidate).name.takeIf { it.isNotBlank() && it != "." && it != ".." } ?: "app.apk"
    }

    private fun sharedUri(incoming: Intent): Uri? {
        if (incoming.action != Intent.ACTION_SEND) return null
        val stream = if (Build.VERSION.SDK_INT >= 33) {
            incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            incoming.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        }
        return stream ?: incoming.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    private fun showPreparingState() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }
        layout.addView(ProgressBar(this))
        layout.addView(TextView(this).apply {
            setText(R.string.preparing_shared_file)
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
        })
        setContentView(layout)
    }

    private companion object {
        const val KEY_STAGED_FILE = "staged_file"
        const val KEY_SUGGESTED_NAME = "suggested_name"
        const val KEY_PICKER_LAUNCHED = "picker_launched"
    }
}
