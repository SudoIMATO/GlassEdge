package com.example.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val versionClean: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val apkSizeBytes: Long
)

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val currentVersion: String) : UpdateUiState()
    data class UpdateAvailable(val release: ReleaseInfo, val currentVersion: String) : UpdateUiState()
    data class Error(val message: String) : UpdateUiState()
}

/**
 * Checks GitHub Releases (SudoIMATO/GlassEdge) for newer versions and surfaces
 * release notes + version diff inside a liquid-glass dialog.
 *
 * Uses zero-permission Intent(Intent.ACTION_VIEW) to open the APK/release page
 * in the user's browser, keeping the app compliant with the Google Play Creator Program
 * (no REQUEST_INSTALL_PACKAGES permission).
 */
class GitHubUpdateChecker {

    companion object {
        const val GITHUB_OWNER = "SudoIMATO"
        const val GITHUB_REPO = "GlassEdge"
        const val RELEASES_API_URL =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
        const val RELEASES_PAGE_URL =
            "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    suspend fun checkForUpdates(silentIfUpToDate: Boolean = false) = withContext(Dispatchers.IO) {
        if (!silentIfUpToDate) {
            _state.value = UpdateUiState.Checking
        }
        val currentVersion = BuildConfig.VERSION_NAME
        runCatching {
            val request = Request.Builder()
                .url(RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "GlassEdge-Android/$currentVersion")
                .get()
                .build()

            client.newCall(request).execute().use { resp ->
                if (resp.code == 404) {
                    if (!silentIfUpToDate) {
                        _state.value = UpdateUiState.UpToDate(currentVersion)
                    }
                    return@withContext
                }
                if (!resp.isSuccessful) {
                    error("GitHub returned HTTP ${resp.code}")
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                val tag = json.optString("tag_name").trim()
                val cleanTag = tag.removePrefix("v").removePrefix("V")
                val body = json.optString("body").ifBlank { "No release notes provided." }
                val htmlUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_URL }

                var apkUrl: String? = null
                var apkName: String? = null
                var apkSize = 0L
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val name = a.optString("name")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url")
                            apkName = name
                            apkSize = a.optLong("size", 0L)
                            break
                        }
                    }
                }

                if (cleanTag.isNotBlank() && isNewerVersion(cleanTag, currentVersion)) {
                    _state.value = UpdateUiState.UpdateAvailable(
                        release = ReleaseInfo(
                            tagName = tag,
                            versionClean = cleanTag,
                            releaseNotes = body,
                            htmlUrl = htmlUrl,
                            apkDownloadUrl = apkUrl,
                            apkAssetName = apkName,
                            apkSizeBytes = apkSize
                        ),
                        currentVersion = currentVersion
                    )
                } else if (!silentIfUpToDate) {
                    _state.value = UpdateUiState.UpToDate(currentVersion)
                }
            }
        }.onFailure { err ->
            if (!silentIfUpToDate) {
                _state.value = UpdateUiState.Error(err.localizedMessage ?: "Unable to reach GitHub Releases.")
            }
        }
    }

    fun dismiss() {
        _state.value = UpdateUiState.Idle
    }

    fun openReleaseInBrowser(context: Context, release: ReleaseInfo) {
        val target = release.apkDownloadUrl?.takeIf { it.startsWith("https://") }
            ?: release.htmlUrl.takeIf { it.startsWith("https://") }
            ?: RELEASES_PAGE_URL
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openReleasesPage(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_PAGE_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = remote.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val lParts = local.split(".", "-", "_").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}
