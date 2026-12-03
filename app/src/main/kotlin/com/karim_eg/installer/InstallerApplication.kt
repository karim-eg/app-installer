package com.karim_eg.installer

import android.app.Application
import com.google.android.gms.ads.MobileAds

class InstallerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppModel.init(this)
        Thread { MobileAds.initialize(this) {} }.start()
    }
}
