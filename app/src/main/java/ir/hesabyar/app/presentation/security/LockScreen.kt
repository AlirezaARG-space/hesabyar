package ir.hesabyar.app.presentation.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Full-screen gate shown while the app is locked. It auto-triggers the system prompt once,
 * but always leaves a button so a dismissed prompt is not a dead end.
 *
 * When the device has neither a biometric nor a secure lock screen, forcing the user through
 * authentication would permanently lock them out; in that case an explicit fallback unlocks.
 */
@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val available = remember(context) { BiometricAuthenticator.isAvailable(context) }
    var error by remember { mutableStateOf<String?>(null) }
    var prompting by remember { mutableStateOf(false) }

    fun authenticate() {
        val host = activity ?: return
        if (!available) return
        prompting = true
        error = null
        BiometricAuthenticator.prompt(
            activity = host,
            title = "قفل حساب‌یار",
            subtitle = "برای دیدن اطلاعات مالی، هویت خود را تأیید کنید.",
            onSuccess = {
                prompting = false
                onUnlocked()
            },
            onCancel = { prompting = false },
            onError = { message ->
                prompting = false
                error = message
            },
        )
    }

    LaunchedEffect(Unit) {
        if (available) authenticate()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "حساب‌یار قفل است",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (available) {
                    "با اثر انگشت، چهره یا رمز دستگاه وارد شوید."
                } else {
                    "روی این دستگاه اثر انگشت یا رمز ورود تنظیم نشده است. برای جلوگیری از قفل‌شدن، " +
                        "قفل برنامه را از تنظیمات خاموش کنید."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            error?.let { message ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(24.dp))
            if (available) {
                Button(
                    onClick = { authenticate() },
                    enabled = !prompting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (prompting) "در حال بررسی…" else "ورود")
                }
            } else {
                OutlinedButton(
                    onClick = onUnlocked,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ورود بدون تأیید هویت")
                }
            }
        }
    }
}
