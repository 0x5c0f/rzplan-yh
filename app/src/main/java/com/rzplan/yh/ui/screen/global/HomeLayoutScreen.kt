package com.rzplan.yh.ui.screen.global

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rzplan.yh.ui.GlobalSettingsViewModel
import com.rzplan.yh.ui.ModuleRegistry
import com.rzplan.yh.ui.components.DragReorderColumn
import com.rzplan.yh.ui.components.Hb
import com.rzplan.yh.ui.components.HbCard
import com.rzplan.yh.ui.components.HbNavBar
import com.rzplan.yh.ui.components.HbRow
import com.rzplan.yh.ui.components.HbSwitch
import com.rzplan.yh.ui.components.HbTip

/**
 * 设置 → 首页布局：与工作台内联编辑完全独立的一页。
 * 改完点「完成」或返回都回到设置，不会跳回首页。
 */
@Composable
fun HomeLayoutScreen(
    viewModel: GlobalSettingsViewModel,
    onBack: () -> Unit
) {
    val modules by viewModel.layoutModules.collectAsState()
    val hidden by viewModel.hiddenModules.collectAsState()
    val orderIds = modules.map { it.id }

    Column(modifier = Modifier.fillMaxSize().background(Hb.Bg).statusBarsPadding().navigationBarsPadding()) {
        HbNavBar(title = "首页布局", onBack = onBack, actionText = "完成", onAction = onBack)

        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            HbTip("关掉只是不在首页出现，数据都还在。按住左侧 ⋮⋮ 可拖动调整顺序，改动立即生效。")

            HbCard {
                Column {
                    DragReorderColumn(
                        itemCount = modules.size,
                        onMove = { from, to -> viewModel.moveModule(orderIds, from, to) }
                    ) { index, handle ->
                        val m = modules[index]
                        val shown = !hidden.contains(m.id)
                        HbRow(
                            title = m.name,
                            subtitle = if (shown) "显示在首页" else "已从首页隐藏",
                            icon = {
                                Icon(
                                    m.icon,
                                    contentDescription = null,
                                    tint = Hb.Blue,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            iconDim = !shown,
                            divider = index != 0,
                            leading = {
                                Box(
                                    modifier = Modifier.width(16.dp).padding(end = 9.dp).height(20.dp).then(handle),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("⋮⋮", fontSize = 12.sp, color = Hb.Grip, letterSpacing = (-1).sp, lineHeight = 12.sp)
                                }
                            },
                            trailing = {
                                HbSwitch(checked = shown, onCheckedChange = { viewModel.setModuleVisible(m.id, it) })
                            }
                        )
                    }

                    // 规划中的模块：固定在最下方，不可开关不可拖
                    ModuleRegistry.all.filter { !it.available }.forEach { m ->
                        HbRow(
                            title = m.name,
                            subtitle = m.subtitle,
                            icon = {
                                Icon(m.icon, contentDescription = null, tint = Hb.Blue, modifier = Modifier.size(19.dp))
                            },
                            iconDim = true,
                            value = "规划中",
                            valueColor = Hb.Sub,
                            divider = true
                        )
                    }
                }
            }

            HbTip("这一页改完点「完成」回设置，不会跳回首页。")
        }
    }
}