package ir.hesabyar.app.presentation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.AmountUnit
import ir.hesabyar.app.util.AppThemeMode
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * Exposes app-wide display preferences to the composition root so every screen reacts
 * to a unit or privacy change immediately.
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val amountUnit: StateFlow<AmountUnit> = preferencesRepository.amountUnit
    val privacyMode: StateFlow<Boolean> = preferencesRepository.privacyMode
    val themeMode: StateFlow<AppThemeMode> = preferencesRepository.themeMode
    val appLockEnabled: StateFlow<Boolean> = preferencesRepository.appLockEnabled
    val userName: StateFlow<String> = preferencesRepository.userName
    val onboardingCompleted: StateFlow<Boolean> = preferencesRepository.onboardingCompleted

    fun setPrivacyMode(enabled: Boolean) {
        preferencesRepository.setPrivacyMode(enabled)
    }

    fun setThemeMode(mode: AppThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }
}
