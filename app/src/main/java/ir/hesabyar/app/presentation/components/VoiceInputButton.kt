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
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.hesabyar.app.data.voice.TinyAsrEngine

/**
 * Compact trailing mic button for **non-numeric** text fields only.
 * Powered offline on-device by Telegram `TinyASR` (`fa.tzf.gz` + `silero_vad.onnx.gz`).
 *
 * Behavior:
 * - Requests `RECORD_AUDIO` only on tap.
 * - First tap extracts the compressed models once into `filesDir/tinyasr/`.
 * - Streams partial Persian text live, appending cleanly after any existing text inside the field.
 * - Tapping again stops recording and commits the second-pass `beam=4` transcript.
 */
@Composable
fun VoiceInputButton(
    currentValue: String,
    onTextResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!TinyAsrEngine.isSupported()) return

    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var sessionId by remember { mutableIntStateOf(-1) }
    var basePrefix by remember { mutableStateOf("") }

    fun mergeText(spoken: String): String {
        val clean = spoken.trim()
        if (clean.isEmpty()) return basePrefix
        return if (basePrefix.isBlank()) clean else "${basePrefix.trimEnd()} $clean"
    }

    fun start() {
        basePrefix = currentValue
        sessionId = TinyAsrEngine.startDictation(
            context = context,
            onPartial = { partial -> onTextResult(mergeText(partial)) },
            onFinal = { finalText -> onTextResult(mergeText(finalText)) },
            onStateChanged = { loading, listening ->
                isLoading = loading
                isListening = listening
            },
            onError = { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            start()
        } else {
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
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_pulse_scale"
    )

    IconButton(
        onClick = {
            if (isLoading || isListening) {
                TinyAsrEngine.stopDictation(sessionId)
                return@IconButton
            }
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                start()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        modifier = modifier
    ) {
        when {
            isLoading -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp
            )
            isListening -> Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = "توقف ضبط صدا",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .size(22.dp)
                    .scale(pulseScale)
            )
            else -> Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = "گفتار به متن آفلاین",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
