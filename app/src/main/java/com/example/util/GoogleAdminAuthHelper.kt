package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAdminAuthHelper {
    private const val TAG = "GoogleAdminAuth"
    const val AUTHORIZED_ADMIN_EMAIL = "appsjejak@gmail.com"

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    fun isAuthorizedAdminEmail(email: String?): Boolean {
        return email?.trim()?.equals(AUTHORIZED_ADMIN_EMAIL, ignoreCase = true) == true
    }

    fun signInAdminWithGoogle(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAdminVerified: (email: String, displayName: String) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit
    ) {
        val activity = context.findActivity() ?: run {
            onError("Tidak dapat membuka Google Sign-In dari konteks saat ini.")
            return
        }
        val clientIdResId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        val clientId = if (clientIdResId != 0) {
            runCatching { context.getString(clientIdResId).trim() }.getOrDefault("")
        } else {
            ""
        }
        if (clientId.isEmpty()) {
            onError("Konfigurasi Google Sign-In (google-services.json) belum tersedia pada build APK ini.")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val idToken = googleCred.idToken
                    val credentialEmail = googleCred.id.trim().lowercase()
                    val displayName = googleCred.displayName?.takeIf { it.isNotBlank() } ?: "Admin D'Saku Guru"

                    val firebaseAuthResult = runCatching {
                        Firebase.auth.signInWithCredential(
                            GoogleAuthProvider.getCredential(idToken, null)
                        ).await()
                    }

                    val verifiedEmail = firebaseAuthResult.getOrNull()?.user?.email?.trim()?.lowercase()
                        ?: credentialEmail

                    if (!isAuthorizedAdminEmail(verifiedEmail)) {
                        withContext(NonCancellable) {
                            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                            runCatching { Firebase.auth.signOut() }
                        }
                        onError("Akses Admin ditolak. Login Admin hanya diizinkan untuk akun Google $AUTHORIZED_ADMIN_EMAIL.")
                        return@launch
                    }

                    onAdminVerified(verifiedEmail, displayName)
                } else {
                    onError("Tipe kredensial Google tidak dikenali.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onError(e.localizedMessage ?: "Gagal masuk dengan akun Google. Pastikan layanan Google Play aktif.")
            }
        }
    }

    fun signOutGoogle(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onComplete: () -> Unit
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onComplete()
                }
            }
        }
    }
}
