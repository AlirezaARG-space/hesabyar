package ir.hesabyar.app.presentation.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit

    fun setAmountUnit(unit: AmountUnit) {
        preferencesRepository.setAmountUnit(unit)
    }
}
