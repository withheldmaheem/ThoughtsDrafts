package com.marufallammahim.thoughtsdrafts.security

import android.os.Handler
import android.os.Looper
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResultLauncher
import androidx.biometric.BiometricManager
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VaultSession {
    companion object { val appSession = VaultSession() }
    private val mutableUnlocked = MutableStateFlow(false)
    private val mutableMessage = MutableStateFlow<String?>(null)
    val unlocked: StateFlow<Boolean> = mutableUnlocked.asStateFlow()
    val message: StateFlow<String?> = mutableMessage.asStateFlow()
    fun unlock() { mutableUnlocked.value = true; mutableMessage.value = null }
    fun lock() { mutableUnlocked.value = false }
    fun report(message: String?) { mutableMessage.value = message }
}

class VaultAutoLockObserver(private val session: VaultSession) : DefaultLifecycleObserver {
    @Volatile private var autoLockMinutes = 1
    @Volatile private var stoppedAtElapsedRealtime: Long? = null
    private val handler = Handler(Looper.getMainLooper())
    private val lockAction = Runnable { lockIfExpired() }

    @Synchronized
    fun updateAutoLockMinutes(minutes: Int) {
        autoLockMinutes = minutes.coerceIn(0, 5)
        if (stoppedAtElapsedRealtime != null) {
            handler.removeCallbacks(lockAction)
            lockIfExpired()
            if (stoppedAtElapsedRealtime != null) scheduleRemainingLock()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        handler.removeCallbacks(lockAction)
        lockIfExpired()
        stoppedAtElapsedRealtime = null
    }

    override fun onStop(owner: LifecycleOwner) {
        stoppedAtElapsedRealtime = android.os.SystemClock.elapsedRealtime()
        handler.removeCallbacks(lockAction)
        lockIfExpired()
        if (stoppedAtElapsedRealtime != null) scheduleRemainingLock()
    }

    @Synchronized
    private fun lockIfExpired() {
        val stoppedAt = stoppedAtElapsedRealtime ?: return
        val limitMs = autoLockMinutes * 60_000L
        val elapsed = (android.os.SystemClock.elapsedRealtime() - stoppedAt).coerceAtLeast(0L)
        if (autoLockMinutes == 0 || elapsed >= limitMs) {
            session.lock()
            stoppedAtElapsedRealtime = null
            handler.removeCallbacks(lockAction)
        }
    }

    @Synchronized
    private fun scheduleRemainingLock() {
        val stoppedAt = stoppedAtElapsedRealtime ?: return
        val remaining = (autoLockMinutes * 60_000L -
            (android.os.SystemClock.elapsedRealtime() - stoppedAt)).coerceAtLeast(0L)
        if (remaining == 0L) lockIfExpired() else handler.postDelayed(lockAction, remaining)
    }

    fun dispose() {
        handler.removeCallbacks(lockAction)
        stoppedAtElapsedRealtime = null
    }
}

/**
 * Builds and launches the stable Biometric 1.4.0 request through a launcher registered
 * unconditionally by ComponentActivity during initialization.
 */
class BiometricVaultAuthenticator(
    private val activity: androidx.activity.ComponentActivity,
    private val launcher: AuthenticationResultLauncher
) {
    fun authenticate(onLaunchFailure: (String) -> Unit) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val availability = BiometricManager.from(activity).canAuthenticate(authenticators)
        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            val message = when (availability) {
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "No supported biometric sensor is available. Use a secure device screen lock instead."
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                    "Biometric authentication is temporarily unavailable. Try again shortly."
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "No biometric or device screen lock is enrolled. Set up a fingerprint, face unlock, PIN, pattern or password first."
                BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED ->
                    "Update device security before unlocking the Vault."
                else -> "Vault authentication is unavailable on this device."
            }
            onLaunchFailure(message)
            return
        }

        val request: AuthenticationRequest = biometricRequest(
            title = "Unlock Vault",
            Biometric.Fallback.DeviceCredential
        ) {
            setSubtitle("Use biometrics or your device screen lock")
            setMinStrength(Biometric.Strength.Class3())
        }

        runCatching { launcher.launch(request) }
            .onFailure { error ->
                AppDiagnostics.recordError("Vault", "Biometric authentication could not start", error)
                onLaunchFailure("Vault authentication could not start. Please try again.")
            }
    }
}
