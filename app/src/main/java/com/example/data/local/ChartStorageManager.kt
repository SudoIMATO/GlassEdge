package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.example.core.model.StrategyDoc
import com.example.core.model.TradeRecord
import com.example.core.model.TradingSettings
import com.example.core.model.WeeklyReview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ChartStorageManager(private val context: Context) {

    val chartsDir: File
        get() = File(context.filesDir, "charts").apply { mkdirs() }

    val exportsDir: File
        get() = File(context.filesDir, "exports").apply { mkdirs() }

    fun getChartFile(fileName: String): File = File(chartsDir, fileName)

    suspend fun importAndCompressToWebp(sourceUri: Uri, targetFileName: String): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = targetFileName
                    .replace(Regex("[^a-zA-Z0-9._-]"), "-")
                    .let { if (it.endsWith(".webp", true)) it else "${it.substringBeforeLast('.')}.webp" }
                val outFile = File(chartsDir, safeName)
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    val original = BitmapFactory.decodeStream(input) ?: return@withContext null
                    val maxDim = 1920
                    val scaled = if (original.width > maxDim || original.height > maxDim) {
                        val ratio = maxDim.toFloat() / maxOf(original.width, original.height)
                        Bitmap.createScaledBitmap(
                            original,
                            (original.width * ratio).toInt().coerceAtLeast(1),
                            (original.height * ratio).toInt().coerceAtLeast(1),
                            true
                        )
                    } else original

                    FileOutputStream(outFile).use { fos ->
                        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        scaled.compress(format, 84, fos)
                    }
                    if (scaled !== original) scaled.recycle()
                    original.recycle()
                }
                outFile
            }.getOrNull()
        }

    suspend fun saveChartBytes(fileName: String, bytes: ByteArray): File =
        withContext(Dispatchers.IO) {
            val file = File(chartsDir, fileName)
            file.writeBytes(bytes)
            file
        }

    suspend fun exportBackupZip(
        trades: List<TradeRecord>,
        settings: TradingSettings,
        reviews: List<WeeklyReview>,
        docs: List<StrategyDoc>
    ): File = withContext(Dispatchers.IO) {
        val stamp = Instant.now().toString().replace(":", "-").take(19)
        val zipFile = File(exportsDir, "GlassEdge_Backup_$stamp.zip")
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            // settings.json
            zos.putNextEntry(ZipEntry("settings.json"))
            zos.write(JsonCodec.settingsAdapter.toJson(settings).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            // trades/*.json
            trades.forEach { t ->
                zos.putNextEntry(ZipEntry("trades/${t.id}.json"))
                zos.write(JsonCodec.tradeAdapter.toJson(t).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            // reviews/*.json
            reviews.forEach { r ->
                zos.putNextEntry(ZipEntry("reviews/${r.id}.json"))
                zos.write(JsonCodec.reviewAdapter.toJson(r).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            // strategy docs
            docs.forEach { d ->
                zos.putNextEntry(ZipEntry("docs/${d.docKey}.md"))
                zos.write(d.bodyMarkdown.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            // attachments
            chartsDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    zos.putNextEntry(ZipEntry("attachments/${file.name}"))
                    zos.write(file.readBytes())
                    zos.closeEntry()
                }
            }
        }
        zipFile
    }
}
