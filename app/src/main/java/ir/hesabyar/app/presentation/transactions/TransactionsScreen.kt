package ir.hesabyar.app.presentation.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.BankLogo
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.TransactionDayHeader
import ir.hesabyar.app.presentation.components.TransactionRow
import ir.hesabyar.app.presentation.components.cardLabel
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.expenseColor
import ir.hesabyar.app.presentation.theme.incomeColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    onAddAccount: () -> Unit,
    onOpenTransaction: (Long) -> Unit,
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddTransaction by rememberSaveable { mutableStateOf(false) }
    var showAdvancedDrawer by rememberSaveable { mutableStateOf(false) }
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val isPureBlack = background == Color.Black

    Scaffold(
        containerColor = background,
        topBar = {
            AppTopBar(
                title = "تراکنش‌ها",
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                iconAccent = AppAccents.Violet
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTransaction = true },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("ثبت تراکنش", fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    if (isPureBlack) {
                        Brush.verticalGradient(colors = listOf(Color.Black, Color.Black))
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(primary.copy(alpha = 0.07f), background)
                        )
                    }
                )
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp)
            ) {
                // Date badge shaped like Dashboard's header badge (prev/next only; no date picker).
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surface,
                        tonalElevation = if (isPureBlack) 0.dp else 1.dp,
                        border = BorderStroke(
                            width = if (isPureBlack) 1.5.dp else 1.2.dp,
                            color = if (isPureBlack) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = viewModel::previousPeriod,
                                enabled = state.scope != TransactionScope.ALL,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    contentDescription = "دوره قبل",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = state.periodLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = viewModel::nextPeriod,
                                enabled = state.scope != TransactionScope.ALL && state.canGoNext,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.ChevronLeft,
                                    contentDescription = "دوره بعد",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Right side (RTL start): period scope chips. Left edge stays open for the flag tab.
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, end = 108.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TransactionScope.entries.forEach { scope ->
                            FilterChip(
                                selected = state.scope == scope,
                                onClick = { viewModel.setScope(scope) },
                                label = { Text(scope.label, maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = scopeIcon(scope),
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                item {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = state.selectedAccountId == null,
                                onClick = { viewModel.setAccount(null) },
                                label = { Text("همه کارت‌ها") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CreditCard,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                        items(state.accounts, key = { it.id }) { account ->
                            FilterChip(
                                selected = state.selectedAccountId == account.id,
                                onClick = { viewModel.setAccount(account.id) },
                                label = { Text(account.cardLabel()) },
                                leadingIcon = {
                                    BankLogo(
                                        bankName = account.bankName,
                                        colorHex = account.colorHex,
                                        size = 20.dp
                                    )
                                }
                            )
                        }
                    }
                }

                item {
                    val hasAnyExtraFilter = state.onlyWithReceipt ||
                        state.onlyWithTrackingCode ||
                        state.searchQuery.isNotBlank() ||
                        state.selectedCategoryIds.isNotEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            colors = appTextFieldColors(),
                            value = state.searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            placeholder = {
                                Text(
                                    text = "جستجو در تراکنش‌ها...",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "جستجو",
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "پاک کردن جستجو",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "دارای :",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                        val filterListState = androidx.compose.foundation.lazy.rememberLazyListState()
                        ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = filterListState) {
                            LazyRow(
                                state = filterListState,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = state.onlyWithReceipt,
                                        onClick = viewModel::toggleOnlyWithReceipt,
                                        label = { Text("رسید", maxLines = 1) }
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = state.onlyWithTrackingCode,
                                        onClick = viewModel::toggleOnlyWithTrackingCode,
                                        label = { Text("شماره پیگیری", maxLines = 1) }
                                    )
                                }
                                if (hasAnyExtraFilter) {
                                    item {
                                        FilterChip(
                                            selected = false,
                                            onClick = viewModel::clearExtraFilters,
                                            label = { Text("حذف فیلتر", maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                labelColor = expenseColor
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryCard(
                            title = "جمع درآمد",
                            amountRials = state.incomeRials,
                            unit = state.amountUnit,
                            color = incomeColor,
                            icon = Icons.Outlined.ArrowDownward,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryCard(
                            title = "جمع هزینه",
                            amountRials = state.expenseRials,
                            unit = state.amountUnit,
                            color = expenseColor,
                            icon = Icons.Outlined.ArrowUpward,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TransactionFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.filter == filter,
                                onClick = { viewModel.setFilter(filter) },
                                label = { Text(filter.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = filterIcon(filter),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${PersianDigits.toPersian(state.totalCount)} تراکنش",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                if (state.sections.isEmpty() && !state.isLoading) {
                    item {
                        EmptyState(
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                            title = "تراکنشی پیدا نشد",
                            subtitle = "با دکمه + یا تغییر فیلترها تراکنش‌ها را ببینید."
                        )
                    }
                } else {
                    state.sections.forEach { section ->
                        item(key = "header-${section.title}") {
                            TransactionDayHeader(title = section.title)
                        }
                        items(section.transactions, key = { it.id }) { transaction ->
                            TransactionRow(
                                transaction = transaction,
                                showDate = false,
                                onClick = { onOpenTransaction(transaction.id) }
                            )
                        }
                    }
                }
            }

            // Physical LEFT-edge flag handle right below the date badge (tap or drag right to open).
            if (!showAdvancedDrawer) {
                AdvancedFilterFlagTab(
                    activeCount = state.selectedCategoryIds.size,
                    isPureBlack = isPureBlack,
                    onOpen = { showAdvancedDrawer = true },
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .padding(top = 60.dp)
                )
            }

            // Animated backdrop scrim.
            AnimatedVisibility(
                visible = showAdvancedDrawer,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(180))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (isPureBlack) 0.72f else 0.48f))
                        .clickable { showAdvancedDrawer = false }
                )
            }

            // Animated pull-out sidebar sliding from the physical LEFT edge.
            AnimatedVisibility(
                visible = showAdvancedDrawer,
                enter = slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { -it }
                ) + fadeIn(tween(180)),
                exit = slideOutHorizontally(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    targetOffsetX = { -it }
                ) + fadeOut(tween(150)),
                modifier = Modifier.align(AbsoluteAlignment.TopLeft)
            ) {
                AdvancedCategoryFilterDrawer(
                    categories = state.categories,
                    selectedCategoryIds = state.selectedCategoryIds,
                    matchingCount = state.totalCount,
                    isPureBlack = isPureBlack,
                    onToggleCategory = viewModel::toggleCategoryFilter,
                    onClearCategories = viewModel::clearCategoryFilters,
                    onClose = { showAdvancedDrawer = false }
                )
            }
        }
    }

    if (showAddTransaction) {
        AddTransactionSheet(
            onDismiss = { showAddTransaction = false },
            onSaved = { showAddTransaction = false },
            onAddAccountRequested = {
                showAddTransaction = false
                onAddAccount()
            }
        )
    }
}

@Composable
private fun AdvancedFilterFlagTab(
    activeCount: Int,
    isPureBlack: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    val primary = MaterialTheme.colorScheme.primary
    val hasActive = activeCount > 0
    val borderColor = when {
        hasActive -> primary
        isPureBlack -> MaterialTheme.colorScheme.outline
        else -> primary.copy(alpha = 0.55f)
    }
    val containerColor = when {
        hasActive && isPureBlack -> primary.copy(alpha = 0.22f)
        hasActive -> MaterialTheme.colorScheme.primaryContainer
        isPureBlack -> Color.Black
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = if (hasActive && !isPureBlack) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp))
            .clickable(onClick = onOpen)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onDragEnd = { dragAccumulated = 0f },
                    onDragCancel = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                        if (dragAccumulated > 40f) {
                            dragAccumulated = 0f
                            onOpen()
                        }
                    }
                )
            },
        shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
        color = containerColor,
        shadowElevation = if (isPureBlack) 0.dp else 4.dp,
        border = BorderStroke(if (isPureBlack || hasActive) 1.4.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .padding(start = 8.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = "فیلتر پیشرفته",
                tint = if (hasActive) primary else contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "فیلتر پیشرفته",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 1
            )
            if (hasActive) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = PersianDigits.toPersian(activeCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(borderColor.copy(alpha = 0.85f))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedCategoryFilterDrawer(
    categories: List<Category>,
    selectedCategoryIds: Set<Long>,
    matchingCount: Int,
    isPureBlack: Boolean,
    onToggleCategory: (Long) -> Unit,
    onClearCategories: () -> Unit,
    onClose: () -> Unit
) {
    var categoryQuery by rememberSaveable { mutableStateOf("") }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val normalized = PersianDigits.normalize(categoryQuery).trim().lowercase()
    val visibleCategories = remember(categories, normalized) {
        if (normalized.isEmpty()) {
            categories
        } else {
            categories.filter { it.name.lowercase().contains(normalized) }
        }
    }
    val expenseCategories = remember(visibleCategories) {
        visibleCategories.filter { it.type == TransactionType.EXPENSE }
    }
    val incomeCategories = remember(visibleCategories) {
        visibleCategories.filter { it.type == TransactionType.INCOME }
    }
    val otherCategories = remember(visibleCategories) {
        visibleCategories.filter {
            it.type != TransactionType.EXPENSE && it.type != TransactionType.INCOME
        }
    }

    val drawerShape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
    Surface(
        modifier = Modifier
            .width(282.dp)
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulated = 0f },
                    onDragEnd = { dragAccumulated = 0f },
                    onDragCancel = { dragAccumulated = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulated += dragAmount
                        if (dragAccumulated < -56f) {
                            dragAccumulated = 0f
                            onClose()
                        }
                    }
                )
            },
        shape = drawerShape,
        color = if (isPureBlack) Color.Black else MaterialTheme.colorScheme.surface,
        shadowElevation = if (isPureBlack) 0.dp else 12.dp,
        border = BorderStroke(
            width = if (isPureBlack) 1.4.dp else 1.dp,
            color = if (isPureBlack) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "فیلتر پیشرفته",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (selectedCategoryIds.isEmpty()) {
                                "همه دسته‌بندی‌ها"
                            } else {
                                "${PersianDigits.toPersian(selectedCategoryIds.size)} دسته‌بندی انتخاب شده"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "بستن فیلتر پیشرفته",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            HorizontalDivider(
                color = if (isPureBlack) {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = categoryQuery,
                    onValueChange = { categoryQuery = it.take(40) },
                    placeholder = {
                        Text(
                            text = "جستجوی دسته‌بندی...",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    trailingIcon = {
                        if (categoryQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { categoryQuery = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "پاک کردن",
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick reset chip (text-only; categories deliberately have no icons).
                FilterChip(
                    selected = selectedCategoryIds.isEmpty(),
                    onClick = onClearCategories,
                    label = { Text("همه دسته‌بندی‌ها", maxLines = 1) }
                )

                if (expenseCategories.isNotEmpty()) {
                    CategoryFilterGroup(
                        title = "هزینه‌ها",
                        accent = expenseColor,
                        categories = expenseCategories,
                        selectedIds = selectedCategoryIds,
                        onToggle = onToggleCategory
                    )
                }
                if (incomeCategories.isNotEmpty()) {
                    CategoryFilterGroup(
                        title = "درآمدها",
                        accent = incomeColor,
                        categories = incomeCategories,
                        selectedIds = selectedCategoryIds,
                        onToggle = onToggleCategory
                    )
                }
                if (otherCategories.isNotEmpty()) {
                    CategoryFilterGroup(
                        title = "سایر موارد",
                        accent = MaterialTheme.colorScheme.primary,
                        categories = otherCategories,
                        selectedIds = selectedCategoryIds,
                        onToggle = onToggleCategory
                    )
                }
                if (visibleCategories.isEmpty()) {
                    Text(
                        text = "دسته‌بندی‌ای پیدا نشد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            HorizontalDivider(
                color = if (isPureBlack) {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${PersianDigits.toPersian(matchingCount)} تراکنش منطبق",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onClearCategories,
                        enabled = selectedCategoryIds.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text("پاک کردن", maxLines = 1)
                    }
                    Button(
                        onClick = onClose,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text("تایید", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryFilterGroup(
    title: String,
    accent: Color,
    categories: List<Category>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { category ->
                val selected = category.id in selectedIds
                FilterChip(
                    selected = selected,
                    onClick = { onToggle(category.id) },
                    label = {
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

private fun scopeIcon(scope: TransactionScope): ImageVector = when (scope) {
    TransactionScope.MONTH -> Icons.Outlined.CalendarMonth
    TransactionScope.YEAR -> Icons.Outlined.DateRange
    TransactionScope.ALL -> Icons.Outlined.AllInclusive
}

private fun filterIcon(filter: TransactionFilter): ImageVector = when (filter) {
    TransactionFilter.ALL -> Icons.Outlined.FilterList
    TransactionFilter.INCOME -> Icons.Outlined.ArrowDownward
    TransactionFilter.EXPENSE -> Icons.Outlined.ArrowUpward
}

@Composable
private fun SummaryCard(
    title: String,
    amountRials: Long,
    unit: AmountUnit,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(
                icon = icon,
                size = 34.dp,
                containerColor = color.copy(alpha = 0.18f),
                contentColor = color
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = privateMoney(amountRials, unit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
    }
}
