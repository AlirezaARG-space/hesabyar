package ir.hesabyar.app.util

/** How the app picks between the light and dark palette. Default follows the device. */
enum class AppThemeMode(val labelFa: String) {
    SYSTEM("سیستم"),
    LIGHT("روشن"),
    DARK("تیره"),
    OLED("OLED"),
    HIGH_CONTRAST("کنتراست بالا"),
    ;

    /** Cycles سیستم → روشن → تیره → OLED → کنتراست بالا → سیستم; used by the header icon. */
    fun next(): AppThemeMode = when (this) {
        SYSTEM -> LIGHT
        LIGHT -> DARK
        DARK -> OLED
        OLED -> HIGH_CONTRAST
        HIGH_CONTRAST -> SYSTEM
    }

    companion object {
        fun fromStored(value: String?): AppThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
