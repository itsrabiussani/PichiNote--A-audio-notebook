package com.pichipie.pichinote.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Wraps AndroidX BiometricPrompt for cleaner ViewModel usage. */
class BiometricHelper(private val context: Context) {

    enum class Availability {
        AVAILABLE,
        NO_HARDWARE,
        NO_ENROLLED,
        UNAVAILABLE
    }

    /** Returns whether biometric authentication is available on this device. */
    fun checkAvailability(): Availability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS          -> Availability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> Availability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED  -> Availability.NO_ENROLLED
            else                                        -> Availability.UNAVAILABLE
        }
    }

    /**
     * Shows the biometric prompt attached to [activity].
     *
     * @param onSuccess called when authentication succeeds.
     * @param onError   called with a user-facing message on failure/cancellation.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock PichiNote",
        subtitle: String = "Use your fingerprint or face to unlock",
        negativeButtonText: String = "Use PIN",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                    onError(errString.toString())
                }
                // ERROR_NEGATIVE_BUTTON means user tapped "Use PIN" — no error shown
            }
            override fun onAuthenticationFailed() {
                // Individual attempt failed — BiometricPrompt handles retry UI automatically
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build()

        prompt.authenticate(promptInfo)
    }
}
