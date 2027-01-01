package com.marufallammahim.thoughtsdrafts

import android.app.Application
import android.content.ComponentCallbacks2
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics

class ThoughtsDraftsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDiagnostics.init(this)
        AppDiagnostics.recordEvent("App", "Started")
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppDiagnostics.recordTrimMemory(level)
    }
}
