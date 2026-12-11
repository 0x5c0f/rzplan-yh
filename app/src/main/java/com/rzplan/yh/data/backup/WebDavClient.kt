package com.rzplan.yh.data.backup

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import java.io.IOException
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * 极简 WebDAV 客户端：只做备份需要的五件事——
 * 测试连接、列出目录、上传、下载、删除。
 *
 * 独立于天气模块的 HttpClient，避免把天气的 CookieJar 等逻辑耦合进来。
 */
class WebDavClient(
    baseUrl: String,
    private val user: String,
    private val password: String
) {
    val baseUrl: String = baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }

    private val auth: String = Credentials.basic(user, password)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** 连接测试：PROPFIND 深度 0，能拿到 207/200 即认为地址与凭据可用，返回耗时毫秒 */
    suspend fun test(): Long = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val request = Request.Builder()
            .url(baseUrl)
            .header("Authorization", auth)
            .header("Depth", "0")
            .method("PROPFIND", PROPFIND_BODY.toRequestBody("application/xml".toMediaType()))
            .build()
        client.newCall(request).execute().use { resp ->
            when {
                resp.code == 207 || resp.code == 200 -> System.currentTimeMillis() - start
                resp.code == 401 -> throw IOException("账号或授权密码不正确（401）")
                resp.code == 404 -> throw IOException("地址不存在，检查是否以 /dav/ 这类目录结尾（404）")
                else -> throw IOException("连接失败（HTTP ${resp.code}）")
            }
        }
    }

    /** 列出目录下的备份文件（忽略子目录与其他文件） */
    suspend fun list(): List<BackupFileMeta> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(baseUrl)
            .header("Authorization", auth)
            .header("Depth", "1")
            .method("PROPFIND", PROPFIND_BODY.toRequestBody("application/xml".toMediaType()))
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("读取目录失败（HTTP ${resp.code}）")
            val body = resp.body?.string() ?: return@use emptyList()
            parseList(body)
        }
    }

    suspend fun upload(name: String, content: String) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(fileUrl(name))
            .header("Authorization", auth)
            .put(content.toRequestBody(jsonType))
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("上传失败（HTTP ${resp.code}）")
        }
    }

    suspend fun download(name: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(fileUrl(name))
            .header("Authorization", auth)
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("下载失败（HTTP ${resp.code}）")
            resp.body?.string() ?: throw IOException("空响应")
        }
    }

    suspend fun delete(name: String) = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(fileUrl(name))
            .header("Authorization", auth)
            .delete()
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("删除失败（HTTP ${resp.code}）")
        }
    }

    private fun fileUrl(name: String): String = baseUrl + URLEncoder.encode(name, "UTF-8").replace("+", "%20")

    /** 用 PullParser 读 WebDAV 多状态响应，只关心 href / 是否是集合 / 大小 / 修改时间 */
    private fun parseList(xml: String): List<BackupFileMeta> {
        val out = mutableListOf<BackupFileMeta>()
        val parser = Xml.newPullParser()
        parser.setInput(xml.reader())

        var href: String? = null
        var length = 0L
        var modified = 0L
        var isCollection = false
        var inResponse = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    "response" -> {
                        inResponse = true
                        href = null; length = 0L; modified = 0L; isCollection = false
                    }
                    "href" -> if (inResponse) href = parser.nextText()
                    "getcontentlength" -> if (inResponse) length = parser.nextText().trim().toLongOrNull() ?: 0L
                    "getlastmodified" -> if (inResponse) modified = parseHttpDate(parser.nextText())
                    "collection" -> if (inResponse) isCollection = true
                }
                XmlPullParser.END_TAG -> if (parser.name.equals("response", true)) {
                    inResponse = false
                    val raw = href
                    if (raw != null && !isCollection) {
                        val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
                        val fileName = decoded.trimEnd('/').substringAfterLast('/')
                        if (fileName.startsWith(BackupPayload.DEFAULT_FILE_PREFIX) && fileName.endsWith(BackupPayload.FILE_EXT)) {
                            out += BackupFileMeta(fileName, length, modified)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return out.sortedByDescending { it.sortKey }
    }

    private fun parseHttpDate(raw: String): Long = runCatching {
        SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).parse(raw.trim())?.time ?: 0L
    }.getOrDefault(0L)

    private companion object {
        const val PROPFIND_BODY =
            """<?xml version="1.0" encoding="utf-8"?>
<d:propfind xmlns:d="DAV:"><d:prop><d:getcontentlength/><d:getlastmodified/><d:resourcetype/></d:prop></d:propfind>"""
    }
}