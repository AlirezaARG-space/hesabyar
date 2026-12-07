package ir.hesabyar.app.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** Maps the stable icon names stored in the categories table to Material icons. */
object CategoryIcons {
    fun iconFor(name: String?): ImageVector = when (name) {
        "restaurant" -> Icons.Outlined.Restaurant
        "directions_car" -> Icons.Outlined.DirectionsCar
        "receipt_long" -> Icons.Outlined.ReceiptLong
        "shopping_bag" -> Icons.Outlined.ShoppingBag
        "local_hospital" -> Icons.Outlined.LocalHospital
        "sports_esports" -> Icons.Outlined.SportsEsports
        "school" -> Icons.Outlined.School
        "flight" -> Icons.Outlined.Flight
        "card_giftcard" -> Icons.Outlined.CardGiftcard
        "work" -> Icons.Outlined.Work
        "savings" -> Icons.Outlined.Savings
        "sell" -> Icons.Outlined.Sell
        "more_horiz" -> Icons.Outlined.MoreHoriz
        "account_balance" -> Icons.Outlined.AccountBalance
        else -> Icons.Outlined.Category
    }
}
