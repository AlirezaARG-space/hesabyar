package ir.hesabyar.app.data.backup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupRequirementsTest {

    @Test
    fun `non-Xiaomi device requires battery, unused restrictions, and disclaimer`() {
        val status = AutoBackupRequirements.Status(
            ignoringBatteryOptimizations = true,
            unusedRestrictionsDisabled = true,
            unusedRestrictionsSupported = true,
            isXiaomiFamily = false
        )

        assertTrue(status.canEnable(xiaomiAutostartConfirmed = false, disclaimerAccepted = true))
        assertFalse(status.canEnable(xiaomiAutostartConfirmed = false, disclaimerAccepted = false))
        assertFalse(
            status.copy(ignoringBatteryOptimizations = false)
                .canEnable(xiaomiAutostartConfirmed = true, disclaimerAccepted = true)
        )
        assertFalse(
            status.copy(unusedRestrictionsDisabled = false)
                .canEnable(xiaomiAutostartConfirmed = true, disclaimerAccepted = true)
        )
    }

    @Test
    fun `Xiaomi family device additionally requires manual autostart confirmation`() {
        val status = AutoBackupRequirements.Status(
            ignoringBatteryOptimizations = true,
            unusedRestrictionsDisabled = true,
            unusedRestrictionsSupported = true,
            isXiaomiFamily = true
        )

        assertFalse(status.canEnable(xiaomiAutostartConfirmed = false, disclaimerAccepted = true))
        assertFalse(status.canEnable(xiaomiAutostartConfirmed = true, disclaimerAccepted = false))
        assertTrue(status.canEnable(xiaomiAutostartConfirmed = true, disclaimerAccepted = true))
    }

    @Test
    fun `unsupported unused-app restrictions do not block enabling`() {
        val status = AutoBackupRequirements.Status(
            ignoringBatteryOptimizations = true,
            unusedRestrictionsDisabled = true,
            unusedRestrictionsSupported = false,
            isXiaomiFamily = false
        )

        assertTrue(status.canEnable(xiaomiAutostartConfirmed = false, disclaimerAccepted = true))
    }
}
