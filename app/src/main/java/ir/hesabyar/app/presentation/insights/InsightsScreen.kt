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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.analytics.BucketSplit
import ir.hesabyar.app.domain.analytics.FiftyThirtyTwentyInsight
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.presentation.components.CategoryIcons
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.bucketColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.PersianDigits

/**
 * Monthly 50/30/20 insight: income, the recommended split, actual spending per bucket and the
 * category→bucket mapping. Amounts go through [privateMoney], so privacy mode masks them all.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    onBack: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("تحلیل ۵۰/۳۰/۲۰", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "بازگشت",
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    MonthHeader(
                        label = state.monthLabel,
                        canGoNextMonth = state.canGoNextMonth,
                        onPreviousMonth = viewModel::previousMonth,
                        onNextMonth = viewModel::nextMonth,
                    )
                }

                item {
                    SummaryCard(state = state)
                }

                item { SectionHeader(title = "سه سهم") }

                item {
                    BucketCard(
                        split = state.insight.splitFor(SpendingBucket.NEEDS),
                        insight = state.insight,
                        unit = state.amountUnit,
                    )
                }
                item {
                    BucketCard(
                        split = state.insight.splitFor(SpendingBucket.WANTS),
                        insight = state.insight,
                        unit = state.amountUnit,
                    )
                }
                item {
                    BucketCard(
                        split = state.insight.splitFor(SpendingBucket.SAVINGS),
                        insight = state.insight,
                        unit = state.amountUnit,
                    )
                }

                if (state.insight.unassignedExpenseRials > 0L) {
                    item {
                        UnassignedCard(
                            amountRials = state.insight.unassignedExpenseRials,
                            count = state.insight.unassignedCount,
                            unit = state.amountUnit,
                        )
                    }
                }

                item {
                    Text(
                        text = "انتقال بین حساب‌های خودتان نه درآمد است و نه هزینه، پس در هیچ سهمی " +
                            "شمرده نمی‌شود. مبالغ قلک پس‌انداز هم چون تراکنش نیستند در این تحلیل " +
                            "نمی‌آیند؛ برای دیدن پس‌انداز در سهم بیست‌درصدی، تراکنش‌های دستهٔ " +
                            "«پس‌انداز» را ثبت کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }

                item {
                    SectionHeader(title = "نگاشت دسته‌ها")
                }

                item {
                    Text(
                        text = "هر دستهٔ هزینه را به یکی از سه سهم نسبت دهید. تغییرها فوراً ذخیره " +
                            "می‌شوند و ماه‌های قبلی هم با همین نگاشت دوباره محاسبه می‌شوند. " +
                            "دستهٔ «تعیین‌نشده» در سه سهم شمرده نمی‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                if (state.categoryRows.isEmpty()) {
                    item {
                        Text(
                            text = "دستهٔ هزینه‌ای ثبت نشده است.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    items(state.categoryRows, key = { "category-${it.categoryId}" }) { row ->
                        CategoryBucketCard(
                            row = row,
                            unit = state.amountUnit,
                            onBucketChange = { bucket -> viewModel.setBucket(row.categoryId, bucket) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    label: String,
    canGoNextMonth: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Outlined.ChevronRight, contentDescription = "ماه قبل")
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNextMonth, enabled = canGoNextMonth) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = "ماه بعد",
                    tint = if (canGoNextMonth) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    },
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
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "درآمد این ماه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = privateMoney(insight.incomeRials, unit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "هزینهٔ ثبت‌شده",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = privateMoney(insight.totalExpenseRials, unit),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(12.dp))

            if (insight.hasIncome) {
                Text(
                    text = "پیشنهاد ۵۰/۳۰/۲۰ بر پایهٔ همین درآمد: " +
                        "${privateMoney(insight.splitFor(SpendingBucket.NEEDS).recommendedRials, unit)}، " +
                        "${privateMoney(insight.splitFor(SpendingBucket.WANTS).recommendedRials, unit)} و " +
                        "${privateMoney(insight.splitFor(SpendingBucket.SAVINGS).recommendedRials, unit)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                val balance = insight.balanceRials
                Text(
                    text = if (balance >= 0L) {
                        "باقی‌ماندهٔ درآمد پس از هزینه‌ها: ${privateMoney(balance, unit)}"
                    } else {
                        "هزینه‌ها از درآمد این ماه ${privateMoney(-balance, unit)} بیشتر است."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (balance >= 0L) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            } else {
                Text(
                    text = "برای این ماه درآمدی ثبت نشده است. قاعدهٔ ۵۰/۳۰/۲۰ نسبت به درآمد " +
                        "سنجیده می‌شود؛ با ثبت درآمد (مثلاً حقوق) سهم‌های پیشنهادی محاسبه می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun BucketCard(
    split: BucketSplit,
    insight: FiftyThirtyTwentyInsight,
    unit: AmountUnit,
) {
    val bucket = split.bucket
    val color = bucketColor(bucket)
    val fraction = if (split.recommendedRials > 0L) {
        split.actualRials.toFloat() / split.recommendedRials.toFloat()
    } else {
        0f
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(color),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bucket.labelFa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${PersianDigits.toPersian(bucket.recommendedPercent)}٪ از درآمد",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = bucket.explanationFa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "پیشنهاد",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = privateMoney(split.recommendedRials, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "خرج‌کرده",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = privateMoney(split.actualRials, unit),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = color,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            BucketBar(fraction = fraction, color = color)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (insight.hasIncome) {
                        "${split.percentOfIncome?.let { PersianDigits.toPersian(it) } ?: "—"}٪ از درآمد"
                    } else {
                        "بدون درآمد"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = differenceLabel(split = split, hasIncome = insight.hasIncome, unit = unit),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (insight.hasIncome && split.overRecommended) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun differenceLabel(split: BucketSplit, hasIncome: Boolean, unit: AmountUnit): String =
    when {
        !hasIncome -> "پس از ثبت درآمد"
        split.actualRials == 0L -> "هنوز هزینه‌ای ثبت نشده"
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
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color),
            )
        }
    }
}

@Composable
private fun UnassignedCard(amountRials: Long, count: Int, unit: AmountUnit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "بدون دسته‌بندی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${PersianDigits.toPersian(count)} تراکنش",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = privateMoney(amountRials, unit),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "این هزینه‌ها در سه سهم بالا شمرده نشده‌اند. با انتخاب دسته در فرم تراکنش، " +
                    "تحلیل دقیق‌تر می‌شود؛ نگاشت دسته‌ها در پایین مشخص می‌کند هر دسته به کدام " +
                    "سهم برود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryBucketCard(
    row: CategoryBucketRow,
    unit: AmountUnit,
    onBucketChange: (SpendingBucket?) -> Unit,
) {
    var expanded by remember(row.categoryId) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = CategoryIcons.iconFor(row.iconName),
                contentDescription = null,
                tint = row.bucket?.let { bucketColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (row.spentRials > 0L) {
                        "${privateMoney(row.spentRials, unit)} این ماه"
                    } else {
                        "بدون هزینه در این ماه"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it },
            ) {
                OutlinedTextField(
                    value = row.bucket?.shortLabel() ?: "تعیین‌نشده",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelMedium,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .width(126.dp),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("تعیین‌نشده") },
                        onClick = {
                            expanded = false
                            onBucketChange(null)
                        },
                    )
                    SpendingBucket.entries.forEach { bucket ->
                        DropdownMenuItem(
                            text = { Text(bucket.labelFa) },
                            onClick = {
                                expanded = false
                                onBucketChange(bucket)
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Short label so the dropdown fits on a 360dp row; the full name is in the menu. */
private fun SpendingBucket.shortLabel(): String = when (this) {
    SpendingBucket.SAVINGS -> "پس‌انداز"
    else -> labelFa
}
