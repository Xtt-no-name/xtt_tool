package com.xtt.toolbox.ui.reading

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.ui.components.BookIcon
import com.xtt.toolbox.ui.theme.xttDesign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 书架封面。
 *
 * 只接受已经由数据层解析过的应用内部文件路径；解码限制缩略图尺寸并共享内存 LRU，
 * 避免滚动时反复解码原图。文件缺失、损坏或未提供封面时回退到项目原有占位图标。
 */
@Composable
fun BookCover(
    coverPath: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
) {
    val design = MaterialTheme.xttDesign
    val bitmap by produceState<Bitmap?>(
        initialValue = coverPath?.let { BookCoverCache.get(it) },
        key1 = coverPath,
    ) {
        value = if (coverPath == null) {
            null
        } else {
            withContext(Dispatchers.IO) { BookCoverCache.load(coverPath) }
        }
    }

    if (design.useModernCoverPlaceholder) {
        ModernBookCover(
            bitmap = bitmap,
            iconSize = iconSize,
            isDark = design.isDark,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                BookIcon(
                    modifier = Modifier.size(iconSize),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/** 现代风封面：冷调黑白纸感画布、左侧极细书脊线与瑞士极简描边。 */
@Composable
private fun ModernBookCover(
    bitmap: Bitmap?,
    iconSize: Dp,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (bitmap == null) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(Color(0xFF1D2029), Color(0xFF14171F))
                            } else {
                                listOf(Color(0xFFF0F2F5), Color(0xFFE4E7EE))
                            },
                        ),
                    )
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 7.dp)
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(
                        if (isDark) {
                            Color(0xFFF5F7FA).copy(alpha = 0.16f)
                        } else {
                            Color(0xFF101216).copy(alpha = 0.14f)
                        },
                    ),
            )
            BookIcon(
                modifier = Modifier.size(iconSize),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            )
        }
    }
}

private object BookCoverCache {
    private const val MAX_DIMENSION = 320
    private const val MAX_BYTES = 8 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    @Synchronized
    fun get(path: String): Bitmap? = cache.get(path)

    fun load(path: String): Bitmap? {
        cache.get(path)?.let { return it }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (
            bounds.outWidth / sample > MAX_DIMENSION ||
            bounds.outHeight / sample > MAX_DIMENSION
        ) {
            sample *= 2
        }
        val bitmap = runCatching {
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        }.getOrNull() ?: return null
        cache.put(path, bitmap)
        return bitmap
    }
}
