package com.rzplan.yh.data

/**
 * 收支类型。库里存的就是这两个字符串，值不能改；这里只是把散落各处的字面量收成一个入口，
 * 免得某处写错一个字母就变成「既不是支出也不是收入」的孤儿数据。
 */
object EntryType {
    const val EXPENSE = AccountCategories.TYPE_EXPENSE
    const val INCOME = AccountCategories.TYPE_INCOME
}
