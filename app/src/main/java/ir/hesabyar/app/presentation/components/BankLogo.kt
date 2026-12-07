package ir.hesabyar.app.presentation.components

import android.graphics.Color.parseColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.bank.IranianBanks

/** Parses a `#RRGGBB` bank colour, falling back to the app brand. */
internal fun bankColor(hex: String): Color =
    runCatching { Color(parseColor(hex)) }.getOrDefault(Color(0xFF00695C))

/**
 * Original, licence-safe bank emblem: a rounded tile in the bank's brand colour with a
 * compact Persian monogram. We intentionally do not bundle official bank logos, which are
 * trademarked; the colour + monogram pair is instantly recognisable inside the app and
 * works fully offline.
 */
@Composable
fun BankLogo(
    bankName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color? = null,
    contentColor: Color = Color.White,
) {
    val brand = remember(colorHex) { bankColor(colorHex) }
    val label = remember(bankName) { IranianBanks.monogram(bankName) }
    val fontSize = with(LocalDensity.current) {
        val factor = when {
            label.length <= 2 -> 0.44f
            label.length == 3 -> 0.34f
            label.length == 4 -> 0.27f
            else -> 0.22f
        }
        (size * factor).toSp()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(containerColor ?: brand),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Small bank emblem for dense rows (dropdown items, compact badges). */
@Composable
fun BankLogoSmall(
    bankName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
) = BankLogo(
    bankName = bankName,
    colorHex = colorHex,
    modifier = modifier,
    size = 28.dp,
)
