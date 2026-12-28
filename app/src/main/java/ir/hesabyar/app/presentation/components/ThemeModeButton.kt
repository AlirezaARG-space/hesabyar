package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.util.AppThemeMode

/**
 * Rounded bordered button that cycles through [AppThemeMode] values on click.
 * Displays compact text badges for [AppThemeMode.OLED] and [AppThemeMode.HIGH_CONTRAST]
 * and an outlined icon for the remaining modes.
 */
@Composable
fun ThemeModeButton(
    mode: AppThemeMode,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(
            1.4.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.85f),
        ),
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            when (mode) {
                AppThemeMode.OLED -> androidx.compose.material3.Text(
                    text = "OLED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                )
                AppThemeMode.HIGH_CONTRAST -> androidx.compose.material3.Text(
                    text = "HC",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false,
                )
                else -> Icon(
                    imageVector = mode.icon(),
                    contentDescription = "ظاهر برنامه: ${mode.labelFa}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Returns the outlined Material icon representing this [AppThemeMode]. */
fun AppThemeMode.icon(): ImageVector = when (this) {
    AppThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
    AppThemeMode.LIGHT -> Icons.Outlined.LightMode
    AppThemeMode.DARK -> Icons.Outlined.DarkMode
    AppThemeMode.OLED -> Icons.Outlined.Bedtime
    AppThemeMode.HIGH_CONTRAST -> Icons.Outlined.Contrast
}
