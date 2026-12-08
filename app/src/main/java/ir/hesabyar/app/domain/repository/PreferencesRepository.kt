package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.DetectedSender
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

    /**
     * Senders of bank-like messages that no account claims yet. Only the sender address and
     * the bank name parsed from the body are kept — never the message text.
     */
    val detectedSenders: StateFlow<List<DetectedSender>>

    fun setAmountUnit(unit: AmountUnit)

    fun setAutoApplySmsBalance(enabled: Boolean)

    /** Records (or bumps) a sender that no account matched. */
    suspend fun rememberDetectedSender(sender: String, bankName: String?)

    /** Removes a sender from the suggestion list, e.g. after it was added to an account. */
    suspend fun forgetDetectedSender(sender: String)

    suspend fun clearDetectedSenders()
}
