package ir.hesabyar.app.presentation.security

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.domain.security.LockSecretHasher
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** State and verification for the launch lock. Holds no plaintext secrets. */
@HiltViewModel
class LockViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

    val passwordConfigured: StateFlow<Boolean> = preferencesRepository.appPasswordConfigured
    val biometricEnabled: StateFlow<Boolean> = preferencesRepository.biometricUnlockEnabled
    val patternEnabled: StateFlow<Boolean> = preferencesRepository.patternUnlockEnabled

    fun verifyPassword(password: String): Boolean =
        preferencesRepository.verifyAppLockPassword(password)

    fun verifyPattern(pattern: List<Int>): Boolean =
        preferencesRepository.verifyAppLockPattern(pattern)

    /** After device-credential recovery or legacy migration. Keeps the optional shortcuts. */
    fun replacePassword(password: String) {
        preferencesRepository.setAppLockPassword(LockSecretHasher.create(password))
    }
}
