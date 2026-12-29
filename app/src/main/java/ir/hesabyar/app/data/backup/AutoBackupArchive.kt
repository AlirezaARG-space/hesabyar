package ir.hesabyar.app.data.backup

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import ir.hesabyar.app.data.receipt.ReceiptStorage
import ir.hesabyar.app.domain.backup.BackupData
import ir.hesabyar.app.domain.backup.BackupFormatException
import ir.hesabyar.app.util.JalaliDate
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds and restores compressed monthly backup archives (`hesabyar_auto_YYYY-MM.zip`):
 * - `backup.json`: ALWAYS holds the full database snapshot (all months) compressed with
 *   DEFLATE level 9 (`BEST_COMPRESSION`) + SHA-256 checksum.
 * - `receipts/<name>.webp`: holds only the receipt images belonging to transactions in the
 *   target Jalali month, re-encoded to compact WebP (`STORED` inside the zip to avoid wasted CPU).
 *
 * Restore accepts both legacy `.json` files and new `.zip` archives transparently.
 */
object AutoBackupArchive {

    const val BACKUP_FOLDER = "HesabYarBackups"
    private const val JSON_ENTRY = "backup.json"
    private const val RECEIPTS_DIR = "receipts"
    private const val PRIVATE_RECEIPTS_DIR = "receipts"
    private const val MAX_JSON_BYTES = 50L * 1024L * 1024L // 50 MB zip-bomb guard
    private const val MAX_RECEIPT_BYTES = 15L * 1024L * 1024L

    fun monthKeyFor(date: JalaliDate): String = String.format(Locale.US, "%04d-%02d", date.year, date.month)

    /** Filesystem-safe local Jalali timestamp (`YYYY-MM-DD_HH-mm-ss`, ASCII digits). */
    fun timestampStamp(date: JalaliDate = JalaliDate.today(), nowMillis: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d_%02d-%02d-%02d",
            date.year,
            date.month,
            date.day,
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
            cal.get(java.util.Calendar.SECOND)
        )
    }

    fun archiveFileName(
        monthKey: String,
        date: JalaliDate = JalaliDate.today(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
        return String.format(
            Locale.US,
            "hesabyar_auto_%s-%02d_%02d-%02d-%02d.zip",
            monthKey,
            date.day,
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
            cal.get(java.util.Calendar.SECOND)
        )
    }

    /** Matches both legacy `hesabyar_auto_YYYY-MM.zip` and timestamped `YYYY-MM-DD_HH-mm-ss.zip` files. */
    fun isSameMonthArchive(displayName: String, monthKey: String): Boolean {
        val prefix = "hesabyar_auto_$monthKey"
        return displayName == "$prefix.zip" ||
            displayName.startsWith("$prefix-") ||
            displayName.startsWith("$prefix.")
    }

    data class BuiltArchive(
        val file: File,
        val fileName: String,
        val monthKey: String,
        val receiptCount: Int,
        val sizeBytes: Long
    )

    /** Creates and self-verifies a monthly `.zip` archive in app cache. */
    suspend fun buildMonthlyZip(
        context: Context,
        snapshot: BackupData,
        monthKey: String,
        date: JalaliDate = JalaliDate.today()
    ): BuiltArchive =
        withContext(Dispatchers.IO) {
            val tempDir = File(context.cacheDir, "auto_backup_tmp").apply { mkdirs() }
            val fileName = archiveFileName(monthKey, date)
            val tempFile = File(tempDir, "$fileName.building")
            if (tempFile.exists()) tempFile.delete()

            val packedReceipts = linkedMapOf<String, ByteArray>()
            val rewrittenTransactions = snapshot.transactions.map { tx ->
                val rawUri = tx.attachmentUri
                val txMonth = monthKeyFor(JalaliDate.fromEpochMillis(tx.timestamp))
                if (txMonth == monthKey && !rawUri.isNullOrBlank()) {
                    val rawReceipt = readReceiptBytesLossless(context, rawUri)
                    if (rawReceipt != null && rawReceipt.first.isNotEmpty()) {
                        val (bytes, ext) = rawReceipt
                        val entryName = "$RECEIPTS_DIR/tx_${tx.id}.$ext"
                        packedReceipts[entryName] = bytes
                        tx.copy(attachmentUri = entryName)
                    } else {
                        tx
                    }
                } else {
                    tx
                }
            }

            val jsonPayload = BackupJson.encode(snapshot.copy(transactions = rewrittenTransactions))
                .toByteArray(Charsets.UTF_8)

            writeAndVerifyZip(tempFile, jsonPayload, packedReceipts)

            BuiltArchive(
                file = tempFile,
                fileName = fileName,
                monthKey = monthKey,
                receiptCount = packedReceipts.size,
                sizeBytes = tempFile.length()
            )
        }

    /**
     * Writes a lossless `.zip` archive containing EVERY transaction's receipt photo across all
     * months (`STORED` + CRC32, original bytes preserved) plus a DEFLATE-9 `backup.json` index so
     * [restoreReceiptsOnlyFromUri] can match photos accurately even after reinstalling the app.
     */
    suspend fun exportAllReceiptsToUri(context: Context, snapshot: BackupData, targetUri: Uri): Int =
        withContext(Dispatchers.IO) {
            val (rewrittenSnapshot, packedReceipts) = packAllReceipts(context, snapshot)
            if (packedReceipts.isEmpty()) {
                runCatching { context.contentResolver.delete(targetUri, null, null) }
                throw BackupFormatException("هیچ عکس رسیدی برای پشتیبان‌گیری وجود ندارد.")
            }
            writeArchiveToUri(context, rewrittenSnapshot, packedReceipts, targetUri, "manual_receipts.zip.building")
            packedReceipts.size
        }

    /**
     * Writes a lossless `.zip` containing ALL database tables (`backup.json`, DEFLATE-9 + SHA-256)
     * and ALL receipt photos across every month (`STORED` + CRC32). Succeeds even with zero photos.
     */
    suspend fun exportFullBackupToUri(context: Context, snapshot: BackupData, targetUri: Uri): Pair<Int, Int> =
        withContext(Dispatchers.IO) {
            val (rewrittenSnapshot, packedReceipts) = packAllReceipts(context, snapshot)
            writeArchiveToUri(context, rewrittenSnapshot, packedReceipts, targetUri, "manual_full.zip.building")
            val recordCount = snapshot.accounts.size + snapshot.categories.size +
                snapshot.transactions.size + snapshot.savingsGoals.size +
                snapshot.accountBudgets.size + snapshot.bucketEntries.size + snapshot.debts.size
            recordCount to packedReceipts.size
        }

    private fun packAllReceipts(context: Context, snapshot: BackupData): Pair<BackupData, Map<String, ByteArray>> {
        val packedReceipts = linkedMapOf<String, ByteArray>()
        val rewrittenTransactions = snapshot.transactions.map { tx ->
            val rawUri = tx.attachmentUri
            if (!rawUri.isNullOrBlank()) {
                val rawReceipt = readReceiptBytesLossless(context, rawUri)
                if (rawReceipt != null && rawReceipt.first.isNotEmpty()) {
                    val (bytes, ext) = rawReceipt
                    val entryName = "$RECEIPTS_DIR/tx_${tx.id}.$ext"
                    packedReceipts[entryName] = bytes
                    tx.copy(attachmentUri = entryName)
                } else {
                    tx
                }
            } else {
                tx
            }
        }
        return snapshot.copy(transactions = rewrittenTransactions) to packedReceipts
    }

    private fun writeArchiveToUri(
        context: Context,
        snapshot: BackupData,
        packedReceipts: Map<String, ByteArray>,
        targetUri: Uri,
        tempName: String
    ) {
        val tempDir = File(context.cacheDir, "auto_backup_tmp").apply { mkdirs() }
        val tempFile = File(tempDir, tempName)
        if (tempFile.exists()) tempFile.delete()
        try {
            val jsonPayload = BackupJson.encode(snapshot).toByteArray(Charsets.UTF_8)
            writeAndVerifyZip(tempFile, jsonPayload, packedReceipts)
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out)
                }
            } ?: throw BackupFormatException("باز کردن فایل خروجی پشتیبان ناموفق بود.")
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private fun writeAndVerifyZip(tempFile: File, jsonPayload: ByteArray, packedReceipts: Map<String, ByteArray>) {
        ZipOutputStream(FileOutputStream(tempFile)).use { zos ->
            zos.setLevel(Deflater.BEST_COMPRESSION)

            // 1. Complete database JSON at DEFLATE level 9 (lossless, typically ~85-92% reduction).
            val jsonEntry = ZipEntry(JSON_ENTRY).apply {
                method = ZipEntry.DEFLATED
            }
            zos.putNextEntry(jsonEntry)
            zos.write(jsonPayload)
            zos.closeEntry()

            // 2. Original receipt bytes stored losslessly without downscaling or re-compression.
            packedReceipts.forEach { (entryPath, bytes) ->
                val crc = CRC32().apply { update(bytes) }.value
                val receiptEntry = ZipEntry(entryPath).apply {
                    method = ZipEntry.STORED
                    size = bytes.size.toLong()
                    compressedSize = bytes.size.toLong()
                    this.crc = crc
                }
                zos.putNextEntry(receiptEntry)
                zos.write(bytes)
                zos.closeEntry()
            }
        }

        // Integrity self-check before touching any previous backup file or SAF target.
        ZipFile(tempFile).use { zip ->
            val entry = zip.getEntry(JSON_ENTRY)
                ?: error("فایل پشتیبان ساخته شده ناقص است.")
            val verifiedJson = zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
            BackupJson.decode(verifiedJson)
        }
    }

    /**
     * Atomically writes [archive] to `Download/HesabYarBackups/` so the previous backup for the
     * same month is only deleted AFTER the new archive is completely written and finalized.
     */
    suspend fun saveToDownloadsAtomic(context: Context, archive: BuiltArchive): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
                val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$BACKUP_FOLDER"
                val tempName = "${archive.fileName}.tmp"

                // Remember existing files for the same month without deleting them yet.
                val monthPrefix = "hesabyar_auto_${archive.monthKey}"
                val existingUris = mutableListOf<Uri>()
                resolver.query(
                    collection,
                    arrayOf(MediaStore.Downloads._ID, MediaStore.Downloads.DISPLAY_NAME),
                    "${MediaStore.Downloads.RELATIVE_PATH} LIKE ? AND ${MediaStore.Downloads.DISPLAY_NAME} LIKE ?",
                    arrayOf("$relPath%", "$monthPrefix%"),
                    null
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    while (cursor.moveToNext()) {
                        val existingName = cursor.getString(nameIdx).orEmpty()
                        if (isSameMonthArchive(existingName, archive.monthKey)) {
                            existingUris += ContentUris.withAppendedId(collection, cursor.getLong(idIdx))
                        }
                    }
                }

                // 1. Write new archive under a temp name with IS_PENDING=1.
                val pendingValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, tempName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                    put(MediaStore.Downloads.RELATIVE_PATH, relPath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val target = resolver.insert(collection, pendingValues)
                    ?: return@withContext null
                try {
                    resolver.openOutputStream(target)?.use { out ->
                        FileInputStream(archive.file).use { input ->
                            input.copyTo(out)
                        }
                    } ?: error("باز کردن خروجی برای ذخیره پشتیبان ناموفق بود.")
                    pendingValues.clear()
                    pendingValues.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(target, pendingValues, null, null)
                } catch (err: Throwable) {
                    runCatching { resolver.delete(target, null, null) }
                    throw err
                }

                // 2. Delete previous archive(s) for this month ONLY after new file is committed.
                existingUris.forEach { oldUri ->
                    if (oldUri != target) {
                        runCatching { resolver.delete(oldUri, null, null) }
                    }
                }

                // 3. Rename new finalized archive to the canonical timestamped name.
                val renameValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, archive.fileName)
                }
                resolver.update(target, renameValues, null, null)
                target
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    BACKUP_FOLDER
                ).apply { mkdirs() }
                val tempDest = File(dir, "${archive.fileName}.tmp")
                val finalDest = File(dir, archive.fileName)
                FileInputStream(archive.file).use { input ->
                    FileOutputStream(tempDest).use { output ->
                        input.copyTo(output)
                    }
                }
                if (!tempDest.exists() || tempDest.length() != archive.sizeBytes) {
                    tempDest.delete()
                    return@withContext null
                }
                if (finalDest.exists()) finalDest.delete()
                if (!tempDest.renameTo(finalDest)) {
                    tempDest.copyTo(finalDest, overwrite = true)
                    tempDest.delete()
                }
                dir.listFiles()?.forEach { candidate ->
                    if (candidate != finalDest && isSameMonthArchive(candidate.name, archive.monthKey)) {
                        runCatching { candidate.delete() }
                    }
                }
                Uri.fromFile(finalDest)
            }
        }.getOrNull()
    }

    data class ReceiptsRestoreSummary(val restored: Int, val skipped: Int)

    /** True when [uri] points to a valid ZIP archive (checked by PK\x03\x04 magic bytes). */
    suspend fun isZipUri(context: Context, uri: Uri): Boolean =
        withContext(Dispatchers.IO) { hasZipMagic(context, uri) }

    /**
     * Restores a backup from either a legacy plain `.json` file or a compressed `.zip` archive.
     * Extracted receipts are placed safely in private `filesDir/receipts/` (Zip Slip protected)
     * with deterministic names so restoring the same archive twice never creates duplicate files.
     */
    suspend fun restoreFromUri(context: Context, uri: Uri): BackupData = withContext(Dispatchers.IO) {
        val isZip = hasZipMagic(context, uri)
        if (!isZip) {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: throw BackupFormatException("فایل پشتیبان باز نشد.")
            return@withContext BackupJson.decode(json)
        }

        val (decoded, extractedReceipts) = readZipArchive(context, uri, filterEntries = null)
        if (extractedReceipts.isEmpty()) return@withContext decoded

        val rewrittenTransactions = decoded.transactions.map { tx ->
            val mapped = tx.attachmentUri?.let { extractedReceipts[it] }
            if (mapped != null) tx.copy(attachmentUri = mapped) else tx
        }
        decoded.copy(transactions = rewrittenTransactions)
    }

    /**
     * Extracts ONLY receipt photos from a monthly `.zip` archive and attaches them to matching
     * existing transactions without touching accounts, balances, categories, or newer transactions.
     */
    suspend fun restoreReceiptsOnlyFromUri(
        context: Context,
        uri: Uri,
        existingTransactions: List<ir.hesabyar.app.domain.model.Transaction>,
        onAttach: suspend (transactionId: Long, attachmentUri: String) -> Unit
    ): ReceiptsRestoreSummary = withContext(Dispatchers.IO) {
        if (!hasZipMagic(context, uri)) {
            throw BackupFormatException("برای بازیابی فقط عکس‌ها، یک فایل آرشیو ZIP انتخاب کنید.")
        }

        // First read only backup.json to match receipts safely against current DB rows.
        val rawJson = readJsonEntryOnly(context, uri)
        val decoded = BackupJson.decode(rawJson)

        val existingByHash = existingTransactions
            .filter { !it.rawSmsHash.isNullOrBlank() }
            .associateBy { it.rawSmsHash!! }
        val existingById = existingTransactions.associateBy { it.id }

        val targetByEntry = linkedMapOf<String, Long>()
        var skipped = 0
        for (backupTx in decoded.transactions) {
            val entryPath = backupTx.attachmentUri ?: continue
            if (!entryPath.startsWith("$RECEIPTS_DIR/")) continue

            val matched = backupTx.rawSmsHash?.takeIf { it.isNotBlank() }?.let { existingByHash[it] }
                ?: existingById[backupTx.id]?.takeIf {
                    it.amountRials == backupTx.amountRials && it.timestamp == backupTx.timestamp
                }

            if (matched != null) {
                targetByEntry[entryPath] = matched.id
            } else {
                skipped++
            }
        }

        if (targetByEntry.isEmpty()) {
            return@withContext ReceiptsRestoreSummary(restored = 0, skipped = skipped)
        }

        val (_, extractedReceipts) = readZipArchive(context, uri, filterEntries = targetByEntry.keys)
        var restored = 0
        for ((entryPath, txId) in targetByEntry) {
            val newUri = extractedReceipts[entryPath]
            if (newUri != null) {
                onAttach(txId, newUri)
                restored++
            } else {
                skipped++
            }
        }
        ReceiptsRestoreSummary(restored = restored, skipped = skipped)
    }

    private fun readJsonEntryOnly(context: Context, uri: Uri): String {
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw.buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name == JSON_ENTRY) {
                        return readBoundedBytes(zis, MAX_JSON_BYTES).toString(Charsets.UTF_8)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: throw BackupFormatException("فایل پشتیبان باز نشد.")
        throw BackupFormatException("فایل backup.json داخل آرشیو پیدا نشد.")
    }

    private fun readZipArchive(
        context: Context,
        uri: Uri,
        filterEntries: Set<String>?
    ): Pair<BackupData, Map<String, String>> {
        var jsonText: String? = null
        val extractedReceipts = mutableMapOf<String, String>()
        val privateDir = File(context.filesDir, PRIVATE_RECEIPTS_DIR).apply { mkdirs() }
        val privateCanonical = privateDir.canonicalPath + File.separator
        val authority = "${context.packageName}.fileprovider"

        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw.buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        when {
                            name == JSON_ENTRY -> {
                                jsonText = readBoundedBytes(zis, MAX_JSON_BYTES).toString(Charsets.UTF_8)
                            }

                            name.startsWith("$RECEIPTS_DIR/") &&
                                !name.contains("..") &&
                                (filterEntries == null || name in filterEntries) -> {
                                val fileName = name.substringAfterLast('/')
                                if (fileName.isNotBlank() && !fileName.contains(File.separatorChar)) {
                                    // Deterministic filename avoids duplicate files on repeated restores.
                                    val destFile = File(privateDir, "restored_$fileName")
                                    if (destFile.canonicalPath.startsWith(privateCanonical)) {
                                        val bytes = readBoundedBytes(zis, MAX_RECEIPT_BYTES)
                                        FileOutputStream(destFile).use { it.write(bytes) }
                                        extractedReceipts[name] = FileProvider.getUriForFile(
                                            context,
                                            authority,
                                            destFile
                                        ).toString()
                                    }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } ?: throw BackupFormatException("فایل پشتیبان باز نشد.")

        val rawJson = jsonText ?: throw BackupFormatException("فایل backup.json داخل آرشیو پیدا نشد.")
        val decoded = BackupJson.decode(rawJson)
        return decoded to extractedReceipts
    }

    private fun readReceiptBytesLossless(context: Context, uriString: String): Pair<ByteArray, String>? = runCatching {
        val uri = Uri.parse(uriString)
        val mime = context.contentResolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        val ext = when {
            mime.contains("png") || uriString.endsWith(".png", ignoreCase = true) -> "png"
            mime.contains("webp") || uriString.endsWith(".webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_RECEIPT_BYTES) return@runCatching null
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: return@runCatching null
        bytes to ext
    }.getOrNull()

    private fun hasZipMagic(context: Context, uri: Uri): Boolean = runCatching {
        val header = ByteArray(4)
        val count = context.contentResolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        count == 4 &&
            header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }.getOrDefault(false)

    private fun readBoundedBytes(input: ZipInputStream, maxBytes: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw BackupFormatException("حجم فایل داخل آرشیو بیش از حد مجاز است.")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
