package ir.hesabyar.app.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import ir.hesabyar.app.util.AppThemeMode

/** Sun/moon/auto icon that cycles سیستم → روشن → تیره. */
@Composable
fun ThemeModeButton(
    mode: AppThemeMode,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = mode.icon(),
            contentDescription = "ظاهر برنامه: ${mode.labelFa}",
        )
    }
}

fun AppThemeMode.icon(): ImageVector = when (this) {
    AppThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
    AppThemeMode.LIGHT -> Icons.Outlined.LightMode
    AppThemeMode.DARK -> Icons.Outlined.DarkMode
}
