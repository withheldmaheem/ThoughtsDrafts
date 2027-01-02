package com.marufallammahim.thoughtsdrafts

import android.app.Application
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import com.marufallammahim.thoughtsdrafts.data.UserPreferences
import com.marufallammahim.thoughtsdrafts.security.VaultAutoLockObserver
import com.marufallammahim.thoughtsdrafts.security.VaultSession
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class ThoughtsDraftsApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val vaultAutoLockObserver by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        VaultAutoLockObserver(VaultSession.appSession)
    }

    override fun onCreate() {
        super.onCreate()
        AppDiagnostics.init(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(vaultAutoLockObserver)
        applicationScope.launch {
            UserPreferences(applicationContext).preferences.collect { preferences ->
                vaultAutoLockObserver.updateAutoLockMinutes(preferences.autoLockMinutes)
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        AppDiagnostics.recordTrimMemory(level)
    }
}
