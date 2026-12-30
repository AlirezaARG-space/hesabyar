package ir.hesabyar.app.presentation.transactions

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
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
import ir.hesabyar.app.presentation.theme.modalBorderStroke
import ir.hesabyar.app.presentation.theme.modalDividerColor
import ir.hesabyar.app.presentation.theme.modalSurfaceColor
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
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val drawerWidthDp = 286.dp
    val drawerWidthPx = with(density) { drawerWidthDp.toPx() }
    val drawerProgress = remember { Animatable(if (showAdvancedDrawer) 1f else 0f) }
    var isDraggingDrawer by remember { mutableStateOf(false) }
    var dragStartedOpen by remember { mutableStateOf(showAdvancedDrawer) }
    var tabAnchorPx by remember { mutableFloatStateOf(if (showAdvancedDrawer) drawerWidthPx else 0f) }
    var rootTopPx by remember { mutableFloatStateOf(0f) }
    var flagTopPx by remember { mutableFloatStateOf(with(density) { 126.dp.toPx() }) }
    val isListScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
        }
    }
    val isDrawerVisible by remember {
        derivedStateOf { drawerProgress.value > 0.001f }
    }
    val showTabText by remember {
        derivedStateOf {
            val p = drawerProgress.value
            when {
                isDraggingDrawer && !dragStartedOpen -> p <= 0.10f
                isDraggingDrawer && dragStartedOpen -> p < 0.90f
                showAdvancedDrawer -> false
                else -> !isListScrolled
            }
        }
    }

    val openDrawer: () -> Unit = {
        showAdvancedDrawer = true
        isDraggingDrawer = false
        scope.launch {
            drawerProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
            )
            if (!isDraggingDrawer) tabAnchorPx = drawerWidthPx
        }
    }
    val closeDrawer: () -> Unit = {
        showAdvancedDrawer = false
        isDraggingDrawer = false
        scope.launch {
            drawerProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f)
            )
            if (!isDraggingDrawer) tabAnchorPx = 0f
        }
    }
    val startDrawerDrag: () -> Unit = {
        isDraggingDrawer = true
        dragStartedOpen = showAdvancedDrawer
    }
    val settleDrawer: (Float) -> Unit = { velocityPx ->
        val p = drawerProgress.value
        val shouldOpen = when {
            velocityPx > 250f -> true
            velocityPx < -250f -> false
            dragStartedOpen -> p > 0.80f
            else -> p >= 0.22f
        }
        showAdvancedDrawer = shouldOpen
        isDraggingDrawer = false
        scope.launch {
            val target = if (shouldOpen) 1f else 0f
            val normalizedVel = (velocityPx / drawerWidthPx).coerceIn(-8f, 8f)
            drawerProgress.animateTo(
                targetValue = target,
                initialVelocity = normalizedVel,
                animationSpec = spring(
                    dampingRatio = if (shouldOpen) 0.86f else 0.92f,
                    stiffness = if (shouldOpen) 360f else 420f
                )
            )
            if (!isDraggingDrawer) {
                tabAnchorPx = if (shouldOpen) drawerWidthPx else 0f
            }
        }
    }
    val dragDrawerBy: (Float) -> Unit = { deltaPx ->
        val next = (drawerProgress.value + deltaPx / drawerWidthPx).coerceIn(0f, 1f)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            drawerProgress.snapTo(next)
        }
    }

    BackHandler(enabled = showAdvancedDrawer) {
        closeDrawer()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootTopPx = it.positionInRoot().y }
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.value
                    translationX = p * 26.dp.toPx()
                    val scale = 1f - (p * 0.024f)
                    scaleX = scale
                    scaleY = scale
                },
            containerColor = background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                    text = { Text("ثبت تراکنش", fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.graphicsLayer {
                        val a = (1f - drawerProgress.value * 2.2f).coerceIn(0f, 1f)
                        alpha = a
                        scaleX = 0.86f + 0.14f * a
                        scaleY = 0.86f + 0.14f * a
                    }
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
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp)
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
                            .padding(top = 6.dp, end = 122.dp)
                            .onGloballyPositioned { coords ->
                                val tabHeightPx = with(density) { 38.dp.toPx() }
                                val centeredY = coords.positionInRoot().y - rootTopPx +
                                    (coords.size.height - tabHeightPx) / 2f
                                if (centeredY > 0f && !isListScrolled) {
                                    flagTopPx = centeredY
                                }
                            },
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
                            .padding(top = 2.dp),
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ir.hesabyar.app.presentation.components.VoiceInputButton(
                                        currentValue = state.searchQuery,
                                        onTextResult = viewModel::setSearchQuery
                                    )
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "پاک کردن جستجو",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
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
                            .padding(top = 6.dp),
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
                            .padding(top = 4.dp, bottom = 0.dp),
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
                            subtitle = "با دکمه + یا تغییر فیلترها تراکنش‌ها را ببینید.",
                            modifier = Modifier.padding(top = 0.dp, bottom = 68.dp)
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
            }
        }

        // Full-screen backdrop scrim above Scaffold (dims both TopAppBar and FAB).
        if (isDrawerVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = drawerProgress.value }
                    .background(Color.Black.copy(alpha = if (isPureBlack) 0.72f else 0.50f))
                    .pointerInput(drawerWidthPx) {
                        val velocityTracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startDrawerDrag()
                                velocityTracker.resetTracking()
                            },
                            onDragCancel = { settleDrawer(0f) },
                            onDragEnd = { settleDrawer(velocityTracker.calculateVelocity().x) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                dragDrawerBy(dragAmount)
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = closeDrawer
                    )
            )
        }

        // Full-height pull-out sidebar sliding smoothly from the physical LEFT edge above TopAppBar and FAB.
        if (isDrawerVisible) {
            Box(
                modifier = Modifier
                    .align(AbsoluteAlignment.TopLeft)
                    .width(drawerWidthDp)
                    .fillMaxHeight()
                    .pointerInput(drawerWidthPx) {
                        val velocityTracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = {
                                startDrawerDrag()
                                velocityTracker.resetTracking()
                            },
                            onDragEnd = { settleDrawer(velocityTracker.calculateVelocity().x) },
                            onDragCancel = { settleDrawer(0f) },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                dragDrawerBy(dragAmount)
                            }
                        )
                    }
            ) {
                AdvancedCategoryFilterDrawer(
                    categories = state.categories,
                    selectedCategoryIds = state.selectedCategoryIds,
                    matchingCount = state.totalCount,
                    isPureBlack = isPureBlack,
                    onToggleCategory = viewModel::toggleCategoryFilter,
                    onClearCategories = viewModel::clearCategoryFilters,
                    onClose = closeDrawer,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = -drawerWidthPx * (1f - drawerProgress.value)
                        }
                )
            }
        }

        // Always-mounted attached pull-tab glued to the drawer's physical RIGHT edge.
        // Its gesture host stays stationary at tabAnchorPx throughout each drag so touch tracking
        // never jitters or cancels mid-swipe, then repositions seamlessly when settled.
        Box(
            modifier = Modifier
                .align(AbsoluteAlignment.TopLeft)
                .absoluteOffset { IntOffset(tabAnchorPx.roundToInt(), (flagTopPx - with(density) { 8.dp.toPx() }).roundToInt()) }
                .pointerInput(drawerWidthPx) {
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            startDrawerDrag()
                            velocityTracker.resetTracking()
                        },
                        onDragEnd = { settleDrawer(velocityTracker.calculateVelocity().x) },
                        onDragCancel = { settleDrawer(0f) },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            dragDrawerBy(dragAmount)
                        }
                    )
                }
                .padding(vertical = 8.dp)
        ) {
            AdvancedFilterFlagTab(
                activeCount = state.selectedCategoryIds.size,
                isPureBlack = isPureBlack,
                showLabel = showTabText,
                chevronProgress = { drawerProgress.value },
                onToggle = {
                    if (showAdvancedDrawer) closeDrawer() else openDrawer()
                },
                modifier = Modifier.graphicsLayer {
                    val p = drawerProgress.value
                    translationX = (p * drawerWidthPx - tabAnchorPx) - if (p > 0.01f) 1.5.dp.toPx() else 0f
                }
            )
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
    showLabel: Boolean,
    chevronProgress: () -> Float,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val hasActive = activeCount > 0
    val modalBg = modalSurfaceColor()
    val modalStroke = modalBorderStroke()
    val borderColor = when {
        hasActive -> primary
        modalStroke != null && isPureBlack -> MaterialTheme.colorScheme.outline
        else -> primary.copy(alpha = 0.6f)
    }
    val containerColor = when {
        hasActive && isPureBlack -> primary.copy(alpha = 0.22f)
        hasActive -> MaterialTheme.colorScheme.primaryContainer
        isPureBlack -> modalBg
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = if (hasActive && !isPureBlack) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val pulse = rememberInfiniteTransition(label = "drawer_flag_pulse")
    val nudgePx by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drawer_flag_nudge"
    )
    // Never mirrored in RTL: flat against the physical LEFT bezel/drawer edge, rounded on RIGHT.
    val tabShape = AbsoluteRoundedCornerShape(topRight = 16.dp, bottomRight = 16.dp)

    Surface(
        modifier = modifier
            .clip(tabShape)
            .clickable(onClick = onToggle),
        shape = tabShape,
        color = containerColor,
        shadowElevation = if (isPureBlack) 0.dp else 6.dp,
        border = when {
            hasActive -> BorderStroke(if (isPureBlack) 1.6.dp else 1.2.dp, primary)
            modalStroke != null -> modalStroke
            else -> BorderStroke(1.dp, borderColor)
        }
    ) {
        // LTR inside the pill keeps the icon, expanding label, rotating chevron, and bar ordered cleanly.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .padding(start = 10.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "فیلتر پیشرفته",
                    tint = if (hasActive) primary else contentColor,
                    modifier = Modifier.size(16.dp)
                )
                AnimatedVisibility(
                    visible = showLabel,
                    enter = expandHorizontally(
                        expandFrom = Alignment.Start,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 160)),
                    exit = shrinkHorizontally(
                        shrinkTowards = Alignment.Start,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 110))
                ) {
                    Text(
                        text = "فیلتر پیشرفته",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 6.dp, end = 2.dp)
                    )
                }
                if (hasActive) {
                    Spacer(Modifier.width(4.dp))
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
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = if (hasActive) primary else contentColor.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer {
                            val p = chevronProgress()
                            rotationZ = p * 180f
                            // Nudge right when closed, left when open.
                            translationX = if (p < 0.5f) nudgePx else -nudgePx
                        }
                )
                Spacer(Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(50))
                        .background(borderColor.copy(alpha = 0.9f))
                )
            }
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
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var categoryQuery by rememberSaveable { mutableStateOf("") }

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

    // Never mirrored in RTL: flat against the physical LEFT bezel, rounded on the RIGHT inner edge.
    val drawerShape = AbsoluteRoundedCornerShape(topRight = 22.dp, bottomRight = 22.dp)
    val drawerBorder = modalBorderStroke()
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val dividerColor = modalDividerColor()
    Surface(
        modifier = modifier,
        shape = drawerShape,
        color = modalSurfaceColor(),
        shadowElevation = if (isPureBlack) 0.dp else 14.dp,
        border = drawerBorder
    ) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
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
            HorizontalDivider(color = dividerColor)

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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ir.hesabyar.app.presentation.components.VoiceInputButton(
                                currentValue = categoryQuery,
                                onTextResult = { categoryQuery = it.take(40) },
                                modifier = Modifier.size(28.dp)
                            )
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

            HorizontalDivider(color = dividerColor)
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
