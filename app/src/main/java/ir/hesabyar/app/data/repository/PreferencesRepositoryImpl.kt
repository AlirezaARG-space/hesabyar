package ir.hesabyar.app.data.repository

import android.content.SharedPreferences
import ir.hesabyar.app.domain.repository.PreferencesRepository
import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val preferences: SharedPreferences,
) : PreferencesRepository {

    private val _amountUnit = MutableStateFlow(readAmountUnit())
    override val amountUnit: StateFlow<AmountUnit> = _amountUnit.asStateFlow()

    override fun setAmountUnit(unit: AmountUnit) {
        preferences.edit().putString(KEY_AMOUNT_UNIT, unit.name).apply()
        _amountUnit.value = unit
    }

    private fun readAmountUnit(): AmountUnit {
        val stored = preferences.getString(KEY_AMOUNT_UNIT, null) ?: return AmountUnit.TOMAN
        return runCatching { AmountUnit.valueOf(stored) }.getOrDefault(AmountUnit.TOMAN)
    }

    private companion object {
        const val KEY_AMOUNT_UNIT = "amount_unit"
    }
}
