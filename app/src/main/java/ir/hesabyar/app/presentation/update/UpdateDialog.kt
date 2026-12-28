package ir.hesabyar.app.presentation.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.hesabyar.app.domain.update.UpdateDownloadStatus
import ir.hesabyar.app.domain.update.UpdateDownloadUiState
import ir.hesabyar.app.domain.update.UpdateStatus
import ir.hesabyar.app.domain.update.UpdateUiState
import ir.hesabyar.app.presentation.components.IconTile
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.util.PersianDigits

/**
 * In-app software update modal, styled after a modern app updater: title, download progress,
 * «تازه‌ها» release notes, and cancel/retry/install actions. The system package installer still
 * shows Android's own confirmation when installing the APK.
 */
@Composable
fun UpdateDialog(
    updateState: UpdateUiState,
    downloadState: UpdateDownloadUiState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRetryDownload: () -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
    onOpenRelease: (String) -> Unit,
) {
    val status = downloadState.status
    val downloading = status == UpdateDownloadStatus.DOWNLOADING
    val version = downloadState.versionName ?: updateState.latestVersionName.orEmpty()
    val notes = downloadState.releaseNotes ?: updateState.releaseNotes
    val releaseUrl = updateState.releaseUrl?.takeIf { it.startsWith("https://github.com/") }
    val error = downloadState.errorMessage

    Dialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconTile(
                    icon = Icons.Outlined.SystemUpdate,
                    accent = AppAccents.Blue,
                    size = 48.dp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "به‌روزرسانی نرم‌افزار",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when (status) {
                        UpdateDownloadStatus.DOWNLOADING ->
                            "در حال دانلود حساب‌یار ${version.ifBlank { "جدید" }}…"
                        UpdateDownloadStatus.READY ->
                            "دانلود حساب‌یار ${version.ifBlank { "جدید" }} کامل شد."
                        UpdateDownloadStatus.NEEDS_PERMISSION ->
                            "برای نصب به‌روزرسانی، اجازهٔ نصب برنامه را فعال کنید."
                        UpdateDownloadStatus.FAILED -> "دانلود به‌روزرسانی ناموفق بود."
                        UpdateDownloadStatus.IDLE ->
                            if (version.isNotBlank()) {
                                "نسخهٔ $version در دسترس است."
                            } else {
                                "نسخهٔ جدید در دسترس است."
                            }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (downloading) {
                    Spacer(Modifier.height(16.dp))
                    val progress = downloadState.progress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = downloadState.percent?.let { "${PersianDigits.toPersian(it)}٪" }
                            ?: "در حال دریافت…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                }

                if (!notes.isNullOrBlank()) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "تازه‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 190.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    }
                }

                if (!error.isNullOrBlank() && status != UpdateDownloadStatus.NEEDS_PERMISSION) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(18.dp))

                when (status) {
                    UpdateDownloadStatus.DOWNLOADING -> {
                        TextButton(
                            onClick = onCancelDownload,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("لغو", style = MaterialTheme.typography.titleSmall)
                        }
                    }

                    UpdateDownloadStatus.FAILED -> {
                        Button(
                            onClick = onRetryDownload,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Text("تلاش دوباره", fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("بستن")
                        }
                    }

                    UpdateDownloadStatus.READY -> {
                        Button(
                            onClick = onInstall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("نصب به‌روزرسانی", fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("بستن")
                        }
                    }

                    UpdateDownloadStatus.NEEDS_PERMISSION -> {
                        Text(
                            text = "پس از فعال‌کردن اجازه، دوباره دکمهٔ نصب را بزنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onInstall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Text("فعال‌کردن اجازهٔ نصب", fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("بستن")
                        }
                    }

                    UpdateDownloadStatus.IDLE -> {
                        if (updateState.apkAssetUrl != null) {
                            Button(
                                onClick = onStartDownload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("دریافت به‌روزرسانی", fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("بعداً")
                            }
                        } else if (releaseUrl != null && updateState.status == UpdateStatus.AVAILABLE) {
                            Button(
                                onClick = { onOpenRelease(releaseUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Text("باز کردن صفحهٔ انتشار", fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("بعداً")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "دریافت از انتشار عمومی GitHub؛ بدون ارسال اطلاعات حساب یا گوشی.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
