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

    /** 备份统一放在这个子目录里，不往用户网盘根目录散文件 */
    private val dirUrl: String = baseUrl + REMOTE_DIR + "/"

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
                resp.code == 401 -> throw IOException("账号或授权密码不正确（401）")
                resp.code == 404 -> throw IOException("地址不存在，检查是否以 /dav/ 这类目录结尾（404）")
                resp.code == 207 || resp.code == 200 -> Unit
                else -> throw IOException("连接失败（HTTP ${resp.code}）")
            }
        }
        // 顺手把备份目录建好，测试通过就等于「目录可写」
        ensureDir()
        System.currentTimeMillis() - start
    }

    /** 建备份目录：已存在（405/301）也算成功 */
    private fun ensureDir() {
        val request = Request.Builder()
            .url(dirUrl)
            .header("Authorization", auth)
            .method("MKCOL", "".toRequestBody(null))
            .build()
        client.newCall(request).execute().use { resp ->
            when {
                resp.code in 200..299 -> Unit
                resp.code == 405 || resp.code == 301 || resp.code == 302 -> Unit
                resp.code == 401 -> throw IOException("账号或授权密码不正确（401）")
                resp.code == 409 -> throw IOException("上级目录不存在，检查地址是否以 /dav/ 这类目录结尾（409）")
                else -> throw IOException("创建备份目录失败（HTTP ${resp.code}）")
            }
        }
    }

    /** 列出目录下的备份文件（忽略子目录与其他文件） */
    suspend fun list(): List<BackupFileMeta> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(dirUrl)
            .header("Authorization", auth)
            .header("Depth", "1")
            .method("PROPFIND", PROPFIND_BODY.toRequestBody("application/xml".toMediaType()))
            .build()
        client.newCall(request).execute().use { resp ->
            // 目录还没建过 = 还没有备份
            if (resp.code == 404) return@use emptyList()
            if (!resp.isSuccessful) throw IOException("读取目录失败（HTTP ${resp.code}）")
            val body = resp.body?.string() ?: return@use emptyList()
            parseList(body)
        }
    }

    /**
     * 上传：先传成 `<name>.part`，成功后再 MOVE 成正式文件名。
     *
     * 直接写最终文件名的话，中途断网会留下半截 JSON——它照样出现在备份列表里、
     * 看着和正常备份没区别，真去恢复才发现是坏的。用临时名 + 改名让「文件存在」等于「内容完整」。
     */
    suspend fun upload(name: String, content: String) = withContext(Dispatchers.IO) {
        val tmp = "$name.part"
        fun put(target: String): Int {
            val request = Request.Builder()
                .url(fileUrl(target))
                .header("Authorization", auth)
                .put(content.toRequestBody(jsonType))
                .build()
            client.newCall(request).execute().use { resp ->
                // 把响应体读掉，OkHttp 才会复用连接
                resp.body?.string()
                return resp.code
            }
        }
        var code = put(tmp)
        if (code == 409 || code == 404) {
            // 备份目录还不存在（首次使用/被手动删掉），建好再传一次
            ensureDir()
            code = put(tmp)
        }
        if (code !in 200..299) {
            runCatching { delete(tmp) }
            throw IOException("上传失败（HTTP $code）")
        }
        try {
            move(tmp, name)
        } catch (e: Exception) {
            runCatching { delete(tmp) }
            throw e
        }
    }

    /** MOVE 改名；目标已存在且服务器拒绝覆盖时，删掉旧文件再试一次 */
    private suspend fun move(from: String, to: String) {
        fun requestMove(): Int {
            val request = Request.Builder()
                .url(fileUrl(from))
                .header("Authorization", auth)
                .header("Destination", fileUrl(to))
                .header("Overwrite", "T")
                .method("MOVE", null)
                .build()
            client.newCall(request).execute().use { resp ->
                resp.body?.string()
                return resp.code
            }
        }
        var code = requestMove()
        if (code == 412) {
            // 有些网盘（含坚果云）不认 Overwrite，目标同名时返回 412
            runCatching { delete(to) }
            code = requestMove()
        }
        if (code !in 200..299) throw IOException("上传收尾失败（HTTP $code）")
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

    private fun fileUrl(name: String): String = dirUrl + URLEncoder.encode(name, "UTF-8").replace("+", "%20")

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
                        val isBackup = (fileName.startsWith(BackupPayload.DEFAULT_FILE_PREFIX) ||
                            fileName.startsWith(BackupPayload.LEGACY_FILE_PREFIX)) &&
                            fileName.endsWith(BackupPayload.FILE_EXT)
                        if (isBackup) {
                            out += BackupFileMeta(fileName, length, modified)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return BackupFileMeta.sortNewestFirst(out)
    }

    private fun parseHttpDate(raw: String): Long = runCatching {
        SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).parse(raw.trim())?.time ?: 0L
    }.getOrDefault(0L)

    private companion object {
        const val REMOTE_DIR = "rzplan-yh"

        const val PROPFIND_BODY =
            """<?xml version="1.0" encoding="utf-8"?>
<d:propfind xmlns:d="DAV:"><d:prop><d:getcontentlength/><d:getlastmodified/><d:resourcetype/></d:prop></d:propfind>"""
    }
}