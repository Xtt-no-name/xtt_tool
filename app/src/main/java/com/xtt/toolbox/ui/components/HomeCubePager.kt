package com.xtt.toolbox.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.ui.MainTab
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/** 主界面四面切换控制器，供顶栏头像、底栏点击及系统返回键平滑触发切页。 */
@Stable
class HomePagerNavigator {
    internal var navigateHandler: ((MainTab) -> Unit)? = null

    fun animateTo(tab: MainTab) {
        navigateHandler?.invoke(tab)
    }
}

@Composable
fun rememberHomePagerNavigator(): HomePagerNavigator = remember { HomePagerNavigator() }

/**
 * 主界面四面（我的、阅读书架、写作书架、工具箱）左右滑动容器。
 *
 * - [cubeMode] 为 true：四面首尾相连构成 3D 长方体，支持 360° 循环立体旋转、隐藏底部导航栏，
 *   并在底部安全区上方显示极简 4 段式微型刻度指示条；
 * - [cubeMode] 为 false：使用普通 4 页平铺左右滑动，保留 3 项底部导航栏，
 *   且在「阅读书架 ↔ 我的」之间滑动时按手指进度平滑下滑淡出底栏，确保「我的」页与原版一致。
 */
@Composable
fun HomeCubePager(
    currentTab: MainTab,
    cubeMode: Boolean,
    navigator: HomePagerNavigator,
    onTabChanged: (MainTab) -> Unit,
    bottomBar: @Composable (selected: MainTab, onSelect: (MainTab) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    pageContent: @Composable (tab: MainTab, bottomInset: Dp) -> Unit,
) {
    val latestOnTabChanged by rememberUpdatedState(onTabChanged)
    val design = MaterialTheme.xttDesign
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    key(cubeMode) {
        val pagerState = rememberPagerState(
            initialPage = if (cubeMode) {
                HomeCubeGeometry.initialLoopIndex(currentTab)
            } else {
                currentTab.ordinal
            },
            pageCount = {
                if (cubeMode) HomeCubeGeometry.LOOP_PAGE_COUNT else HomeCubeGeometry.FACE_COUNT
            },
        )

        LaunchedEffect(pagerState, cubeMode) {
            snapshotFlow {
                if (cubeMode) {
                    HomeCubeGeometry.loopIndexToTab(pagerState.currentPage)
                } else {
                    MainTab.entries[pagerState.currentPage.coerceIn(0, HomeCubeGeometry.FACE_COUNT - 1)]
                }
            }
                .distinctUntilChanged()
                .collect { tab -> latestOnTabChanged(tab) }
        }

        val animateToTab: (MainTab) -> Unit = { target ->
            scope.launch {
                val targetPage = if (cubeMode) {
                    HomeCubeGeometry.shortestLoopTarget(pagerState.currentPage, target)
                } else {
                    target.ordinal
                }
                if (targetPage != pagerState.currentPage) {
                    pagerState.animateScrollToPage(
                        page = targetPage,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
        }
        navigator.navigateHandler = animateToTab

        val flingBehavior = PagerDefaults.flingBehavior(
            state = pagerState,
            pagerSnapDistance = PagerSnapDistance.atMost(1),
            snapAnimationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )

        var bottomBarHeightPx by remember { mutableIntStateOf(0) }
        val fallbackBottomBarPx = with(density) { 80.dp.roundToPx() }
        val bottomBarHeightDp = with(density) { bottomBarHeightPx.toDp() }
        val stageColor = if (cubeMode) {
            if (design.isDark) {
                if (design.isModern) Color(0xFF050507) else Color(0xFF0A0D0B)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        } else {
            MaterialTheme.colorScheme.background
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(stageColor),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                flingBehavior = flingBehavior,
                key = { page -> page },
            ) { page ->
                val tab = if (cubeMode) {
                    HomeCubeGeometry.loopIndexToTab(page)
                } else {
                    MainTab.entries[page.coerceIn(0, HomeCubeGeometry.FACE_COUNT - 1)]
                }
                val bottomInset = if (!cubeMode && tab != MainTab.PROFILE) {
                    bottomBarHeightDp
                } else {
                    0.dp
                }
                val pageOffset =
                    (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction

                if (cubeMode) {
                    val transform = HomeCubeGeometry.computeCubeTransform(pageOffset)
                    val seamColor = MaterialTheme.colorScheme.outlineVariant.copy(
                        alpha = if (design.isDark) 0.72f else 0.85f,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = if (transform.visible) 1f else 0f
                                rotationY = transform.rotationY
                                transformOrigin = TransformOrigin(transform.pivotX, 0.5f)
                                scaleX = transform.scale
                                scaleY = transform.scale
                                cameraDistance = 16f * density.density
                            }
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        pageContent(tab, bottomInset)
                        if (transform.scrimAlpha > 0.002f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = transform.scrimAlpha)),
                            )
                        }
                        if (abs(pageOffset) in 0.01f..0.99f) {
                            Box(
                                modifier = Modifier
                                    .align(
                                        if (transform.seamOnRight) {
                                            Alignment.CenterEnd
                                        } else {
                                            Alignment.CenterStart
                                        },
                                    )
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(seamColor),
                            )
                        }
                    }
                } else {
                    val distance = abs(pageOffset).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = 1f - distance * 0.12f
                            }
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        pageContent(tab, bottomInset)
                    }
                }
            }

            if (cubeMode) {
                val activeTab = HomeCubeGeometry.loopIndexToTab(pagerState.currentPage)
                CubeFaceMicroIndicator(
                    activeTab = activeTab,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 6.dp),
                )
            } else {
                val settledOnProfile =
                    pagerState.currentPage == MainTab.PROFILE.ordinal &&
                        abs(pagerState.currentPageOffsetFraction) < 0.001f
                if (!settledOnProfile) {
                    val activeTab = MainTab.entries[
                        pagerState.currentPage.coerceIn(0, HomeCubeGeometry.FACE_COUNT - 1),
                    ]
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                if (size.height > 0) bottomBarHeightPx = size.height
                            }
                            .graphicsLayer {
                                val reveal = HomeCubeGeometry.profileRevealFraction(
                                    pagerState.currentPage,
                                    pagerState.currentPageOffsetFraction,
                                )
                                val effectiveHeight = if (bottomBarHeightPx > 0) {
                                    bottomBarHeightPx
                                } else {
                                    fallbackBottomBarPx
                                }
                                translationY = effectiveHeight * reveal
                                alpha = 1f - reveal
                            },
                    ) {
                        bottomBar(activeTab, animateToTab)
                    }
                }
            }
        }
    }
}

/** 3D 长方体隐藏底部导航栏时的极简 4 段式微型位置刻度，低对比不刺眼、不抢内容高度。 */
@Composable
private fun CubeFaceMicroIndicator(
    activeTab: MainTab,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    val shape = if (design.isModern) RoundedCornerShape(1.dp) else RoundedCornerShape(50)
    val activeColor = MaterialTheme.colorScheme.onSurface.copy(
        alpha = if (design.isDark) 0.44f else 0.40f,
    )
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(
        alpha = if (design.isDark) 0.14f else 0.14f,
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val width by animateDpAsState(
                targetValue = if (selected) 16.dp else 6.dp,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "cube-indicator-width",
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(2.5.dp)
                    .clip(shape)
                    .background(if (selected) activeColor else inactiveColor),
            )
        }
    }
}
