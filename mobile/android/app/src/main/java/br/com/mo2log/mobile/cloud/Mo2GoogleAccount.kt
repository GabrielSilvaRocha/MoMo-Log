package br.com.mo2log.mobile.cloud

import android.accounts.Account
import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope

/** Pede ao Google acesso somente a pasta do proprio app. O token nunca e gravado no celular. */
class Mo2GoogleAccount(private val activity: Activity) : Mo2TokenSource {
    private val client by lazy { Identity.getAuthorizationClient(activity) }

    /** Lista de contas do proprio Android; nao exige permissao para ler contas. */
    fun chooseAccountIntent(): Intent = AccountManager.newChooseAccountIntent(
        null, null, arrayOf(ACCOUNT_TYPE), null, null, null, null,
    )

    fun requestConsent(account: String, requestCode: Int, onGranted: () -> Unit, onError: (Mo2TokenResult) -> Unit) {
        client.authorize(request(account))
            .addOnSuccessListener(activity) { result ->
                val pending = result.pendingIntent
                if (result.hasResolution() && pending != null) {
                    activity.startIntentSenderForResult(pending.intentSender, requestCode, null, 0, 0, 0)
                } else {
                    onGranted()
                }
            }
            .addOnFailureListener(activity) { error -> onError(failure(error)) }
    }

    fun consentGranted(data: Intent?): Boolean = try {
        client.getAuthorizationResultFromIntent(data).accessToken != null
    } catch (error: ApiException) {
        Log.w(LOG_TAG, "Autorizacao recusada: ${error.statusCode}")
        false
    }

    override fun token(account: String, onResult: (Mo2TokenResult) -> Unit) {
        client.authorize(request(account))
            .addOnSuccessListener { result ->
                val token = result.accessToken
                onResult(if (result.hasResolution() || token == null) Mo2TokenResult.NeedsConsent else Mo2TokenResult.Ok(token))
            }
            .addOnFailureListener { error -> onResult(failure(error)) }
    }

    override fun discard(token: String) {
        client.clearToken(ClearTokenRequest.builder().setToken(token).build())
    }

    private fun request(account: String) = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(DRIVE_APPDATA)))
        .setAccount(Account(account, ACCOUNT_TYPE))
        .build()

    private fun failure(error: Exception): Mo2TokenResult {
        val code = (error as? ApiException)?.statusCode
        Log.w(LOG_TAG, "Falha ao autorizar no Google: $code")
        return Mo2TokenResult.Failed(offline = code == CommonStatusCodes.NETWORK_ERROR || !isOnline())
    }

    private fun isOnline(): Boolean =
        activity.getSystemService(ConnectivityManager::class.java)?.activeNetwork != null

    private companion object {
        const val ACCOUNT_TYPE = "com.google"
        const val DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
        const val LOG_TAG = "Mo2Cloud"
    }
}

class Mo2CloudPrefs(context: Context) : Mo2CloudState {
    private val prefs: SharedPreferences = context.getSharedPreferences("mo2log_cloud", Context.MODE_PRIVATE)

    override var account: String?
        get() = prefs.getString("account", null)
        set(value) = prefs.edit().putString("account", value).apply()

    override var user: Mo2CloudUser?
        get() = prefs.getString("user_email", null)?.let { Mo2CloudUser(prefs.getString("user_name", "").orEmpty(), it) }
        set(value) = prefs.edit().putString("user_name", value?.name).putString("user_email", value?.email).apply()

    override var base: Mo2CloudBase?
        get() {
            val revision = prefs.getString("base_revision", null) ?: return null
            return Mo2CloudBase(revision, prefs.getString("base_fingerprint", "").orEmpty())
        }
        set(value) = prefs.edit()
            .putString("base_revision", value?.revision)
            .putString("base_fingerprint", value?.fingerprint)
            .apply()

    override var savedAt: Long
        get() = prefs.getLong("saved_at", 0L)
        set(value) = prefs.edit().putLong("saved_at", value).apply()

    override fun clear() = prefs.edit().clear().apply()
}
