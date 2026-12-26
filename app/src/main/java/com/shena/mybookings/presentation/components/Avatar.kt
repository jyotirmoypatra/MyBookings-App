package com.shena.mybookings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage

/**
 * Circular avatar: shows the image if available, else a [fallbackIcon] (placeholder profile
 * image) when one is given, otherwise the name's initials on a tinted circle.
 */
@Composable
fun Avatar(
    name: String,
    imageUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    fallbackIcon: ImageVector? = null,
) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercase() }.ifBlank { "A" }
    // Branding images are stored on-device (absolute path); wrap as a file:// URI for Coil.
    val model = when {
        imageUrl.isNullOrBlank() -> null
        imageUrl.startsWith("/") -> "file://$imageUrl"
        else -> imageUrl
    }
    // Shown when there's no image, or when the image fails to load (e.g. a local logo file
    // was removed on reinstall) — so the avatar never ends up blank.
    val fallback: @Composable () -> Unit = {
        if (fallbackIcon != null) {
            Icon(
                fallbackIcon,
                contentDescription = name,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size * 0.55f),
            )
        } else {
            Text(
                initials,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value / 2.8f).sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
                // Drop font padding so the glyph sits centered in the circle, not clipped.
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            )
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null) {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
                error = { fallback() },
            )
        } else {
            fallback()
        }
    }
}
