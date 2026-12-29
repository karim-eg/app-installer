package com.karim_eg.apkInstaller

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.karim_eg.installer.ui.Actions
import com.karim_eg.installer.ui.AdPlacement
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

            val picker =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                    when {
                        uris.isEmpty() -> Unit
                        uris.size == 1 -> AppModel.open(uris.first())
                        else -> AppModel.openBatch(uris)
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
                override fun installBatch() = AppModel.installBatch()
                override fun cancelBatch() = AppModel.cancelBatch()
                override fun uninstallAndInstall() = AppModel.uninstallAndInstall()
            }

            val dark = when (state.theme) {
                ThemeMode.Dark -> true; ThemeMode.Light -> false; else -> isSystemInDarkTheme()
            }
            InstallerApp(
                state.copy(privacyOptionsRequired = privacyRequired),
                actions
            ) { placement ->
                if (canAds) NativeAdSlot(
                    arabic = state.arabic,
                    dark = dark,
                    unitId = when (placement) {
                        AdPlacement.HistoryRow -> BuildConfig.HISTORY_NATIVE_AD_UNIT_ID
                        else -> BuildConfig.NATIVE_AD_UNIT_ID
                    },
                    compact = placement != AdPlacement.HomeBottom,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        AppModel.onResume()
    }

    private fun handle(i: Intent?) {
        val uri = if (i?.action == Intent.ACTION_VIEW) i.data

            else null
        if (uri != null) AppModel.open(uri)
    }
}
