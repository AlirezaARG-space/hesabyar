package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.UiMoney

/**
 * The human-readable echo of an amount field: grouped digits plus the amount spelled
 * out in Persian, e.g. «۱,۰۰۰ تومان — هزار تومان». Shown under money inputs.
 */
@Composable
fun AmountWordsPreview(
    amountRials: Long,
    unit: AmountUnit,
    modifier: Modifier = Modifier,
) {
    if (amountRials <= 0L) return

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Translate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = UiMoney.preview(amountRials, unit),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
