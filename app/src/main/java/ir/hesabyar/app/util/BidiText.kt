package ir.hesabyar.app.util

/**
 * Bidirectional-text helpers.
 *
 * Persian digits are bidi-neutral "Arabic Numbers". Inside an RTL paragraph a run like
 * `۶۰۳۷ - ۹۹۱۲` gets reordered visually, which is why grouped card/amount text appears
 * mirrored. Wrapping the numeric chunk in LRM marks keeps the digits in logical order
 * while the surrounding Persian words stay RTL.
 */
object BidiText {

    private const val LRM = "\u200E"

    /** Isolates a purely numeric/grouped string (card number, date, amount) as LTR. */
    fun isolate(text: String): String = "$LRM$text$LRM"
}
