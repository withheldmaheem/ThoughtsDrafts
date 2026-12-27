package com.marufallammahim.thoughtsdrafts.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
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
    private val handler = Handler(Looper.getMainLooper())
    private val lockAction = Runnable { session.lock() }
    private var autoLockMinutes = 1
    private var stopped = false

    fun updateAutoLockMinutes(minutes: Int) {
        autoLockMinutes = minutes.coerceIn(0, 5)
        handler.removeCallbacks(lockAction)
        if (stopped) scheduleLock()
    }
    override fun onStart(owner: LifecycleOwner) {
        stopped = false
        handler.removeCallbacks(lockAction)
    }
    override fun onStop(owner: LifecycleOwner) {
        stopped = true
        scheduleLock()
    }
    fun dispose() {
        handler.removeCallbacks(lockAction)
        stopped = false
    }
    private fun scheduleLock() {
        handler.removeCallbacks(lockAction)
        if (autoLockMinutes == 0) session.lock()
        else handler.postDelayed(lockAction, autoLockMinutes * 60_000L)
    }
}

class BiometricVaultAuthenticator(private val activity: FragmentActivity) {
    fun authenticate(onResult: (Boolean, String?) -> Unit) {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val availability = BiometricManager.from(activity).canAuthenticate(authenticators)
        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            val message = when (availability) {
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No supported biometric sensor is available. Use a secure device screen lock instead."
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Biometric authentication is temporarily unavailable. Try again shortly."
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "No biometric or device screen lock is enrolled. Set up a fingerprint, face unlock, PIN, pattern or password first."
                BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> "Update device security before unlocking the Vault."
                else -> "Vault authentication is unavailable on this device."
            }
            onResult(false, message)
            return
        }
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onResult(true, null) }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { onResult(false, errString.toString()) }
                override fun onAuthenticationFailed() { onResult(false, "Authentication was not recognized. Try again.") }
            })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Vault")
            .setSubtitle("Use biometrics or your device screen lock")
            .setAllowedAuthenticators(authenticators)
            .build()
        runCatching { prompt.authenticate(info) }
            .onFailure { onResult(false, it.message ?: "Vault authentication could not start.") }
    }
}
