package ir.hesabyar.app.util

/** Curated brand color palettes applied across both light and dark modes. */
enum class AppThemePalette(val labelFa: String, val previewHex: Long) {
    TEAL("سبزآبی کلاسیک", 0xFF00897B),
    ROYAL_BLUE("آبی سلطنتی", 0xFF2563EB),
    EMERALD("زمردی", 0xFF059669),
    VIOLET("بنفش مدرن", 0xFF7C3AED),
    SUNSET("غروب نارنجی", 0xFFEA580C),
    ROSE("رز شرابی", 0xFFBE123C),
    ;

    companion object {
        fun fromStored(value: String?): AppThemePalette =
            entries.firstOrNull { it.name == value } ?: TEAL
    }
}

/** Curated shape style for icon tiles across cards, rows and forms. */
enum class AppIconStyle(val labelFa: String, val cornerFraction: Float) {
    ROUNDED("گرد کلاسیک", 0.30f),
    CIRCLE("دایره‌ای", 0.50f),
    SHARP("مینیمال تیز", 0.14f),
    ;

    companion object {
        fun fromStored(value: String?): AppIconStyle =
            entries.firstOrNull { it.name == value } ?: ROUNDED
    }
}

/** Curated typography scale options keeping Persian line-height balanced. */
enum class AppFontScale(val labelFa: String, val factor: Float) {
    COMPACT("فشرده", 0.90f),
    NORMAL("استاندارد", 1.00f),
    COMFORT("درشت و خوانا", 1.12f),
    ;

    companion object {
        fun fromStored(value: String?): AppFontScale =
            entries.firstOrNull { it.name == value } ?: NORMAL
    }
}

/** Curated font family choices keeping zero extra APK bloat. */
enum class AppFontFamily(val labelFa: String) {
    VAZIRMATN("وزیرمتن"),
    ESTEDAD("استعداد"),
    SYSTEM("پیش‌فرض سیستم"),
    SERIF("کلاسیک (سریف)"),
    ;

    companion object {
        fun fromStored(value: String?): AppFontFamily =
            entries.firstOrNull { it.name == value } ?: VAZIRMATN
    }
}
