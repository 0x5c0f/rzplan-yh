package com.rzplan.yh.ui.screen

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.rzplan.yh.data.LocationEntity
import com.rzplan.yh.data.weather.PlaceCandidate
import com.rzplan.yh.data.weather.WeatherProviderFactory
import com.rzplan.yh.ui.WeatherViewModel
import com.rzplan.yh.ui.theme.BlueLight
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary

@Composable
fun LocationScreen(
    viewModel: WeatherViewModel,
    onSelectLocation: (LocationEntity) -> Unit = {}
) {
    val locations by viewModel.locations.collectAsState()
    val currentId by viewModel.currentLocationId.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LocationEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("我的地点", style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.padding(end = 4.dp))
                Text("添加")
            }
        }
        Spacer(Modifier.height(8.dp))

        if (locations.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("暂无地点", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(locations, key = { it.id }) { loc ->
                    LocationCard(
                        location = loc,
                        isCurrent = loc.id == currentId,
                        onClick = {
                            viewModel.setDefault(loc)
                            onSelectLocation(loc)
                        },
                        onEdit = { editing = loc },
                        onDelete = { viewModel.deleteLocation(loc) }
                    )
                }
            }
        }
    }

    if (showAdd) {
        SearchAddLocationDialog(viewModel = viewModel, onDismiss = { showAdd = false })
    }

    val target = editing
    if (target != null) {
        EditLocationDialog(
            location = target,
            onSave = { updated -> viewModel.updateLocation(updated); editing = null },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun LocationCard(
    location: LocationEntity,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = if (isCurrent) BlueLight else Surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = if (isCurrent) BorderStroke(1.5.dp, BluePrimary) else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(location.name, style = MaterialTheme.typography.titleMedium)
                    if (isCurrent) {
                        Spacer(Modifier.padding(end = 6.dp))
                        Text("当前", style = MaterialTheme.typography.bodySmall, color = BluePrimary)
                    }
                }
                Spacer(Modifier.height(2.dp))
                val coord = listOfNotNull(
                    location.cityKeyword.ifBlank { null },
                    if (location.lat != null && location.lng != null) {
                        "%.2f,%.2f".format(location.lat, location.lng)
                    } else null
                ).joinToString(" · ")
                Text(coord.ifBlank { "未填写城市/经纬度" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (!isCurrent) {
                Text("查看", style = MaterialTheme.typography.bodySmall, color = BluePrimary)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "编辑", tint = TextSecondary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "删除", tint = TextSecondary)
            }
        }
    }
}

/** 添加地点：选择数据源 + 联调数据源搜索选择（首选），底部折叠手动输入兜底 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SearchAddLocationDialog(
    viewModel: WeatherViewModel,
    onDismiss: () -> Unit
) {
    val candidates by viewModel.candidates.collectAsState()
    val searching by viewModel.searching.collectAsState()
    val searchMessage by viewModel.searchMessage.collectAsState()

    var keyword by remember { mutableStateOf("") }
    // 该地点独立数据源：免费（县级参考）或和风（需经纬度+Key，精确村镇）
    var addSource by remember { mutableStateOf("free") }
    val context = LocalContext.current

    // 打开时清空上一次搜索结果
    LaunchedEffect(Unit) { viewModel.clearSearch() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加地点") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 数据源：标签单独一行，两个数据源选项并排（避免换行错位）
                Text("数据源：", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = addSource == "free",
                        onClick = { addSource = "free" },
                        label = { Text(WeatherProviderFactory.byId("free").displayName) }
                    )
                    FilterChip(
                        selected = addSource == "heweather",
                        onClick = { addSource = "heweather" },
                        label = { Text(WeatherProviderFactory.byId("heweather").displayName) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (addSource == "heweather")
                        "和风按经纬度查询，请用定位或手动输入经纬度"
                    else "按地名搜索（县级参考天气）",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))

                if (addSource == "free") {
                    // 免费源：只提供区域搜索 + 手动地名（无经纬度、无定位）
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = keyword,
                            onValueChange = { keyword = it },
                            label = { Text("城市/区县/村镇名") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { viewModel.searchLocations(keyword, "free") }) {
                            Icon(Icons.Default.Search, contentDescription = "搜索", tint = BluePrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    when {
                        searching -> Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center
                        ) { CircularProgressIndicator(color = BluePrimary) }

                        candidates.isNotEmpty() -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().height(200.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                itemsIndexed(candidates, key = { index, _ -> index }) { _, c ->
                                    CandidateRow(c) {
                                        viewModel.addFromCandidate(c, "free")
                                        onDismiss()
                                    }
                                }
                            }
                        }

                        else -> {
                            searchMessage?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                } else {
                    // 和风源：只提供定位 / 手动经纬度（无区域搜索），名称可空默认当前位置
                    ManualForm(showCoord = true) { name, city, lat, lng ->
                        viewModel.addLocation(
                            name.ifBlank { "当前位置" },
                            name,
                            lat,
                            lng,
                            "heweather"
                        )
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditLocationDialog(
    location: LocationEntity,
    onSave: (LocationEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(location.name) }
    var city by remember { mutableStateOf(location.cityKeyword) }
    var latText by remember {
        mutableStateOf(location.lat?.let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() } ?: "")
    }
    var lngText by remember {
        mutableStateOf(location.lng?.let { if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString() } ?: "")
    }
    var editSource by remember { mutableStateOf(location.source) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑地点") },
        text = {
            Column {
                // 数据源：标签单独一行，两个数据源选项并排（避免换行错位）
                Text("数据源：", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = editSource == "free",
                        onClick = { editSource = "free" },
                        label = { Text(WeatherProviderFactory.byId("free").displayName) }
                    )
                    FilterChip(
                        selected = editSource == "heweather",
                        onClick = { editSource = "heweather" },
                        label = { Text(WeatherProviderFactory.byId("heweather").displayName) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (editSource == "heweather")
                        "和风需经纬度与 Key；无经纬度或未配 Key 时将回退免费源"
                    else "中国天气网按邻近县城参考",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                // 别名（显示名）
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称（如：爷爷家）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (editSource == "heweather") {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it },
                            label = { Text("纬度") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lngText,
                            onValueChange = { lngText = it },
                            label = { Text("经度") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    CurrentLocationButton(onLocated = { lat, lng ->
                        latText = fmtCoord(lat)
                        lngText = fmtCoord(lng)
                    })
                    Spacer(Modifier.height(4.dp))
                    Text("和风按经纬度查询，配 Key 后显示精确村镇天气", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                } else {
                    // 免费源：地区（查询用），无经纬度
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("地区/地名（免费源查询用）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        location.copy(
                            name = name.trim().ifBlank { location.name },
                            cityKeyword = city.trim().ifBlank { location.cityKeyword },
                            lat = if (editSource == "heweather") latText.trim().toDoubleOrNull() else null,
                            lng = if (editSource == "heweather") lngText.trim().toDoubleOrNull() else null,
                            source = editSource
                        )
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun CandidateRow(candidate: PlaceCandidate, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(candidate.name, style = MaterialTheme.typography.titleSmall)
                val sub = listOfNotNull(
                    candidate.province,
                    candidate.city,
                    candidate.levelLabel
                ).joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
            if (candidate.source == "heweather") {
                Text("精确", style = MaterialTheme.typography.bodySmall, color = BluePrimary)
            } else {
                Text("县城", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun ManualForm(
    showCoord: Boolean,
    onAdd: (name: String, city: String, lat: Double?, lng: Double?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }

    Column {
        // 名称（可空，定位无地名时默认"当前位置"）
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("名称（可空）") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (showCoord) {
            // 和风：经纬度 + 定位
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("纬度") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lngText,
                    onValueChange = { lngText = it },
                    label = { Text("经度") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            CurrentLocationButton(onLocated = { lat, lng ->
                latText = fmtCoord(lat)
                lngText = fmtCoord(lng)
            })
        } else {
            // 免费源：地区（查询用），无经纬度
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("地区/地名（免费源查询用）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                onAdd(
                    name.trim(),
                    city.trim(),
                    if (showCoord) latText.trim().toDoubleOrNull() else null,
                    if (showCoord) lngText.trim().toDoubleOrNull() else null
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("添加") }
    }
}

/** 坐标显示：整数坐标去小数点（如 30.0 → 30） */
private fun fmtCoord(v: Double): String =
    if (v == v.toInt().toDouble()) v.toInt().toString() else v.toString()

/** 取最近一次已知定位（GPS 优先、网络兜底；不依赖 GMS，国产机型可用） */
private fun lastKnownLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    var best: Location? = null
    for (p in providers) {
        try {
            val l = lm.getLastKnownLocation(p) ?: continue
            if (best == null || l.time > best.time) best = l
        } catch (_: Exception) { }
    }
    return best
}

/** 一键获取当前位置并回填经纬度（避免用户手动查坐标） */
@Composable
private fun CurrentLocationButton(onLocated: (lat: Double, lng: Double) -> Unit) {
    val context = LocalContext.current
    val currentOnLocated by rememberUpdatedState(onLocated)

    fun fill() {
        val loc = lastKnownLocation(context)
        if (loc != null) {
            currentOnLocated(loc.latitude, loc.longitude)
        } else {
            Toast.makeText(context, "未能获取当前位置，请确认已开启定位", Toast.LENGTH_SHORT).show()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) fill()
        else Toast.makeText(context, "需要定位权限才能获取当前位置", Toast.LENGTH_SHORT).show()
    }

    OutlinedButton(
        onClick = {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (fine || coarse) fill()
            else launcher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("使用当前位置") }
}
