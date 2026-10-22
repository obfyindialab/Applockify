package com.example

import android.app.Application
import com.example.service.AppLockManager

class ApplockifyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLockManager.initialize(this)
    }
}
