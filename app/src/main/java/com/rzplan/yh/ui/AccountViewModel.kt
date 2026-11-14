package com.rzplan.yh.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rzplan.yh.data.AccountCategories
import com.rzplan.yh.data.AppDatabase
import com.rzplan.yh.data.EntryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class AccountViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).entryDao()

    val allEntries = dao.all().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    /**
     * 正在编辑的记录。非空时「记一笔」页进入编辑模式。
     * 用状态传递实体本身，避免导航参数与数据库二次查询。
     */
    var editingEntry by mutableStateOf<EntryEntity?>(null)
        private set

    fun startEdit(entry: EntryEntity) {
        editingEntry = entry
    }

    fun clearEdit() {
        editingEntry = null
    }

    fun saveEntry(
        type: String,
        amountFen: Long,
        category: String,
        subCategory: String?,
        note: String,
        dateTime: Long
    ) {
        viewModelScope.launch {
            dao.insert(
                EntryEntity(
                    type = type,
                    amountFen = amountFen,
                    category = category,
                    subCategory = subCategory,
                    note = note,
                    dateTime = dateTime
                )
            )
        }
    }

    suspend fun loadEntry(id: Long): EntryEntity? = dao.byId(id)

    fun deleteEntry(entry: EntryEntity) {
        viewModelScope.launch { dao.delete(entry) }
    }

    fun updateEntry(entry: EntryEntity) {
        viewModelScope.launch { dao.update(entry) }
    }

    /** 今日 00:00 ~ 次日 00:00 */
    fun todayRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return start to cal.timeInMillis
    }

    /** 本月 1 号 00:00 ~ 下月 1 号 00:00 */
    fun monthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        return start to cal.timeInMillis
    }

    fun categoryLabel(type: String, key: String, subKey: String? = null): String =
        AccountCategories.labelOf(type, key, subKey)
}
