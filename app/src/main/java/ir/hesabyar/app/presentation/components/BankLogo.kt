package ir.hesabyar.app.presentation.components

import android.graphics.Color.parseColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.presentation.theme.mix
import kotlin.math.cos
import kotlin.math.sin

/** Parses a `#RRGGBB` bank colour, falling back to the app brand. */
internal fun bankColor(hex: String): Color = runCatching { Color(parseColor(hex)) }.getOrDefault(Color(0xFF00695C))

/**
 * Original, licence-safe bank emblem drawn as simple geometry on a 24×24 grid: a rounded tile in
 * the bank's brand gradient with its own white symbol (arch, sun, column, shield, globe, …).
 * Unknown banks get a generic bank-building emblem, so every account has a recognisable mark.
 */
@Composable
fun BankLogo(
    bankName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color? = null,
    contentColor: Color = Color.White
) {
    val brand = remember(colorHex) { bankColor(colorHex) }
    val brush = remember(brand, containerColor) {
        if (containerColor != null) {
            SolidColor(containerColor)
        } else {
            Brush.linearGradient(
                listOf(
                    brand.mix(Color.White, 0.22f),
                    brand,
                    brand.mix(Color.Black, 0.20f)
                )
            )
        }
    }
    val shape = RoundedCornerShape(size * 0.30f)
    // Light brand tiles (e.g. amber) get a dark glyph so the emblem stays readable.
    val glyphColor = if (
        containerColor == null &&
        contentColor == Color.White &&
        brand.luminance() > 0.42f
    ) {
        Color(0xFF2B1E00)
    } else {
        contentColor
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(brush),
        contentAlignment = Alignment.Center
    ) {
        BankEmblem(
            bankName = bankName,
            tint = glyphColor,
            modifier = Modifier.fillMaxSize(0.58f)
        )
    }
}

/** Small bank emblem for dense rows (dropdown items, compact badges). */
@Composable
fun BankLogoSmall(bankName: String, colorHex: String, modifier: Modifier = Modifier) = BankLogo(
    bankName = bankName,
    colorHex = colorHex,
    modifier = modifier,
    size = 28.dp
)

/** Draws just the bank symbol (no tile) in [tint]; used for cards' watermarks and badges. */
@Composable
fun BankEmblem(bankName: String?, modifier: Modifier = Modifier, tint: Color = Color.White) {
    val symbol = remember(bankName) { BankSymbols.symbolFor(bankName) }
    Canvas(modifier = modifier) {
        val pen = EmblemPen(this, size.minDimension / 24f, tint)
        drawBankSymbol(symbol, pen)
    }
}

/** Monogram fallback kept for tests and non-tile contexts. */
@Composable
fun BankMonogram(
    bankName: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color? = null,
    contentColor: Color = Color.White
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
            .clip(RoundedCornerShape(size * 0.30f))
            .background(containerColor ?: brand),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}

private class EmblemPen(val scope: DrawScope, val s: Float, val tint: Color) {
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 1.9f) {
        scope.drawLine(
            color = tint,
            start = Offset(x1 * s, y1 * s),
            end = Offset(x2 * s, y2 * s),
            strokeWidth = w * s,
            cap = StrokeCap.Round
        )
    }

    fun dot(cx: Float, cy: Float, r: Float) {
        scope.drawCircle(color = tint, radius = r * s, center = Offset(cx * s, cy * s))
    }

    fun ring(cx: Float, cy: Float, r: Float, w: Float = 1.9f) {
        scope.drawCircle(
            color = tint,
            radius = r * s,
            center = Offset(cx * s, cy * s),
            style = Stroke(width = w * s)
        )
    }

    fun roundRect(x: Float, y: Float, w: Float, h: Float, r: Float = 1f, filled: Boolean = true, stroke: Float = 1.9f) {
        val topLeft = Offset(x * s, y * s)
        val size = Size(w * s, h * s)
        val corner = CornerRadius(r * s, r * s)
        if (filled) {
            scope.drawRoundRect(tint, topLeft, size, corner)
        } else {
            scope.drawRoundRect(
                color = tint,
                topLeft = topLeft,
                size = size,
                cornerRadius = corner,
                style = Stroke(width = stroke * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    fun path(filled: Boolean = false, w: Float = 1.9f, block: ScaledPath.() -> Unit) {
        val path = Path()
        ScaledPath(path, s).block()
        if (filled) {
            scope.drawPath(path, tint)
        } else {
            scope.drawPath(
                path = path,
                color = tint,
                style = Stroke(width = w * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private class ScaledPath(val path: Path, val s: Float) {
    fun move(x: Float, y: Float) = path.moveTo(x * s, y * s)
    fun line(x: Float, y: Float) = path.lineTo(x * s, y * s)
    fun quad(cx: Float, cy: Float, x: Float, y: Float) = path.quadraticBezierTo(cx * s, cy * s, x * s, y * s)

    fun cubic(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) =
        path.cubicTo(c1x * s, c1y * s, c2x * s, c2y * s, x * s, y * s)

    /** Arc along the ellipse centred at ([cx], [cy]); angles in degrees, 0° = 3 o'clock. */
    fun arc(cx: Float, cy: Float, rx: Float, ry: Float, start: Float, sweep: Float) {
        path.arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                (cx - rx) * s,
                (cy - ry) * s,
                (cx + rx) * s,
                (cy + ry) * s
            ),
            startAngleDegrees = start,
            sweepAngleDegrees = sweep,
            forceMoveTo = false
        )
    }

    fun close() = path.close()
}

private fun drawBankSymbol(symbol: BankSymbol, p: EmblemPen) {
    when (symbol) {
        BankSymbol.MELLI -> {
            // Twin arch gate with a small sun between the arch tops.
            p.path(w = 1.9f) {
                move(4f, 20.2f)
                line(4f, 9.2f)
                arc(7.5f, 9.2f, 3.5f, 3.5f, 180f, 180f)
                line(11f, 20.2f)
            }
            p.path(w = 1.9f) {
                move(13f, 20.2f)
                line(13f, 9.2f)
                arc(16.5f, 9.2f, 3.5f, 3.5f, 180f, 180f)
                line(20f, 20.2f)
            }
            p.dot(12f, 4.5f, 1.2f)
        }

        BankSymbol.MELLAT -> {
            // Rising sun with eight rays.
            p.dot(12f, 12.6f, 3.1f)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                p.line(12f + 5.1f * dx, 12.6f + 5.1f * dy, 12f + 8.2f * dx, 12.6f + 8.2f * dy, w = 1.8f)
            }
        }

        BankSymbol.SAMAN -> {
            // Two interlocking diamonds around a solid centre.
            p.path(w = 1.9f) {
                move(12f, 3.4f)
                line(16.6f, 8.2f)
                line(12f, 13f)
                line(7.4f, 8.2f)
                close()
            }
            p.path(w = 1.9f) {
                move(12f, 11f)
                line(16.6f, 15.8f)
                line(12f, 20.6f)
                line(7.4f, 15.8f)
                close()
            }
            p.path(filled = true) {
                move(12f, 10.6f)
                line(13.6f, 12f)
                line(12f, 13.4f)
                line(10.4f, 12f)
                close()
            }
        }

        BankSymbol.PASARGAD -> {
            // Persepolis-inspired column: capital, fluted shaft and stepped base.
            p.roundRect(6f, 3.8f, 12f, 2.4f, r = 1.2f)
            p.line(9.2f, 7.8f, 9.2f, 17.6f, w = 2f)
            p.line(14.8f, 7.8f, 14.8f, 17.6f, w = 2f)
            p.line(12f, 9.4f, 12f, 16.4f, w = 1.5f)
            p.roundRect(5f, 18.2f, 14f, 2.4f, r = 1.2f)
        }

        BankSymbol.KESHAVARZI -> {
            // Sprout with two leaves and a curved stem.
            p.path(filled = true) {
                move(11.6f, 14.8f)
                cubic(8.4f, 15.2f, 5.2f, 12.6f, 4.8f, 8.2f)
                cubic(8.4f, 8.2f, 11.4f, 10.6f, 11.6f, 14.8f)
                close()
            }
            p.path(filled = true) {
                move(12.4f, 11.6f)
                cubic(12.6f, 8.2f, 15.4f, 5.6f, 19.2f, 5.4f)
                cubic(19f, 9.4f, 16f, 12f, 12.4f, 11.6f)
                close()
            }
            p.path(w = 2f) {
                move(12f, 20.6f)
                quad(11.4f, 17.2f, 12f, 13.4f)
            }
        }

        BankSymbol.SEPAH -> {
            // Shield with two rank chevrons.
            p.path(w = 1.9f) {
                move(12f, 3.4f)
                cubic(14.6f, 5.2f, 17.2f, 5.8f, 19f, 6f)
                cubic(19f, 11.8f, 17f, 16.4f, 12f, 20.6f)
                cubic(7f, 16.4f, 5f, 11.8f, 5f, 6f)
                cubic(6.8f, 5.8f, 9.4f, 5.2f, 12f, 3.4f)
                close()
            }
            p.path(w = 2.1f) {
                move(8.4f, 11.6f)
                line(12f, 8.2f)
                line(15.6f, 11.6f)
            }
            p.path(w = 1.7f) {
                move(9.2f, 15.3f)
                line(12f, 12.5f)
                line(14.8f, 15.3f)
            }
        }

        BankSymbol.TEJARAT -> {
            // Globe with meridians and latitudes.
            p.ring(12f, 12f, 8.2f, w = 1.9f)
            p.path(w = 1.5f) {
                move(12f, 3.8f)
                cubic(8.2f, 6.8f, 8.2f, 17.2f, 12f, 20.2f)
                cubic(15.8f, 17.2f, 15.8f, 6.8f, 12f, 3.8f)
                close()
            }
            p.line(3.8f, 12f, 20.2f, 12f, w = 1.6f)
            p.line(4.7f, 8.2f, 19.3f, 8.2f, w = 1.4f)
            p.line(4.7f, 15.8f, 19.3f, 15.8f, w = 1.4f)
        }

        BankSymbol.SADERAT -> {
            // Three ascending chevrons over a short base line.
            for (i in 0..2) {
                val y = 4.8f + i * 4.6f
                p.path(w = 2.2f) {
                    move(5.4f, y + 3.6f)
                    line(12f, y)
                    line(18.6f, y + 3.6f)
                }
            }
            p.line(9f, 20.6f, 15f, 20.6f, w = 1.8f)
        }

        BankSymbol.EN_BANK -> {
            // Hexagon with a lightning spark.
            p.path(w = 1.9f) {
                move(12f, 3.2f)
                line(19f, 7.3f)
                line(19f, 16.7f)
                line(12f, 20.8f)
                line(5f, 16.7f)
                line(5f, 7.3f)
                close()
            }
            p.path(filled = true) {
                move(13.2f, 6.6f)
                line(8.9f, 12.8f)
                line(11.7f, 12.8f)
                line(10.8f, 17.4f)
                line(15.1f, 11f)
                line(12.3f, 11f)
                close()
            }
        }

        BankSymbol.PARSIAN -> {
            // Three-peak crown with tip pearls and a base bar.
            p.path(filled = true) {
                move(4.8f, 18.2f)
                line(3.8f, 8.6f)
                line(8.8f, 12.6f)
                line(12f, 5.4f)
                line(15.2f, 12.6f)
                line(20.2f, 8.6f)
                line(19.2f, 18.2f)
                close()
            }
            p.roundRect(4.4f, 18.6f, 15.2f, 2f, r = 1f)
            p.dot(3.8f, 7.4f, 1.2f)
            p.dot(12f, 4.2f, 1.35f)
            p.dot(20.2f, 7.4f, 1.2f)
        }

        BankSymbol.BLUBANK -> {
            // Water drop with an inner wave.
            p.path(w = 1.9f) {
                move(12f, 3.4f)
                cubic(13.8f, 7.2f, 18.4f, 10.6f, 18.4f, 14.8f)
                arc(12f, 14.8f, 6.4f, 6.4f, 0f, 180f)
                cubic(5.6f, 10.6f, 10.2f, 7.2f, 12f, 3.4f)
                close()
            }
            p.path(w = 1.8f) {
                move(7.6f, 15f)
                quad(9.8f, 12.8f, 12f, 15f)
                quad(14.2f, 17.2f, 16.4f, 15f)
            }
        }

        BankSymbol.SHAHR -> {
            // Three-tower skyline with an antenna on the tallest tower.
            p.line(12f, 4.8f, 12f, 2.6f, w = 1.8f)
            p.dot(12f, 2.4f, 0.8f)
            p.roundRect(4.2f, 10.4f, 3.8f, 9.8f, r = 0.8f)
            p.roundRect(8.8f, 4.8f, 6.4f, 15.4f, r = 0.8f)
            p.roundRect(16f, 12.6f, 3.8f, 7.6f, r = 0.8f)
        }

        BankSymbol.AYANDEH -> {
            // Rising sun over the horizon with three rays and a reflection line.
            p.path(filled = true) {
                move(6.4f, 16.8f)
                arc(12f, 16.8f, 5.6f, 5.6f, 180f, 180f)
                close()
            }
            p.line(12f, 4.6f, 12f, 8f, w = 1.8f)
            p.line(7.1f, 6.4f, 9.2f, 9f, w = 1.8f)
            p.line(16.9f, 6.4f, 14.8f, 9f, w = 1.8f)
            p.line(3.6f, 17.2f, 20.4f, 17.2f, w = 2f)
            p.line(8.8f, 20.4f, 15.2f, 20.4f, w = 1.8f)
        }

        BankSymbol.REFAH -> {
            // Sheltering bowl cradling a seed/sun, evoking welfare and care.
            p.dot(12f, 8.2f, 2.4f)
            p.path(w = 1.9f) {
                move(4.6f, 12.4f)
                cubic(5.4f, 17.2f, 8.2f, 19.6f, 12f, 19.6f)
                cubic(15.8f, 19.6f, 18.6f, 17.2f, 19.4f, 12.4f)
            }
            p.path(w = 1.7f) {
                move(8.4f, 14.6f)
                cubic(9.4f, 16f, 10.6f, 16.8f, 12f, 16.8f)
                cubic(13.4f, 16.8f, 14.6f, 16f, 15.6f, 14.6f)
            }
        }

        BankSymbol.MIDDLE_EAST -> {
            // Compass star with a solid centre diamond, evoking the region's crossroads.
            p.path(w = 1.9f) {
                move(12f, 3.2f)
                line(14.2f, 9.8f)
                line(20.8f, 12f)
                line(14.2f, 14.2f)
                line(12f, 20.8f)
                line(9.8f, 14.2f)
                line(3.2f, 12f)
                line(9.8f, 9.8f)
                close()
            }
            p.path(filled = true) {
                move(12f, 9.4f)
                line(14.6f, 12f)
                line(12f, 14.6f)
                line(9.4f, 12f)
                close()
            }
        }

        BankSymbol.GENERIC -> {
            // Generic bank building: pediment, three columns and a base.
            p.path(filled = true) {
                move(12f, 3.8f)
                line(20.4f, 8.6f)
                line(3.6f, 8.6f)
                close()
            }
            p.roundRect(5.2f, 10f, 2f, 8f, r = 0.6f)
            p.roundRect(11f, 10f, 2f, 8f, r = 0.6f)
            p.roundRect(16.8f, 10f, 2f, 8f, r = 0.6f)
            p.roundRect(3.8f, 18.8f, 16.4f, 2f, r = 0.8f)
        }
    }
}
