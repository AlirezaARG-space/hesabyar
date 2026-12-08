package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.util.AmountUnit
import kotlinx.coroutines.flow.StateFlow

/**
 * Local, on-device user preferences. Nothing here leaves the device.
 */
interface PreferencesRepository {

    /** Rials are always the storage unit; this only changes display/input. */
    val amountUnit: StateFlow<AmountUnit>

    /**
     * When enabled, a bank SMS that reports an account balance is applied directly to that
     * account (each application is still recorded for audit). Default on: it keeps the balance
     * equal to the bank after a historical import, which would otherwise double-count past
     * activity on top of a manually entered balance.
     */
    val autoApplySmsBalance: StateFlow<Boolean>

    fun setAmountUnit(unit: AmountUnit)

    fun setAutoApplySmsBalance(enabled: Boolean)
}
