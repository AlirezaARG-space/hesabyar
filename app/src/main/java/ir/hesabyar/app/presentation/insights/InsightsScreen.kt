package ir.hesabyar.app.presentation.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.analytics.BucketSplit
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.bucketColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation

/**
 * Monthly 50/30/20 insight: the month's income suggests a share for each bucket, and the user
 * records actual amounts through the month with the plus button on each card. The plus opens a
 * small dialog so the keyboard cannot cover the number being typed. A wrong entry can be deleted
 * from the same card. The month starts at the install month and can move forward
 * to the running month. Categories and transactions are not mapped to buckets.
 * Amounts go through [privateMoney], so privacy mode masks them all.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(onBack: () -> Unit, viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "تحلیل ۵۰/۳۰/۲۰",
                icon = Icons.Outlined.Insights,
                iconAccent = AppAccents.Violet,
                onBack = onBack
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    MonthHeader(
                        label = state.monthLabel,
                        canGoPreviousMonth = state.canGoPreviousMonth,
                        canGoNextMonth = state.canGoNextMonth,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth
                    )
                }

                item {
                    SummaryCard(state = state)
                }

                item { SectionHeader(title = "سه سهم") }

                val monthKey = "${state.selectedMonth.year}-${state.selectedMonth.month}"
                SpendingBucket.entries.forEach { bucket ->
                    item(key = "bucket-${bucket.name}-$monthKey") {
                        BucketCard(
                            split = state.insight.splitFor(bucket),
                            hasIncome = state.insight.hasIncome,
                            unit = state.amountUnit,
                            monthKey = monthKey,
                            entries = state.entriesByBucket[bucket].orEmpty(),
                            onAdd = { amount -> viewModel.addToBucket(bucket, amount) },
                            onDeleteEntry = viewModel::removeEntry
                        )
                    }
                }

                item {
                    Text(
                        text = "پیشنهادها فقط راهنما هستند و سقف نیستند. مبالغی که با دکمهٔ + ثبت " +
                            "می‌کنید فقط روی همین دستگاه و برای همین ماه ذخیره می‌شوند و هر ثبت " +
                            "را می‌توانید از همان کارت حذف کنید. درآمد از تراکنش‌های درآمدی همین " +
                            "ماه گرفته می‌شود؛ انتقال بین حساب‌های خودتان درآمد نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Month navigation for the insight. In RTL the right chevron goes to the previous month and the
 * left one to the next. Previous stops at the install month; next stops at the running month.
 */
@Composable
private fun MonthHeader(
    label: String,
    canGoPreviousMonth: Boolean,
    canGoNextMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousMonth, enabled = canGoPreviousMonth) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = "ماه قبل",
                    tint = if (canGoPreviousMonth) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    }
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onNextMonth, enabled = canGoNextMonth) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = "ماه بعد",
                    tint = if (canGoNextMonth) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    }
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(state: InsightsUiState) {
    val insight = state.insight
    val unit = state.amountUnit
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "درآمد این ماه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = privateMoney(insight.incomeRials, unit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ثبت‌شده در سه سهم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = privateMoney(insight.totalRecordedRials, unit),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))

            if (insight.hasIncome) {
                Text(
                    text = "پیشنهاد ۵۰/۳۰/۲۰ بر پایهٔ همین درآمد: ۵۰٪ نیازها، ۳۰٪ خواسته‌ها و " +
                        "۲۰٪ پس‌انداز و بدهی.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                val unallocated = insight.incomeRials - insight.totalRecordedRials
                Text(
                    text = if (unallocated >= 0L) {
                        "باقی‌مانده از درآمد: ${privateMoney(unallocated, unit)}"
                    } else {
                        "مبالغ ثبت‌شده از درآمد این ماه ${privateMoney(-unallocated, unit)} بیشتر است."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (unallocated >= 0L) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
            } else {
                Text(
                    text = "برای این ماه درآمدی ثبت نشده است. می‌توانید مبالغ هر سهم را دستی ثبت " +
                        "کنید، اما درصدها و پیشنهادها تا ثبت درآمد نمایش داده نمی‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun BucketCard(
    split: BucketSplit,
    hasIncome: Boolean,
    unit: AmountUnit,
    monthKey: String,
    entries: List<BucketEntry>,
    onAdd: (Long) -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    val bucket = split.bucket
    val color = bucketColor(bucket)
    val fraction = if (split.recommendedRials > 0L) {
        split.recordedRials.toFloat() / split.recommendedRials.toFloat()
    } else {
        0f
    }
    var showAddDialog by rememberSaveable(monthKey, bucket) { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bucket.labelFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${PersianDigits.toPersian(bucket.recommendedPercent)}٪ از درآمد",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "افزودن مبلغ به ${bucket.labelFa}",
                        tint = color
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = bucket.explanationFa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "پیشنهاد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = privateMoney(split.recommendedRials, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "ثبت‌شده",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = privateMoney(split.recordedRials, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            BucketBar(fraction = fraction, color = color)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (hasIncome) {
                        "${split.percentOfIncome?.let { PersianDigits.toPersian(it) } ?: "0"}٪ از درآمد"
                    } else {
                        "بدون درآمد"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = differenceLabel(split = split, hasIncome = hasIncome, unit = unit),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasIncome && split.overRecommended) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (entries.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 10.dp))
                Text(
                    text = "ثبت‌های این ماه — برای اصلاح هر کدام را حذف کنید",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                entries.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = privateMoney(entry.amountRials, unit),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteEntry(entry.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "حذف این ثبت از ${bucket.labelFa}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    // A dialog keeps the keyboard from covering the field: the platform pans the dialog window so
    // the user can always read the digits being typed, even on small screens.
    if (showAddDialog) {
        AddBucketAmountDialog(
            bucketLabel = bucket.labelFa,
            hint = amountHint(split, unit),
            unit = unit,
            onDismiss = { showAddDialog = false },
            onAdd = { amount ->
                onAdd(amount)
                showAddDialog = false
            }
        )
    }
}

/**
 * Small amount entry for one bucket. The typed value is cleared when the dialog closes, so every
 * opening starts from zero as the user expects.
 */
@Composable
private fun AddBucketAmountDialog(
    bucketLabel: String,
    hint: String,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onAdd: (Long) -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    val parsed = MoneyFormatter.parseToRials(input, unit)
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = { Text("افزودن مبلغ به $bucketLabel") },
        text = {
            Column {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = input,
                    onValueChange = { value ->
                        input = PersianDigits.normalize(value)
                            .filter { it.isDigit() }
                            .take(15)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    label = { Text("مبلغ") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    visualTransformation = ThousandsSeparatorVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = parsed
                    if (amount != null && amount > 0L) onAdd(amount)
                },
                enabled = parsed != null && parsed > 0L
            ) {
                Text("افزودن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

/**
 * The visible hint carries the app's suggestion for this bucket: the recommended amount still
 * unrecorded, or the whole recommendation when nothing has been added yet. With no income there is
 * no recommendation, so a neutral example is shown.
 */
@Composable
private fun amountHint(split: BucketSplit, unit: AmountUnit): String {
    val suggestion = when {
        split.remainingRials > 0L -> split.remainingRials
        split.recommendedRials > 0L -> split.recommendedRials
        else -> 1_000_000L
    }
    return "مثلاً ${privateMoney(suggestion, unit)}"
}

@Composable
private fun differenceLabel(split: BucketSplit, hasIncome: Boolean, unit: AmountUnit): String = when {
    !hasIncome -> "پس از ثبت درآمد"

    split.recordedRials == 0L -> "هنوز مبلغی ثبت نشده"

    split.overRecommended ->
        "بیش از سهم: ${privateMoney(split.differenceRials, unit)}"

    else -> "باقی سهم: ${privateMoney(-split.differenceRials, unit)}"
}

@Composable
private fun BucketBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}
