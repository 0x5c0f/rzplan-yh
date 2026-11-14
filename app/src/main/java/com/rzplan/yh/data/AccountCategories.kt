package com.rzplan.yh.data

/** 记账分类常量：key 存库，label 显示，icon 用 Material Icon 名 */
object AccountCategories {
    const val TYPE_EXPENSE = "expense"
    const val TYPE_INCOME = "income"
    const val TYPE_OTHER = "other"

    data class Category(val key: String, val label: String)

    val expense: List<Category> = listOf(
        Category("transfer", "转账"),
        Category("consume", "消费"),
        Category("food", "餐饮"),
        Category("shopping", "购物"),
        Category("housing", "住房"),
        Category("transport", "交通"),
        Category("telecom", "通讯"),
        Category("fun", "娱乐"),
        Category("medical", "医疗"),
        Category("education", "教育"),
        Category("redpacket", "红包"),
        Category("travel", "旅行"),
        Category("invest", "投资"),
        Category("lend", "借出"),
        Category("repay_debt", "还债"),
        Category("beauty", "美容"),
        Category("kids", "亲子"),
        Category("social", "人情社交"),
        Category("pet", "宠物"),
        Category("other", "其他"),
        Category("payfor", "代付"),
    )

    val income: List<Category> = listOf(
        Category("transfer", "转账"),
        Category("salary", "薪资"),
        Category("finance", "理财"),
        Category("redpacket", "红包"),
        Category("borrow", "借入"),
        Category("collect_debt", "收债"),
        Category("refund", "退款"),
        Category("other", "其他"),
    )

    val other: List<Category> = listOf(
        Category("repay", "还款"),
        Category("recharge", "充值"),
        Category("withdraw", "提现"),
        Category("payfor", "代付"),
    )

    fun byType(type: String): List<Category> = when (type) {
        TYPE_EXPENSE -> expense
        TYPE_INCOME -> income
        TYPE_OTHER -> other
        else -> expense
    }

    fun labelOf(type: String, key: String): String =
        byType(type).find { it.key == key }?.label ?: key
}
