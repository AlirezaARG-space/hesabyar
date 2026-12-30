package ir.hesabyar.app.presentation.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import ir.hesabyar.app.data.voice.TinyAsrEngine
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.modalSurfaceColor

private enum class VoiceUiState {
    IDLE,
    LOADING,
    LISTENING,
    FINALIZING,
    PREVIEW
}

/**
 * Walkie-talkie (Hold-to-Talk) trailing mic button for **non-numeric** text fields only.
 * Powered offline on-device by Telegram `TinyASR` (`fa.tzf` + `silero_vad.onnx`).
 *
 * Interaction:
 * - Hold the mic button and speak; a floating preview bar appears above the text box.
 * - Release to finish decoding.
 * - Tap Cancel (`×`) to discard the recognized text, or Approve (`✓`) to inject it into the field.
 */
@Composable
fun VoiceInputButton(
    currentValue: String,
    onTextResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!TinyAsrEngine.isSupported()) return

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var uiState by remember { mutableStateOf(VoiceUiState.IDLE) }
    var sessionId by remember { mutableIntStateOf(-1) }
    var transcript by remember { mutableStateOf("") }

    fun dismissPreview() {
        if (sessionId > 0) {
            TinyAsrEngine.stopDictation(sessionId)
            sessionId = -1
        }
        transcript = ""
        uiState = VoiceUiState.IDLE
    }

    fun approvePreview() {
        val spoken = transcript.trim()
        if (spoken.isNotEmpty()) {
            val merged = if (currentValue.isBlank()) spoken else "${currentValue.trimEnd()} $spoken"
            onTextResult(merged)
        }
        dismissPreview()
    }

    fun beginHold() {
        if (uiState == VoiceUiState.LISTENING || uiState == VoiceUiState.LOADING) return
        transcript = ""
        uiState = VoiceUiState.LOADING
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        sessionId = TinyAsrEngine.startDictation(
            context = context,
            onPartial = { partial ->
                if (partial.isNotBlank()) transcript = partial
            },
            onFinal = { finalText ->
                val clean = finalText.trim()
                if (clean.isNotEmpty()) {
                    transcript = clean
                    uiState = VoiceUiState.PREVIEW
                } else if (transcript.isNotBlank()) {
                    uiState = VoiceUiState.PREVIEW
                } else {
                    uiState = VoiceUiState.IDLE
                    Toast.makeText(context, "صدایی تشخیص داده نشد.", Toast.LENGTH_SHORT).show()
                }
            },
            onStateChanged = { loading, listening ->
                when {
                    loading -> uiState = VoiceUiState.LOADING
                    listening -> uiState = VoiceUiState.LISTENING
                }
            },
            onError = { message ->
                uiState = VoiceUiState.IDLE
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    fun endHold() {
        if (uiState == VoiceUiState.LISTENING || uiState == VoiceUiState.LOADING) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            uiState = VoiceUiState.FINALIZING
            TinyAsrEngine.stopDictation(sessionId)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "برای تبدیل گفتار به متن، اجازه دسترسی به میکروفون لازم است.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (sessionId > 0) {
                TinyAsrEngine.stopDictation(sessionId)
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_pulse_scale"
    )

    val popupOffsetY = with(density) { (-62).dp.roundToPx() }
    val showPopup = uiState != VoiceUiState.IDLE

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (showPopup) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(x = 0, y = popupOffsetY),
                onDismissRequest = {
                    if (uiState == VoiceUiState.PREVIEW) dismissPreview()
                },
                properties = PopupProperties(focusable = false)
            ) {
                val shape = RoundedCornerShape(14.dp)
                Surface(
                    shape = shape,
                    color = modalSurfaceColor(),
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .widthIn(min = 210.dp, max = 330.dp)
                        .modalBorder(shape)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (uiState) {
                            VoiceUiState.LOADING -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "در حال آماده‌سازی...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            VoiceUiState.LISTENING -> {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                                Text(
                                    text = transcript.ifBlank { "در حال شنیدن... رها کنید" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            VoiceUiState.FINALIZING -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "در حال تبدیل...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            VoiceUiState.PREVIEW -> {
                                Text(
                                    text = transcript,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .heightIn(max = 72.dp)
                                        .verticalScroll(rememberScrollState())
                                )
                                Spacer(Modifier.width(2.dp))
                                IconButton(
                                    onClick = ::dismissPreview,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "لغو متن",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = ::approvePreview,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "تأیید و درج در فیلد",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            VoiceUiState.IDLE -> Unit
                        }
                    }
                }
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (uiState == VoiceUiState.LISTENING) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    }
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!hasPerm) {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                return@detectTapGestures
                            }
                            beginHold()
                            try {
                                tryAwaitRelease()
                            } finally {
                                endHold()
                            }
                        }
                    )
                }
        ) {
            when (uiState) {
                VoiceUiState.LOADING, VoiceUiState.FINALIZING -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                VoiceUiState.LISTENING -> Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "در حال ضبط صدا",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .size(20.dp)
                        .scale(pulseScale)
                )
                else -> Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "نگه دارید و صحبت کنید",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
