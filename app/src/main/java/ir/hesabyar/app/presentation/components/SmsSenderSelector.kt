package ir.hesabyar.app.presentation.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.hesabyar.app.domain.bank.IranianBanks
import ir.hesabyar.app.domain.model.SmsSenderCandidate
import ir.hesabyar.app.domain.sms.BankSmsSenders
import ir.hesabyar.app.domain.sms.SmsSenderIds
import ir.hesabyar.app.presentation.theme.AppAccents
import ir.hesabyar.app.presentation.theme.appTextFieldColors
import ir.hesabyar.app.presentation.theme.isPureBlackTheme
import ir.hesabyar.app.presentation.theme.modalSurfaceColor
import ir.hesabyar.app.util.BidiText
import ir.hesabyar.app.util.PersianDigits
import ir.hesabyar.app.util.hasSmsPermissions

/**
 * Poolaki-style SMS sender picker for the account form.
 *
 * Selected sender IDs are shown as removable chips; the prominent action opens a sheet that scans
 * the device inbox for bank senders (with permission) and lets the user tick the ones that belong
 * to this account. A manual entry row in the sheet covers senders the scan cannot see yet.
 * Sender IDs are mandatory: the form highlights the empty state and blocks saving without one.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SmsSenderSelector(
    selectedInput: String,
    onInputChange: (String) -> Unit,
    candidates: List<SmsSenderCandidate>,
    candidatesLoaded: Boolean,
    isLoadingCandidates: Boolean,
    onLoadCandidates: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selected = remember(selectedInput) { SmsSenderIds.parse(selectedInput) }
    var showPicker by remember { mutableStateOf(false) }
    var hasPermission by remember { mutableStateOf(context.hasSmsPermissions()) }
    var permissionDenied by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = context.hasSmsPermissions()
        permissionDenied = !hasPermission
        if (hasPermission) onLoadCandidates()
    }

    fun setSelected(sender: String, checked: Boolean) {
        val current = SmsSenderIds.parse(selectedInput)
        val next = if (checked) {
            if (current.any { SmsSenderIds.matches(it, sender) }) current else current + sender
        } else {
            current.filterNot { SmsSenderIds.matches(it, sender) }
        }
        onInputChange(next.joinToString(", "))
    }

    fun addManual() {
        val normalized = SmsSenderIds.normalize(manualInput) ?: return
        val current = SmsSenderIds.parse(selectedInput)
        if (current.none { SmsSenderIds.matches(it, normalized) }) {
            onInputChange((current + normalized).joinToString(", "))
        }
        manualInput = ""
    }

    LaunchedEffect(showPicker, hasPermission) {
        if (showPicker && hasPermission && !candidatesLoaded) {
            onLoadCandidates()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = Icons.Outlined.Sms,
                accent = AppAccents.Teal,
                size = 34.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "شناسهٔ فرستندهٔ پیامک",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = "الزامی",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = if (selected.isEmpty()) {
                        "برای ثبت خودکار پیامک‌های این حساب، حداقل یک شناسه لازم است."
                    } else {
                        "${PersianDigits.toPersian(selected.size)} شناسه انتخاب شده است."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected.isEmpty()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        if (selected.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                selected.forEach { sender ->
                    val candidate = candidates.firstOrNull { SmsSenderIds.matches(it.sender, sender) }
                    val bankName = candidate?.bankName ?: BankSmsSenders.nameFor(sender)
                    val colorHex = bankName
                        ?.let { name -> IranianBanks.byName(name)?.colorHex }
                        ?: "#607D8B"
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bankName != null) {
                                BankLogo(
                                    bankName = bankName,
                                    colorHex = colorHex,
                                    size = 24.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Sms,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = BidiText.isolate(sender),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { setSelected(sender, false) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "حذف شناسه",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        FilledTonalButton(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Sms,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "انتخاب شناسه از پیامک‌های گوشی",
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "شناسه‌های بانکی که روی گوشی‌تان پیامک فرستاده‌اند پیدا و برای انتخاب نمایش داده می‌شوند؛ " +
                "متن پیامک‌ها ذخیره یا نمایش داده نمی‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }

    if (showPicker) {
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = modalSurfaceColor(),
            tonalElevation = if (isPureBlackTheme()) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTile(
                        icon = Icons.Outlined.Sms,
                        accent = AppAccents.Teal,
                        size = 40.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "انتخاب شناسهٔ فرستنده",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "شناسه‌هایی را که مربوط به این حساب‌اند تیک بزنید؛ فقط فرستنده‌های " +
                                "بانکی با دست‌کم ۳ پیامک نمایش داده می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showPicker = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "بستن")
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (!hasPermission) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "اجازهٔ خواندن پیامک",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (permissionDenied) {
                                    "اجازه داده نشد؛ می‌توانید شناسه را پایین دستی وارد کنید یا دوباره اجازه بدهید."
                                } else {
                                    "برای پیدا کردن شناسه‌های بانکی از روی پیامک‌های گوشی، " +
                                        "اجازهٔ خواندن پیامک لازم است. " +
                                        "پیامک‌ها فقط روی همین گوشی بررسی می‌شوند و متن آن‌ها جایی ذخیره نمی‌شود."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.RECEIVE_SMS,
                                            Manifest.permission.READ_SMS
                                        )
                                    )
                                }
                            ) {
                                Text("اجازه دادن و پیدا کردن شناسه‌ها")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "شناسه‌های بانکی با دست‌کم ۳ پیامک",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = onLoadCandidates,
                            enabled = !isLoadingCandidates
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "جست‌وجوی دوباره",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))

                    when {
                        isLoadingCandidates -> {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "در حال بررسی پیامک‌های گوشی…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        candidatesLoaded && candidates.isEmpty() -> {
                            Text(
                                text = "پیامک بانکی‌ای از فرستندهٔ قابل‌تشخیص با دست‌کم ۳ پیامک پیدا نشد. " +
                                    "می‌توانید شناسه را پایین دستی وارد کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }

                        else -> {
                            candidates.forEach { candidate ->
                                val checked = selected.any { SmsSenderIds.matches(it, candidate.sender) }
                                SenderCandidateRow(
                                    candidate = candidate,
                                    checked = checked,
                                    onToggle = { setSelected(candidate.sender, !checked) }
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "شناسه را پیدا نکردید؟ دستی وارد کنید",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = { manualInput = it.take(40) },
                        placeholder = { Text("مثلاً 0983 000 9417") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        colors = appTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { addManual() },
                        enabled = SmsSenderIds.normalize(manualInput) != null,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text("افزودن")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { showPicker = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (selected.isEmpty()) {
                            "بستن"
                        } else {
                            "تأیید (${PersianDigits.toPersian(selected.size)} شناسه)"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SenderCandidateRow(candidate: SmsSenderCandidate, checked: Boolean, onToggle: () -> Unit) {
    val bankInfo = remember(candidate.bankName) {
        candidate.bankName?.let { IranianBanks.byName(it) }
    }
    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (checked) 0.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            if (checked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null
            )
            Spacer(Modifier.width(4.dp))
            if (candidate.bankName != null) {
                BankLogo(
                    bankName = candidate.bankName,
                    colorHex = bankInfo?.colorHex ?: "#607D8B",
                    size = 36.dp
                )
            } else {
                IconTile(
                    icon = Icons.Outlined.Sms,
                    accent = AppAccents.Slate,
                    size = 36.dp
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.bankName ?: "شناسهٔ بانکی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = BidiText.isolate(candidate.sender),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (candidate.messageCount > 0) {
                        Text(
                            text = " • ${PersianDigits.toPersian(candidate.messageCount)} پیامک",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
