package ir.hesabyar.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/** True only when both the live receiver and the inbox reader are allowed. */
fun Context.hasSmsPermissions(): Boolean {
    val receive = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.RECEIVE_SMS,
    ) == PackageManager.PERMISSION_GRANTED
    val read = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.READ_SMS,
    ) == PackageManager.PERMISSION_GRANTED
    return receive && read
}
