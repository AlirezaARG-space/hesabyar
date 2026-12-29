package ir.hesabyar.app.presentation.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import ir.hesabyar.app.data.receipt.ReceiptOcrEngine
import ir.hesabyar.app.data.receipt.ReceiptStorage
import ir.hesabyar.app.domain.ocr.ReceiptOcrResult
import ir.hesabyar.app.presentation.security.findFragmentActivity
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Receipt photo picker (camera + gallery) saving to `Pictures/HesabYar/` plus one-tap offline
 * Persian/English OCR that extracts amount, Jalali date, tracking code and payment method.
 */
@Composable
fun ReceiptAttachmentSection(
    attachmentUri: String?,
    onAttachmentChange: (String?) -> Unit,
    onOcrResult: (ReceiptOcrResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val amountUnit = ir.hesabyar.app.presentation.theme.LocalAmountUnit.current
    val scope = rememberCoroutineScope()
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isSavingImage by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var thumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var lastOcrResult by remember(attachmentUri) { mutableStateOf<ReceiptOcrResult?>(null) }
    var selectedTab by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var pastedReceiptText by remember { mutableStateOf("") }
    var parsedTextResult by remember { mutableStateOf<ReceiptOcrResult?>(null) }

    LaunchedEffect(attachmentUri) {
        thumbnail = if (attachmentUri.isNullOrBlank()) {
            null
        } else {
            ReceiptStorage.loadBitmap(context, attachmentUri, maxSide = 720)
        }
    }

    fun handleIncomingUri(sourceUri: Uri) {
        scope.launch {
            isSavingImage = true
            isError = false
            statusMessage = "در حال آماده‌سازی موقت تصویر…"
            val previous = attachmentUri
            val staged = ReceiptStorage.stageToCache(context, sourceUri)
            isSavingImage = false
            if (staged != null) {
                if (previous != null && previous != staged.toString()) {
                    ReceiptStorage.deleteStaged(context, previous)
                }
                ir.hesabyar.app.data.debug.AppLogStore.info("Receipt", "Staged receipt image: $staged")
                onAttachmentChange(staged.toString())
                statusMessage = "آمادهٔ ثبت (پس از ذخیره در فضای خصوصی و امن برنامه نگهداری می‌شود)"
            } else {
                ir.hesabyar.app.data.debug.AppLogStore.error("Receipt", "Failed to stage image from $sourceUri")
                isError = true
                statusMessage = "آماده‌سازی تصویر ناموفق بود."
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            handleIncomingUri(uri)
        }
    }

    fun launchCamera() {
        val temp = runCatching { ReceiptStorage.createTempCameraUri(context) }.getOrNull()
        if (temp == null) {
            isError = true
            statusMessage = "آماده‌سازی دوربین ناموفق بود."
            return
        }
        pendingCameraUri = temp
        cameraLauncher.launch(temp)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            isError = true
            statusMessage = "اجازهٔ دسترسی به دوربین داده نشد."
        }
    }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pageUri = scanResult?.pages?.firstOrNull()?.imageUri
            if (pageUri != null) {
                ir.hesabyar.app.data.debug.AppLogStore.info("Scanner", "Document scanned successfully")
                handleIncomingUri(pageUri)
            }
        }
    }

    fun launchDocumentScanner() {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            isError = true
            statusMessage = "اسکنر سند روی این دستگاه آماده نشد؛ از دوربین استفاده کنید."
            return
        }
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(1)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { err ->
                ir.hesabyar.app.data.debug.AppLogStore.error("Scanner", "Scanner launch failed", err)
                isError = true
                statusMessage = "اسکنر هوشمند در دسترس نیست (Play Services)؛ از دوربین یا گالری استفاده کنید."
            }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gallery pick can proceed after prompt */ }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            handleIncomingUri(uri)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            androidx.compose.material3.TabRow(selectedTabIndex = selectedTab) {
                androidx.compose.material3.Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = "عکس / اسکن",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
                androidx.compose.material3.Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = "رسید متنی",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }

            if (selectedTab == 1) {
                androidx.compose.material3.OutlinedTextField(
                    value = pastedReceiptText,
                    onValueChange = { text ->
                        pastedReceiptText = text
                        if (text.isNotBlank()) {
                            val parsed = ir.hesabyar.app.domain.ocr.ReceiptOcrParser.parse(text)
                            parsedTextResult = parsed
                            onOcrResult(parsed)
                        } else {
                            parsedTextResult = null
                        }
                    },
                    label = { Text("متن رسید بانکی را اینجا پیست کنید") },
                    placeholder = { Text("مثلاً رسید متنی بلو، ملت، ملی، سپه، سامان و...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                if (pastedReceiptText.isNotBlank()) {
                    val extractedFields = remember(parsedTextResult, amountUnit) {
                        parsedTextResult?.toCopyableFields(amountUnit).orEmpty()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (extractedFields.isNotEmpty()) {
                                "${extractedFields.size} مورد خودکار استخراج و در فرم قرار گرفت."
                            } else {
                                "مورد مشخصی پیدا نشد؛ می‌توانید دستی وارد کنید."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                pastedReceiptText = ""
                                parsedTextResult = null
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Text("پاک کردن", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (extractedFields.isNotEmpty()) {
                        ExtractedFieldsDropdown(
                            key = extractedFields,
                            title = "نتایج استخراج متنی (${extractedFields.size} مورد)",
                            collapsedSubtitle = "برای مشاهده و کپی موارد استخراج‌شده ضربه بزنید",
                            fields = extractedFields,
                            rawText = null,
                            context = context
                        )
                    }
                }
            } else {
                if (attachmentUri.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
                        )
                    ) {
                        Text(
                            text = "توجه: خواندن خودکار متن (OCR) کاملاً آفلاین است و بهترین دقت را " +
                                "روی اسکرین‌شات و رسیدهای دیجیتالی دارد؛ در رسیدهای کاغذی ممکن است " +
                                "نیاز به بررسی یا اصلاح دستی باشد.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    // Preview area placeholder; replaced by the scrollable receipt image once attached.
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "افزودن رسید",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val captureButtonColors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    val captureButtonBorder = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    launchCamera()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            enabled = !isSavingImage,
                            shape = RoundedCornerShape(12.dp),
                            colors = captureButtonColors,
                            border = captureButtonBorder,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .height(54.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "دوربین",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { launchDocumentScanner() },
                            enabled = !isSavingImage,
                            shape = RoundedCornerShape(12.dp),
                            colors = captureButtonColors,
                            border = captureButtonBorder,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1.55f)
                                .height(54.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Outlined.DocumentScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "اسکن سند هوشمند",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "برش و صاف خودکار",
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isSavingImage,
                            shape = RoundedCornerShape(12.dp),
                            colors = captureButtonColors,
                            border = captureButtonBorder,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .height(54.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "گالری",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    thumbnail?.let { bmp ->
                        ScrollableReceiptPreview(
                            bitmap = bmp,
                            attachmentUri = attachmentUri,
                            onOpenFull = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(attachmentUri), "image/*")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    )
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                scope.launch {
                                    isScanning = true
                                    isError = false
                                    statusMessage = "در حال خواندن متن رسید (آفلاین)…"
                                    val result = ReceiptOcrEngine.recognize(
                                        context,
                                        Uri.parse(attachmentUri)
                                    )
                                    isScanning = false
                                    result.onSuccess { parsed ->
                                        lastOcrResult = parsed
                                        onOcrResult(parsed)
                                        val fieldCount = parsed.toCopyableFields(amountUnit).size
                                        statusMessage = when {
                                            fieldCount > 0 ->
                                                "$fieldCount مورد استخراج شد — لطفاً بررسی و در صورت نیاز کپی کنید."

                                            parsed.rawText.isNotBlank() ->
                                                "متن خام استخراج شد؛ مبلغ مشخص پیدا نشد."

                                            else ->
                                                "متنی از تصویر خوانده نشد؛ دستی وارد کنید."
                                        }
                                    }.onFailure { err ->
                                        isError = true
                                        statusMessage = err.message ?: "خواندن رسید ناموفق بود."
                                    }
                                }
                            },
                            enabled = !isScanning,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        ) {
                            if (isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.DocumentScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isScanning) "در حال اسکن…" else "خواندن با OCR",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        androidx.compose.material3.IconButton(
                            onClick = {
                                ReceiptStorage.deleteStaged(context, attachmentUri)
                                onAttachmentChange(null)
                                lastOcrResult = null
                                statusMessage = null
                            },
                            enabled = !isScanning,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "حذف پیوست",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (isSavingImage) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                lastOcrResult?.let { ocr ->
                    val fields = remember(ocr, amountUnit) { ocr.toCopyableFields(amountUnit) }
                    ExtractedFieldsDropdown(
                        key = ocr,
                        title = "نتایج استخراج OCR (${fields.size} مورد)",
                        collapsedSubtitle = "برای مشاهده، انتخاب و کپی متن خام ضربه بزنید",
                        fields = fields,
                        rawText = ocr.rawText.takeIf { it.isNotBlank() },
                        context = context
                    )
                }
            }
        }
    }
}

/**
 * Compact `96.dp` vertically scrollable receipt preview with an initial auto-nudge animation,
 * a slim persistent scrollbar thumb, a bottom scroll gradient, and an auto-fading hint pill.
 */
@Composable
private fun ScrollableReceiptPreview(bitmap: Bitmap, attachmentUri: String, onOpenFull: () -> Unit) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var showHintPill by remember(attachmentUri) { mutableStateOf(true) }
    var viewportHeightPx by remember(attachmentUri) { androidx.compose.runtime.mutableIntStateOf(0) }

    // One-time subtle scroll nudge + auto-fade hint pill so users discover vertical scrolling immediately.
    LaunchedEffect(attachmentUri, scrollState.maxValue > 0) {
        if (scrollState.maxValue > 0) {
            showHintPill = true
            kotlinx.coroutines.delay(350L)
            if (!scrollState.isScrollInProgress && scrollState.value == 0) {
                val nudgePx = minOf(scrollState.maxValue, with(density) { 42.dp.roundToPx() })
                scrollState.animateScrollTo(nudgePx, animationSpec = tween(durationMillis = 480))
                kotlinx.coroutines.delay(140L)
                if (!scrollState.isScrollInProgress) {
                    scrollState.animateScrollTo(0, animationSpec = tween(durationMillis = 400))
                }
            }
            kotlinx.coroutines.delay(2400L)
            showHintPill = false
        }
    }

    LaunchedEffect(scrollState.value) {
        if (scrollState.value > 10) {
            showHintPill = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(12.dp))
            .onSizeChanged { viewportHeightPx = it.height }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(scrollState)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "پیش‌نمایش رسید (قابل اسکرول)",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFull)
            )
        }

        // Bottom fade indicating more receipt content below the fold.
        if (scrollState.canScrollForward) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                        )
                    )
            )
        }

        // Slim persistent scrollbar thumb showing scrollability and position with zero extra height.
        if (scrollState.maxValue > 0 && viewportHeightPx > 0) {
            val totalHeightPx = viewportHeightPx + scrollState.maxValue
            val trackHeightPx = (viewportHeightPx - with(density) { 12.dp.roundToPx() }).coerceAtLeast(1)
            val thumbFraction = (viewportHeightPx.toFloat() / totalHeightPx.toFloat()).coerceIn(0.22f, 0.7f)
            val thumbHeightPx = (trackHeightPx * thumbFraction).roundToInt()
            val maxThumbOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0)
            val scrollFraction = (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
            val thumbOffsetPx = (maxThumbOffsetPx * scrollFraction).roundToInt()

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp, top = 6.dp, bottom = 6.dp)
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.Black.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, thumbOffsetPx) }
                        .fillMaxWidth()
                        .height(with(density) { thumbHeightPx.toDp() })
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.9f))
                )
            }
        }

        // Auto-fading hint pill explaining vertical scrolling for details like tracking code.
        AnimatedVisibility(
            visible = showHintPill && scrollState.maxValue > 0,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(380)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UnfoldMore,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "برای دیدن جزئیات اسکرول کنید",
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Shared auto-collapsing dropdown displaying extracted OCR/regex fields with one-tap copy buttons.
 * Opens briefly (`1600ms`) whenever [key] changes so the user sees extraction succeeded, then collapses.
 */
@Composable
private fun ExtractedFieldsDropdown(
    key: Any,
    title: String,
    collapsedSubtitle: String,
    fields: List<Pair<String, String>>,
    rawText: String?,
    context: android.content.Context
) {
    var expanded by remember(key) { mutableStateOf(false) }

    LaunchedEffect(key) {
        expanded = true
        kotlinx.coroutines.delay(1600L)
        expanded = false
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (expanded) "برای بستن ضربه بزنید" else collapsedSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                Text(
                    text = if (expanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (fields.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "موارد استخراج‌شده (فقط خواندنی)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        fields.forEach { (label, value) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            copyToClipboard(context, label, value, "$label کپی شد.")
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            contentDescription = "کپی $label",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (!rawText.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "متن کامل استخراج‌شده (قابل انتخاب و کپی)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        copyToClipboard(
                                            context,
                                            "OCR Text",
                                            rawText,
                                            "متن کامل کپی شد."
                                        )
                                    },
                                    modifier = Modifier.height(28.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("کپی کل", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            androidx.compose.material3.OutlinedTextField(
                                colors = ir.hesabyar.app.presentation.theme.appTextFieldColors(),
                                value = rawText,
                                onValueChange = {},
                                readOnly = true,
                                textStyle = MaterialTheme.typography.bodySmall,
                                minLines = 2,
                                maxLines = 8,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Read-only preview card shown on TransactionDetailScreen for rows that carry a receipt photo.
 * Supports viewing via external image viewer and explicitly exporting a copy to the gallery.
 */
@Composable
fun ReceiptPreviewCard(attachmentUri: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(attachmentUri) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(attachmentUri) { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    val isPrivate = remember(attachmentUri) { ReceiptStorage.isPrivateUri(context, attachmentUri) }

    fun performExport() {
        if (isExporting) return
        scope.launch {
            isExporting = true
            val exported = ReceiptStorage.exportToGallery(context, attachmentUri)
            isExporting = false
            val message = if (exported != null) {
                "کپی رسید در گالری (Pictures/HesabYar) ذخیره شد."
            } else {
                "ذخیره در گالری ناموفق بود."
            }
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val exportPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            performExport()
        } else {
            android.widget.Toast.makeText(
                context,
                "اجازهٔ ذخیره‌سازی داده نشد.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(attachmentUri) {
        loadFailed = false
        val loaded = ReceiptStorage.loadBitmap(context, attachmentUri, maxSide = 960)
        bitmap = loaded
        loadFailed = loaded == null
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "تصویر رسید پیوست‌شده",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (isPrivate) {
                    Text(
                        text = "فضای خصوصی امن",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (loadFailed) {
                Text(
                    text = "فایل تصویر پیدا نشد (ممکن است از گالری حذف شده باشد).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                bitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "تصویر رسید",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(attachmentUri), "image/*")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    )
                                }
                            }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                exportPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } else {
                                performExport()
                            }
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("ذخیره در گالری", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(attachmentUri), "image/*")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Icon(
                            Icons.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("باز کردن", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}
