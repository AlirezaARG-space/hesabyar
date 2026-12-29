package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.modalSurfaceColor
import ir.hesabyar.app.util.JalaliCalendar
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.PersianDigits

/**
 * Self-contained Jalali date picker (no external calendar dependency).
 * Empty cells before the 1st keep the Persian week grid aligned.
 *
 * When [maxDate] is set, later days are disabled and the «next month» arrow stops at that
 * month, so callers can forbid future dates (e.g. manual transactions). [minDate] works the same
 * way in the other direction, for deadlines that cannot be in the past.
 */
@Composable
fun JalaliDatePickerDialog(
    initialDate: JalaliDate = JalaliDate.today(),
    maxDate: JalaliDate? = null,
    minDate: JalaliDate? = null,
    onDismiss: () -> Unit,
    onConfirm: (JalaliDate) -> Unit,
    confirmLabel: String = "تأیید"
) {
    val startDate = when {
        minDate != null && initialDate < minDate -> minDate
        maxDate != null && initialDate > maxDate -> maxDate
        else -> initialDate
    }
    var viewYear by remember(startDate) { mutableIntStateOf(startDate.year) }
    var viewMonth by remember(startDate) { mutableIntStateOf(startDate.month) }
    var pendingDate by remember(startDate) { mutableStateOf(startDate) }

    val canGoNextMonth = maxDate == null ||
        viewYear < maxDate.year ||
        (viewYear == maxDate.year && viewMonth < maxDate.month)
    val canGoPreviousMonth = minDate == null ||
        viewYear > minDate.year ||
        (viewYear == minDate.year && viewMonth > minDate.month)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(pendingDate) }) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "انتخاب تاریخ", style = MaterialTheme.typography.titleMedium)
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (viewMonth == 1) {
                                viewYear -= 1
                                viewMonth = 12
                            } else {
                                viewMonth -= 1
                            }
                        },
                        enabled = canGoPreviousMonth
                    ) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "ماه قبل")
                    }
                    Text(
                        text = "${JalaliCalendar.MONTH_NAMES[viewMonth - 1]} ${PersianDigits.toPersian(viewYear)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = {
                            if (viewMonth == 12) {
                                viewYear += 1
                                viewMonth = 1
                            } else {
                                viewMonth += 1
                            }
                        },
                        enabled = canGoNextMonth
                    ) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "ماه بعد")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach { label ->
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                val daysInMonth = JalaliCalendar.daysInMonth(viewYear, viewMonth)
                val firstWeekday = JalaliDate(viewYear, viewMonth, 1).weekdayIndex()
                val cells: List<Int?> = buildList {
                    repeat(firstWeekday) { add(null) }
                    for (day in 1..daysInMonth) add(day)
                    while (size % 7 != 0) add(null)
                }

                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        week.forEach { day ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day != null) {
                                    val date = JalaliDate(viewYear, viewMonth, day)
                                    val enabled = (maxDate == null || date <= maxDate) &&
                                        (minDate == null || date >= minDate)
                                    val isSelected = pendingDate == date
                                    Surface(
                                        onClick = {
                                            pendingDate = date
                                        },
                                        enabled = enabled,
                                        shape = CircleShape,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color.Transparent
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier.size(36.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = PersianDigits.toPersian(day),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                fontWeight = if (isSelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        containerColor = modalSurfaceColor(),
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape)
    )
}
