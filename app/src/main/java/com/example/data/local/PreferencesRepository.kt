package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppPreferences
import com.example.core.model.GlassThemeId
import com.example.core.model.MotionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.glassEdgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "glassedge_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_ID = stringPreferencesKey("theme_id")
        val MOTION_MODE = stringPreferencesKey("motion_mode")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val SPECULAR_INTENSITY = floatPreferencesKey("specular_intensity")
        val ORB_SPEED = floatPreferencesKey("orb_speed")
        val ALIAS_NORM = booleanPreferencesKey("alias_norm")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val EXPORT_REPORTS = booleanPreferencesKey("export_reports")
        val OBSIDIAN_READ_ONLY = booleanPreferencesKey("obsidian_read_only")
        val OBSIDIAN_TREE_URI = stringPreferencesKey("obsidian_tree_uri")
        val OBSIDIAN_FOLDER_NAME = stringPreferencesKey("obsidian_folder_name")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_NAME = stringPreferencesKey("google_name")
        val GOOGLE_DRIVE_FOLDER_ID = stringPreferencesKey("google_drive_folder_id")
        val LAST_OBSIDIAN_SYNC = longPreferencesKey("last_obsidian_sync")
        val LAST_DRIVE_SYNC = longPreferencesKey("last_drive_sync")
        val CHECKLIST_DATE = stringPreferencesKey("checklist_date")
        val CHECKED_RULES = stringSetPreferencesKey("checked_rules")
    }

    val preferencesFlow: Flow<AppPreferences> = context.glassEdgeDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            val today = LocalDate.now().toString()
            val storedDate = p[Keys.CHECKLIST_DATE].orEmpty()
            val checked = if (storedDate == today) {
                p[Keys.CHECKED_RULES].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
            } else {
                emptySet()
            }
            AppPreferences(
                onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
                themeId = p[Keys.THEME_ID]?.let { runCatching { GlassThemeId.valueOf(it) }.getOrNull() }
                    ?: GlassThemeId.OBSIDIAN_AMOLED,
                motionMode = p[Keys.MOTION_MODE]?.let { runCatching { MotionMode.valueOf(it) }.getOrNull() }
                    ?: MotionMode.FULL_LIQUID,
                blurIntensity = p[Keys.BLUR_INTENSITY] ?: 0.82f,
                specularIntensity = p[Keys.SPECULAR_INTENSITY] ?: 0.72f,
                orbSpeed = p[Keys.ORB_SPEED] ?: 0.65f,
                aliasNormalizationEnabled = p[Keys.ALIAS_NORM] ?: true,
                autoSyncEnabled = p[Keys.AUTO_SYNC] ?: true,
                exportMarkdownReports = p[Keys.EXPORT_REPORTS] ?: false,
                obsidianReadOnly = p[Keys.OBSIDIAN_READ_ONLY] ?: false,
                obsidianTreeUri = p[Keys.OBSIDIAN_TREE_URI],
                obsidianFolderName = p[Keys.OBSIDIAN_FOLDER_NAME],
                googleAccountEmail = p[Keys.GOOGLE_EMAIL],
                googleAccountName = p[Keys.GOOGLE_NAME],
                googleDriveFolderId = p[Keys.GOOGLE_DRIVE_FOLDER_ID],
                lastObsidianSyncMs = p[Keys.LAST_OBSIDIAN_SYNC] ?: 0L,
                lastDriveSyncMs = p[Keys.LAST_DRIVE_SYNC] ?: 0L,
                checklistDate = today,
                checkedRuleIndices = checked
            )
        }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.glassEdgeDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setTheme(themeId: GlassThemeId) {
        context.glassEdgeDataStore.edit { it[Keys.THEME_ID] = themeId.name }
    }

    suspend fun setMotionMode(mode: MotionMode) {
        context.glassEdgeDataStore.edit { it[Keys.MOTION_MODE] = mode.name }
    }

    suspend fun setBlurIntensity(value: Float) {
        context.glassEdgeDataStore.edit { it[Keys.BLUR_INTENSITY] = value.coerceIn(0f, 1f) }
    }

    suspend fun setSpecularIntensity(value: Float) {
        context.glassEdgeDataStore.edit { it[Keys.SPECULAR_INTENSITY] = value.coerceIn(0f, 1f) }
    }

    suspend fun setOrbSpeed(value: Float) {
        context.glassEdgeDataStore.edit { it[Keys.ORB_SPEED] = value.coerceIn(0.1f, 1.5f) }
    }

    suspend fun setAliasNormalization(enabled: Boolean) {
        context.glassEdgeDataStore.edit { it[Keys.ALIAS_NORM] = enabled }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.glassEdgeDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setExportMarkdownReports(enabled: Boolean) {
        context.glassEdgeDataStore.edit { it[Keys.EXPORT_REPORTS] = enabled }
    }

    suspend fun setObsidianVault(uriString: String?, folderName: String?, readOnly: Boolean = false) {
        context.glassEdgeDataStore.edit {
            if (uriString == null) {
                it.remove(Keys.OBSIDIAN_TREE_URI)
                it.remove(Keys.OBSIDIAN_FOLDER_NAME)
            } else {
                it[Keys.OBSIDIAN_TREE_URI] = uriString
                it[Keys.OBSIDIAN_FOLDER_NAME] = folderName ?: "Obsidian Vault"
            }
            it[Keys.OBSIDIAN_READ_ONLY] = readOnly
        }
    }

    suspend fun setObsidianReadOnly(readOnly: Boolean) {
        context.glassEdgeDataStore.edit { it[Keys.OBSIDIAN_READ_ONLY] = readOnly }
    }

    suspend fun setGoogleAccount(email: String?, name: String?, driveFolderId: String? = null) {
        context.glassEdgeDataStore.edit {
            if (email == null) {
                it.remove(Keys.GOOGLE_EMAIL)
                it.remove(Keys.GOOGLE_NAME)
                it.remove(Keys.GOOGLE_DRIVE_FOLDER_ID)
            } else {
                it[Keys.GOOGLE_EMAIL] = email
                it[Keys.GOOGLE_NAME] = name ?: email
                if (driveFolderId != null) it[Keys.GOOGLE_DRIVE_FOLDER_ID] = driveFolderId
            }
        }
    }

    suspend fun setDriveFolderId(folderId: String) {
        context.glassEdgeDataStore.edit { it[Keys.GOOGLE_DRIVE_FOLDER_ID] = folderId }
    }

    suspend fun updateSyncTimestamps(obsidianMs: Long? = null, driveMs: Long? = null) {
        context.glassEdgeDataStore.edit {
            if (obsidianMs != null) it[Keys.LAST_OBSIDIAN_SYNC] = obsidianMs
            if (driveMs != null) it[Keys.LAST_DRIVE_SYNC] = driveMs
        }
    }

    suspend fun toggleChecklistIndex(index: Int) {
        val today = LocalDate.now().toString()
        context.glassEdgeDataStore.edit { prefs ->
            val current = if (prefs[Keys.CHECKLIST_DATE] == today) {
                prefs[Keys.CHECKED_RULES].orEmpty().toMutableSet()
            } else {
                mutableSetOf()
            }
            val key = index.toString()
            if (!current.add(key)) current.remove(key)
            prefs[Keys.CHECKLIST_DATE] = today
            prefs[Keys.CHECKED_RULES] = current
        }
    }

    suspend fun resetChecklist() {
        context.glassEdgeDataStore.edit {
            it[Keys.CHECKLIST_DATE] = LocalDate.now().toString()
            it[Keys.CHECKED_RULES] = emptySet()
        }
    }
}
