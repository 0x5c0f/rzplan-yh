package com.rzplan.yh.data.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 轻量 HTTP 客户端：天气接口均为简单 GET+JSON。
 * 内置简单 CookieJar：中国天气网免费接口需要先访问主页种 cookie 才能通过反爬。
 */
object HttpClient {

    /** 极简内存 CookieJar：仅针对 weather.com.cn 域，种到的 cookie 全局共享（跨 www/toy1 子域） */
    private object MemCookieJar : CookieJar {
        private var cookies: List<Cookie> = emptyList()
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (url.host.endsWith("weather.com.cn")) this.cookies = cookies
        }
        override fun loadForRequest(url: HttpUrl): List<Cookie> = cookies
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .cookieJar(MemCookieJar)
        .build()

    suspend fun get(url: String, referer: String? = null): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (YhWeather/0.2)")
        if (referer != null) builder.header("Referer", referer)
        client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body?.string() ?: throw IOException("空响应")
        }
    }
}
