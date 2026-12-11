package com.rzplan.yh.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rzplan.yh.data.AppDatabase
import com.rzplan.yh.data.weather.WeatherInfo
import com.rzplan.yh.data.weather.WeatherInfoJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * 工作台首页的摘要数据。
 *
 * 只读：天气取「默认地点 + 该地点最近一次缓存」，账单取「本月合计」，
 * 不发起网络请求、不写库——首页不承担刷新职责，点进模块才刷新。
 */
class WorkspaceViewModel(app: Application) : AndroidViewModel(app) {

    data class WeatherBrief(
        val place: String,
        val tempC: Int,
        val condition: String,
        val humidity: Int?,
        val wind: String?,
        val fromCache: Boolean
    )

    data class MoneyBrief(
        val expenseFen: Long = 0,
        val incomeFen: Long = 0,
        val count: Int = 0
    )

    private val db = AppDatabase.getInstance(app)

    private val _weather = MutableStateFlow<WeatherBrief?>(null)
    val weather: StateFlow<WeatherBrief?> = _weather.asStateFlow()

    /** 本月 1 号 00:00 ~ 下月 1 号 00:00，与记账模块的口径一致 */
    private fun monthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return start to cal.timeInMillis
    }

    val money: StateFlow<MoneyBrief> = run {
        val (start, end) = monthRange()
        db.entryDao().inRange(start, end)
            .map { list ->
                MoneyBrief(
                    expenseFen = list.filter { it.type == "expense" }.sumOf { it.amountFen },
                    incomeFen = list.filter { it.type == "income" }.sumOf { it.amountFen },
                    count = list.size
                )
            }
            .flowOn(Dispatchers.IO)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MoneyBrief())
    }

    init {
        refreshWeather()
    }

    /** 首页每次回到前台都调一次，拿最新缓存，不联网 */
    fun refreshWeather() {
        viewModelScope.launch {
            val brief = withContext(Dispatchers.IO) {
                runCatching {
                    val locations = db.locationDao().allOnce()
                    if (locations.isEmpty()) return@runCatching null
                    val loc = locations.firstOrNull { it.isDefault } ?: locations.first()
                    val cached = db.weatherCacheDao().get(loc.id.toString()) ?: return@runCatching null
                    val info: WeatherInfo = WeatherInfoJson.fromJson(cached.payload) ?: return@runCatching null
                    WeatherBrief(
                        place = loc.name,
                        tempC = info.tempC.toInt(),
                        condition = info.condition,
                        humidity = info.humidity,
                        wind = listOfNotNull(info.windDir, info.windScale?.let { "$it 级" })
                            .joinToString(" ")
                            .ifBlank { null },
                        fromCache = true
                    )
                }.getOrNull()
            }
            _weather.value = brief
        }
    }
}