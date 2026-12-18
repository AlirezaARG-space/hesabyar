package ir.hesabyar.app.data.backup

import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import ir.hesabyar.app.domain.backup.BackupData
import ir.hesabyar.app.domain.backup.BackupFormatException
import java.security.MessageDigest

/**
 * JSON codec for [BackupData] with a SHA-256 checksum over the payload.
 *
 * The checksum is computed on the exact Gson output with the checksum field blanked, so a file
 * edited by hand (or truncated in transit) is rejected instead of silently importing partial data.
 */
object BackupJson {

    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .serializeNulls()
        .disableHtmlEscaping()
        .create()

    private val checksumField = Regex("(\"checksum\"\\s*:\\s*)\"[^\"]*\"")

    fun encode(data: BackupData): String {
        val sealed = data.copy(checksum = "")
        return gson.toJson(sealed.copy(checksum = checksumOf(sealed)))
    }

    fun decode(json: String): BackupData {
        if (json.isBlank()) throw BackupFormatException("فایل پشتیبان خالی است.")

        val parsed = try {
            gson.fromJson(json, BackupData::class.java)
        } catch (error: JsonSyntaxException) {
            throw BackupFormatException("فایل پشتیبان معتبر نیست.", error)
        } ?: throw BackupFormatException("فایل پشتیبان معتبر نیست.")

        if (parsed.formatVersion !in 1..BackupData.CURRENT_FORMAT_VERSION) {
            throw BackupFormatException(
                "نسخهٔ فایل پشتیبان (${parsed.formatVersion}) با این نسخهٔ برنامه سازگار نیست.",
            )
        }
        if (parsed.checksum.isBlank()) {
            throw BackupFormatException("فایل پشتیبان checksum ندارد و قابل اعتماد نیست.")
        }
        // Hash the file's own bytes with the checksum blanked. This keeps backups written by
        // older versions valid after a field is added to the snapshot (a re-serialised hash
        // would silently gain or lose keys) while still catching edited values.
        val expected = checksumOfRaw(json) ?: checksumOf(parsed)
        if (!parsed.checksum.equals(expected, ignoreCase = true)) {
            throw BackupFormatException("فایل پشتیبان ناقص یا دست‌کاری‌شده است.")
        }
        return normalizeLegacyAccounts(json, parsed).copy(checksum = expected)
    }

    /**
     * Gson fills missing primitives with 0/null instead of Kotlin default values, so a backup
     * written before account kinds/overdraft existed would otherwise restore a current account
     * with a 0% rate. Fill the documented defaults whenever the JSON object lacks the key.
     */
    private fun normalizeLegacyAccounts(json: String, parsed: BackupData): BackupData {
        if (parsed.accounts.isEmpty()) return parsed
        val rawAccounts = runCatching {
            JsonParser.parseString(json).asJsonObject.getAsJsonArray("accounts")
        }.getOrNull() ?: return parsed
        var changed = false
        val accounts = parsed.accounts.mapIndexed { index, account ->
            val element = if (index < rawAccounts.size()) rawAccounts.get(index) else null
            val raw = element?.takeIf { it.isJsonObject }?.asJsonObject
            val missingType = raw == null || !raw.has("accountType") ||
                raw.get("accountType").isJsonNull
            val missingLimit = raw == null || !raw.has("overdraftLimitRials") ||
                raw.get("overdraftLimitRials").isJsonNull
            val missingRate = raw == null || !raw.has("overdraftRateBps") ||
                raw.get("overdraftRateBps").isJsonNull
            if (!missingType && !missingLimit && !missingRate) return@mapIndexed account
            changed = true
            account.copy(
                accountType = if (missingType) "CURRENT" else account.accountType,
                overdraftLimitRials = if (missingLimit) 0L else account.overdraftLimitRials,
                overdraftRateBps = if (missingRate) 2400 else account.overdraftRateBps,
            )
        }
        return if (changed) parsed.copy(accounts = accounts) else parsed
    }

    private fun checksumOfRaw(json: String): String? {
        val stripped = checksumField.replace(json) { match: MatchResult ->
            "${match.groupValues[1]}\"\""
        }
        if (stripped == json) return null
        return sha256(stripped)
    }

    private fun checksumOf(data: BackupData): String = sha256(gson.toJson(data.copy(checksum = "")))

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }
}
