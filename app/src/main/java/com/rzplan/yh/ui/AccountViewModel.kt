package com.rzplan.yh.ui

import com.rzplan.yh.ui.util.DateRange
import android.app.Application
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

    fun deleteEntry(entry: EntryEntity) {
        viewModelScope.launch { dao.delete(entry) }
    }

    fun updateEntry(entry: EntryEntity) {
        viewModelScope.launch { dao.update(entry) }
    }

    /** 今日 00:00 ~ 次日 00:00（区间算法统一在 DateRange） */
    fun todayRange(): Pair<Long, Long> = DateRange.today()

    /** 本月 1 号 00:00 ~ 下月 1 号 00:00 */
    fun monthRange(): Pair<Long, Long> = DateRange.thisMonth()

    fun categoryLabel(type: String, key: String, subKey: String? = null): String =
        AccountCategories.labelOf(type, key, subKey)
}
