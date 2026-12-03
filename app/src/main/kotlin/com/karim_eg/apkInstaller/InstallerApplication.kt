package com.karim_eg.apkInstaller

import android.app.Application

class InstallerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppModel.init(this)
    }
}
