package ir.hesabyar.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.credit.OverdraftPolicy
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.presentation.theme.LocalAmountUnit
import ir.hesabyar.app.presentation.theme.accentTone
import ir.hesabyar.app.presentation.theme.mix
import ir.hesabyar.app.presentation.theme.privateMoney
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.CardFormatter
import ir.hesabyar.app.util.PersianDigits

@Composable
fun BankCard(account: Account, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val base = remember(account.colorHex) {
        val raw = bankColor(account.colorHex)
        // Keep white text readable on light brand colours such as Sepah's amber.
        if (raw.luminance() > 0.5f) raw.mix(Color.Black, 0.32f) else raw
    }
    val brush = remember(base) {
        Brush.linearGradient(
            colors = listOf(
                base.mix(Color.White, 0.24f),
                base,
                base.mix(Color.Black, 0.34f)
            ),
            start = Offset.Zero,
            end = Offset(950f, 1400f)
        )
    }
    val onCard = Color.White
    val amountUnit = LocalAmountUnit.current
    val bankInfo = remember(account.bankName) { IranianBanks.byName(account.bankName) }

    Box(
        modifier = modifier
            .width(300.dp)
            .height(178.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(brush)
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        // Soft ambient circles + embossed bank emblem behind the content.
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.08f, size.height * 0.02f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.minDimension * 0.9f,
                center = Offset(size.width * 1.02f, size.height * 1.08f)
            )
        }
        BankEmblem(
            bankName = account.bankName,
            tint = Color.White.copy(alpha = 0.10f),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = 36.dp, y = 4.dp)
                .size(136.dp)
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BankLogo(
                        bankName = account.bankName,
                        colorHex = account.colorHex,
                        size = 36.dp,
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = onCard
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = account.bankName,
                            style = MaterialTheme.typography.titleSmall,
                            color = onCard,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        bankInfo?.nameEn?.let { english ->
                            Text(
                                text = english,
                                style = MaterialTheme.typography.labelSmall,
                                color = onCard.copy(alpha = 0.68f),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = when {
                                account.accountType != AccountType.CURRENT ->
                                    "حساب ${account.accountType.labelFa}"

                                account.balanceRials < 0L ->
                                    "حساب جاری — قابل استفاده: ${
                                        privateMoney(
                                            OverdraftPolicy.availableCreditRials(account),
                                            amountUnit
                                        )
                                    }"

                                else ->
                                    "حساب جاری — اعتبار تا ${privateMoney(account.overdraftLimitRials, amountUnit)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = onCard.copy(alpha = 0.82f),
                            maxLines = 1
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!account.isActive) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.24f)
                        ) {
                            Text(
                                text = "غیرفعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = onCard.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    ContactlessIcon()
                }
            }

            if (account.cardNumber.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardChip()
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = BidiText.isolate(CardFormatter.mask(account.cardNumber)),
                        style = MaterialTheme.typography.titleMedium,
                        color = onCard.copy(alpha = 0.95f),
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = null,
                            tint = onCard,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "حساب بانکی بدون کارت",
                            style = MaterialTheme.typography.titleSmall,
                            color = onCard.copy(alpha = 0.95f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (account.balanceRials < 0L) "بدهی اضافه برداشت" else "موجودی",
                        style = MaterialTheme.typography.labelSmall,
                        color = onCard.copy(alpha = 0.72f)
                    )
                    Text(
                        text = privateMoney(account.balanceRials, amountUnit),
                        style = MaterialTheme.typography.titleMedium,
                        color = onCard,
                        fontWeight = FontWeight.Bold
                    )
                }
                account.accountNumber?.takeIf { it.isNotBlank() }?.let { number ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "حساب ${PersianDigits.toPersian(number.takeLast(4))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = onCard.copy(alpha = 0.9f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Gold EMV-style chip drawn from simple rounded geometry. */
@Composable
private fun CardChip(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(width = 36.dp, height = 27.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFFE9A8), Color(0xFFE0B255), Color(0xFFC4922F))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val line = Color(0x66704A0A)
            val stroke = 1.dp.toPx()
            drawLine(
                line,
                Offset(size.width * 0.34f, 0f),
                Offset(size.width * 0.34f, size.height),
                strokeWidth = stroke
            )
            drawLine(
                line,
                Offset(size.width * 0.66f, 0f),
                Offset(size.width * 0.66f, size.height),
                strokeWidth = stroke
            )
            drawLine(line, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = stroke)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(size.width * 0.08f, size.height * 0.08f),
                size = Size(size.width * 0.84f, size.height * 0.36f),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
    }
}

/** Contactless waves in the card corner. */
@Composable
private fun ContactlessIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
        val origin = Offset(size.width * 0.16f, size.height * 0.5f)
        val stroke = 1.7.dp.toPx()
        for (i in 0..2) {
            val radius = size.minDimension * (0.25f + i * 0.19f)
            drawArc(
                color = Color.White.copy(alpha = 0.88f - i * 0.18f),
                startAngle = -48f,
                sweepAngle = 96f,
                useCenter = false,
                topLeft = Offset(origin.x - radius, origin.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun AddAccountCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = modifier
            .width(132.dp)
            .height(178.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.2.dp, primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            IconTile(
                icon = Icons.Outlined.Add,
                accent = primary,
                size = 48.dp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "افزودن حساب",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = primary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "کارت جدید",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BankBadge(bankName: String, colorHex: String, modifier: Modifier = Modifier) {
    val brand = remember(colorHex) { bankColor(colorHex) }
    val tone = accentTone(brand)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = tone.container,
        border = BorderStroke(1.dp, tone.content.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BankLogoSmall(
                bankName = bankName,
                colorHex = colorHex,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = bankName,
                style = MaterialTheme.typography.labelMedium,
                color = tone.content,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
