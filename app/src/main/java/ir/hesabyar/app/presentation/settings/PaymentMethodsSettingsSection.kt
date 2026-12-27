package ir.hesabyar.app.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.model.PaymentMethod
import ir.hesabyar.app.presentation.components.PaymentMethodNameDialog
import ir.hesabyar.app.presentation.components.paymentMethodIcon

@Composable
fun PaymentMethodsSettingsSection(
    methods: List<PaymentMethod>,
    onAdd: (String) -> Unit,
    onRename: (PaymentMethod, String) -> Unit,
    onDelete: (PaymentMethod) -> Unit,
) {
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "روش‌های پرداخت و دریافتی که در فرم تراکنش و فیلترها نمایش داده می‌شوند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        methods.forEach { method ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = paymentMethodIcon(method.iconName),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = method.name,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { editing = method.id }) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "ویرایش",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { deleting = method.id }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "حذف",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        OutlinedButton(
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("افزودن روش جدید")
        }
    }

    if (showAdd) {
        PaymentMethodNameDialog(
            title = "افزودن روش پرداخت / دریافت",
            initialName = "",
            confirmLabel = "افزودن",
            onDismiss = { showAdd = false },
            onConfirm = { name ->
                showAdd = false
                onAdd(name)
            },
        )
    }

    val editingMethod = editing?.let { id -> methods.firstOrNull { it.id == id } }
    if (editingMethod != null) {
        PaymentMethodNameDialog(
            title = "ویرایش نام روش پرداخت",
            initialName = editingMethod.name,
            confirmLabel = "ذخیره",
            onDismiss = { editing = null },
            onConfirm = { name ->
                editing = null
                onRename(editingMethod, name)
            },
        )
    }

    val deletingMethod = deleting?.let { id -> methods.firstOrNull { it.id == id } }
    if (deletingMethod != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف روش پرداخت") },
            text = {
                Text(
                    "روش «${deletingMethod.name}» حذف شود؟ تراکنش‌های قبلی پاک نمی‌شوند و فقط برچسب روش آن‌ها «نامشخص» می‌شود.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = null
                        onDelete(deletingMethod)
                    },
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("انصراف")
                }
            },
        )
    }
}
