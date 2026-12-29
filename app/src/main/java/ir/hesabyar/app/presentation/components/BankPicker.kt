package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.BankInfo
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.modalBorder

/**
 * Tappable bank chooser used on the add/edit account form. Card-less accounts cannot rely on
 * BIN detection, so the user picks their bank here (with the new bank emblems shown inline).
 */
@Composable
fun BankPickerField(
    bankName: String?,
    colorHex: String,
    enabled: Boolean,
    supportingText: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            border = BorderStroke(
                1.dp,
                if (enabled) {
                    MaterialTheme.colorScheme.outlineVariant
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                }
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (bankName != null) {
                    BankLogo(
                        bankName = bankName,
                        colorHex = colorHex,
                        size = 34.dp
                    )
                } else {
                    IconTile(
                        icon = Icons.Outlined.AccountBalance,
                        accent = AppAccents.Blue,
                        size = 34.dp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "بانک",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = bankName ?: "انتخاب بانک",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (bankName != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (bankName != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        }
                    )
                }
                Icon(
                    imageVector = if (enabled) Icons.Outlined.ArrowDropDown else Icons.Outlined.CheckCircle,
                    contentDescription = "انتخاب بانک",
                    tint = if (!enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

/** Scrollable picker with every supported bank and its emblem. */
@Composable
fun BankPickerDialog(selectedBankName: String?, onDismiss: () -> Unit, onSelect: (BankInfo) -> Unit) {
    AlertDialog(
        modifier = Modifier.modalBorder(AlertDialogDefaults.shape),
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "انتخاب بانک",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                IranianBanks.all.forEach { bank ->
                    val selected = bank.nameFa == selectedBankName
                    Surface(
                        onClick = { onSelect(bank) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            Color.Transparent
                        },
                        border = if (selected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BankLogo(
                                bankName = bank.nameFa,
                                colorHex = bank.colorHex,
                                size = 36.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = bank.nameFa,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "انتخاب‌شده",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
