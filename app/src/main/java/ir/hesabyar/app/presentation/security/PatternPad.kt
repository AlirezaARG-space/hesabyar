package ir.hesabyar.app.presentation.security

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * A 3×3 pattern pad. The finger may pass over a node repeatedly; only the first hit counts.
 * The caller owns [selected] so a setup screen can ask for the pattern twice.
 */
@Composable
fun PatternPad(
    selected: List<Int>,
    onSelectedChange: (List<Int>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onComplete: (List<Int>) -> Unit = {}
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var dragPoint by remember { mutableStateOf<Offset?>(null) }
    val currentOnSelected = rememberUpdatedState(onSelectedChange)
    val currentOnComplete = rememberUpdatedState(onComplete)

    val primary = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    Canvas(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics { contentDescription = "صفحهٔ الگوی ورود" }
            .onSizeChanged { size = it }
            .pointerInput(enabled, size) {
                if (!enabled || size.width == 0) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val points = mutableListOf<Int>()
                    dragPoint = down.position
                    nodeAt(down.position, size)?.let { node ->
                        points += node
                        currentOnSelected.value(points.toList())
                    }
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        dragPoint = change.position
                        nodeAt(change.position, size)?.let { node ->
                            if (node !in points) {
                                points += node
                                currentOnSelected.value(points.toList())
                            }
                        }
                        change.consume()
                    }
                    dragPoint = null
                    currentOnComplete.value(points.toList())
                }
            }
    ) {
        val cell = this.size.width / 3f
        val nodeRadius = cell * 0.085f
        val hitRadius = cell * 0.27f

        fun center(node: Int): Offset {
            val row = node / 3
            val column = node % 3
            return Offset(cell * (column + 0.5f), cell * (row + 0.5f))
        }

        // Connecting lines first, so the nodes sit on top.
        for (i in 0 until selected.lastIndex) {
            drawLine(
                color = primary,
                start = center(selected[i]),
                end = center(selected[i + 1]),
                strokeWidth = cell * 0.035f,
                cap = StrokeCap.Round
            )
        }
        val last = selected.lastOrNull()
        val pointer = dragPoint
        if (last != null && pointer != null) {
            drawLine(
                color = primary.copy(alpha = 0.45f),
                start = center(last),
                end = pointer,
                strokeWidth = cell * 0.03f,
                cap = StrokeCap.Round
            )
        }

        for (node in 0..8) {
            val isSelected = node in selected
            drawCircle(
                color = if (isSelected) primary else idle,
                radius = if (isSelected) nodeRadius * 1.25f else nodeRadius,
                center = center(node),
                style = if (isSelected) {
                    androidx.compose.ui.graphics.drawscope.Fill
                } else {
                    Stroke(width = cell * 0.025f)
                }
            )
            if (isSelected) {
                drawCircle(
                    color = primary.copy(alpha = 0.25f),
                    radius = hitRadius * 0.55f,
                    center = center(node)
                )
            }
        }
    }
}

private fun nodeAt(position: Offset, size: IntSize): Int? {
    if (size.width == 0 || size.height == 0) return null
    val cell = size.width / 3f
    val hitRadius = cell * 0.30f
    for (node in 0..8) {
        val row = node / 3
        val column = node % 3
        val center = Offset(cell * (column + 0.5f), cell * (row + 0.5f))
        if ((position - center).getDistance() <= hitRadius) return node
    }
    return null
}
