package com.rzplan.yh.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rzplan.yh.data.AppDatabase
import com.rzplan.yh.data.LocationEntity
import com.rzplan.yh.data.SettingsStore
import com.rzplan.yh.data.WeatherCacheEntity
import com.rzplan.yh.data.weather.PlaceCandidate
import com.rzplan.yh.data.weather.WeatherInfoJson
import com.rzplan.yh.data.weather.WeatherProvider
import com.rzplan.yh.data.weather.WeatherProviderFactory
import com.rzplan.yh.data.weather.WeatherResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).locationDao()
    private val weatherCacheDao = AppDatabase.getInstance(application).weatherCacheDao()
    private val settings = SettingsStore(application)

    val locations: StateFlow<List<LocationEntity>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentLocationId = MutableStateFlow<Long?>(null)
    val currentLocationId: StateFlow<Long?> = _currentLocationId.asStateFlow()

    private val _currentWeather = MutableStateFlow<WeatherResult?>(null)
    val currentWeather: StateFlow<WeatherResult?> = _currentWeather.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _selectedProviderId = MutableStateFlow("free")
    val selectedProviderId: StateFlow<String> = _selectedProviderId.asStateFlow()

    private val _heweatherKey = MutableStateFlow("")
    val heweatherKey: StateFlow<String> = _heweatherKey.asStateFlow()

    private val _heweatherHost = MutableStateFlow("")
    val heweatherHost: StateFlow<String> = _heweatherHost.asStateFlow()

    private val _fontScale = MutableStateFlow(1f)
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    // 地点搜索（添加地点时联调数据源）
    private val _candidates = MutableStateFlow<List<PlaceCandidate>>(emptyList())
    val candidates: StateFlow<List<PlaceCandidate>> = _candidates.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private val _searchMessage = MutableStateFlow<String?>(null)
    val searchMessage: StateFlow<String?> = _searchMessage.asStateFlow()

    val providers: List<WeatherProvider> = WeatherProviderFactory.all

    init {
        viewModelScope.launch {
            _selectedProviderId.value = settings.selectedProviderId.first()
            _heweatherKey.value = settings.heweatherKey.first()
            _heweatherHost.value = settings.heweatherHost.first()
            _fontScale.value = settings.fontScale.first()
        }
        viewModelScope.launch {
            locations.collect { list ->
                if (list.isEmpty()) {
                    _currentLocationId.value = null
                    _currentWeather.value = null
                } else {
                    val current = _currentLocationId.value
                    if (current == null || list.none { it.id == current }) {
                        _currentLocationId.value = (list.firstOrNull { it.isDefault } ?: list.first()).id
                        refreshWeather()
                    }
                }
            }
        }
    }

    fun selectLocation(id: Long) {
        _currentLocationId.value = id
        refreshWeather()
    }

    fun refreshWeather() {
        val id = _currentLocationId.value ?: return
        val loc = locations.value.firstOrNull { it.id == id } ?: return
        loadWeather(loc)
    }

    /** 实际加载天气，不依赖异步的地点列表 Flow（避免添加后竞态）。
     *  每次查询前先实时同步最新的数据源/Key/Host（消除启动加载竞态，升级安装后无需手动点保存）；
     *  每个地点按自身 source 选源：source=="heweather" 且有经纬度+Key → 和风精确；
     *  否则（免费 / 和风缺经纬度或 Key）→ 免费源（县级参考） */
    private fun loadWeather(loc: LocationEntity) {
        val hasCoord = loc.lat != null && loc.lng != null
        viewModelScope.launch {
            syncSettingsToState()
            val useHe = loc.source == "heweather" && hasCoord && _heweatherKey.value.isNotBlank() && _heweatherHost.value.isNotBlank()
            val provider = if (useHe) WeatherProviderFactory.byId("heweather")
                else WeatherProviderFactory.byId("free")
            val key = if (provider.requiresKey) _heweatherKey.value else null
            _loading.value = true
            val result = provider.getWeather(loc, key)
            when (result) {
                is WeatherResult.Success -> {
                    // 成功：写本地缓存，供断网/失败时离线回退
                    try {
                        weatherCacheDao.upsert(
                            WeatherCacheEntity(
                                key = loc.id.toString(),
                                payload = WeatherInfoJson.toJson(result.info),
                                updatedAt = result.info.updatedAt
                            )
                        )
                    } catch (_: Exception) { }
                    _currentWeather.value = WeatherResult.Success(result.info.copy(fromCache = false))
                }
                is WeatherResult.Error -> {
                    // 失败：回退本地缓存（若有）
                    val cached = try { weatherCacheDao.get(loc.id.toString()) } catch (_: Exception) { null }
                    val cachedInfo = cached?.let { WeatherInfoJson.fromJson(it.payload) }
                    if (cachedInfo != null) {
                        _currentWeather.value = WeatherResult.Success(cachedInfo.copy(fromCache = true))
                    } else {
                        _currentWeather.value = result
                    }
                }
            }
            _loading.value = false
        }
    }

    /** 把用户配置的和风专属 Host 同步到 Provider（和风 2025 起需专属 Host） */
    private fun syncHeHost() {
        val he = WeatherProviderFactory.byId("heweather") as? com.rzplan.yh.data.weather.HeWeatherProvider
        he?.configuredHost = _heweatherHost.value.ifBlank { null }
    }

    /** 查询前实时读取持久化的数据源/Key/Host 到运行时 state，并同步 Host 到 Provider */
    private suspend fun syncSettingsToState() {
        _selectedProviderId.value = settings.selectedProviderId.first()
        _heweatherKey.value = settings.heweatherKey.first()
        _heweatherHost.value = settings.heweatherHost.first()
        syncHeHost()
    }

    /** 手动输入添加（兜底）：source 为该地点独立数据源 */
    fun addLocation(name: String, cityKeyword: String, lat: Double?, lng: Double?, source: String = "free") {
        val trimmedName = name.trim().ifBlank { cityKeyword.trim().ifBlank { "未命名地点" } }
        val isFirst = locations.value.isEmpty()
        val entity = LocationEntity(
            name = trimmedName,
            cityKeyword = cityKeyword.trim(),
            lat = lat,
            lng = lng,
            source = source,
            isDefault = isFirst
        )
        viewModelScope.launch {
            val newId = dao.insert(entity)
            _currentLocationId.value = newId
            loadWeather(entity.copy(id = newId))
        }
    }

    /** 按数据源搜索候选后添加（首选交互）；source 为该地点独立数据源 */
    fun addFromCandidate(candidate: PlaceCandidate, source: String = candidate.source) {
        if (source == "heweather" && (candidate.lat == null || candidate.lng == null)) {
            _searchMessage.value = "和风精确需要经纬度，请用「使用当前位置」或手动输入经纬度添加"
            return
        }
        val cityKeyword = if (source == "heweather") {
            listOfNotNull(candidate.city, candidate.name).joinToString(" ").ifBlank { candidate.name }
        } else {
            candidate.name
        }
        val isFirst = locations.value.isEmpty()
        val entity = LocationEntity(
            name = candidate.name,
            cityKeyword = cityKeyword,
            lat = candidate.lat,
            lng = candidate.lng,
            source = source,
            isDefault = isFirst
        )
        viewModelScope.launch {
            val newId = dao.insert(entity)
            _currentLocationId.value = newId
            loadWeather(entity.copy(id = newId))
        }
    }

    /** 地名搜索：source 指定数据源（"free" 免费县级 / "heweather" 和风精确）；
     *  传空串则自动选源（有 Key 用和风，无 Key 用免费）。每次搜索前清空上一次结果。 */
    fun searchLocations(keyword: String, source: String = "") {
        _candidates.value = emptyList()
        _searchMessage.value = null
        val kw = keyword.trim()
        if (kw.isEmpty()) return
        viewModelScope.launch {
            _searching.value = true
            syncSettingsToState()
            val provider = when (source) {
                "heweather" -> WeatherProviderFactory.byId("heweather")
                "free" -> WeatherProviderFactory.byId("free")
                else -> if (_heweatherKey.value.isNotBlank()) {
                    WeatherProviderFactory.byId("heweather")
                } else {
                    WeatherProviderFactory.byId("free")
                }
            }
            val key = if (provider.requiresKey) _heweatherKey.value else null
            val result = try {
                provider.search(kw, key)
            } catch (e: Exception) {
                _searchMessage.value = if (provider.requiresKey && _heweatherKey.value.isBlank()) {
                    "未配置和风 API Key，请先在设置页填写 Key 与专属 Host"
                } else {
                    "搜索失败：${e.message ?: "网络异常"}"
                }
                _searching.value = false
                return@launch
            }
            _candidates.value = result
            if (result.isEmpty()) {
                _searchMessage.value = if (provider.requiresKey) {
                    "精确源未找到匹配地点，试试更短的关键词"
                } else {
                    "未找到匹配地点，试试更短的关键词"
                }
            }
            _searching.value = false
        }
    }

    /** 清空搜索候选（打开添加对话框时调用） */
    fun clearSearch() {
        _candidates.value = emptyList()
        _searchMessage.value = null
    }

    /** 编辑已有地点（补录经纬度等） */
    fun updateLocation(location: LocationEntity) {
        viewModelScope.launch {
            dao.update(location)
            if (_currentLocationId.value == location.id) refreshWeather()
        }
    }

    fun deleteLocation(location: LocationEntity) {
        viewModelScope.launch { dao.delete(location) }
    }

    fun setDefault(location: LocationEntity) {
        viewModelScope.launch {
            dao.clearAllDefault()
            dao.setDefault(location.id)
            _currentLocationId.value = location.id
            refreshWeather()
        }
    }

    fun setProvider(id: String) {
        _selectedProviderId.value = id
        viewModelScope.launch { settings.setProvider(id) }
        refreshWeather()
    }

    fun setHeWeatherKey(key: String) {
        _heweatherKey.value = key.trim()
        viewModelScope.launch { settings.setHeWeatherKey(key) }
    }

    fun setHeWeatherHost(host: String) {
        _heweatherHost.value = host.trim()
        viewModelScope.launch { settings.setHeWeatherHost(host) }
    }

    /** 关爱版：设置全局字体缩放系数 */
    fun setFontScale(scale: Float) {
        _fontScale.value = scale
        viewModelScope.launch { settings.setFontScale(scale) }
    }

    /** 关爱版：拖动滑块时的实时预览（仅更新内存，松手后由 setFontScale 持久化） */
    fun setFontScalePreview(scale: Float) {
        _fontScale.value = scale
    }
}
