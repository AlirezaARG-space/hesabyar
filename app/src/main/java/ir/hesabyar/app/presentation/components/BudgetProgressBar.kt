package ir.hesabyar.app.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.presentation.theme.mix

/**
 * Thin animated budget bar used by the dashboard cards and the budget screen. The track stays
 * neutral; the fill turns into an error gradient as soon as spending passes the limit.
 */
@Composable
fun BudgetProgressBar(
    fraction: Float,
    overBudget: Boolean,
    modifier: Modifier = Modifier,
) {
    val target = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 600),
        label = "progress",
    )
    val primary = MaterialTheme.colorScheme.primary
    val error = MaterialTheme.colorScheme.error
    val fillBrush = if (overBudget) {
        Brush.horizontalGradient(listOf(error.mix(Color.White, 0.18f), error))
    } else {
        Brush.horizontalGradient(listOf(primary.mix(Color.White, 0.22f), primary))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)),
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(fillBrush),
            )
        }
    }
}
