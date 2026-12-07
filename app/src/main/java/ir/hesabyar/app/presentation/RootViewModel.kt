package ir.hesabyar.app.presentation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * Exposes app-wide display preferences to the composition root so every screen reacts
 * to a unit change immediately.
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit
}
