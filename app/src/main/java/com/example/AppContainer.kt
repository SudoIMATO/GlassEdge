package com.example

import android.content.Context
import com.example.data.GlassEdgeRepository
import com.example.data.cloud.FirebaseAuthHelper
import com.example.data.cloud.FirestoreJournalRepository
import com.example.data.cloud.GoogleAuthManager
import com.example.data.cloud.GoogleDriveClient
import com.example.data.local.ChartStorageManager
import com.example.data.local.GlassEdgeDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.obsidian.ObsidianVaultManager
import com.example.data.sync.SyncEngine
import com.example.data.updater.GitHubUpdateChecker

class AppContainer(context: Context) {
    val database = GlassEdgeDatabase.getInstance(context)
    val preferences = PreferencesRepository(context)
    val chartStorage = ChartStorageManager(context)
    val obsidianManager = ObsidianVaultManager(context)
    val authManager = GoogleAuthManager(context)
    val firebaseAuth = FirebaseAuthHelper(context.applicationContext)
    val firestoreRepo = FirestoreJournalRepository(context.applicationContext)
    val driveClient = GoogleDriveClient()
    val updateChecker = GitHubUpdateChecker()
    val syncEngine = SyncEngine(
        db = database,
        prefsRepo = preferences,
        chartStorage = chartStorage,
        obsidianManager = obsidianManager,
        authManager = authManager,
        driveClient = driveClient
    )
    val repository = GlassEdgeRepository(
        db = database,
        prefsRepo = preferences,
        chartStorage = chartStorage,
        obsidianManager = obsidianManager,
        syncEngine = syncEngine,
        firestoreRepo = firestoreRepo
    )
}
