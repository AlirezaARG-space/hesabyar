package ir.hesabyar.app.presentation.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.hesabyar.app.domain.crypto.CryptoValueCalculator
import ir.hesabyar.app.domain.model.CoinPrice
import ir.hesabyar.app.domain.model.CryptoAsset
import ir.hesabyar.app.domain.model.CryptoWallet
import ir.hesabyar.app.domain.usecase.CryptoWalletDraft
import ir.hesabyar.app.presentation.components.AppTopBar
import ir.hesabyar.app.presentation.components.EmptyState
import ir.hesabyar.app.presentation.components.SectionHeader
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.modalBorder
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.mix
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.JalaliDate
import ir.hesabyar.app.util.MoneyFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.PriceFormatter
import ir.hesabyar.app.util.PriceUnit
import ir.hesabyar.app.util.UiMoney
import java.math.BigDecimal
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(viewModel: FinanceViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val unit = LocalAmountUnit.current

    var editorTarget by remember { mutableStateOf<WalletEditorTarget?>(null) }
    var deleteTarget by remember { mutableStateOf<CryptoWallet?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshIfStale()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "دارایی دیجیتال",
                icon = Icons.Outlined.AccountBalanceWallet,
                iconAccent = AppAccents.Amber
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val assetId = state.holdings.firstOrNull()?.asset?.id ?: 0L
                    if (assetId != 0L) editorTarget = WalletEditorTarget(assetId = assetId)
                }
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "افزودن کیف پول")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                val heroStart = MaterialTheme.colorScheme.primaryContainer
                val heroEnd = MaterialTheme.colorScheme.tertiaryContainer
                val heroBrush = remember(heroStart, heroEnd) {
                    Brush.linearGradient(listOf(heroStart, heroStart.mix(heroEnd, 0.42f)))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(heroBrush)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "ارزش کل کیف پول‌ها",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = PriceFormatter.display(
                                if (state.priceUnit == PriceUnit.TOMAN) {
                                    state.totalValueToman
                                } else {
                                    state.totalValueUsd
                                },
                                state.priceUnit
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${PersianDigits.toPersian(state.wallets.size)} کیف پول · " +
                                "${PersianDigits.toPersian(state.holdings.size)} ارز",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.priceUnit == PriceUnit.TOMAN,
                                onClick = { viewModel.setPriceUnit(PriceUnit.TOMAN) },
                                label = { Text("تومان") }
                            )
                            FilterChip(
                                selected = state.priceUnit == PriceUnit.USD,
                                onClick = { viewModel.setPriceUnit(PriceUnit.USD) },
                                label = { Text("دلار") }
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(
                                onClick = viewModel::refreshPrices,
                                enabled = !state.isRefreshing
                            ) {
                                if (state.isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text("به‌روزرسانی")
                            }
                        }
                        state.lastUpdated?.let { timestamp ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "آخرین قیمت: ${JalaliDate.fromEpochMillis(timestamp).formatNumeric()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wifi,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "قیمت‌ها به‌صورت آنلاین از نوبیتکس به‌روز می‌شوند. بدون اینترنت، " +
                                "آخرین قیمت ذخیره‌شده نمایش داده می‌شود و مقدار ارزها دستی است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { SectionHeader(title = "ارزهای محبوب") }

            item {
                val coinsRowState = androidx.compose.foundation.lazy.rememberLazyListState()
                ir.hesabyar.app.presentation.components.HorizontalScrollHintBox(listState = coinsRowState) {
                    LazyRow(
                        state = coinsRowState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(state.popular, key = { it.asset.id }) { holding ->
                            CoinCard(
                                holding = holding,
                                priceUnit = state.priceUnit,
                                onClick = {
                                    editorTarget = WalletEditorTarget(assetId = holding.asset.id)
                                }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "کیف پول‌های من",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = viewModel::connectWallet) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("اتصال کیف پول")
                    }
                }
            }

            if (state.wallets.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = "هنوز کیف پولی اضافه نشده",
                        subtitle = "مقدار تتر، بیت‌کوین یا هر ارز دیگری را دستی وارد کنید. قیمت لحظه‌ای " +
                            "به‌صورت خودکار از نوبیتکس خوانده می‌شود.",
                        actionText = "افزودن کیف پول",
                        onAction = {
                            val assetId = state.holdings.firstOrNull()?.asset?.id ?: 0L
                            if (assetId != 0L) editorTarget = WalletEditorTarget(assetId = assetId)
                        }
                    )
                }
            } else {
                items(state.wallets, key = { it.id }) { wallet ->
                    val asset = state.holdings.firstOrNull { it.asset.id == wallet.assetId }?.asset
                    WalletRow(
                        wallet = wallet,
                        asset = asset,
                        price = asset?.let { state.prices[it.symbol] },
                        priceUnit = state.priceUnit,
                        onEdit = {
                            editorTarget = WalletEditorTarget(
                                assetId = wallet.assetId,
                                wallet = wallet
                            )
                        },
                        onDelete = { deleteTarget = wallet }
                    )
                }
            }
        }
    }

    val target = editorTarget
    if (target != null) {
        WalletEditorDialog(
            assets = state.holdings.map { it.asset },
            initialAssetId = target.assetId,
            wallet = target.wallet,
            unit = unit,
            onDismiss = { editorTarget = null },
            onConnect = viewModel::connectWallet,
            onSave = { draft ->
                viewModel.saveWallet(draft)
                editorTarget = null
            },
            onDelete = { wallet ->
                viewModel.deleteWallet(wallet)
                editorTarget = null
            }
        )
    }

    val toDelete = deleteTarget
    if (toDelete != null) {
        AlertDialog(
            modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف کیف پول") },
            text = { Text("کیف پول «${toDelete.label}» حذف شود؟ این کار قابل بازگشت نیست.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWallet(toDelete)
                        deleteTarget = null
                    }
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("انصراف") }
            }
        )
    }
}

private data class WalletEditorTarget(val assetId: Long, val wallet: CryptoWallet? = null)

@Composable
private fun CoinCard(holding: AssetHolding, priceUnit: PriceUnit, onClick: () -> Unit) {
    val color = assetColor(holding.asset.colorHex)
    Surface(
        modifier = Modifier
            .width(158.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(
            1.3.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(color.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = holding.asset.symbol.take(3),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = holding.asset.nameFa,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = holding.asset.symbol,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = PriceFormatter.display(
                    if (priceUnit == PriceUnit.TOMAN) holding.priceToman else holding.priceUsd,
                    priceUnit
                ),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = BidiText.isolate(
                    "${PersianDigits.toPersian(holding.totalAmount)} ${holding.asset.symbol}"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WalletRow(
    wallet: CryptoWallet,
    asset: CryptoAsset?,
    price: CoinPrice?,
    priceUnit: PriceUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val color = assetColor(asset?.colorHex ?: "#607D8B")
    val amount = wallet.amount.toBigDecimalOrNull() ?: BigDecimal.ZERO
    val priceValue = price?.let {
        if (priceUnit == PriceUnit.TOMAN) it.priceToman else it.priceUsd
    }
    val valueText = if (priceValue != null) {
        PriceFormatter.display(amount.multiply(priceValue), priceUnit)
    } else {
        wallet.valueRials?.let {
            PriceFormatter.display(CryptoValueCalculator.manualToman(it), PriceUnit.TOMAN) + " (دستی)"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = asset?.symbol?.take(3) ?: "?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = wallet.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = BidiText.isolate(
                        "${PersianDigits.toPersian(wallet.amount)} ${asset?.symbol.orEmpty()}"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                valueText?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = "ویرایش")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "حذف")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletEditorDialog(
    assets: List<CryptoAsset>,
    initialAssetId: Long,
    wallet: CryptoWallet?,
    unit: AmountUnit,
    onDismiss: () -> Unit,
    onConnect: () -> Unit,
    onSave: (CryptoWalletDraft) -> Unit,
    onDelete: (CryptoWallet) -> Unit
) {
    var selectedAssetId by rememberSaveable { androidx.compose.runtime.mutableLongStateOf(initialAssetId) }
    var label by rememberSaveable { mutableStateOf(wallet?.label.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(wallet?.amount.orEmpty()) }
    var valueInput by rememberSaveable {
        mutableStateOf(wallet?.valueRials?.let { UiMoney.inputValue(it, unit) }.orEmpty())
    }
    var address by rememberSaveable { mutableStateOf(wallet?.address.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }

    val selectedAsset = assets.firstOrNull { it.id == selectedAssetId } ?: assets.firstOrNull()

    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = { Text(if (wallet == null) "افزودن کیف پول" else "ویرایش کیف پول") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        colors = appTextFieldColors(),
                        value = selectedAsset?.let { "${it.nameFa} (${it.symbol})" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ارز") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                        },
                        modifier = Modifier
                            .menuAnchor(
                                type = androidx.compose.material3.MenuAnchorType.PrimaryNotEditable,
                                enabled = true
                            )
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        assets.forEach { asset ->
                            DropdownMenuItem(
                                text = { Text("${asset.nameFa} (${asset.symbol})") },
                                onClick = {
                                    selectedAssetId = asset.id
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("برچسب کیف پول") },
                    trailingIcon = {
                        ir.hesabyar.app.presentation.components.VoiceInputButton(
                            currentValue = label,
                            onTextResult = { label = it }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = amount,
                    onValueChange = { input ->
                        amount = input
                            .replace('٫', '.')
                            .filter { it.isDigit() || it == '.' || it == ',' }
                            .take(28)
                    },
                    label = { Text("مقدار ارز") },
                    placeholder = { Text("مثلاً 0.015") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = valueInput,
                    onValueChange = { valueInput = MoneyFormatter.groupInput(it) },
                    label = { Text("ارزش ریالی دستی (اختیاری)") },
                    suffix = { Text(unit.labelFa) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = appTextFieldColors(),
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("آدرس یا شناسه کیف پول (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(onClick = onConnect) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("اتصال کیف پول (به‌زودی)")
                }

                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val asset = selectedAsset
                    if (asset == null) {
                        error = "ارزی برای انتخاب وجود ندارد."
                        return@Button
                    }
                    val normalized = PersianDigits.normalize(amount)
                        .replace(",", "")
                        .replace(" ", "")
                        .trim()
                    val parsed = normalized.toBigDecimalOrNull()
                    if (parsed == null || parsed <= BigDecimal.ZERO) {
                        error = "مقدار ارز باید یک عدد مثبت باشد."
                        return@Button
                    }
                    val valueRials = if (valueInput.isBlank()) {
                        null
                    } else {
                        MoneyFormatter.parseToRials(valueInput, unit)
                    }
                    onSave(
                        CryptoWalletDraft(
                            id = wallet?.id ?: 0L,
                            assetId = asset.id,
                            label = label,
                            amountText = normalized,
                            valueRials = valueRials,
                            address = address
                        )
                    )
                }
            ) { Text("ذخیره") }
        },
        dismissButton = {
            Row {
                if (wallet != null) {
                    TextButton(onClick = { onDelete(wallet) }) { Text("حذف") }
                }
                TextButton(onClick = onDismiss) { Text("انصراف") }
            }
        }
    )
}

@Composable
private fun assetColor(hex: String): Color = runCatching { Color(android.graphics.Color.parseColor(hex)) }
    .getOrDefault(MaterialTheme.colorScheme.primary)
