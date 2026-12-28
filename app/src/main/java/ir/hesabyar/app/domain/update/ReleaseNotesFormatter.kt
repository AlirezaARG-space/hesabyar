package ir.hesabyar.app.domain.update

/**
 * Turns GitHub release Markdown into short, plain Persian text for the in-app update dialog.
 * Images and link targets are dropped; nothing is fetched or rendered as HTML.
 */
object ReleaseNotesFormatter {
    const val MAX_LENGTH = 1200

    fun plainText(raw: String?, maxLength: Int = MAX_LENGTH): String? {
        if (raw.isNullOrBlank()) return null
        var text = raw.replace("\r\n", "\n").replace('\r', '\n')
        text = text.replace(Regex("!\\[[^\\]]*\\]\\([^)]*\\)"), "")
        text = text.replace(Regex("\\[([^\\]]+)\\]\\([^)]*\\)"), "$1")
        val lines = text.lines().mapNotNull { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("```") -> null
                trimmed.startsWith("![") -> null
                else -> {
                    val noHeading = trimmed.replaceFirst(Regex("^#{1,6}\\s+"), "")
                    val noBullet = when {
                        noHeading.startsWith("- ") || noHeading.startsWith("* ") ->
                            "• " + noHeading.drop(2)
                        else -> noHeading
                    }
                    noBullet
                        .replace("**", "")
                        .replace("__", "")
                        .replace("`", "")
                }
            }
        }
        text = lines.joinToString("\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
        if (text.isEmpty()) return null
        return if (text.length <= maxLength) {
            text
        } else {
            text.take(maxLength).trimEnd() + "…"
        }
    }
}
