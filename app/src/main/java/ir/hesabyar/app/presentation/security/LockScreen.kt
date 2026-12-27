package ir.hesabyar.app.presentation.security

import ir.hesabyar.app.presentation.theme.appTextFieldColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pattern
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.security.LockSecretHasher

private enum class LockMode { PASSWORD, PATTERN }

/**
 * Full-screen gate shown while the app is locked.
 *
 * The app password is always available. Fingerprint/face and the 3×3 pattern are optional
 * shortcuts. A forgotten password can be replaced after the device screen lock (PIN, pattern
 * or password) proves ownership; the database is never touched by the lock.
 */
@Composable
fun LockScreen(
    onUnlocked: () -> Unit,
    viewModel: LockViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val passwordConfigured by viewModel.passwordConfigured.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val patternEnabled by viewModel.patternEnabled.collectAsStateWithLifecycle()
    val biometricAvailable = remember(context) {
        BiometricAuthenticator.isBiometricAvailable(context)
    }
    val deviceSecure = remember(context) { BiometricAuthenticator.isDeviceSecure(context) }

    var mode by remember { mutableStateOf(LockMode.PASSWORD) }
    var password by remember { mutableStateOf("") }
    var pattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var prompting by remember { mutableStateOf(false) }
    var showRecoveryPassword by remember { mutableStateOf(false) }

    fun unlockBiometric() {
        val host = activity ?: return
        if (!biometricEnabled || !biometricAvailable) return
        prompting = true
        error = null
        BiometricAuthenticator.promptBiometric(
            activity = host,
            title = "ورود به حساب‌یار",
            subtitle = "اثر انگشت یا چهره را تأیید کنید.",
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

    fun startRecovery() {
        val host = activity ?: return
        if (!deviceSecure) {
            error = "برای بازیابی رمز، ابتدا روی دستگاه قفل صفحه (رمز یا الگو) تنظیم کنید."
            return
        }
        prompting = true
        error = null
        BiometricAuthenticator.promptDeviceCredential(
            activity = host,
            title = "بازیابی رمز حساب‌یار",
            subtitle = "با رمز یا الگوی صفحهٔ دستگاه هویت خود را تأیید کنید.",
            onSuccess = {
                prompting = false
                showRecoveryPassword = true
            },
            onCancel = { prompting = false },
            onError = { message ->
                prompting = false
                error = message
            },
        )
    }

    // Fingerprint is the quickest path when the user enabled it.
    LaunchedEffect(biometricEnabled, biometricAvailable, passwordConfigured) {
        if (passwordConfigured && biometricEnabled && biometricAvailable) {
            unlockBiometric()
        }
    }

    if (showRecoveryPassword) {
        NewPasswordDialog(
            onDismiss = { showRecoveryPassword = false },
            onSubmit = { newPassword ->
                viewModel.replacePassword(newPassword)
                showRecoveryPassword = false
                onUnlocked()
            },
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .imePadding()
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

            if (!passwordConfigured) {
                LegacyPasswordNotice(
                    deviceSecure = deviceSecure,
                    prompting = prompting,
                    onCreatePassword = { showRecoveryPassword = true },
                    onProveDevice = ::startRecovery,
                )
                error?.let { ErrorText(it) }
                if (prompting) {
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                return@Column
            }

            Text(
                text = when (mode) {
                    LockMode.PASSWORD -> "رمز برنامه را وارد کنید."
                    LockMode.PATTERN -> "الگوی ورود را رسم کنید."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))

            if (mode == LockMode.PASSWORD) {
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = password,
                    onValueChange = {
                        password = it.take(LockSecretHasher.MAX_PASSWORD_LENGTH)
                        error = null
                    },
                    label = { Text("رمز برنامه") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (viewModel.verifyPassword(password)) {
                            onUnlocked()
                        } else {
                            password = ""
                            error = "رمز درست نیست."
                        }
                    },
                    enabled = password.isNotEmpty() && !prompting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text("ورود", fontWeight = FontWeight.SemiBold)
                }
            } else {
                PatternPad(
                    selected = pattern,
                    onSelectedChange = { pattern = it },
                    onComplete = { drawn ->
                        if (viewModel.verifyPattern(drawn)) {
                            onUnlocked()
                        } else {
                            pattern = emptyList()
                            error = "الگو درست نیست."
                        }
                    },
                    enabled = !prompting,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        mode = LockMode.PASSWORD
                        pattern = emptyList()
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ورود با رمز")
                }
            }

            error?.let { ErrorText(it) }

            if (mode == LockMode.PASSWORD && biometricEnabled && biometricAvailable) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = ::unlockBiometric,
                    enabled = !prompting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(if (prompting) "در حال بررسی…" else "ورود با اثر انگشت یا چهره")
                }
            }

            if (mode == LockMode.PASSWORD && patternEnabled) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        mode = LockMode.PATTERN
                        error = null
                        password = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Pattern,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("ورود با الگو")
                }
            }

            Spacer(Modifier.height(12.dp))
            TextButton(onClick = ::startRecovery, enabled = !prompting) {
                Text("رمز را فراموش کرده‌ام")
            }
            if (!deviceSecure) {
                Text(
                    text = "برای بازیابی رمز، روی دستگاه قفل صفحه تنظیم کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (prompting) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
private fun LegacyPasswordNotice(
    deviceSecure: Boolean,
    prompting: Boolean,
    onCreatePassword: () -> Unit,
    onProveDevice: () -> Unit,
) {
    Text(
        text = "قفل این نسخه با گذرواژهٔ دستگاه کار می‌کرد. برای ادامه، یک رمز مخصوص " +
            "حساب‌یار تعیین کنید؛ از این به بعد رمز همیشه در دسترس است.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(20.dp))
    if (deviceSecure) {
        Button(
            onClick = onProveDevice,
            enabled = !prompting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("تأیید با قفل دستگاه")
        }
    } else {
        Button(
            onClick = onCreatePassword,
            enabled = !prompting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("تعیین رمز برنامه")
        }
    }
}

@Composable
private fun ErrorText(message: String) {
    Spacer(Modifier.height(10.dp))
    Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
    )
}
