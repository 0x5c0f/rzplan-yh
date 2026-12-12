@file:OptIn(ExperimentalLayoutApi::class)

package com.rzplan.yh.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rzplan.yh.data.weather.WeatherProvider
import com.rzplan.yh.ui.WeatherViewModel
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Divider
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun WeatherSettingsScreen(viewModel: WeatherViewModel) {
    val context = LocalContext.current
    val key by viewModel.heweatherKey.collectAsState()
    val host by viewModel.heweatherHost.collectAsState()
    var keyInput by remember { mutableStateOf(key) }
    var hostInput by remember { mutableStateOf(host) }
    var expandedHe by remember { mutableStateOf(false) }
    val fontScale by viewModel.fontScale.collectAsState()
    val providers = viewModel.providers

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 一盒品牌定位区
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(BluePrimary, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("一", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("一盒 · 天气设置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text("归零计划 · 一盒 · 天气模块", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Spacer(Modifier.height(20.dp))

        Text("数据源", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "多个数据源同时启用，App 自动择优：无经纬度的地点用免费县城，有经纬度且已配置和风则用精确村镇",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(Modifier.height(16.dp))

        providers.forEach { provider ->
            val status = if (provider.requiresKey) {
                if (key.isNotBlank() && host.isNotBlank()) ConfigStatus.Configured else ConfigStatus.NotConfigured
            } else {
                ConfigStatus.None
            }
            if (provider.requiresKey) {
                HeProviderCard(
                    provider = provider,
                    status = status,
                    expanded = expandedHe,
                    onToggle = { expandedHe = !expandedHe },
                    keyInput = keyInput,
                    onKeyChange = { keyInput = it },
                    hostInput = hostInput,
                    onHostChange = { hostInput = it },
                    onSave = {
                        viewModel.setHeWeatherKey(keyInput)
                        viewModel.setHeWeatherHost(hostInput)
                        viewModel.refreshWeather()
                        Toast.makeText(context, "已保存", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                FreeProviderCard(provider = provider)
            }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(20.dp))

        Text("天气显示", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text("关爱版：放大天气模块字体，提升老年用户阅读体验；仅影响天气功能，不影响一盒其他功能", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("字体大小", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text("横向拖动滑块调整天气模块字号（100%~160%）", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("A", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.width(12.dp))
                    FontScaleSlider(
                        value = fontScale.coerceIn(1f, 1.6f),
                        onValueChange = { viewModel.setFontScalePreview(it) },
                        onValueChangeFinished = { viewModel.setFontScale(fontScale.coerceIn(1f, 1.6f)) },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("A", style = MaterialTheme.typography.titleLarge, color = TextSecondary)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${(fontScale.coerceIn(1f, 1.6f) * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

/** 完全自绘的字体大小滑块：轨道 + 圆点间距完全可控，杜绝系统滑块的白缝问题 */
@Composable
private fun FontScaleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // pointerInput(Unit) 只跑一次，会把首次组合的 lambda 永久捕获；
    // 这样松手时执行的是旧回调，把拖动前的字号又写了回去（表现为「松手回弹」）。
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    val range = 1f..1.6f
    val progress = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    var boxWidthPx by remember { mutableStateOf(0f) }
    val density = LocalDensity.current
    val thumbSize = 22.dp
    val thumbPx = with(density) { thumbSize.toPx() }
    val trackHeight = 6.dp

    Box(
        modifier = modifier
            .height(40.dp)
            .onSizeChanged { boxWidthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                fun fracToValue(x: Float, w: Float): Float {
                    if (w <= 0f) return range.start
                    val f = (x / w).coerceIn(0f, 1f)
                    return range.start + f * (range.endInclusive - range.start)
                }
                detectDragGestures(
                    onDragStart = { offset ->
                        currentOnChange(fracToValue(offset.x, size.width.toFloat()))
                    },
                    onDragEnd = { currentOnFinished() },
                    onDrag = { change, _ ->
                        change.consume()
                        currentOnChange(fracToValue(change.position.x, size.width.toFloat()))
                    }
                )
            }
    ) {
        // 轨道背景
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(Divider)
        )
        // 已滑过轨道
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(progress)
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(BluePrimary)
        )
        // 圆点 thumb（紧贴轨道中心，无间隙）
        val thumbOffset = with(density) { ((boxWidthPx - thumbPx) * progress).toDp() }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(BluePrimary)
        )
    }
}

/** 免费源信息卡：无需任何配置 */
@Composable
private fun FreeProviderCard(provider: WeatherProvider) {    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(provider.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(provider.accuracyLabel, style = MaterialTheme.typography.bodySmall, color = BluePrimary)
                }
                Spacer(Modifier.height(2.dp))
                Text(provider.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Spacer(Modifier.width(10.dp))
            Text("开箱即用", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

/** 和风信息卡：状态徽标 + 「配置」展开 Key/Host */
@Composable
private fun HeProviderCard(
    provider: WeatherProvider,
    status: ConfigStatus,
    expanded: Boolean,
    onToggle: () -> Unit,
    keyInput: String,
    onKeyChange: (String) -> Unit,
    hostInput: String,
    onHostChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (expanded) BlueLight else Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(provider.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(provider.accuracyLabel, style = MaterialTheme.typography.bodySmall, color = BluePrimary)
                        if (status != ConfigStatus.None) {
                            Text(
                                if (status == ConfigStatus.Configured) "已配置" else "未配置",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (status == ConfigStatus.Configured) Color(0xFF0A9B2F) else Color(0xFFD9730D),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(provider.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                TextButton(onClick = onToggle) {
                    Text(if (expanded) "收起配置" else "配置")
                }
            }

            if (expanded) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = onKeyChange,
                    label = { Text("和风天气 API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = onHostChange,
                    label = { Text("和风专属 API Host") },
                    placeholder = { Text("如 abc.xyz.qweatherapi.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "和风 2025 起为每个开发者分配专属 Host，须在「控制台-设置」查看并填入（形如 xxx.qweatherapi.com），否则报 Invalid Host 403",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("保存 Key 与 Host") }
                Spacer(Modifier.height(16.dp))

                Text("获取 Key 与 Host 方式", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Surface)
                ) {
                    Text(
                        "前往和风天气开发者服务（dev.qweather.com）注册，在「控制台-设置」查看 API Key 和专属 API Host。2025 年起和风为每个开发者分配独立专属 Host（形如 xxx.qweatherapi.com），必须与 Key 一起填入。免费额度可满足个人使用，填好后地点按精确经纬度返回农村点天气。",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

/** 数据源配置状态：None=无需配置（免费源）；NotConfigured=需 Key 但尚未配置；Configured=已配置 */
private enum class ConfigStatus { None, NotConfigured, Configured }
