package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.analytics.BucketSplit
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.presentation.theme.bucketColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.PersianDigits
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Interactive 50/30/20 donut based on the month's manual amounts.
 *
 * Only buckets with a recorded amount get a slice, so the chart grows with the user instead of
 * showing empty wedges. Tapping a slice (or its legend chip) selects it and the line under the
 * chart shows the amount and its share of the month's income — the touch equivalent of a tooltip.
 * Amounts go through [privateMoney], so privacy mode masks the total and the detail line.
 */
@Composable
fun BucketDonut(
    splits: List<BucketSplit>,
    incomeRials: Long,
    unit: AmountUnit,
    modifier: Modifier = Modifier,
) {
    val slices = splits.filter { it.recordedRials > 0L }
    val totalRials = slices.sumOf { it.recordedRials }
    var selected by remember(slices.map { it.bucket }) { mutableStateOf<SpendingBucket?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .size(160.dp)
                    .pointerInput(slices) {
                        detectTapGestures { position ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = position.x - center.x
                            val dy = position.y - center.y
                            val radius = minOf(size.width, size.height).toFloat() / 2f
                            val distance = hypot(dx, dy)
                            if (distance > radius || distance < radius * 0.32f) return@detectTapGestures
                            val degrees = ((atan2(dy, dx) * 180f / PI.toFloat()) + 90f + 360f) % 360f
                            var cursor = 0f
                            slices.forEach { slice ->
                                val sweep = sweepOf(slice, totalRials)
                                if (degrees < cursor + sweep) {
                                    selected = if (selected == slice.bucket) null else slice.bucket
                                    return@detectTapGestures
                                }
                                cursor += sweep
                            }
                        }
                    },
            ) {
                val baseStroke = 22.dp.toPx()
                val selectedStroke = 30.dp.toPx()
                var startAngle = -90f
                slices.forEach { slice ->
                    val isSelected = selected == slice.bucket
                    val stroke = if (isSelected) selectedStroke else baseStroke
                    val inset = selectedStroke / 2f
                    drawArc(
                        color = bucketColor(slice.bucket).copy(
                            alpha = if (selected == null || isSelected) 1f else 0.32f,
                        ),
                        startAngle = startAngle,
                        sweepAngle = sweepOf(slice, totalRials),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        style = Stroke(width = stroke),
                    )
                    startAngle += sweepOf(slice, totalRials)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ثبت‌شده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = privateMoney(totalRials, unit, withUnit = false),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = unit.labelFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 22.dp),
            contentAlignment = Alignment.Center,
        ) {
            val chosen = slices.firstOrNull { it.bucket == selected }
            if (chosen == null) {
                Text(
                    text = "برای دیدن مبلغ و سهم هر بخش، روی نمودار بزنید.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(bucketColor(chosen.bucket), RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${chosen.bucket.labelFa}: " +
                            privateMoney(chosen.recordedRials, unit) +
                            " — " + shareLabel(chosen, incomeRials),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ordered = slices
            ordered.forEach { slice ->
                Surface(
                    onClick = {
                        selected = if (selected == slice.bucket) null else slice.bucket
                    },
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(bucketColor(slice.bucket), RoundedCornerShape(50)),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = slice.bucket.labelFa,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun sweepOf(split: BucketSplit, totalRials: Long): Float =
    if (totalRials <= 0L) 0f else split.recordedRials.toFloat() / totalRials.toFloat() * 360f

private fun shareLabel(split: BucketSplit, incomeRials: Long): String =
    if (incomeRials > 0L && split.percentOfIncome != null) {
        "${PersianDigits.toPersian(split.percentOfIncome)}٪ از درآمد"
    } else {
        "بدون درآمد"
    }
