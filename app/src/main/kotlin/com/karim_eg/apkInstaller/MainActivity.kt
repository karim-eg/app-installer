package com.karim_eg.apkInstaller

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.karim_eg.installer.ui.Actions
import com.karim_eg.installer.ui.InstallerApp
import com.karim_eg.installer.ui.Lang
import com.karim_eg.installer.ui.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdConsent.gather(this)
        if (savedInstanceState == null) handle(intent)

        setContent {
            val state by AppModel.state.collectAsState()
            val canAds by AdConsent.canRequestAds.collectAsState()
            val privacyRequired by AdConsent.privacyOptionsRequired.collectAsState()
            // One picker for both flows: one file goes through the single-file screen, several go to
            // the batch screen.
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                when {
                    uris.isEmpty() -> Unit
                    uris.size == 1 -> AppModel.open(uris.first())
                    else -> AppModel.openBatch(uris)
                }
            }
            val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
                if (uri != null) AppModel.writeExport(uri) else AppModel.cancelExport()
            }
            // The screen asks where to save a packed package once per request, even after a rotation.
            var handledExport by rememberSaveable { mutableLongStateOf(0L) }
            LaunchedEffect(state.export?.id) {
                val request = state.export ?: return@LaunchedEffect
                if (request.id != handledExport) {
                    handledExport = request.id
                    saver.launch(request.suggestedName)
                }
            }

            val actions = object : Actions {
                override fun pickFiles() = picker.launch(arrayOf("*/*"))
                override fun install() = AppModel.install()
                override fun reset() = AppModel.reset()
                override fun openApp(packageName: String) = AppModel.openApp(packageName)
                override fun allowInstalls() = AppModel.allowInstalls()
                override fun clearHistory() = AppModel.clearHistory()
                override fun setTheme(mode: ThemeMode) = AppModel.setTheme(mode)
                override fun setLang(lang: Lang) = AppModel.setLang(lang)
                override fun showPrivacyOptions() = AdConsent.showPrivacyOptions(this@MainActivity)
                override fun loadApps() = AppModel.loadApps()
                override fun saveApp(packageName: String) = AppModel.saveApp(packageName)
                override fun shareApp(packageName: String) = AppModel.shareApp(packageName)
                override fun installBatch() = AppModel.installBatch()
                override fun cancelBatch() = AppModel.cancelBatch()
            }

            val dark = when (state.theme) { ThemeMode.Dark -> true; ThemeMode.Light -> false; else -> isSystemInDarkTheme() }
            InstallerApp(state.copy(privacyOptionsRequired = privacyRequired), actions) { history -> if (canAds) NativeAdSlot(state.arabic, dark, if (history) BuildConfig.HISTORY_NATIVE_AD_UNIT_ID else BuildConfig.NATIVE_AD_UNIT_ID) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        AppModel.refreshPermission()
    }

    private fun handle(i: Intent?) {
        val uri: Uri? = when (i?.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> if (android.os.Build.VERSION.SDK_INT >= 33) {
                i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION") i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            }
            else -> null
        }
        if (uri != null) AppModel.open(uri)
    }
}
