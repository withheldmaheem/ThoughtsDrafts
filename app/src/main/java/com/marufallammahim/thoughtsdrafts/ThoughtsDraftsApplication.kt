package com.marufallammahim.thoughtsdrafts

import android.app.Application
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics

class ThoughtsDraftsApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDiagnostics.init(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppDiagnostics.recordTrimMemory(level)
    }
}
