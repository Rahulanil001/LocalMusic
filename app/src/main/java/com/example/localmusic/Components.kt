package com.example.localmusic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Color as AndroidColor

data class ArtworkPalette(
    val dominant: Color,
    val accent: Color
)

private object ArtworkCache {
    val paletteCache = LruCache<Long, ArtworkPalette>(64)
}

@Composable
fun rememberArtworkPalette(song: Song?): ArtworkPalette {
    val defaultDominant = MaterialTheme.colorScheme.primaryContainer
    val defaultAccent = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    val extracted by produceState(
        initialValue = ArtworkPalette(defaultDominant, defaultAccent),
        key1 = song?.albumId,
        key2 = song?.id
    ) {
        if (song == null) {
            value = ArtworkPalette(defaultDominant, defaultAccent)
            return@produceState
        }
        ArtworkCache.paletteCache.get(song.albumId)?.let {
            value = it
            return@produceState
        }
        val computed = withContext(Dispatchers.IO) {
            val bmp = loadArtBitmap(context, song, 96)
            if (bmp != null) {
                extractPaletteFromBitmap(bmp, defaultDominant, defaultAccent).also {
                    ArtworkCache.paletteCache.put(song.albumId, it)
                }
            } else {
                ArtworkPalette(defaultDominant, defaultAccent)
            }
        }
        value = computed
    }

    val animDom by animateColorAsState(
        targetValue = extracted.dominant,
        animationSpec = tween(650),
        label = "dominantColor"
    )
    val animAcc by animateColorAsState(
        targetValue = extracted.accent,
        animationSpec = tween(650),
        label = "accentColor"
    )
    return ArtworkPalette(animDom, animAcc)
}

private fun extractPaletteFromBitmap(
    bitmap: Bitmap,
    fallbackDominant: Color,
    fallbackAccent: Color
): ArtworkPalette {
    val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0

    var bestAccentColor = fallbackAccent.toArgb()
    var bestScore = -1f
    val hsv = FloatArray(3)

    for (x in 0 until scaled.width) {
        for (y in 0 until scaled.height) {
            val px = scaled.getPixel(x, y)
            if (AndroidColor.alpha(px) < 180) continue
            rSum += AndroidColor.red(px)
            gSum += AndroidColor.green(px)
            bSum += AndroidColor.blue(px)
            count++

            AndroidColor.colorToHSV(px, hsv)
            val sat = hsv[1]
            val valBright = hsv[2]
            if (sat > 0.25f && valBright in 0.25f..0.95f) {
                val score = sat * 1.6f + (1f - kotlin.math.abs(valBright - 0.65f))
                if (score > bestScore) {
                    bestScore = score
                    bestAccentColor = px
                }
            }
        }
    }
    if (scaled !== bitmap) {
        scaled.recycle()
    }

    if (count == 0) return ArtworkPalette(fallbackDominant, fallbackAccent)

    val avgR = (rSum / count).toInt()
    val avgG = (gSum / count).toInt()
    val avgB = (bSum / count).toInt()
    val avgColor = Color(avgR, avgG, avgB)
    val accent = if (bestScore > 0f) Color(bestAccentColor) else fallbackAccent
    return ArtworkPalette(dominant = avgColor, accent = accent)
}

/** Album art from the phone's own files (embedded cover or MediaStore thumbnail). */
@Composable
fun AlbumArt(
    song: Song?,
    modifier: Modifier = Modifier,
    sizePx: Int = 256,
    iconScale: Float = 0.46f
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, song?.id, sizePx) {
        value = if (song == null) null
        else withContext(Dispatchers.IO) { loadArtBitmap(context, song, sizePx)?.asImageBitmap() }
    }
    val gradientColors = listOf(
        MaterialTheme.colorScheme.surfaceContainerHigh,
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    )
    Box(
        modifier.background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxSize(iconScale)
            )
        }
    }
}

private fun loadArtBitmap(context: Context, song: Song, sizePx: Int): Bitmap? = try {
    if (Build.VERSION.SDK_INT >= 29) {
        context.contentResolver.loadThumbnail(song.uri, Size(sizePx, sizePx), null)
    } else {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, song.uri)
            retriever.embeddedPicture?.let {
                BitmapFactory.decodeByteArray(it, 0, it.size)
            }
        } finally {
            retriever.release()
        }
    }
} catch (_: Exception) {
    null
}

@Composable
fun FavoriteIconButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    inactiveTint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    var burst by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (burst) 1.28f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        finishedListener = { burst = false },
        label = "favScale"
    )
    IconButton(
        onClick = {
            burst = true
            onToggle()
        },
        modifier = modifier
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
            tint = if (isFavorite) BrandRose else inactiveTint,
            modifier = Modifier
                .size(iconSize)
                .scale(scale)
        )
    }
}

@Composable
fun AnimatedNowPlayingBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eqBars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(510, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(430, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    Canvas(modifier = modifier.size(18.dp)) {
        val barWidth = size.width / 5f
        val gap = barWidth
        val heights = if (isPlaying) {
            listOf(bar1, bar2, bar3)
        } else {
            listOf(0.35f, 0.55f, 0.35f)
        }
        heights.forEachIndexed { index, fraction ->
            val h = size.height * fraction
            val left = index * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, size.height - h),
                size = androidx.compose.ui.geometry.Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatTotalDuration(totalMs: Long): String {
    val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0)
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        else -> "${mins}m"
    }
}
