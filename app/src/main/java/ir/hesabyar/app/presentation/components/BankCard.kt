package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.UiMoney

private fun Color.blendWith(other: Color, ratio: Float): Color = Color(
    red = red + (other.red - red) * ratio,
    green = green + (other.green - green) * ratio,
    blue = blue + (other.blue - blue) * ratio,
    alpha = alpha,
)

@Composable
fun BankCard(
    account: Account,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = remember(account.colorHex) { bankColor(account.colorHex) }
    val brush = remember(base) {
        Brush.linearGradient(listOf(base.blendWith(Color.White, 0.14f), base.blendWith(Color.Black, 0.24f)))
    }
    val onCard = Color.White
    val amountUnit = LocalAmountUnit.current

    Box(
        modifier = modifier
            .width(300.dp)
            .height(178.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(brush)
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BankLogo(
                        bankName = account.bankName,
                        colorHex = account.colorHex,
                        size = 34.dp,
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = onCard,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = account.bankName,
                        style = MaterialTheme.typography.titleSmall,
                        color = onCard,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (!account.isActive) {
                    Text(
                        text = "غیرفعال",
                        style = MaterialTheme.typography.labelSmall,
                        color = onCard.copy(alpha = 0.8f),
                    )
                }
            }

            Text(
                text = BidiText.isolate(CardFormatter.mask(account.cardNumber)),
                style = MaterialTheme.typography.titleMedium,
                color = onCard.copy(alpha = 0.92f),
                letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified,
                fontWeight = FontWeight.Medium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "موجودی",
                        style = MaterialTheme.typography.labelSmall,
                        color = onCard.copy(alpha = 0.7f),
                    )
                    Text(
                        text = privateMoney(account.balanceRials, amountUnit),
                        style = MaterialTheme.typography.titleMedium,
                        color = onCard,
                        fontWeight = FontWeight.Bold,
                    )
                }
                account.accountNumber?.takeIf { it.isNotBlank() }?.let { number ->
                    Text(
                        text = "حساب ${PersianDigits.toPersian(number.takeLast(4))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = onCard.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}

@Composable
fun AddAccountCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .width(132.dp)
            .height(178.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "افزودن حساب",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun BankBadge(
    bankName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
) {
    val brand = remember(colorHex) { bankColor(colorHex) }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = brand.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BankLogoSmall(
                bankName = bankName,
                colorHex = colorHex,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = bankName,
                style = MaterialTheme.typography.labelMedium,
                color = brand,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
