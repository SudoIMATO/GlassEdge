package com.example.data.cloud

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class GoogleUserInfo(
    val email: String,
    val displayName: String,
    val idToken: String
)

sealed class DriveAuthResult {
    data class Success(val accessToken: String) : DriveAuthResult()
    data class NeedsResolution(val pendingIntent: android.app.PendingIntent) : DriveAuthResult()
    data class Error(val message: String) : DriveAuthResult()
}

class GoogleAuthManager(private val context: Context) {

    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
    }

    private val credentialManager = CredentialManager.create(context)

    /**
     * Initiates real Google Sign-In via Jetpack Credential Manager.
     * Note: serverClientId must be your Web OAuth 2.0 Client ID from Google Cloud Console
     * (configured via Secrets panel / BuildConfig or string resource in production).
     */
    suspend fun signIn(activity: Activity, webClientId: String): Result<GoogleUserInfo> {
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("Google OAuth Client ID is not configured yet. Add it in Google Cloud Console & Secrets panel to enable Drive sync.")
            )
        }
        return runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                GoogleUserInfo(
                    email = googleCred.id,
                    displayName = googleCred.displayName ?: googleCred.id,
                    idToken = googleCred.idToken
                )
            } else {
                throw IllegalStateException("Unexpected credential type received.")
            }
        }
    }

    suspend fun authorizeDriveFileScope(): DriveAuthResult {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DRIVE_FILE_SCOPE)))
            .build()

        return suspendCancellableCoroutine { cont ->
            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { authResult ->
                    if (authResult.hasResolution()) {
                        val pi = authResult.pendingIntent
                        if (pi != null) {
                            cont.resume(DriveAuthResult.NeedsResolution(pi))
                        } else {
                            cont.resume(DriveAuthResult.Error("Drive authorization requires consent."))
                        }
                    } else {
                        val token = authResult.accessToken
                        if (!token.isNullOrBlank()) {
                            cont.resume(DriveAuthResult.Success(token))
                        } else {
                            cont.resume(DriveAuthResult.Error("No Drive access token returned."))
                        }
                    }
                }
                .addOnFailureListener { e ->
                    cont.resume(DriveAuthResult.Error(e.localizedMessage ?: "Drive authorization failed."))
                }
        }
    }

    suspend fun signOut() {
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
