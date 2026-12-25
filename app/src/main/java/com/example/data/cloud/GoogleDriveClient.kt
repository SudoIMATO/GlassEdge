package com.example.data.cloud

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class DriveFileItem(
    val id: String,
    val name: String,
    val mimeType: String,
    val modifiedTime: String
)

class GoogleDriveClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val baseFiles = "https://www.googleapis.com/drive/v3/files"
    private val baseUpload = "https://www.googleapis.com/upload/drive/v3/files"
    private val jsonMedia = "application/json; charset=UTF-8".toMediaType()
    private val folderMime = "application/vnd.google-apps.folder"

    suspend fun ensureGlassEdgeFolder(token: String): Result<String> =
        ensureFolder(token, "GlassEdge", parentId = null)

    suspend fun ensureSubFolder(token: String, name: String, parentId: String): Result<String> =
        ensureFolder(token, name, parentId = parentId)

    private suspend fun ensureFolder(token: String, name: String, parentId: String?): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = buildString {
                    append("name = '").append(name).append("' and mimeType = '$folderMime' and trashed = false")
                    if (parentId != null) append(" and '").append(parentId).append("' in parents")
                }
                val encoded = URLEncoder.encode(query, "UTF-8")
                val listReq = Request.Builder()
                    .url("$baseFiles?q=$encoded&fields=files(id,name,mimeType,modifiedTime)")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                client.newCall(listReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("Drive list failed: HTTP ${resp.code}")
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val files = json.optJSONArray("files")
                    if (files != null && files.length() > 0) {
                        return@runCatching files.getJSONObject(0).getString("id")
                    }
                }
                val meta = JSONObject().apply {
                    put("name", name)
                    put("mimeType", folderMime)
                    if (parentId != null) put("parents", org.json.JSONArray().put(parentId))
                }
                val createReq = Request.Builder()
                    .url("$baseFiles?fields=id")
                    .header("Authorization", "Bearer $token")
                    .post(meta.toString().toRequestBody(jsonMedia))
                    .build()
                client.newCall(createReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("Drive folder create failed: HTTP ${resp.code}")
                    JSONObject(resp.body?.string().orEmpty()).getString("id")
                }
            }
        }

    suspend fun listChildren(token: String, parentId: String): Result<List<DriveFileItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val q = URLEncoder.encode("'$parentId' in parents and trashed = false", "UTF-8")
                val req = Request.Builder()
                    .url("$baseFiles?q=$q&pageSize=1000&fields=files(id,name,mimeType,modifiedTime)")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Drive listChildren failed: HTTP ${resp.code}")
                    val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("files")
                        ?: return@runCatching emptyList()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                DriveFileItem(
                                    id = obj.getString("id"),
                                    name = obj.getString("name"),
                                    mimeType = obj.optString("mimeType"),
                                    modifiedTime = obj.optString("modifiedTime")
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun downloadFileBytes(token: String, fileId: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$baseFiles/$fileId?alt=media")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Drive download failed: HTTP ${resp.code}")
                    resp.body?.bytes() ?: ByteArray(0)
                }
            }
        }

    suspend fun upsertFile(
        token: String,
        parentId: String,
        fileName: String,
        mimeType: String,
        contentBytes: ByteArray,
        existingFileId: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val media = mimeType.toMediaType()
            val meta = JSONObject().apply {
                put("name", fileName)
                put("mimeType", mimeType)
                if (existingFileId == null) {
                    put("parents", org.json.JSONArray().put(parentId))
                }
            }
            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(meta.toString().toRequestBody(jsonMedia))
                .addPart(contentBytes.toRequestBody(media))
                .build()

            val url = if (existingFileId == null) {
                "$baseUpload?uploadType=multipart&fields=id"
            } else {
                "$baseUpload/$existingFileId?uploadType=multipart&fields=id"
            }
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
            val req = if (existingFileId == null) reqBuilder.post(multipart).build()
            else reqBuilder.patch(multipart).build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Drive upload failed: HTTP ${resp.code}")
                JSONObject(resp.body?.string().orEmpty()).getString("id")
            }
        }
    }
}
