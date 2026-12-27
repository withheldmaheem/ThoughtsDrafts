package com.marufallammahim.thoughtsdrafts.security

import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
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
    override fun onStop(owner: LifecycleOwner) = session.lock()
}

class BiometricVaultAuthenticator(private val activity: FragmentActivity) {
    fun authenticate(onResult: (Boolean, String?) -> Unit) {
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onResult(true, null) }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { onResult(false, errString.toString()) }
                override fun onAuthenticationFailed() { onResult(false, "Biometric not recognized. Try again.") }
            })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Vault")
            .setSubtitle("Authenticate to access encrypted notes")
            .setNegativeButtonText("Cancel")
            .build()
        prompt.authenticate(info)
    }
}
