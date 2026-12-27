package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.model.PaymentMethod
import ir.hesabyar.app.presentation.theme.appTextFieldColors

fun paymentMethodIcon(iconName: String?): ImageVector = when (iconName) {
    "cash" -> Icons.Outlined.Payments
    "card_to_card" -> Icons.Outlined.SwapHoriz
    "pos" -> Icons.Outlined.PointOfSale
    "bank_transfer" -> Icons.Outlined.AccountBalance
    else -> Icons.Outlined.CreditCard
}

/**
 * Compact pill showing the transaction's payment/receipt method (e.g. نقد, کارت‌به‌کارت, کارتخوان).
 */
@Composable
fun PaymentMethodBadge(
    name: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * Modular chip selector for payment/receipt methods. Includes an optional «نامشخص» option,
 * every user-defined and built-in [PaymentMethod], and a «+ روش جدید» chip that lets the user
 * create a custom method directly inline without leaving the transaction form.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentMethodSelector(
    methods: List<PaymentMethod>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onAddCustom: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    title: String = "روش پرداخت / دریافت (اختیاری)",
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelect(null) },
                label = { Text("نامشخص") },
            )
            methods.forEach { method ->
                val isSelected = method.id == selectedId
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(method.id) },
                    leadingIcon = {
                        Icon(
                            imageVector = paymentMethodIcon(method.iconName),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(method.name) },
                )
            }
            if (onAddCustom != null) {
                AssistChip(
                    onClick = { showAddDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("روش جدید") },
                )
            }
        }
    }

    if (showAddDialog && onAddCustom != null) {
        PaymentMethodNameDialog(
            title = "افزودن روش پرداخت / دریافت",
            initialName = "",
            confirmLabel = "افزودن",
            onDismiss = { showAddDialog = false },
            onConfirm = { name ->
                showAddDialog = false
                onAddCustom(name)
            },
        )
    }
}

@Composable
fun PaymentMethodNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(title)
            }
        },
        text = {
            OutlinedTextField(
                colors = appTextFieldColors(),
                value = name,
                onValueChange = {
                    name = it.take(32)
                    error = null
                },
                label = { Text("نام روش") },
                placeholder = { Text("مثلاً چک، پیک، اسنپ‌پی") },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { msg -> { Text(msg) } },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "نام را وارد کنید."
                    } else {
                        onConfirm(trimmed)
                    }
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        },
    )
}
