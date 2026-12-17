package ir.hesabyar.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable

/**
 * Shared colours for every outlined form field. Placeholders are intentionally a softer,
 * lighter grey than helper text so examples (like «مثلاً علی») never compete with real values.
 */
@Composable
fun appTextFieldColors(): TextFieldColors {
    val placeholder = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
    return OutlinedTextFieldDefaults.colors(
        focusedPlaceholderColor = placeholder,
        unfocusedPlaceholderColor = placeholder,
        disabledPlaceholderColor = placeholder.copy(alpha = 0.35f),
    )
}
