package com.rzplan.yh.data

/**
 * 记账分类常量：两级结构。
 * 一级为大类型（key 存 entry.category），二级为子类型（key 存 entry.subCategory）。
 * children 为空表示只有一级。
 */
object AccountCategories {
    const val TYPE_EXPENSE = "expense"
    const val TYPE_INCOME = "income"
    const val TYPE_OTHER = "other"

    data class Category(
        val key: String,
        val label: String,
        val children: List<Category> = emptyList()
    )

    val expense: List<Category> = listOf(
        Category("transfer", "转账"),
        Category("consume", "消费", listOf(
            Category("daily", "日用百货"),
            Category("digital", "数码电器"),
            Category("clothes", "服饰鞋包"),
            Category("beauty_skin", "美妆护肤")
        )),
        Category("food", "餐饮", listOf(
            Category("grain_oil", "粮油调味"),
            Category("drink", "咖啡奶茶"),
            Category("tobacco_tea", "烟酒茶叶"),
            Category("snack", "零食水果"),
            Category("meal", "早中晚餐")
        )),
        Category("shopping", "购物", listOf(
            Category("online", "网购"),
            Category("market", "超市"),
            Category("market_shop", "菜市场")
        )),
        Category("housing", "住房", listOf(
            Category("rent", "房租"),
            Category("mortgage", "房贷"),
            Category("utility", "水电燃气"),
            Category("property", "物业")
        )),
        Category("transport", "交通", listOf(
            Category("bus", "公交地铁"),
            Category("taxi", "打车"),
            Category("fuel", "加油"),
            Category("parking", "停车"),
            Category("repair", "维修保养")
        )),
        Category("telecom", "通讯", listOf(
            Category("phone_fee", "话费"),
            Category("broadband", "宽带"),
            Category("data", "流量")
        )),
        Category("fun", "娱乐", listOf(
            Category("movie", "电影演出"),
            Category("game", "游戏"),
            Category("vip", "会员订阅"),
            Category("sport", "运动健身")
        )),
        Category("medical", "医疗", listOf(
            Category("clinic", "门诊"),
            Category("medicine", "药品"),
            Category("hospital", "住院"),
            Category("checkup", "体检")
        )),
        Category("education", "教育", listOf(
            Category("tuition", "学费"),
            Category("book", "书籍"),
            Category("training", "培训"),
            Category("stationery", "文具")
        )),
        Category("redpacket", "红包", listOf(
            Category("send", "发红包"),
            Category("receive", "收红包")
        )),
        Category("travel", "旅行", listOf(
            Category("trip_transport", "交通"),
            Category("hotel", "住宿"),
            Category("ticket", "门票")
        )),
        Category("invest", "投资", listOf(
            Category("fund", "股票基金"),
            Category("finance", "理财"),
            Category("insurance", "保险")
        )),
        Category("lend", "借出", listOf(Category("lend_person", "借给亲友"))),
        Category("repay_debt", "还债", listOf(
            Category("credit_card", "还信用卡"),
            Category("huabei", "还花呗"),
            Category("loan", "还贷款")
        )),
        Category("beauty", "美容", listOf(
            Category("haircut", "理发"),
            Category("skin_care", "护肤"),
            Category("manicure", "美甲")
        )),
        Category("kids", "亲子", listOf(
            Category("diaper", "奶粉尿布"),
            Category("toy", "玩具"),
            Category("kids_tuition", "学费"),
            Category("kids_medical", "医疗")
        )),
        Category("social", "人情社交", listOf(
            Category("treat", "请客"),
            Category("gift", "送礼"),
            Category("gift_money", "份子钱")
        )),
        Category("pet", "宠物", listOf(
            Category("pet_food", "宠物食品"),
            Category("pet_medical", "医疗"),
            Category("pet_supply", "用品")
        )),
        Category("other", "其他"),
        Category("payfor", "代付")
    )

    val income: List<Category> = listOf(
        Category("transfer", "转账"),
        Category("salary", "薪资", listOf(
            Category("wage", "工资"),
            Category("bonus", "奖金"),
            Category("subsidy", "补贴")
        )),
        Category("finance", "理财", listOf(
            Category("interest", "利息"),
            Category("dividend", "分红"),
            Category("fund_income", "基金收益")
        )),
        Category("redpacket", "红包", listOf(Category("receive", "收红包"))),
        Category("borrow", "借入"),
        Category("collect_debt", "收债"),
        Category("refund", "退款"),
        Category("other", "其他")
    )

    val other: List<Category> = listOf(
        Category("repay", "还款"),
        Category("recharge", "充值"),
        Category("withdraw", "提现"),
        Category("payfor", "代付")
    )

    fun byType(type: String): List<Category> = when (type) {
        TYPE_EXPENSE -> expense
        TYPE_INCOME -> income
        TYPE_OTHER -> other
        else -> expense
    }

    fun find(type: String, key: String): Category? = byType(type).find { it.key == key }

    /** 一级 + 二级拼接，如「餐饮·早中晚餐」 */
    fun labelOf(type: String, key: String, subKey: String? = null): String {
        val parent = find(type, key) ?: return key
        if (subKey.isNullOrBlank()) return parent.label
        val child = parent.children.find { it.key == subKey }
        return if (child == null) parent.label else "${parent.label}·${child.label}"
    }

    /** 大类型下有无子分类 */
    fun hasChildren(type: String, key: String): Boolean =
        find(type, key)?.children?.isNotEmpty() == true
}
