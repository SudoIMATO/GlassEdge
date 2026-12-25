package com.example.data.obsidian

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.core.math.TradeCalculator
import com.example.core.model.StrategyDoc
import com.example.core.model.TradeRecord
import com.example.core.model.TradingSettings
import com.example.core.model.WeeklyReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VaultScanResult(
    val isEmptyTradingFolder: Boolean,
    val tradingFolderExists: Boolean,
    val trades: List<TradeRecord>,
    val reviews: List<WeeklyReview>,
    val settings: TradingSettings?,
    val rulesDoc: StrategyDoc?,
    val setupsDoc: StrategyDoc?,
    val syncConflictFiles: List<Pair<String, String>>, // relativePath to rawContent
    val blankOrCorruptFiles: List<Pair<String, String>>,
    val attachmentNames: List<String>,
    val totalFilesScanned: Int
)

class ObsidianVaultManager(private val context: Context) {

    fun getRootDocument(treeUriString: String?): DocumentFile? {
        if (treeUriString.isNullOrBlank()) return null
        return runCatching {
            DocumentFile.fromTreeUri(context, Uri.parse(treeUriString))
        }.getOrNull()?.takeIf { it.exists() && it.isDirectory }
    }

    suspend fun scanVault(
        treeUriString: String,
        chartsDir: File
    ): VaultScanResult = withContext(Dispatchers.IO) {
        val root = getRootDocument(treeUriString)
            ?: return@withContext VaultScanResult(
                isEmptyTradingFolder = true,
                tradingFolderExists = false,
                trades = emptyList(),
                reviews = emptyList(),
                settings = null,
                rulesDoc = null,
                setupsDoc = null,
                syncConflictFiles = emptyList(),
                blankOrCorruptFiles = emptyList(),
                attachmentNames = emptyList(),
                totalFilesScanned = 0
            )

        val tradingDir = findChildDir(root, "02 - Trading")
        if (tradingDir == null) {
            return@withContext VaultScanResult(
                isEmptyTradingFolder = true,
                tradingFolderExists = false,
                trades = emptyList(),
                reviews = emptyList(),
                settings = null,
                rulesDoc = null,
                setupsDoc = null,
                syncConflictFiles = emptyList(),
                blankOrCorruptFiles = emptyList(),
                attachmentNames = emptyList(),
                totalFilesScanned = 0
            )
        }

        val trades = mutableListOf<TradeRecord>()
        val reviews = mutableListOf<WeeklyReview>()
        val conflicts = mutableListOf<Pair<String, String>>()
        val corrupts = mutableListOf<Pair<String, String>>()
        var settings: TradingSettings? = null
        var rulesDoc: StrategyDoc? = null
        var setupsDoc: StrategyDoc? = null
        var scannedCount = 0

        // Helper to read markdown files
        fun readDocText(doc: DocumentFile): String {
            return runCatching {
                context.contentResolver.openInputStream(doc.uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()
            }.getOrDefault("")
        }

        // Scan top-level 02 - Trading/*.md
        tradingDir.listFiles().forEach { child ->
            val name = child.name ?: return@forEach
            if (name.startsWith(".") || !child.isFile || !name.endsWith(".md", true)) return@forEach
            scannedCount++
            val relPath = "02 - Trading/$name"
            val raw = readDocText(child)

            if (name.contains(".sync-conflict-", ignoreCase = true)) {
                conflicts.add(relPath to raw)
                return@forEach
            }

            // Never touch generated PC reports
            if (name in setOf("Trading Dashboard.md", "Performance Analytics.md", "Confluence Lab.md")) {
                return@forEach
            }

            when (name) {
                "Trading Settings.md" -> {
                    settings = ObsidianYamlCodec.parseSettings(raw, relPath)
                    if (settings == null && raw.isBlank()) corrupts.add(relPath to raw)
                }
                "Strategy Rules.md" -> {
                    val parsed = ObsidianYamlCodec.splitFrontmatter(raw)
                    rulesDoc = StrategyDoc(
                        docKey = "rules",
                        title = "Strategy Rules",
                        bodyMarkdown = parsed.body.trim(),
                        obsidianPath = relPath,
                        lastSyncedHash = TradeCalculator.sha256(raw),
                        updatedAtMs = child.lastModified(),
                        frontmatterExtras = parsed.rawFrontmatter
                    )
                }
                "Trade Setups.md" -> {
                    val parsed = ObsidianYamlCodec.splitFrontmatter(raw)
                    setupsDoc = StrategyDoc(
                        docKey = "setups",
                        title = "Trade Setups",
                        bodyMarkdown = parsed.body.trim(),
                        obsidianPath = relPath,
                        lastSyncedHash = TradeCalculator.sha256(raw),
                        updatedAtMs = child.lastModified(),
                        frontmatterExtras = parsed.rawFrontmatter
                    )
                }
                else -> {
                    val review = ObsidianYamlCodec.parseWeeklyReview(raw, relPath, name, child.lastModified())
                    if (review != null) reviews.add(review)
                }
            }
        }

        // Scan 02 - Trading/Trade Logs/*.md
        val logsDir = findChildDir(tradingDir, "Trade Logs")
        logsDir?.listFiles()?.forEach { child ->
            val name = child.name ?: return@forEach
            if (name.startsWith(".") || !child.isFile || !name.endsWith(".md", true)) return@forEach
            scannedCount++
            val relPath = "02 - Trading/Trade Logs/$name"
            val raw = readDocText(child)

            if (name.contains(".sync-conflict-", ignoreCase = true)) {
                conflicts.add(relPath to raw)
                return@forEach
            }

            if (raw.isBlank()) {
                corrupts.add(relPath to raw)
                return@forEach
            }

            val parsed = ObsidianYamlCodec.splitFrontmatter(raw)
            if (parsed.scalarMap["type"].equals("weekly-review", ignoreCase = true)) {
                ObsidianYamlCodec.parseWeeklyReview(raw, relPath, name, child.lastModified())
                    ?.let { reviews.add(it) }
            } else {
                val trade = ObsidianYamlCodec.parseTrade(raw, relPath, name, child.lastModified())
                if (trade != null) trades.add(trade)
                else corrupts.add(relPath to raw)
            }
        }

        // Copy referenced attachments into local cache (offline-first!)
        val attachmentNames = mutableListOf<String>()
        val attachDir = findChildDir(root, "99 - System")?.let { findChildDir(it, "Attachments") }
        if (attachDir != null) {
            attachDir.listFiles().forEach { img ->
                val name = img.name ?: return@forEach
                if (name.startsWith(".") || !img.isFile) return@forEach
                val lower = name.lowercase()
                val isImage = lower.endsWith(".webp") || lower.endsWith(".png") ||
                    lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".gif")
                if (isImage) {
                    attachmentNames.add(name)
                    val dest = File(chartsDir, name)
                    if (!dest.exists() || dest.length() != img.length()) {
                        runCatching {
                            context.contentResolver.openInputStream(img.uri)?.use { input ->
                                dest.outputStream().use { output -> input.copyTo(output) }
                            }
                        }
                    }
                }
            }
        }

        val isEmpty = trades.isEmpty() && settings == null && reviews.isEmpty()
        VaultScanResult(
            isEmptyTradingFolder = isEmpty,
            tradingFolderExists = true,
            trades = trades,
            reviews = reviews,
            settings = settings,
            rulesDoc = rulesDoc,
            setupsDoc = setupsDoc,
            syncConflictFiles = conflicts,
            blankOrCorruptFiles = corrupts,
            attachmentNames = attachmentNames,
            totalFilesScanned = scannedCount
        )
    }

    suspend fun writeTrade(
        treeUriString: String,
        trade: TradeRecord,
        settings: TradingSettings
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        val root = getRootDocument(treeUriString) ?: return@withContext null
        val tradingDir = getOrCreateDir(root, "02 - Trading") ?: return@withContext null
        val logsDir = getOrCreateDir(tradingDir, "Trade Logs") ?: return@withContext null
        val fileName = trade.obsidianFileName?.takeIf { it.isNotBlank() }
            ?: ObsidianYamlCodec.buildTradeFileName(trade)
        val content = ObsidianYamlCodec.serializeTrade(trade, settings)
        val success = writeTextFile(logsDir, fileName, content)
        if (success) {
            "02 - Trading/Trade Logs/$fileName" to TradeCalculator.sha256(content)
        } else null
    }

    suspend fun writeSettings(treeUriString: String, settings: TradingSettings): String? =
        withContext(Dispatchers.IO) {
            val root = getRootDocument(treeUriString) ?: return@withContext null
            val tradingDir = getOrCreateDir(root, "02 - Trading") ?: return@withContext null
            val content = ObsidianYamlCodec.serializeSettings(settings)
            if (writeTextFile(tradingDir, "Trading Settings.md", content)) {
                TradeCalculator.sha256(content)
            } else null
        }

    suspend fun writeStrategyDoc(treeUriString: String, doc: StrategyDoc): String? =
        withContext(Dispatchers.IO) {
            val root = getRootDocument(treeUriString) ?: return@withContext null
            val tradingDir = getOrCreateDir(root, "02 - Trading") ?: return@withContext null
            val fileName = if (doc.docKey == "rules") "Strategy Rules.md" else "Trade Setups.md"
            val content = ObsidianYamlCodec.serializeStrategyDoc(doc)
            if (writeTextFile(tradingDir, fileName, content)) {
                TradeCalculator.sha256(content)
            } else null
        }

    suspend fun writeWeeklyReview(treeUriString: String, review: WeeklyReview): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            val root = getRootDocument(treeUriString) ?: return@withContext null
            val tradingDir = getOrCreateDir(root, "02 - Trading") ?: return@withContext null
            val fileName = "${review.weekStart.ifBlank { "review" }} - Weekly Review (${review.id.take(5)}).md"
            val content = ObsidianYamlCodec.serializeWeeklyReview(review)
            if (writeTextFile(tradingDir, fileName, content)) {
                "02 - Trading/$fileName" to TradeCalculator.sha256(content)
            } else null
        }

    suspend fun copyAttachmentToVault(treeUriString: String, localFile: File): Boolean =
        withContext(Dispatchers.IO) {
            if (!localFile.exists()) return@withContext false
            val root = getRootDocument(treeUriString) ?: return@withContext false
            val sysDir = getOrCreateDir(root, "99 - System") ?: return@withContext false
            val attachDir = getOrCreateDir(sysDir, "Attachments") ?: return@withContext false
            val existing = attachDir.findFile(localFile.name)
            val target = existing ?: attachDir.createFile(mimeForFile(localFile.name), localFile.name)
                ?: return@withContext false
            runCatching {
                context.contentResolver.openOutputStream(target.uri, "wt")?.use { out ->
                    localFile.inputStream().use { input -> input.copyTo(out) }
                }
                true
            }.getOrDefault(false)
        }

    /**
     * Soft-deletes an Obsidian note by copying it to `.trash/` and removing the original.
     */
    suspend fun moveToTrash(treeUriString: String, relativePath: String): Boolean =
        withContext(Dispatchers.IO) {
            val root = getRootDocument(treeUriString) ?: return@withContext false
            val parts = relativePath.split("/")
            var cur: DocumentFile = root
            for (i in 0 until parts.size - 1) {
                cur = findChildDir(cur, parts[i]) ?: return@withContext false
            }
            val fileName = parts.last()
            val target = cur.findFile(fileName) ?: return@withContext false
            val content = runCatching {
                context.contentResolver.openInputStream(target.uri)?.bufferedReader()?.readText()
            }.getOrNull()
            if (content != null) {
                val trashDir = getOrCreateDir(root, ".trash")
                trashDir?.let { writeTextFile(it, fileName, content) }
            }
            target.delete()
        }

    private fun findChildDir(parent: DocumentFile, name: String): DocumentFile? =
        parent.findFile(name)?.takeIf { it.isDirectory }

    private fun getOrCreateDir(parent: DocumentFile, name: String): DocumentFile? =
        findChildDir(parent, name) ?: parent.createDirectory(name)

    private fun writeTextFile(dir: DocumentFile, fileName: String, content: String): Boolean {
        val target = dir.findFile(fileName) ?: dir.createFile("text/markdown", fileName) ?: return false
        return runCatching {
            context.contentResolver.openOutputStream(target.uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            true
        }.getOrDefault(false)
    }

    private fun mimeForFile(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "webp" -> "image/webp"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        else -> "application/octet-stream"
    }
}
