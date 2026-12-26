package com.veruxen.passman.app.data.drive

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Google Drive API v3 の最小限 REST クライアント.
 * DB ファイルのダウンロード / アップロードとロックファイル操作のみを扱う.
 */
class DriveApi(private val accessToken: String) {

    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class DriveFile(
        val id: String,
        val name: String,
        @SerialName("headRevisionId") val headRevisionId: String? = null,
        @SerialName("modifiedTime") val modifiedTime: String? = null,
        val parents: List<String> = emptyList(),
    )

    @Serializable
    private data class FileList(val files: List<DriveFile> = emptyList())

    @Serializable
    private data class CreateMetadata(
        val name: String,
        val parents: List<String>? = null,
        val appProperties: Map<String, String>? = null,
    )

    private fun authed(url: String) = Request.Builder()
        .url(url)
        .header("Authorization", "Bearer $accessToken")

    /** 指定フォルダ内 (省略時はどこでも) の同名ファイルを検索. */
    suspend fun findByName(name: String, parentId: String? = null): List<DriveFile> =
        withContext(Dispatchers.IO) {
            val q = buildString {
                append("name='$name' and trashed=false")
                if (parentId != null) append(" and '$parentId' in parents")
            }
            val url = "https://www.googleapis.com/drive/v3/files" +
                "?q=${java.net.URLEncoder.encode(q, "UTF-8")}" +
                "&fields=files(id,name,headRevisionId,modifiedTime,parents)"
            val body = client.newCall(authed(url).build()).execute().use { it.body.string() }
            json.decodeFromString<FileList>(body).files
        }

    /** ファイルメタデータ取得 (アップロード前の競合チェック用). */
    suspend fun getMetadata(fileId: String): DriveFile = withContext(Dispatchers.IO) {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId" +
            "?fields=id,name,headRevisionId,modifiedTime,parents"
        val body = client.newCall(authed(url).build()).execute().use { it.body.string() }
        json.decodeFromString(body)
    }

    /** メタデータのみの新規ファイル作成. */
    suspend fun createFile(name: String, parentId: String? = null): DriveFile =
        withContext(Dispatchers.IO) {
            val meta = json.encodeToString(CreateMetadata(name, parentId?.let { listOf(it) }))
            val request = authed("https://www.googleapis.com/drive/v3/files?fields=id,name,parents")
                .post(meta.toRequestBody("application/json".toMediaType()))
                .build()
            val body = client.newCall(request).execute().use { it.body.string() }
            json.decodeFromString(body)
        }

    /** ファイル内容をダウンロード. */
    suspend fun download(fileId: String): ByteArray = withContext(Dispatchers.IO) {
        client.newCall(
            authed("https://www.googleapis.com/drive/v3/files/$fileId?alt=media").build(),
        ).execute().use { it.body.bytes() }
    }

    /** 既存ファイルの内容を上書きアップロード (revision は変わらず新規 revision になる). */
    suspend fun uploadContent(fileId: String, content: ByteArray): DriveFile =
        withContext(Dispatchers.IO) {
            val request = authed(
                "https://www.googleapis.com/upload/drive/v3/files/$fileId" +
                    "?uploadType=media&fields=id,name,headRevisionId,modifiedTime",
            ).patch(content.toRequestBody("application/octet-stream".toMediaType())).build()
            val body = client.newCall(request).execute().use { it.body.string() }
            json.decodeFromString(body)
        }

    /** `<db名>.lock` ロックファイルを作成. */
    suspend fun createLockFile(dbFileName: String, parentId: String, lockInfo: String): DriveFile =
        withContext(Dispatchers.IO) {
            val lock = createFile("$dbFileName.lock", parentId)
            uploadContent(lock.id, lockInfo.toByteArray())
        }

    suspend fun delete(fileId: String): Unit = withContext(Dispatchers.IO) {
        client.newCall(
            authed("https://www.googleapis.com/drive/v3/files/$fileId").delete().build(),
        ).execute().close()
    }
}
