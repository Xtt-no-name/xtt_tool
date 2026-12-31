package com.xtt.toolbox.ui.components

import com.xtt.toolbox.ui.MainTab
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * 单个长方体侧面的 3D 变换参数。
 *
 * - [rotationY]：绕 Y 轴旋转角度（度），离开面为 [-90, 0]，进入面为 [0, +90]；
 * - [pivotX]：旋转轴横向归一化锚点（离开面锚定右缘 1f，进入面锚定左缘 0f）；
 * - [scale]：旋转中段轻微后退缩放，避免 45° 棱角顶出视口造成突兀裁切；
 * - [scrimAlpha]：侧转面暗部立体遮罩透明度；
 * - [seamOnRight]：活跃棱线所在边缘（true 为右缘，false 为左缘）；
 * - [visible]：超出 ±1 页后隐藏，防止背面透穿。
 */
data class CubeFaceTransform(
    val rotationY: Float,
    val pivotX: Float,
    val scale: Float,
    val scrimAlpha: Float,
    val seamOnRight: Boolean,
    val visible: Boolean,
)

/** 四面长方体循环索引、最短旋转路径与 3D 透视变换纯计算工具。 */
object HomeCubeGeometry {
    const val FACE_COUNT = 4
    const val LOOP_PAGE_COUNT = 40_000
    const val INITIAL_LOOP_ORIGIN = 20_000

    private const val MAX_ROTATION_DEG = 90f
    private const val MIDPOINT_SCALE_DIP = 0.045f
    private const val MAX_SCRIM_ALPHA = 0.28f

    /** 将任意正负或循环页码安全映射至四面 [MainTab]。 */
    fun loopIndexToTab(pageIndex: Int): MainTab {
        val mod = ((pageIndex % FACE_COUNT) + FACE_COUNT) % FACE_COUNT
        return MainTab.entries[mod]
    }

    /** 计算指定主界面在循环 Pager 中段对应的初始页码。 */
    fun initialLoopIndex(tab: MainTab): Int = INITIAL_LOOP_ORIGIN + tab.ordinal

    /**
     * 计算四面闭环上从 [currentLoopPage] 到 [targetTab] 的最短目标页码。
     * 例如从 TOOLBOX(3) 前往 PROFILE(0) 向前转 +1 面（90°），而非倒转 -3 面（270°）。
     */
    fun shortestLoopTarget(currentLoopPage: Int, targetTab: MainTab): Int {
        val currentOrdinal = loopIndexToTab(currentLoopPage).ordinal
        val rawDelta = (targetTab.ordinal - currentOrdinal + FACE_COUNT) % FACE_COUNT
        val signedDelta = when (rawDelta) {
            0 -> 0
            1 -> 1
            2 -> 2
            else -> -1
        }
        return (currentLoopPage + signedDelta).coerceIn(0, LOOP_PAGE_COUNT - 1)
    }

    /**
     * 根据页面相对视口中心的偏移量计算外凸 3D 长方体侧面变换。
     *
     * [pageOffset] = `(page - currentPage) - currentPageOffsetFraction`：
     * - `0f`：正面居中；
     * - `(-1f, 0f)`：正在向左退出，绕右缘（pivotX = 1f）折向屏幕内部；
     * - `(0f, +1f)`：正在从右侧进入，绕左缘（pivotX = 0f）转至正面。
     */
    fun computeCubeTransform(pageOffset: Float): CubeFaceTransform {
        val distance = abs(pageOffset)
        if (distance >= 1f) {
            return CubeFaceTransform(
                rotationY = if (pageOffset < 0f) -MAX_ROTATION_DEG else MAX_ROTATION_DEG,
                pivotX = if (pageOffset < 0f) 1f else 0f,
                scale = 1f,
                scrimAlpha = MAX_SCRIM_ALPHA,
                seamOnRight = pageOffset < 0f,
                visible = false,
            )
        }
        val clamped = pageOffset.coerceIn(-1f, 1f)
        val seamOnRight = clamped < 0f
        val scale = 1f - MIDPOINT_SCALE_DIP * sin(distance * PI).toFloat()
        val scrim = (distance.pow(1.15f) * MAX_SCRIM_ALPHA).coerceIn(0f, MAX_SCRIM_ALPHA)
        return CubeFaceTransform(
            rotationY = clamped * MAX_ROTATION_DEG,
            pivotX = if (seamOnRight) 1f else 0f,
            scale = scale,
            scrimAlpha = scrim,
            seamOnRight = seamOnRight,
            visible = true,
        )
    }

    /**
     * 计算普通四页滑动模式下「我的」页面权重（0f = 非我的页，1f = 完整处于我的页），
     * 用于平滑联动底部导航栏下滑淡出，避免硬切跳动。
     */
    fun profileRevealFraction(currentPage: Int, currentPageOffsetFraction: Float): Float {
        val absolutePage = currentPage + currentPageOffsetFraction
        return (1f - absolutePage).coerceIn(0f, 1f)
    }
}
