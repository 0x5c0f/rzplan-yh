package com.rzplan.yh.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 首页功能模块注册表：工作台、首页布局页、模块库抽屉都从这里取数据，
 * 新增模块只改这一处，不必在多处复制 id 与文案。
 */
data class AppModule(
    val id: String,
    val name: String,
    val subtitle: String,
    val icon: ImageVector,
    /** false = 尚未上线，只在模块库里露一行「规划中」，不参与开关与排序 */
    val available: Boolean = true
)

object ModuleRegistry {
    val weather = AppModule("weather", "天气", "查看老家、农村地点的天气", Icons.Default.Cloud)
    val account = AppModule("account", "记账", "记录收支，看清钱花在哪", Icons.Default.AccountBalanceWallet)
    val ocr = AppModule("ocr", "识图记账", "拍小票自动生成账单", Icons.Default.DocumentScanner, available = false)

    /** 可开关、可排序的模块（默认顺序） */
    val available: List<AppModule> = listOf(weather, account)

    /** 全部模块，含规划中的，仅用于模块库展示 */
    val all: List<AppModule> = listOf(weather, account, ocr)

    fun byId(id: String): AppModule? = all.firstOrNull { it.id == id }

    /** 把持久化的顺序洗成合法顺序：丢掉未知 id、补齐新增模块 */
    fun sanitizeOrder(stored: List<String>): List<String> {
        val known = available.map { it.id }
        val cleaned = stored.filter { known.contains(it) }.distinct().toMutableList()
        known.forEach { if (!cleaned.contains(it)) cleaned.add(it) }
        return cleaned
    }

    fun sanitizeHidden(stored: Set<String>): Set<String> {
        val known = available.map { it.id }.toSet()
        return stored.filter { known.contains(it) }.toSet()
    }
}