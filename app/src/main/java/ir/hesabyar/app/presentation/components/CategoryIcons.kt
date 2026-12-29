package ir.hesabyar.app.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Toys
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Work
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.presentation.theme.AppAccents

/**
 * Maps the stable icon names stored in the categories table to Material icons and a matching
 * accent colour. A broad set of names is mapped so restored/custom categories also get a fitting
 * icon; unknown names fall back by transaction type.
 */
object CategoryIcons {

    fun iconFor(name: String?, type: TransactionType? = null): ImageVector = when (name) {
        "restaurant" -> Icons.Outlined.Restaurant

        "local_cafe", "coffee" -> Icons.Outlined.LocalCafe

        "fastfood" -> Icons.Outlined.Fastfood

        "shopping_cart", "groceries" -> Icons.Outlined.ShoppingCart

        "directions_car" -> Icons.Outlined.DirectionsCar

        "directions_bus", "directions_transit" -> Icons.Outlined.DirectionsBus

        "train", "subway" -> Icons.Outlined.Train

        "local_taxi", "taxi" -> Icons.Outlined.LocalTaxi

        "local_gas_station", "fuel" -> Icons.Outlined.LocalGasStation

        "local_parking" -> Icons.Outlined.LocalParking

        "receipt_long" -> Icons.Outlined.ReceiptLong

        "receipt" -> Icons.Outlined.Receipt

        "shopping_bag" -> Icons.Outlined.ShoppingBag

        "local_hospital", "health" -> Icons.Outlined.LocalHospital

        "medication", "pharmacy" -> Icons.Outlined.Medication

        "health_and_safety", "insurance" -> Icons.Outlined.HealthAndSafety

        "fitness_center", "sports" -> Icons.Outlined.FitnessCenter

        "spa", "beauty" -> Icons.Outlined.Spa

        "checkroom", "clothing" -> Icons.Outlined.Checkroom

        "sports_esports" -> Icons.Outlined.SportsEsports

        "toys", "child_care" -> Icons.Outlined.Toys

        "pets" -> Icons.Outlined.Pets

        "school", "education" -> Icons.Outlined.School

        "menu_book", "books" -> Icons.Outlined.MenuBook

        "flight", "travel" -> Icons.Outlined.Flight

        "card_giftcard", "gift" -> Icons.Outlined.CardGiftcard

        "redeem" -> Icons.Outlined.Redeem

        "work" -> Icons.Outlined.Work

        "savings" -> Icons.Outlined.Savings

        "sell" -> Icons.Outlined.Sell

        "trending_up", "investment" -> Icons.Outlined.TrendingUp

        "payments", "salary" -> Icons.Outlined.Payments

        "volunteer_activism", "charity" -> Icons.Outlined.VolunteerActivism

        "home", "rent" -> Icons.Outlined.Home

        "bolt", "electricity" -> Icons.Outlined.Bolt

        "water_drop", "water" -> Icons.Outlined.WaterDrop

        "local_fire_department", "gas" -> Icons.Outlined.LocalFireDepartment

        "wifi", "internet" -> Icons.Outlined.Wifi

        "phone_android", "mobile" -> Icons.Outlined.PhoneAndroid

        "subscriptions" -> Icons.Outlined.Subscriptions

        "music_note", "music" -> Icons.Outlined.MusicNote

        "movie", "cinema" -> Icons.Outlined.Movie

        "build", "repair" -> Icons.Outlined.Build

        "cleaning_services" -> Icons.Outlined.CleaningServices

        "account_balance" -> Icons.Outlined.AccountBalance

        "account_balance_wallet" -> Icons.Outlined.AccountBalanceWallet

        "more_horiz" -> Icons.Outlined.MoreHoriz

        else -> when (type) {
            TransactionType.INCOME -> Icons.Outlined.Payments
            TransactionType.INTERNAL_TRANSFER -> Icons.Outlined.SwapHoriz
            TransactionType.EXPENSE -> Icons.Outlined.AccountBalanceWallet
            null -> Icons.Outlined.Category
        }
    }

    fun colorFor(name: String?, type: TransactionType? = null): Color = when (name) {
        "restaurant" -> AppAccents.Orange

        "local_cafe", "coffee" -> Color(0xFF8D6E63)

        "fastfood" -> Color(0xFFD84315)

        "shopping_cart", "groceries" -> AppAccents.Emerald

        "directions_car" -> AppAccents.Blue

        "directions_bus", "directions_transit", "train", "subway" -> Color(0xFF00838F)

        "local_taxi", "taxi" -> Color(0xFFF9A825)

        "local_gas_station", "fuel" -> Color(0xFF6D4C41)

        "local_parking" -> Color(0xFF3949AB)

        "receipt_long" -> AppAccents.Violet

        "receipt" -> Color(0xFF5E35B1)

        "shopping_bag" -> AppAccents.Rose

        "local_hospital", "health" -> Color(0xFFE53935)

        "medication", "pharmacy" -> Color(0xFFD81B60)

        "health_and_safety", "insurance" -> Color(0xFF00897B)

        "fitness_center", "sports" -> Color(0xFF00897B)

        "spa", "beauty" -> Color(0xFFEC407A)

        "checkroom", "clothing" -> Color(0xFF8E24AA)

        "sports_esports" -> AppAccents.Indigo

        "toys", "child_care" -> Color(0xFFFF7043)

        "pets" -> Color(0xFF8D6E63)

        "school", "education" -> Color(0xFF00897B)

        "menu_book", "books" -> Color(0xFF5C6BC0)

        "flight", "travel" -> AppAccents.Cyan

        "card_giftcard", "gift" -> AppAccents.Rose

        "redeem" -> Color(0xFFAB47BC)

        "work" -> Color(0xFF00695C)

        "savings" -> AppAccents.Emerald

        "sell" -> AppAccents.Amber

        "trending_up", "investment" -> Color(0xFF2E7D32)

        "payments", "salary" -> Color(0xFF00897B)

        "volunteer_activism", "charity" -> Color(0xFFD81B60)

        "home", "rent" -> Color(0xFF6D4C41)

        "bolt", "electricity" -> Color(0xFFF9A825)

        "water_drop", "water" -> AppAccents.Sky

        "local_fire_department", "gas" -> Color(0xFFE65100)

        "wifi", "internet" -> AppAccents.Blue

        "phone_android", "mobile" -> Color(0xFF00897B)

        "subscriptions" -> Color(0xFF7E57C2)

        "music_note", "music" -> Color(0xFFD81B60)

        "movie", "cinema" -> Color(0xFF3949AB)

        "build", "repair" -> Color(0xFF546E7A)

        "cleaning_services" -> AppAccents.Cyan

        "account_balance" -> Color(0xFF795548)

        "account_balance_wallet" -> AppAccents.Slate

        "more_horiz" -> AppAccents.Slate

        else -> when (type) {
            TransactionType.INCOME -> AppAccents.Emerald
            TransactionType.INTERNAL_TRANSFER -> AppAccents.Slate
            TransactionType.EXPENSE, null -> AppAccents.Slate
        }
    }
}

/**
 * Fixed transaction-type badge distinguishing Expense (red), Income (emerald), and Transfer (blue).
 * Category icons/logos are intentionally ignored so categories only affect reporting and filtering.
 */
@Composable
fun CategoryBadge(
    @Suppress("UNUSED_PARAMETER") iconName: String?,
    modifier: Modifier = Modifier,
    type: TransactionType? = null,
    size: Dp = 44.dp,
    contentDescription: String? = null
) {
    val icon = when (type) {
        TransactionType.INCOME -> Icons.Outlined.ArrowDownward
        TransactionType.INTERNAL_TRANSFER -> Icons.Outlined.SwapHoriz
        TransactionType.EXPENSE, null -> Icons.Outlined.ArrowUpward
    }
    val accent = when (type) {
        TransactionType.INCOME -> AppAccents.Emerald
        TransactionType.INTERNAL_TRANSFER -> AppAccents.Blue
        TransactionType.EXPENSE, null -> androidx.compose.material3.MaterialTheme.colorScheme.error
    }
    IconTile(
        icon = icon,
        accent = accent,
        size = size,
        contentDescription = contentDescription,
        modifier = modifier
    )
}
