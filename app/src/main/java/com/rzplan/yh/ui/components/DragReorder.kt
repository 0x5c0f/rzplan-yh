package com.rzplan.yh.ui.components

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 通用的「按住手柄拖动排序」列容器。
 *
 * 只负责手势与位移，不管内容长什么样：调用方在 content 里把 [handle] 贴到拖动手柄上即可。
 * 拖动中被拖元素跟手移动，其余元素实时让位（180ms 缓动）；松手才回调 [onMove]，由上层落库。
 */
@Composable
fun DragReorderColumn(
    itemCount: Int,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = Dp.Unspecified,
    content: @Composable (index: Int, handle: Modifier) -> Unit
) {
    val density = LocalDensity.current
    val spacingPx = if (spacing == Dp.Unspecified) 0f else with(density) { spacing.toPx() }
    val heights = remember(itemCount) { mutableStateMapOf<Int, Int>() }

    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    // 拖动过程中实时的目标位置：让位动画与松手落位都以它为准
    var targetIndex by remember { mutableIntStateOf(-1) }

    val dragHeight = if (draggingIndex >= 0) (heights[draggingIndex] ?: 0).toFloat() else 0f
    val slot = dragHeight + spacingPx

    Column(modifier = modifier) {
        for (index in 0 until itemCount) {
            val isDragging = draggingIndex == index

            // 其余元素：被拖元素跨过谁，谁就往相反方向让出一个槽位
            val shift = when {
                isDragging || draggingIndex < 0 || targetIndex < 0 -> 0f
                targetIndex > draggingIndex && index in (draggingIndex + 1)..targetIndex -> -slot
                targetIndex < draggingIndex && index in targetIndex until draggingIndex -> slot
                else -> 0f
            }
            val shiftOffset by animateIntOffsetAsState(
                targetValue = IntOffset(0, shift.roundToInt()),
                animationSpec = tween(180),
                label = "shift-$index"
            )

            Box(
                modifier = Modifier
                    .zIndex(if (isDragging) 2f else 0f)
                    .offset { if (isDragging) IntOffset(0, dragOffset.roundToInt()) else shiftOffset }
                    .onGloballyPositioned { heights[index] = it.size.height }
            ) {
                content(
                    index,
                    Modifier.pointerInput(index, itemCount) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingIndex = index
                                targetIndex = index
                                dragOffset = 0f
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragOffset += amount.y
                                targetIndex = nearestIndex(index, dragOffset, heights, spacingPx, itemCount)
                            },
                            onDragEnd = {
                                val from = draggingIndex
                                val to = targetIndex
                                draggingIndex = -1
                                targetIndex = -1
                                dragOffset = 0f
                                if (from >= 0 && to >= 0 && to != from) onMove(from, to)
                            },
                            onDragCancel = {
                                draggingIndex = -1
                                targetIndex = -1
                                dragOffset = 0f
                            }
                        )
                    }
                )
            }
            if (index != itemCount - 1 && spacingPx > 0f) Spacer(Modifier.height(spacing))
        }
    }
}

/** 以「被拖元素中心最近」判目标位置，跨过一半高度就换位 */
private fun nearestIndex(
    start: Int,
    offsetY: Float,
    heights: Map<Int, Int>,
    spacingPx: Float,
    count: Int
): Int {
    val startH = heights[start] ?: return start
    var acc = 0f
    for (i in 0 until start) acc += (heights[i] ?: 0) + spacingPx
    val draggedCenter = acc + startH / 2f + offsetY

    var best = start
    var bestDist = Float.MAX_VALUE
    var cursor = 0f
    for (i in 0 until count) {
        val h = (heights[i] ?: 0).toFloat()
        val center = cursor + h / 2f
        val dist = abs(center - draggedCenter)
        if (dist < bestDist) {
            bestDist = dist
            best = i
        }
        cursor += h + spacingPx
    }
    return best
}