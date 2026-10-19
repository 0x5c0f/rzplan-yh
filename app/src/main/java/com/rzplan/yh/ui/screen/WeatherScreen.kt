package com.rzplan.yh.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.data.weather.WeatherResult
import com.rzplan.yh.ui.WeatherViewModel
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherScreen(
    viewModel: WeatherViewModel,
    onNavigateToLocations: () -> Unit
) {
    val locations by viewModel.locations.collectAsState()
    val currentId by viewModel.currentLocationId.collectAsState()
    val weather by viewModel.currentWeather.collectAsState()
    val loading by viewModel.loading.collectAsState()

    val currentLocation = locations.firstOrNull { it.id == currentId }

    if (currentLocation == null) {
        // 空态
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.AddLocationAlt, contentDescription = null, tint = BluePrimary, modifier = Modifier.height(56.dp))
            Spacer(Modifier.height(16.dp))
            Text("还没有天气地点", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "添加老家、亲戚家等农村地点，查看该点天气",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(Modifier.height(24.dp))
            TextButton(onClick = onNavigateToLocations) {
                Icon(Icons.Default.AddLocationAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("去添加地点")
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 顶部：地点名 + 刷新
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(currentLocation.name, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        currentLocation.cityKeyword.ifBlank { "未填写城市/区县" },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (!loading) {
                    IconButton(onClick = { viewModel.refreshWeather() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新", tint = BluePrimary)
                    }
                }
            }
        }

        // 天气主体
        when (val w = weather) {
            null -> if (loading) {
                item { Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = BluePrimary) } }
            }
            is WeatherResult.Error -> item {
                ErrorCard(w.message) { viewModel.refreshWeather() }
            }
            is WeatherResult.Success -> {
                item { RealtimeCard(w.info) }
                if (w.info.hourly.isNotEmpty()) {
                    item { HourlyCard(w.info.hourly, w.info.minuteSummary) }
                }
                if (w.info.daily.isNotEmpty()) {
                    item {
                        Text(
                            if (w.info.dailyDays != null) "未来预报 · ${w.info.dailyDays}天" else "未来预报",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(w.info.daily) { DailyRow(it) }
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface)
    ) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD9730D))
            Spacer(Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onRetry) { Text("重试") }
        }
    }
}

/** 逐小时预报详情（点击展开），回答「几点有雨」 */
@Composable
private fun HourlyCard(
    hourly: List<com.rzplan.yh.data.weather.HourlyForecast>,
    minuteSummary: String?
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = BluePrimary)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("逐小时预报（未来24小时）", style = MaterialTheme.typography.titleMedium)
                    minuteSummary?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = BluePrimary)
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = TextSecondary
                )
            }
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                hourly.forEach { h -> HourlyRow(h) }
            }
        }
    }
}

@Composable
private fun HourlyRow(h: com.rzplan.yh.data.weather.HourlyForecast) {
    val rainy = h.condition.contains("雨") || (h.pop ?: 0) >= 40
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (h.dayLabel != null) "${h.dayLabel} ${h.time}" else h.time,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(if (h.dayLabel != null) 92.dp else 56.dp)
        )
        Icon(
            conditionIcon(h.condition),
            contentDescription = null,
            tint = if (rainy) Color(0xFF2E6BFF) else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            h.condition,
            style = MaterialTheme.typography.bodyMedium,
            color = if (rainy) Color(0xFF2E6BFF) else Color.Unspecified,
            fontWeight = if (rainy) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Text("${h.tempC.toInt()}°", style = MaterialTheme.typography.bodyMedium)
        if (h.pop != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                "降水概率${h.pop}%",
                style = MaterialTheme.typography.bodySmall,
                color = if (rainy) BluePrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun RealtimeCard(info: com.rzplan.yh.data.weather.WeatherInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // 数据源 + 精度（蓝色小胶囊）
            Row(
                modifier = Modifier.background(BlueLight, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${info.source} · ${info.accuracy}", style = MaterialTheme.typography.bodySmall, color = BluePrimary)
            }
            if (info.fromCache) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "离线缓存 · 上次更新 ${timeHM(info.updatedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD9730D)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "${info.tempC.toInt()}°",
                fontSize = 76.sp,
                fontWeight = FontWeight.Light,
                color = Color(0xFF1F2329)
            )
            Text(info.condition, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                info.humidity?.let { h ->
                    MetaItem(
                        "湿度",
                        "$h%",
                        trailingIcon = if (h >= 98) {
                            {
                                Icon(
                                    Icons.Default.WaterDrop,
                                    contentDescription = "空气近饱和",
                                    tint = BluePrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null
                    )
                }
                info.windDir?.let { MetaItem("风向", it) }
                info.windScale?.let { MetaItem("风力", it) }
            }
        }
    }
}

@Composable
private fun MetaItem(
    label: String,
    value: String,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(2.dp))
        if (trailingIcon != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(2.dp))
                trailingIcon()
            }
        } else {
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun DailyRow(d: com.rzplan.yh.data.weather.DailyForecast) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(shortDate(d.date), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(80.dp))
        Icon(
            conditionIcon(d.dayCondition),
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(d.dayCondition, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("${d.tempMinC.toInt()}°", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(" / ${d.tempMaxC.toInt()}°", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

/** 天气状况 → 图标映射（按关键词匹配，兼容和风/免费源中文文案） */
private fun conditionIcon(condition: String): ImageVector = when {
    condition.contains("雷") -> Icons.Filled.Thunderstorm
    condition.contains("雪") -> Icons.Filled.AcUnit
    condition.contains("雨") -> Icons.Filled.WaterDrop
    condition.contains("晴") -> Icons.Filled.WbSunny
    condition.contains("雾") -> Icons.Filled.BlurOn
    condition.contains("风") -> Icons.Filled.Air
    condition.contains("阴") || condition.contains("云") -> Icons.Filled.Cloud
    else -> Icons.Filled.Cloud
}

private fun shortDate(date: String): String {
    if (date.length < 10) return date
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date)
        parsed?.let { SimpleDateFormat("MM-dd", Locale.getDefault()).format(it) } ?: date
    } catch (_: Exception) { date }
}

private fun timeHM(ts: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
