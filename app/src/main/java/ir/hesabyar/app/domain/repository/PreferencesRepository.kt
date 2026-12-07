package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.StateFlow

/**
 * Local, on-device user preferences. Nothing here leaves the device.
 */
interface PreferencesRepository {

    /** Rials are always the storage unit; this only changes display/input. */
    val amountUnit: StateFlow<AmountUnit>

    fun setAmountUnit(unit: AmountUnit)
}
