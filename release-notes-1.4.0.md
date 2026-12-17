# HesabYar 1.4.0

Visual refresh: **an original emblem for every supported bank**, a much larger icon set across the
app, and redesigned cards, headers and light/dark palettes — all drawn locally with no new
permissions, dependencies or network calls.

## What's new

- **A distinct emblem for all 13 banks.** Every bank in the card catalogue now has its own
  original, licence-safe vector emblem drawn on-device inside a brand-gradient tile:
  - ملی: twin arches with a sun dot
  - ملت: eight-ray sun
  - سامان: interlocking diamonds
  - پاسارگاد: Persepolis-style column
  - کشاورزی: sprout with two leaves
  - سپه: shield with rank chevrons
  - تجارت: globe with meridians and latitudes
  - صادرات: ascending chevrons
  - اقتصاد نوین: hexagon with a lightning spark
  - پارسیان: three-peak crown
  - بلوبانک: water droplet with an inner wave
  - شهر: three-tower skyline
  - آینده: rising sun over the horizon
  - Accounts with a custom or unrecognised bank name get a generic bank-building emblem, so every
    card has an icon. Light brand colours automatically use a dark glyph for readability.
  - Official bank logos are trademarked and are **not** bundled; these are original geometric
    drawings matched to each bank's colour and short name.
- **Premium bank cards.** `BankCard` now shows a branded diagonal gradient, glass logo tile, gold
  EMV-style chip, contactless waves, an embossed emblem watermark, the English bank name and a
  rounded account-number pill. The add-account tile, bank badge and account selectors pick up the
  new emblems automatically.
- **More icons and category colours.** `CategoryIcons` maps 45+ icon names to Material icons and
  matching accent colours (the 16 default categories plus coffee, groceries, bus/train/taxi, fuel,
  parking, pharmacy, insurance, fitness, beauty, clothing, toys, pets, books, home/rent,
  electricity, water, gas, internet, mobile, subscriptions, music, cinema, repair, cleaning,
  charity, investments and more). Transaction rows, the add sheet and transaction detail use
  tinted rounded category badges, and transaction rows carry a small bank emblem badge.
- **Redesigned dashboard.** Avatar circle with the user's initial, date with calendar icon, a
  white month pill, frosted-glass income/expense tiles inside a deeper teal net-worth gradient
  with ambient circles, three quick-action tiles (بودجه ماهانه / قلک پس‌انداز / بدهی‌ها),
  colour-coded icon tiles on every feature card, iconized section headers and card-style
  transaction rows.
- **Other screens.**
  - Accounts: blue gradient total-balance hero card, count pill, and cards with bank emblem,
    active/inactive pill, account suffix and chevron; extended “افزودن حساب” button.
  - Transactions: pill period selector, icon filter chips, account chips with mini bank logos,
    tinted income/expense summary cards with icons, and calendar-badged day headers.
  - Settings: teal “حریم خصوصی” hero card, colour-coded icon tiles (security, theme, backup, SMS,
    senders, unit, about) and iconized theme chips.
  - Add transaction sheet: icon header, three-way segmented type selector (هزینه / درآمد / انتقال)
    and coloured category chips with icons.
  - Transaction detail: iconized detail rows (date, time, account, category, description, source)
    and a category badge in the summary card.
  - Finance: soft mint-to-cream gradient hero card.
  - Shared `AppTopBar` with a tinted icon tile on every screen; bottom navigation uses filled
    icons for the active tab; animated budget progress bars; layered empty-state icon badges.
- **Refreshed theme.** New light/dark colour schemes with explicit surface-container tones (white
  cards on a soft mint-grey background in light mode; deep charcoal-green surfaces in dark mode),
  softer shapes, and a subtle top gradient on the dashboard and transactions screens. The
  launcher icon gained a `<monochrome>` layer for Android 13+ themed icons.
- **Everything stays local.** All emblems are Canvas geometry and all icons come from the already
  bundled Material icons library; privacy mode still masks every amount in the new cards and
  dialogs.

## Unchanged guarantees

- Room schema stays at **v9**; no migration was added or needed.
- No new permissions, no new dependencies, no new network calls; `allowBackup=false`.
- All existing debt, reminder, SMS-linking, backup and privacy behaviour is unchanged.

## Verified on the emulator

Installed `1.4.0-debug` (versionCode 40) in place over `1.3.0-debug` on the LDPlayer Android 9
image; the app started with no crash and existing data intact: schema v9, **6105** transactions,
0 debts, 16 categories, 3 `bucket_entries`, 3 budgets, balances 15,999,000 / 5,500,000 /
6,500,000 Rials, `integrity_check` = `ok`, preferences back on `theme_mode = SYSTEM`.

- Light and dark dashboard themes were both opened and inspected; palette, icon tiles, frosted
  figures and bottom navigation remain readable in both.
- All 13 bank emblems were rendered side by side and each is distinct and legible (including the
  dark glyph on Sepah's amber tile); the rendered bank cards show the new chip, contactless icon,
  watermark and logo tiles.
- Walked through the rebuilt Accounts screen, Transactions screen, Settings (top and scrolled),
  Add transaction sheet, Transaction detail, Debts screen and Finance screen.
- The emulator was left on `1.4.0-debug` with the original data and light/system theme.

## Build details

- Version `1.4.0` (versionCode 40).
- `lintDebug testDebugUnitTest assembleDebug assembleRelease` green; **377 unit tests**, 0 failures
  (3 new tests in `BankSymbolsTest`), 0 lint errors. Warnings dropped from 56 to **54** (the two
  `MonochromeLauncherIcon` warnings are now fixed; remaining are 51 dependency/AGP update notices
  and 3 pre-existing manifest/SDK/icon notices; 3 pre-existing informational notes).
- **Release APK** (`app-release.apk`, package `ir.hesabyar.app`, versionName `1.4.0`): 3,787,457
  bytes, SHA-256 `219C222AF34AAD56327459D9C8887B757B715D86C40B34310208E08F65432EB7`; signed with the
  project release key (certificate SHA-256
  `995a9b80467f21ff49f9ed0c2af55ec7c80c5963e8b4e5a8958b7f353bad5510`).
- **Debug APK** (`app-debug.apk`, package `ir.hesabyar.app.debug`, versionName `1.4.0-debug`):
  22,691,907 bytes, SHA-256
  `F2AA8DECFC88A53B679DC1DC8056A27A1BC50A17776503F7BB48859C950D45D2`.

## Known limitations

- The bank emblems are original geometric symbols, not the official bank logos (those are
  trademarked); they are intended to be instantly recognisable by colour and motif inside the app
  but will not match official brand artwork one-to-one.
- Category icon names are mapped from the 45+ known names; an unknown custom icon name falls back
  to a type-based wallet/payments icon. There is still no category editor in the UI.
- The optional link from savings-goal contributions to transactions remains unimplemented (goals
  stay manual).
- Release APK stays on the self-managed release key (not published on Google Play); the debug APK
  is attached for devices already running the debug package.
