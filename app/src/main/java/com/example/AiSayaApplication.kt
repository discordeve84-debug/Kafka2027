package com.example

import android.app.Application
import com.example.util.AppCrashReporter

class AiSayaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCrashReporter.install(this)
    }
}
