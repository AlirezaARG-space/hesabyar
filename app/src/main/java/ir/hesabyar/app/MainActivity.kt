package ir.hesabyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ir.hesabyar.app.presentation.RootViewModel
import ir.hesabyar.app.presentation.navigation.AppNavHost
import ir.hesabyar.app.presentation.theme.HesabYarTheme
import ir.hesabyar.app.presentation.theme.LocalAmountUnit

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val rootViewModel: RootViewModel = hiltViewModel()
            val amountUnit by rootViewModel.amountUnit.collectAsStateWithLifecycle()

            HesabYarTheme {
                // The product is Persian-only for now; force RTL regardless of device locale.
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalAmountUnit provides amountUnit,
                ) {
                    AppNavHost()
                }
            }
        }
    }
}
