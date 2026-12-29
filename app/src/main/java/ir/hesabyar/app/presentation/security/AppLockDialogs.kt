package ir.hesabyar.app.presentation.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pattern
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.hesabyar.app.domain.security.LockSecretHasher
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.isPureBlackTheme
import ir.hesabyar.app.presentation.theme.modalBorderStroke
import ir.hesabyar.app.presentation.theme.modalSurfaceColor

/**
 * First-time setup for the app lock. The password is mandatory; fingerprint and pattern are
 * optional shortcuts. The caller receives the pattern only after it was drawn twice.
 */
@Composable
fun AppLockSetupDialog(
    title: String,
    description: String,
    submitLabel: String,
    biometricAvailable: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (password: String, biometric: Boolean, pattern: List<Int>?) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var biometricEnabled by remember { mutableStateOf(false) }
    var patternEnabled by remember { mutableStateOf(false) }
    var firstPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var secondPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var patternStage by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<List<Int>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun resetPattern() {
        firstPattern = emptyList()
        secondPattern = emptyList()
        patternStage = 0
        selected = emptyList()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.height(44.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = password,
                    onValueChange = {
                        password = it.take(LockSecretHasher.MAX_PASSWORD_LENGTH)
                        error = null
                    },
                    label = { Text("رمز برنامه") },
                    supportingText = {
                        Text("حداقل ${LockSecretHasher.MIN_PASSWORD_LENGTH} کاراکتر؛ رمز فقط به‌صورت هش ذخیره می‌شود.")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = confirm,
                    onValueChange = {
                        confirm = it.take(LockSecretHasher.MAX_PASSWORD_LENGTH)
                        error = null
                    },
                    label = { Text("تکرار رمز برنامه") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(18.dp))
                ShortcutRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = "باز کردن با اثر انگشت یا چهره",
                    subtitle = if (biometricAvailable) {
                        "علاوه بر رمز، می‌توانید با حسگر دستگاه وارد شوید."
                    } else {
                        "روی این دستگاه اثر انگشت یا چهرهٔ ثبت‌شده وجود ندارد."
                    },
                    checked = biometricEnabled && biometricAvailable,
                    enabled = biometricAvailable,
                    onCheckedChange = { biometricEnabled = it }
                )

                Spacer(Modifier.height(8.dp))
                ShortcutRow(
                    icon = Icons.Outlined.Pattern,
                    title = "باز کردن با الگو",
                    subtitle = "یک الگوی ۳×۳ برای ورود سریع‌تر رسم کنید؛ رمز همیشه کار می‌کند.",
                    checked = patternEnabled,
                    enabled = true,
                    onCheckedChange = { enabled ->
                        patternEnabled = enabled
                        resetPattern()
                        error = null
                    }
                )

                if (patternEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = when {
                            patternStage == 0 -> "الگو را رسم کنید (حداقل ۴ نقطه)."
                            secondPattern.isNotEmpty() -> "الگو ثبت شد."
                            else -> "برای اطمینان، همان الگو را دوباره رسم کنید."
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    PatternPad(
                        selected = selected,
                        onSelectedChange = { selected = it },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        onComplete = { drawn ->
                            error = null
                            if (patternStage == 0) {
                                if (!LockSecretHasher.isValidPattern(drawn)) {
                                    error = "الگو باید حداقل ۴ نقطهٔ متمایز داشته باشد."
                                    selected = emptyList()
                                } else {
                                    firstPattern = drawn
                                    patternStage = 1
                                    selected = emptyList()
                                }
                            } else {
                                if (drawn != firstPattern) {
                                    error = "الگو با بار اول یکسان نیست. دوباره تلاش کنید."
                                    resetPattern()
                                } else {
                                    secondPattern = drawn
                                    selected = drawn
                                }
                            }
                        }
                    )
                }

                error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        when {
                            !LockSecretHasher.isValidPassword(password) -> {
                                error = "رمز باید بین ${LockSecretHasher.MIN_PASSWORD_LENGTH} تا " +
                                    "${LockSecretHasher.MAX_PASSWORD_LENGTH} کاراکتر باشد."
                            }

                            password != confirm -> {
                                error = "رمز و تکرار آن یکسان نیستند."
                            }

                            patternEnabled && firstPattern.isEmpty() -> {
                                error = "الگو را کامل رسم کنید یا گزینهٔ الگو را خاموش کنید."
                            }

                            patternEnabled && secondPattern.isEmpty() -> {
                                error = "برای ثبت الگو، آن را دوباره رسم کنید."
                            }

                            else -> onSubmit(
                                password,
                                biometricEnabled && biometricAvailable,
                                if (patternEnabled) firstPattern else null
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(submitLabel, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("انصراف")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "اگر رمز را فراموش کنید، با قفل صفحهٔ دستگاه می‌توانید رمز تازه تعیین کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ShortcutRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

/**
 * Re-authentication with the in-app password. Used to turn the lock off or change the
 * password; [onForgot] is shown when the device can recover it.
 */
@Composable
fun PasswordPromptDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onVerify: (String) -> Boolean,
    onSuccess: () -> Unit,
    onForgot: (() -> Unit)? = null
) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = modalSurfaceColor(),
            border = modalBorderStroke(),
            tonalElevation = if (isPureBlackTheme()) 0.dp else 4.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = password,
                    onValueChange = {
                        password = it
                        error = null
                    },
                    label = { Text("رمز برنامه") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = {
                            if (onVerify(password)) {
                                onSuccess()
                            } else {
                                error = "رمز درست نیست."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(confirmLabel)
                    }
                }
                if (onForgot != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onForgot, modifier = Modifier.fillMaxWidth()) {
                        Text("رمز را فراموش کرده‌ام")
                    }
                }
            }
        }
    }
}

/** Sets a new pattern after the password was verified in Settings. */
@Composable
fun PatternSetupDialog(onDismiss: () -> Unit, onSubmit: (List<Int>) -> Unit) {
    var firstPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var secondPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var selected by remember { mutableStateOf<List<Int>>(emptyList()) }
    var stage by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    fun reset() {
        firstPattern = emptyList()
        secondPattern = emptyList()
        selected = emptyList()
        stage = 0
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = modalSurfaceColor(),
            border = modalBorderStroke(),
            tonalElevation = if (isPureBlackTheme()) 0.dp else 4.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "تعیین الگوی ورود",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = when {
                        stage == 0 -> "الگو را رسم کنید (حداقل ۴ نقطهٔ متمایز)."
                        secondPattern.isNotEmpty() -> "الگو ثبت شد."
                        else -> "برای اطمینان، همان الگو را دوباره رسم کنید."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                PatternPad(
                    selected = selected,
                    onSelectedChange = { selected = it },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onComplete = { drawn ->
                        error = null
                        if (stage == 0) {
                            if (!LockSecretHasher.isValidPattern(drawn)) {
                                error = "الگو باید حداقل ۴ نقطهٔ متمایز داشته باشد."
                                selected = emptyList()
                            } else {
                                firstPattern = drawn
                                stage = 1
                                selected = emptyList()
                            }
                        } else if (drawn != firstPattern) {
                            error = "الگو با بار اول یکسان نیست. دوباره تلاش کنید."
                            reset()
                        } else {
                            secondPattern = drawn
                            selected = drawn
                        }
                    }
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            reset()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = {
                            if (secondPattern.isEmpty()) {
                                error = "برای ثبت الگو، آن را دوباره رسم کنید."
                            } else {
                                onSubmit(secondPattern)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره")
                    }
                }
            }
        }
    }
}

/** Sets a new password after the device credential proved ownership. */
@Composable
fun NewPasswordDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = modalSurfaceColor(),
            border = modalBorderStroke(),
            tonalElevation = if (isPureBlackTheme()) 0.dp else 4.dp
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "تعیین رمز تازه",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "هویت شما تأیید شد. رمز تازهٔ برنامه را وارد کنید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = password,
                    onValueChange = {
                        password = it.take(LockSecretHasher.MAX_PASSWORD_LENGTH)
                        error = null
                    },
                    label = { Text("رمز تازه") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = confirm,
                    onValueChange = {
                        confirm = it.take(LockSecretHasher.MAX_PASSWORD_LENGTH)
                        error = null
                    },
                    label = { Text("تکرار رمز تازه") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("انصراف")
                    }
                    Button(
                        onClick = {
                            when {
                                !LockSecretHasher.isValidPassword(password) ->
                                    error = "رمز باید حداقل ${LockSecretHasher.MIN_PASSWORD_LENGTH} کاراکتر باشد."

                                password != confirm -> error = "رمز و تکرار آن یکسان نیستند."

                                else -> onSubmit(password)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره")
                    }
                }
            }
        }
    }
}
