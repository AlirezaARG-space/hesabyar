package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.presentation.theme.accentTone
import ir.hesabyar.app.presentation.theme.mix

/**
 * Rounded, softly tinted icon tile used for headers, feature cards and quick actions.
 * [accent] drives both the container tint and a readable icon colour in light/dark themes.
 */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 44.dp,
    contentDescription: String? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val tone = accentTone(accent)
    val container = containerColor ?: tone.container
    val content = contentColor ?: tone.content
    val iconStyle = ir.hesabyar.app.presentation.theme.LocalIconStyle.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * iconStyle.cornerFraction))
            .background(
                Brush.linearGradient(
                    listOf(container, container.mix(content, 0.08f)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = content,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}
