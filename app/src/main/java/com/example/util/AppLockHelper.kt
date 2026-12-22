package com.example.util

import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class AppLockAvailability {
    AVAILABLE,
    NOT_CONFIGURED,
    UNAVAILABLE
}

object AppLockHelper {

    fun checkAvailability(context: Context): AppLockAvailability {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val manager = BiometricManager.from(context)
            val result = manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            return when (result) {
                BiometricManager.BIOMETRIC_SUCCESS -> AppLockAvailability.AVAILABLE
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> AppLockAvailability.NOT_CONFIGURED
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
                BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED,
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                    val kg = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    if (kg?.isDeviceSecure == true) AppLockAvailability.AVAILABLE
                    else AppLockAvailability.NOT_CONFIGURED
                }
                else -> AppLockAvailability.UNAVAILABLE
            }
        }

        // API 24–29: rely on KeyguardManager.isDeviceSecure (covers Pattern, PIN, Password, and Biometric)
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            ?: return AppLockAvailability.UNAVAILABLE
        return if (keyguard.isDeviceSecure) {
            AppLockAvailability.AVAILABLE
        } else {
            AppLockAvailability.NOT_CONFIGURED
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onCancel: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED -> onCancel()
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                            onError("Terlalu banyak percobaan. Tunggu sebentar atau gunakan pola/PIN layar HP.")
                        BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                        BiometricPrompt.ERROR_NO_BIOMETRICS ->
                            onError("Kunci layar atau sidik jari belum diaktifkan di Pengaturan HP.")
                        else -> {
                            val msg = errString.toString().trim()
                            onError(if (msg.isNotEmpty()) msg else "Autentikasi gagal. Silakan coba lagi.")
                        }
                    }
                }
            }
        )

        val promptInfoResult = runCatching {
            val builder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setConfirmationRequired(false)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
            builder.build()
        }

        val promptInfo = promptInfoResult.getOrNull()
        if (promptInfo == null) {
            onError("Perangkat tidak mendukung dialog kunci layar otomatis.")
            return
        }

        runCatching {
            prompt.authenticate(promptInfo)
        }.onFailure {
            onError("Gagal membuka layar kunci HP. Silakan coba lagi.")
        }
    }

    fun openDeviceSecuritySettings(context: Context): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun formatTimeoutLabel(seconds: Int): String = when (seconds) {
        60 -> "Setelah 1 menit"
        300 -> "Setelah 5 menit"
        else -> "Langsung saat keluar"
    }

    tailrec fun findFragmentActivity(context: Context): FragmentActivity? = when (context) {
        is FragmentActivity -> context
        is ContextWrapper -> findFragmentActivity(context.baseContext)
        else -> null
    }
}
