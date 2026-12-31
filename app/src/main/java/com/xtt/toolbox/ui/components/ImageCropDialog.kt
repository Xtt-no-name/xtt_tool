package com.xtt.toolbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xtt.toolbox.data.importing.WritingImageCropSource
import com.xtt.toolbox.domain.writing.WritingImageCropGeometry
import com.xtt.toolbox.domain.writing.WritingImageCropHandle
import com.xtt.toolbox.domain.writing.WritingImageCropRect
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign

/** 共用图片裁剪预设：统一覆盖头像、作品封面与写作正文插图三类场景。 */
enum class ImageCropPreset(
    val title: String,
    val confirmLabel: String,
    val description: String,
    val lockedAspectRatio: Float?,
    val initialAspectRatio: Float?,
) {
    AVATAR(
        title = "调整头像",
        confirmLabel = "使用此头像",
        description = "完整展示原图，拖动方框或边缘调整头像区域。",
        lockedAspectRatio = 1f,
        initialAspectRatio = 1f,
    ),
    COVER(
        title = "裁剪封面",
        confirmLabel = "使用此封面",
        description = "完整展示原图，默认匹配书封比例，可拖动或切换比例。",
        lockedAspectRatio = null,
        initialAspectRatio = 3f / 4f,
    ),
    WRITING_IMAGE(
        title = "裁剪图片",
        confirmLabel = "使用此图片",
        description = "拖动裁剪框或边缘调整范围，确认后从源图重新取样。",
        lockedAspectRatio = null,
        initialAspectRatio = null,
    ),
}

/** 计算各预设在源图上的初始裁剪矩形：原图完整可见，不预先裁切显示画面。 */
internal fun initialCropRectForPreset(
    preset: ImageCropPreset,
    sourceWidth: Int,
    sourceHeight: Int,
): WritingImageCropRect {
    val full = WritingImageCropGeometry.full(sourceWidth, sourceHeight)
    val targetRatio = preset.lockedAspectRatio ?: preset.initialAspectRatio
    return if (targetRatio != null && targetRatio > 0f) {
        WritingImageCropGeometry.withAspect(
            rect = full,
            ratio = targetRatio,
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight,
        )
    } else {
        full
    }
}

/**
 * 全应用共用图片裁剪编辑界面（头像 / 作品封面 / 写作正文插图）。
 *
 * 始终以 ContentScale.Fit 完整展示原图，在源图像素空间内维护裁剪框并压暗框外区域，
 * 避免选图后被提前裁剪导致看不到完整构图；确认后从源图重新取样输出。
 */
@Composable
fun ImageCropDialog(
    source: WritingImageCropSource,
    preset: ImageCropPreset,
    busy: Boolean,
    onCancel: () -> Unit,
    onConfirm: (WritingImageCropRect) -> Unit,
) {
    val sourceRatio = remember(source) {
        source.sourceWidth.toFloat() / source.sourceHeight.coerceAtLeast(1)
    }
    var crop by remember(source, preset) {
        mutableStateOf(
            initialCropRectForPreset(preset, source.sourceWidth, source.sourceHeight),
        )
    }
    var ratio by remember(source, preset) {
        mutableFloatStateOf(
            preset.lockedAspectRatio ?: preset.initialAspectRatio ?: sourceRatio,
        )
    }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var activeHandle by remember { mutableStateOf<WritingImageCropHandle?>(null) }
    val density = LocalDensity.current
    val touchRadius = with(density) { 24.dp.toPx() }
    val imageRect = WritingImageCropGeometry.fitRect(
        viewport.width.toFloat(),
        viewport.height.toFloat(),
        source.sourceWidth,
        source.sourceHeight,
    )
    val cropDisplay = WritingImageCropGeometry.sourceToDisplay(
        crop,
        imageRect,
        source.sourceWidth,
        source.sourceHeight,
    )
    val currentCropDisplay by rememberUpdatedState(cropDisplay)
    val currentCrop by rememberUpdatedState(crop)
    val previewImage = remember(source) {
        source.preview.takeUnless { it.isRecycled }?.asImageBitmap()
    }
    val design = MaterialTheme.xttDesign
    val handleFill = if (design.isModern) Color(0xFFDCDCD8) else MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onCancel, enabled = !busy) { Text("取消") }
                    Text(
                        text = preset.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Button(
                        onClick = { onConfirm(crop) },
                        enabled = !busy && crop.width > 0 && crop.height > 0,
                        shape = RoundedCornerShape(if (design.isModern) 4.dp else 12.dp),
                        colors = if (design.isModern) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                    ) {
                        Text(if (busy) "保存中…" else preset.confirmLabel)
                    }
                }
                Text(
                    text = preset.description,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(if (design.isModern) 4.dp else 8.dp))
                        .background(Color(0xFF0A0A0C))
                        .onSizeChanged { viewport = it }
                        .pointerInput(source, preset, ratio, viewport) {
                            detectDragGestures(
                                onDragStart = { position ->
                                    activeHandle = WritingImageCropGeometry.handleAt(
                                        pointX = position.x,
                                        pointY = position.y,
                                        cropDisplay = currentCropDisplay,
                                        touchRadius = touchRadius,
                                    )
                                },
                                onDrag = { change, dragAmount ->
                                    val handle = activeHandle ?: return@detectDragGestures
                                    change.consume()
                                    val (dx, dy) = WritingImageCropGeometry.displayDeltaToSource(
                                        deltaX = dragAmount.x,
                                        deltaY = dragAmount.y,
                                        image = imageRect,
                                        sourceWidth = source.sourceWidth,
                                        sourceHeight = source.sourceHeight,
                                    )
                                    val effectiveRatio = preset.lockedAspectRatio
                                        ?: ratio.takeIf { it > 0f }
                                    crop = WritingImageCropGeometry.resize(
                                        rect = currentCrop,
                                        handle = handle,
                                        deltaX = dx,
                                        deltaY = dy,
                                        sourceWidth = source.sourceWidth,
                                        sourceHeight = source.sourceHeight,
                                        aspectRatio = effectiveRatio,
                                    )
                                },
                                onDragEnd = { activeHandle = null },
                                onDragCancel = { activeHandle = null },
                            )
                        },
                ) {
                    if (previewImage != null) {
                        Image(
                            bitmap = previewImage,
                            contentDescription = "待裁剪原图",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val imageLeft = imageRect.left
                        val imageTop = imageRect.top
                        val imageRight = imageRect.right
                        val imageBottom = imageRect.bottom
                        if (imageRect.width <= 0f || imageRect.height <= 0f) return@Canvas
                        val dark = Color.Black.copy(alpha = 0.52f)
                        drawRect(
                            dark,
                            topLeft = Offset(imageLeft, imageTop),
                            size = Size(
                                imageRect.width,
                                (cropDisplay.top - imageTop).coerceAtLeast(0f),
                            ),
                        )
                        drawRect(
                            dark,
                            topLeft = Offset(imageLeft, cropDisplay.bottom),
                            size = Size(
                                imageRect.width,
                                (imageBottom - cropDisplay.bottom).coerceAtLeast(0f),
                            ),
                        )
                        drawRect(
                            dark,
                            topLeft = Offset(imageLeft, cropDisplay.top),
                            size = Size(
                                (cropDisplay.left - imageLeft).coerceAtLeast(0f),
                                cropDisplay.height,
                            ),
                        )
                        drawRect(
                            dark,
                            topLeft = Offset(cropDisplay.right, cropDisplay.top),
                            size = Size(
                                (imageRight - cropDisplay.right).coerceAtLeast(0f),
                                cropDisplay.height,
                            ),
                        )
                        drawRect(
                            color = Color(0xFFEAEAE6),
                            topLeft = Offset(cropDisplay.left, cropDisplay.top),
                            size = Size(cropDisplay.width, cropDisplay.height),
                            style = Stroke(width = with(density) { 1.75.dp.toPx() }),
                        )
                        val handleRadius = with(density) { 4.5.dp.toPx() }
                        listOf(
                            Offset(cropDisplay.left, cropDisplay.top),
                            Offset(cropDisplay.right, cropDisplay.top),
                            Offset(cropDisplay.left, cropDisplay.bottom),
                            Offset(cropDisplay.right, cropDisplay.bottom),
                            Offset(cropDisplay.left, cropDisplay.top + cropDisplay.height / 2f),
                            Offset(cropDisplay.right, cropDisplay.top + cropDisplay.height / 2f),
                            Offset(cropDisplay.left + cropDisplay.width / 2f, cropDisplay.top),
                            Offset(cropDisplay.left + cropDisplay.width / 2f, cropDisplay.bottom),
                        ).forEach { point ->
                            drawCircle(Color(0xFF141417), radius = handleRadius + 2f, center = point)
                            drawCircle(handleFill, radius = handleRadius, center = point)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${crop.width} × ${crop.height} px",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (preset.lockedAspectRatio != null) {
                        Text(
                            text = "比例锁定 1:1",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (preset.lockedAspectRatio == null) {
                    val ratios = remember(preset, sourceRatio) {
                        if (preset == ImageCropPreset.COVER) {
                            listOf(
                                (3f / 4f) to "3:4 书封",
                                null to "自由",
                                sourceRatio to "原图",
                                1f to "1:1",
                                (4f / 3f) to "4:3",
                                (9f / 16f) to "9:16",
                            )
                        } else {
                            listOf(
                                null to "自由",
                                sourceRatio to "原图",
                                1f to "1:1",
                                (4f / 3f) to "4:3",
                                (3f / 4f) to "3:4",
                                (16f / 9f) to "16:9",
                                (9f / 16f) to "9:16",
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ratios.forEach { (value, label) ->
                            val selected = if (value == null) {
                                ratio <= 0f
                            } else {
                                kotlin.math.abs(ratio - value) < 0.001f
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable(enabled = !busy) {
                                        ratio = value ?: 0f
                                        crop = WritingImageCropGeometry.withAspect(
                                            rect = crop,
                                            ratio = value,
                                            sourceWidth = source.sourceWidth,
                                            sourceHeight = source.sourceHeight,
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
            }
        }
    }
}
