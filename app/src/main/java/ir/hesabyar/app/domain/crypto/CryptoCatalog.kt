package ir.hesabyar.app.domain.crypto

import ir.hesabyar.app.domain.model.CryptoAsset

/**
 * Offline catalogue of popular coins. No prices, no network: users enter holdings and
 * optional fiat values manually.
 */
object CryptoCatalog {

    val defaults: List<CryptoAsset> = listOf(
        CryptoAsset(
            symbol = "BTC",
            nameFa = "بیت‌کوین",
            nameEn = "Bitcoin",
            colorHex = "#F7931A",
            sortOrder = 1,
        ),
        CryptoAsset(
            symbol = "ETH",
            nameFa = "اتریوم",
            nameEn = "Ethereum",
            colorHex = "#627EEA",
            sortOrder = 2,
        ),
        CryptoAsset(
            symbol = "USDT",
            nameFa = "تتر",
            nameEn = "Tether",
            colorHex = "#26A17B",
            sortOrder = 3,
        ),
        CryptoAsset(
            symbol = "BNB",
            nameFa = "بایننس‌کوین",
            nameEn = "BNB",
            colorHex = "#F3BA2F",
            sortOrder = 4,
        ),
        CryptoAsset(
            symbol = "TRX",
            nameFa = "ترون",
            nameEn = "TRON",
            colorHex = "#FF060A",
            sortOrder = 5,
        ),
        CryptoAsset(
            symbol = "DOT",
            nameFa = "پولکادات",
            nameEn = "Polkadot",
            colorHex = "#E6007A",
            sortOrder = 6,
        ),
        CryptoAsset(
            symbol = "SOL",
            nameFa = "سولانا",
            nameEn = "Solana",
            colorHex = "#9945FF",
            sortOrder = 7,
        ),
        CryptoAsset(
            symbol = "XRP",
            nameFa = "ریپل",
            nameEn = "XRP",
            colorHex = "#23292F",
            sortOrder = 8,
        ),
        CryptoAsset(
            symbol = "DOGE",
            nameFa = "دوج‌کوین",
            nameEn = "Dogecoin",
            colorHex = "#C2A633",
            sortOrder = 9,
        ),
        CryptoAsset(
            symbol = "ADA",
            nameFa = "کاردانو",
            nameEn = "Cardano",
            colorHex = "#0033AD",
            sortOrder = 10,
        ),
    )
}
