package ir.hesabyar.app.presentation.transactions

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.presentation.components.AmountWordsPreview
import ir.hesabyar.app.presentation.components.BankLogoSmall
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.components.JalaliDatePickerDialog
import ir.hesabyar.app.presentation.components.maskedCardOrAccount
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.accentTone
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.isPureBlackTheme
import ir.hesabyar.app.presentation.theme.modalBorderStroke
import ir.hesabyar.app.presentation.theme.modalSurfaceColor
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onAddAccountRequested: () -> Unit,
    viewModel: AddTransactionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }

    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }.coerceAtLeast(1200f)
    val sheetOffsetY = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(screenHeightPx) }
    var isClosing by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }
    var didSave by remember { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            if (!didSave) {
                viewModel.cleanupUncommitted(context)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.reset()
        isVisible = true
    }

    fun requestClose() {
        if (isClosing) return
        isClosing = true
        viewModel.cleanupUncommitted(context)
        scope.launch {
            sheetOffsetY.animateTo(
                targetValue = sheetHeightPx.coerceAtLeast(1000f),
                animationSpec = tween(
                    durationMillis = 240,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                )
            )
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is AddTransactionEvent.Saved) {
                didSave = true
                isClosing = true
                onSaved()
            }
        }
    }

    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val scrimAlpha = (0.48f * (1f - (sheetOffsetY.value / sheetHeightPx.coerceAtLeast(1f)))).coerceIn(0f, 0.48f)

    Dialog(
        onDismissRequest = { requestClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false
        )
    ) {
        val viewParent = androidx.compose.ui.platform.LocalView.current.parent
        val dialogWindow = (viewParent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        androidx.compose.runtime.SideEffect {
            dialogWindow?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (isVisible) scrimAlpha else 0f))
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                )
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = false,
                    onClick = {}
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isVisible,
                enter = androidx.compose.animation.slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(
                        durationMillis = 320,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                sheetHeightPx = size.height.toFloat()
                            }
                        }
                        .offset { IntOffset(0, sheetOffsetY.value.roundToInt().coerceAtLeast(0)) },
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = modalSurfaceColor(),
                    border = modalBorderStroke(),
                    tonalElevation = if (isPureBlackTheme()) 0.dp else 2.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Top drag handle: ONLY this area drags/closes the sheet with 1:1 physics.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            if (sheetOffsetY.value >= dismissThresholdPx) {
                                                requestClose()
                                            } else {
                                                scope.launch {
                                                    sheetOffsetY.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    )
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            scope.launch {
                                                sheetOffsetY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            scope.launch {
                                                val next = (sheetOffsetY.value + dragAmount).coerceAtLeast(0f)
                                                sheetOffsetY.snapTo(next)
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f))
                            )
                        }

                        // Frozen top section: compact close button + receipt preview stays visible while scrolling form fields.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "افزودن تراکنش",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { requestClose() },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "بستن")
                                }
                            }
                            ir.hesabyar.app.presentation.components.ReceiptAttachmentSection(
                                attachmentUri = state.attachmentUri,
                                onAttachmentChange = viewModel::onAttachmentChange,
                                onOcrResult = viewModel::applyOcrResult
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        // Scrollable form area: pure vertical scroll, never triggers sheet dismissal.
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TransactionTypeSegment(
                                    label = "هزینه",
                                    icon = Icons.Outlined.ArrowUpward,
                                    selected = state.type == TransactionType.EXPENSE,
                                    accent = MaterialTheme.colorScheme.error,
                                    onClick = { viewModel.onTypeChange(TransactionType.EXPENSE) },
                                    modifier = Modifier.weight(1f)
                                )
                                TransactionTypeSegment(
                                    label = "درآمد",
                                    icon = Icons.Outlined.ArrowDownward,
                                    selected = state.type == TransactionType.INCOME,
                                    accent = AppAccents.Emerald,
                                    onClick = { viewModel.onTypeChange(TransactionType.INCOME) },
                                    modifier = Modifier.weight(1f)
                                )
                                TransactionTypeSegment(
                                    label = "انتقال",
                                    icon = Icons.Outlined.SwapHoriz,
                                    selected = state.isTransfer,
                                    accent = AppAccents.Blue,
                                    onClick = { viewModel.onTypeChange(TransactionType.INTERNAL_TRANSFER) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                colors = appTextFieldColors(),
                                value = state.amountInput,
                                onValueChange = viewModel::onAmountChange,
                                label = { Text("مبلغ") },
                                suffix = { Text(state.amountUnit.labelFa) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineSmall,
                                visualTransformation = ir.hesabyar.app.util.ThousandsSeparatorVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                supportingText = {
                                    val rials = MoneyFormatter.parseToRials(state.amountInput, state.amountUnit)
                                    if (rials != null && rials > 0L) {
                                        AmountWordsPreview(amountRials = rials, unit = state.amountUnit)
                                    } else {
                                        Text("مبلغ را به ${state.amountUnit.labelFa} وارد کنید.")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (state.accounts.isEmpty()) {
                                Text(
                                    text = "برای ثبت تراکنش ابتدا یک حساب اضافه کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                TextButton(onClick = onAddAccountRequested) {
                                    Text("افزودن حساب")
                                }
                            } else {
                                AccountSelector(
                                    state = state,
                                    label = if (state.isTransfer) "از حساب" else "حساب",
                                    selectedId = state.selectedAccountId,
                                    excludeAccountId = null,
                                    onAccountSelected = viewModel::onAccountSelected
                                )
                                val sourceAccount = state.accounts.firstOrNull { it.id == state.selectedAccountId }
                                if (sourceAccount != null &&
                                    sourceAccount.accountType == AccountType.CURRENT &&
                                    sourceAccount.balanceRials < 0L &&
                                    sourceAccount.overdraftLimitRials > 0L
                                ) {
                                    Text(
                                        text = "قابل استفاده از سقف اضافه برداشت: ${
                                            privateMoney(
                                                OverdraftPolicy.availableCreditRials(sourceAccount),
                                                state.amountUnit
                                            )
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (state.isTransfer) {
                                    AccountSelector(
                                        state = state,
                                        label = "به حساب",
                                        selectedId = state.targetAccountId,
                                        excludeAccountId = state.selectedAccountId,
                                        onAccountSelected = viewModel::onTargetAccountSelected
                                    )
                                    val amountRials = MoneyFormatter.parseToRials(
                                        state.amountInput,
                                        state.amountUnit
                                    )
                                    if (amountRials != null && amountRials > state.sourceAvailableRials) {
                                        Text(
                                            text = "موجودی یا اعتبار حساب مبدأ برای این انتقال کافی نیست.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (!state.isTransfer) {
                                Text(
                                    text = "دسته‌بندی",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val categories = state.categories.filter { it.type == state.type }
                                if (categories.isEmpty()) {
                                    Text(
                                        text = "در حال آماده‌سازی دسته‌بندی‌ها…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    val categoryRowState = androidx.compose.foundation.lazy.rememberLazyListState()
                                    ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(
                                        listState = categoryRowState
                                    ) {
                                        LazyRow(
                                            state = categoryRowState,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(end = 4.dp)
                                        ) {
                                            items(categories, key = { it.id }) { category ->
                                                CategoryChip(
                                                    category = category,
                                                    selected = state.selectedCategoryId == category.id,
                                                    onClick = { viewModel.onCategorySelected(category.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("تاریخ: ${state.date.formatShort()}")
                            }

                            OutlinedTextField(
                                colors = appTextFieldColors(),
                                value = state.trackingCode,
                                onValueChange = viewModel::onTrackingCodeChange,
                                label = { Text("شماره پیگیری / مرجع (اختیاری)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    autoCorrectEnabled = false
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                colors = appTextFieldColors(),
                                value = state.note,
                                onValueChange = viewModel::onNoteChange,
                                label = { Text("توضیحات (اختیاری)") },
                                singleLine = true,
                                trailingIcon = {
                                    ir.hesabyar.app.presentation.components.VoiceInputButton(
                                        currentValue = state.note,
                                        onTextResult = viewModel::onNoteChange
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            )

                            state.error?.let { error ->
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Button(
                                onClick = { viewModel.save(context) },
                                enabled = !state.isSaving && state.accounts.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                if (state.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (state.isTransfer) "ثبت انتقال" else "ثبت تراکنش",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = state.date,
            maxDate = JalaliDate.today(),
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                viewModel.onDateSelected(date)
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun TransactionTypeSegment(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        tonalElevation = if (selected) 2.dp else 0.dp,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.40f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
        }
    ) {
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSelector(
    state: AddTransactionUiState,
    label: String,
    selectedId: Long?,
    excludeAccountId: Long?,
    onAccountSelected: (Long) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = state.accounts.firstOrNull { it.id == selectedId }
    val value = selected?.let {
        "${it.bankName} • ${BidiText.isolate(it.maskedCardOrAccount())}"
    } ?: "انتخاب حساب"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            colors = appTextFieldColors(),
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = selected?.let { account ->
                {
                    BankLogoSmall(
                        bankName = account.bankName,
                        colorHex = account.colorHex
                    )
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            state.accounts
                .filter { it.isActive && it.id != excludeAccountId }
                .forEach { account ->
                    DropdownMenuItem(
                        leadingIcon = {
                            BankLogoSmall(
                                bankName = account.bankName,
                                colorHex = account.colorHex
                            )
                        },
                        text = {
                            Column {
                                Text(account.bankName)
                                Text(
                                    text = BidiText.isolate(account.maskedCardOrAccount()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            onAccountSelected(account.id)
                            expanded = false
                        }
                    )
                }
        }
    }
}
