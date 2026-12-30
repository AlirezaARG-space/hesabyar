package ir.hesabyar.app.domain.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Broad multi-bank corpus sourced from public anonymized Iranian bank corpora
 * (bank-sms-ir, bank-sms-eval) plus 25 realistic shared text-receipt templates.
 */
class ExternalReceiptCorpusTest {

    private data class CorpusCase(
        val id: String,
        val raw: String,
        val expectedAmountRials: Long,
        val expectedTracking: String? = null
    )

    @Test
    fun `parses multi-bank text receipt and SMS corpus with high accuracy`() {
        val cases = listOf(
            CorpusCase("sms_ir:blu:blu-deposit", "بلو\nواریز پول\nمریم عزیز، 750,000,000 ریال به حساب شما نشست.\nموجودی: 1,204,880,600 ریال\n۱۸:۳۲\n۱۴۰۵.۰۶.۱۱", 750000000L, null),
            CorpusCase("sms_ir:blu:blu-withdrawal", "بلو\nبرداشت پول\nمریم عزیز، 12,500,000 ریال از حساب شما پرید.\nموجودی: 1,192,380,600 ریال\n۰۹:۱۵\n۱۴۰۵.۰۶.۱۲", 12500000L, null),
            CorpusCase("sms_ir:blu:blu-transfer-typo", "بلو\nانتقال پل\n مریم عزیز، 300,000,000 ریال از حساب شما پرید.\n موجودی: 892,380,600 ریال\n۱۰:۰۴\n۱۴۰۵.۰۶.۱۳", 300000000L, null),
            CorpusCase("sms_ir:blu:blu-app-notification", "بلو\nبرداشت پول\nمریم عزیز، 1,000,000 ریال از حساب شما پرید.\nموجودی: 891,380,600 ریال\n۱۵:۲۴\n۱۴۰۵.۰۷.۰۵", 1000000L, null),
            CorpusCase("sms_ir:eghtesad-novin:enbank-withdrawal", "برداشت: 213-800-3305871-1\n-1,850,000ريال\nمانده:640,212,900ريال\n6/14-11:20\nمرکزآواي نوين:02162740", 1850000L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-atm", "بانک خاورمیانه\nبرداشت وجه از خودپرداز\n-2,010,000\n020/000031852\nمانده 215,700,410\n06/18\n12:07", 2010000L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-transfer-in", "بانک خاورمیانه\nانتقال از اینترنت بانک از کارت 4417\n+3,500,000\n020/**********\nمانده **********\n06/20\n10:41", 3500000L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-transfer-out", "بانک خاورمیانه\nانتقال از اینترنت بانک به\nکارت 8820\n-4,200,000\n0**/********5\nمانده **********\n06/20\n21:03", 4200000L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-card-purchase", "بانک خاورمیانه\nخرید با کارت 3306\n-6,800,000\n0**/********5\nمانده **********\n06/21\n13:30", 6800000L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-paya-word-last", "بانک خاورمیانه\n0**/********5\n+9,000,000\n06/22\n09:12\nمانده **********\nواریز پایا", 9000000L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-fund-interest", "بانک خاورمیانه\n0**/5\n+1,904,220\n06/22\n11:29\nمانده **********\n1***/**/***/**** سود صندوق", 1904220L, null),
            CorpusCase("sms_ir:khavarmianeh:khavarmianeh-sms-fee", "بانک خاورمیانه\n0**/********5\n-660,000\n07/01\n15:09\nمانده **********\nکارمزد اطلاع رسانی پیامکی\nشش ماهه دوم سال 04", 660000L, null),
            CorpusCase("sms_ir:mellat:mellat-glued-labels", "حساب3184402917\nبرداشت250,000,000\nمانده86,410,552\n05/06/14-09:41", 250000000L, null),
            CorpusCase("sms_ir:mellat:mellat-6104-interest", "ملت\n\nواریز سود کوتاه مدت\n\nحساب6620318\n\nمبلغ3,215,870\n\n05/04/31", 3215870L, null),
            CorpusCase("sms_ir:mellat:mellat-6104-withdrawal", "ملت\n\nحساب6620318\n\nبرداشت7,350,000\n\nمانده1,402,566,310", 7350000L, null),
            CorpusCase("sms_ir:melli:melli-interest-trailing-plus", "بانك ملي ايران\nسود:1,836,250+\nحساب:48213\nمانده:52,904,117\n0612-02:20", 1836250L, null),
            CorpusCase("sms_ir:pasargad:pasargad-signed-figure", "381.900.612740.1\n-15,000,000\n06/09_19:05\nمانده: 21,330,450", 15000000L, null),
            CorpusCase("sms_ir:pasargad:pasargad-sms-fee", "*بانك ياساركاد* كارمزد پيامك بانكي 6 ماهه اول سال 1405 برداشت از: 2207.8000.13340987.1 مبلغ: 75,000 ريال 05/06/31_16:43 موجودي: 1,248,310 ريال", 75000L, null),
            CorpusCase("sms_ir:refah:refah-deposit", "بانک رفاه\nواریز مبلغ 8,000,000 ریال\nمانده 64,000,000 ریال", 8000000L, null),
            CorpusCase("sms_ir:refah:refah-paya-glued", "بانک رفاه\nحساب7720914\nپایا22,480,000+\nمانده415,902,330\n06/29-09:58", 22480000L, null),
            CorpusCase("sms_ir:refah:refah-sign-after-word", "بانک رفاه\nحساب7720914\nکارت-1,250,000\nمانده414,652,330", 1250000L, null),
            CorpusCase("sms_ir:resalat:resalat-signed-figure", "12.5530917.1\n-200,000,000\n06/02_10:30\nمانده: 9,415,260", 200000000L, null),
            CorpusCase("sms_ir:saderat:saderat-paya-one-line", "پايا: 2,750,000+ حساب: 61204 مانده: 18,320,500 0511 - 10:22", 2750000L, null),
            CorpusCase("sms_ir:saderat:saderat-pos-trailing-minus", "پايانه فروش: 1,250,000- حساب: 61204 مانده:17,070,500 0511 - 19:48", 1250000L, null),
            CorpusCase("sms_ir:saderat:saderat-repayment-deposit", "کارت:7731\nبازپرداخت/واریز:20,000,000\nمانده:44,118,902\n1405/08/02 12:10:05", 20000000L, null),
            CorpusCase("sms_ir:saderat:saderat-card-purchase", "کارت:7731\nخرید شتابي:3,400,000\nمانده:40,718,902\n1405/08/03 20:15:31", 3400000L, null),
            CorpusCase("sms_ir:saderat:saderat-transfer-in", "انتقال: 45,000,000+\nحساب:93315\nمانده:120,557,000\n0802 - 08:45", 45000000L, null),
            CorpusCase("sms_ir:saman:saman-deposit", "بانك سامان\nواريز مبلغ  120,000,000ريال\nبه  841-800-2203117-1\nمانده 905,330,214\n1405/6/9\n10:03", 120000000L, null),
            CorpusCase("sms_ir:saman:saman-withdrawal", "بانك سامان\nبرداشت مبلغ 400,000,000 انتقال وجه\nاز  841-800-2203117-1\nمانده 505,330,214\n1405/6/10\n18:22:40", 400000000L, null),
            CorpusCase("sms_ir:shapes:shape-toman", "واریز مبلغ 250,000 تومان\nمانده 3,000,000 تومان", 2500000L, null),
            CorpusCase("sms_ir:shapes:shape-equivalent-in-brackets", "واریز مبلغ 300,000,000 ریال (معادل 30,000,000 تومان)\nمانده 1,978,750,309 ریال", 300000000L, null),
            CorpusCase("sms_ir:shapes:shape-toman-fee", "برداشت مبلغ 5,000,000 ریال\nمانده 200,000,000 ریال\nکارمزد 500 تومان", 5000000L, null),
            CorpusCase("sms_ir:shapes:shape-dot-thousands", "واریز مبلغ 500.000 ریال\nمانده 20.000.000 ریال", 500000L, null),
            CorpusCase("sms_ir:shapes:shape-loan-balance-is-debt", "قسط تسهیلات پرداخت مبلغ 3,000,000 ریال\nمانده بدهی 2,400,000,000 ریال", 3000000L, null),
            CorpusCase("sms_ir:shapes:shape-persian-digits", "واریز مبلغ ۱٬۲۰۰٬۰۰۰ ریال\nمانده ۸٬۰۰۰٬۰۰۰ ریال", 1200000L, null),
            CorpusCase("sms_ir:shapes:shape-account-between-label-and-figure", "برداشت 5,000,000 ریال\nمانده حساب 829-811-2004417-1 : 50,000,000 ریال", 5000000L, null),
            CorpusCase("sms_ir:shapes:shape-two-accounts", "انتقال مبلغ 1,000,000 ریال از حساب 0101234567890 به حساب 0109876543210\nمانده 5,000,000 ریال", 1000000L, null),
            CorpusCase("sms_ir:shapes:shape-masked-card", "خرید مبلغ 1,000,000 ریال کارت 6037****1234 مانده 460,725,309 ریال", 1000000L, null),
            CorpusCase("sms_ir:shapes:shape-bill-and-rial-after-label", "پرداخت قبض صورتحساب 1234567\nمبلغ 500,000 ریال\nمانده حساب: 9,000,000 ریال", 500000L, null),
            CorpusCase("sms_ir:shapes:shape-emptied-account", "برداشت 50,000,000 ریال\nمانده: 0 ریال", 50000000L, null),
            CorpusCase("sms_ir:shapes:pos-name-and-terminal", "نام پذیرنده: کتاب‌فروشي نمونه\nشماره پایانه: ۰۰۰۷۱۹\nخرید: ۹۲٬۰۰۰ ریال\nمانده: ۴۰۰٬۰۰۰ ریال", 92000L, null),
            CorpusCase("sms_ir:shapes:pos-delimited", "خرید: ۹۲٬۰۰۰ ریال؛مانده: ۴۰۰٬۰۰۰ ریال؛فروشگاه：نمونه ۲؛شناسه پایانه: ٠٠١٢", 92000L, null),
            CorpusCase("sms_ir:shapes:pos-conflicting", "خرید: ۹۲٬۰۰۰ ریال\nمانده: ۴۰۰٬۰۰۰ ریال\nپذیرنده: غرفه اول\nنام فروشگاه: غرفه دوم\nشماره پایانه: 0012\nکد پایانه: 3456", 92000L, null),
            CorpusCase("sms_ir:shapes:pos-duplicate", "خرید: ۹۲٬۰۰۰ ریال\nمانده: ۴۰۰٬۰۰۰ ریال\nپذیرنده: نمونه\nنام فروشگاه: نمونه\nکد پایانه: ۰۱۲۳\nشماره پایانه: 0123", 92000L, null),
            CorpusCase("sms_ir:shapes:pos-bad-values", "خرید: ۹۲٬۰۰۰ ریال\nمانده: ۴۰۰٬۰۰۰ ریال\nفروشگاه: ۱۲۳۴\nشماره پایانه: 12-34", 92000L, null),
            CorpusCase("sms_ir:shapes:pos-inline-amount", "پذیرنده: نمونه مبلغ: ۹۲٬۰۰۰ ریال\nبرداشت\nمانده: ۴۰۰٬۰۰۰ ریال", 92000L, null),
            CorpusCase("sms_ir:shapes:shape-overdrawn-balance-leading-minus", "بانک ملت\nحساب:3184402917\nبرداشت:250,000\nمانده:-1,750,000\n1405/06/14-09:41", 250000L, null),
            CorpusCase("sms_ir:shapes:shape-overdrawn-balance-trailing-minus", "بانك ملي ايران\nانتقال:200,000-\nحساب:0101234567008\nمانده:1,250,000-\n0914-09:41", 200000L, null),
            CorpusCase("eve:blu.txn", "بلو\nبرداشت پول\nکاربر عزیز، 121,479 ریال از حساب شما پرید.\nموجودی: 22,326,071 ریال\n13:58\n1402.12.07", 121479L, null),
            CorpusCase("eve:saman.txn.debit", "بانک سامان\nبرداشت مبلغ 321,699 بابت کارمزد\nاز 1416-573-6975086-8\nمانده 34,555,793\n1402/12/16\n22:28:39", 321699L, null),
            CorpusCase("eve:saman.txn.credit", "بانک سامان\nواریز مبلغ 497,316,101ریال\nبه 9911-280-5541120-9\nمانده 078,734,059\n1403/1/16\n11:18", 497316101L, null),
            CorpusCase("eve:melli.txn", "بانک ملی\nخریداینترنتی:05,549,645-\nحساب:09612\nمانده:07,280,051\n1212-14:57", 5549645L, null),
            CorpusCase("eve:melli.fee.sms", "بانک ملی\nمشتری گرامی کارمزد تمدید \"سرویس پیامک\"به مبلغ:56041از حساب:1374762282933 شما کسر گردید.", 56041L, null),
            CorpusCase("eve:melli.psp.sadad", "شرکت شبکه الکترونیکی پرداخت کارت-شاپرک\nتراکنش با موفقیت انجام شد.شماره سفارش 081319274763241828 مبلغ 47619126 شماره مرجع 549224350654. شرکت پرداخت الکترونیک سداد", 47619126L, "549224350654"),
            CorpusCase("eve:mellat.txn", "حساب4589685034\nواریز45,510,544\nمانده61,892,222\n02/12/09-20:26", 45510544L, null),
            CorpusCase("eve:sepah.txn.v1", "*بانک سپه*\nکارت\nواریز به: 3752015199926\nمبلغ: 0,420,819 ریال\n03/12/04_14:48\nموجودی: 25,820,638 ریال", 420819L, null),
            CorpusCase("eve:sepah.txn.group", "بانک سپه\nپرداخت گروهی\nحساب:6155435585460\nمبلغ:193,830,203\nمانده:745,358,881\nزمان:1404/4/21\nواریز گروهی", 193830203L, null),
            CorpusCase("eve:pasargad.txn", "608.8034.98462081.2\n-51,091\n05/29_11:08\nمانده: 42,726,401", 51091L, null),
            CorpusCase("eve:pasargad.txn.wepod_fee", "کارمزد ارائه خدمات با شناسه 6964445731 به مبلغ 214,289 ریال جهت عضویت در حساب پشتوانه با موفقیت پرداخت گردید.\nموجودی حساب دیجیتال: 3,206,352,330 ریال\nزمان: 1404/10/02 21:05:44", 214289L, null),
            CorpusCase("eve:pasargad.txn.wepod_installment", "*بانکداری دیجیتالی پاسارگاد*\nاقساط قرارداد 5925 - حساب پشتوانه به مبلغ 69,878,270 ریال از حساب دیجیتال با موفقیت پرداخت گردید.\nنام اقساط باقی مانده:9\nنام اقساط معوق: 6", 69878270L, null),
            CorpusCase("eve:pasargad.txn.wepod_refund", "*بانکداری دیجیتالی پاسارگاد*\nفاکتور 6481295793 به مبلغ 500,532 ریال با موفقیت برگشت داده شد.\nتاریخ : 1404/10/02 15:55", 500532L, null),
            CorpusCase("eve:pasargad_broker.txn", "مشتری گرامی، کاربر\nخرید 100 نماد نمونه\nپرداخت : 7,569,388\nمانده: 281428084-\n03/10/30\nکارگزاری بانک پاسارگاد", 7569388L, null),
            CorpusCase("text:mehr_iran_30d", "رسید واریز وجه\n\nمبلغ: 520,000 ریال\nمبدأ:\n IR120930000000000000000001\nمقصد:\n 5210********000001\nتاریخ: چهار‌شنبه 1405/10/9  04:31\nشماره پیگیری: 051008111160000000000000000802\n\nارسال شده توسط همراه‌بانک قرض‌الحسنه مهر ایران", 520000L, "051008111160000000000000000802"),
            CorpusCase("text:melli_bam_paya", "سامانه بام بانک ملی ایران\nرسید انتقال وجه پایا\nمبلغ به ریال: 25,000,000\nکارمزد: 2,500 ریال\nشبای مقصد: IR120170000000000000000002\nکد پیگیری پایا: 140510080172000000123456\nتاریخ: 1405/10/08 11:20", 25000000L, "140510080172000000123456"),
            CorpusCase("text:mellat_transfer", "رسید انتقال وجه - همراه بانک ملت\nمبلغ واریزی: 12,400,000 ریال\nاز حساب: 1234567890\nبه حساب: 9876543210\nکد پیگیری شاپرک: 890123456789\nزمان: 1405/10/03 - 14:15", 12400000L, "890123456789"),
            CorpusCase("text:sepah_omid_pol", "امید بانک سپه\nانتقال لحظه‌ای پل موفق\nمبلغ (تومان): 3,500,000\nکارمزد: 700 تومان\nشماره پیگیری پل\n14051008015300000099887766\nتاریخ: 1405.10.08", 35000000L, "14051008015300000099887766"),
            CorpusCase("text:saderat_sepino", "سپینو | نئوبانک صادرات ایران\nرسید کارت به کارت\nمبلغ انتقال: 8,200,000 ریال\nمبدا: 6037********1111\nمقصد: 6104********2222\nکد پیگیری: 774411\nشماره ارجاع شاپرک: 612345678901", 8200000L, "774411"),
            CorpusCase("text:tejarat_satna", "همراه بانک تجارت\nرسید حواله ساتنا\nمبلغ حواله: 250,000,000 ریال\nشماره پیگیری انتقال وجه\n140510080181000000554433\nتاریخ: 1405/10/08", 250000000L, "140510080181000000554433"),
            CorpusCase("text:resalat_mresalat", "بانک قرض‌الحسنه رسالت\nرسید پرداخت موفق\nمبلغ: ۶۵۰٬۰۰۰ تومان\nمقصد: IR120700000000000000000003\nشناسه ارجاع: 998877665544\nتاریخ: ۱۴۰۵/۱۰/۰۴", 6500000L, "998877665544"),
            CorpusCase("text:keshavarzi_c2c", "همراه بانک کشاورزی\nانتقال وجه کارت به کارت\nمبلغ پرداخت: 1,950,000 ریال\nکد ارجاع بانکی: 456789012345\nتاریخ: 1405/10/02 09:40", 1950000L, "456789012345"),
            CorpusCase("text:refah_bill", "بانک رفاه کارگران\nپرداخت قبض برق\nشناسه قبض: 1234567890123\nشناسه پرداخت: 12345678\nمبلغ قبض: 840,000 ریال\nشماره پیگیری: 332211\nتاریخ: 1405/10/01", 840000L, "332211"),
            CorpusCase("text:maskan_transfer", "همراه بانک مسکن\nرسید انتقال\nمبلغ (ریال): 4,100,000\nکد رهگیری پایا: 051008014200000000445566\nزمان: 1405/10/08 16:05", 4100000L, "051008014200000000445566"),
            CorpusCase("text:shahr_transfer", "همراه شهر پلاس\nمبلغ برداشتی: 2,750,000 ریال\nشماره مرجع بانکی: 506070809012\nتاریخ: 1405/10/05", 2750000L, "506070809012"),
            CorpusCase("text:parsian_man", "پارسیان من\nرسید تراکنش موفق\nمبلغ: 920,000 تومان\nموجودی: 12,500,000 تومان\nشناسه مرجع: 123987456012\nتاریخ: 1405/10/06", 9200000L, "123987456012"),
            CorpusCase("text:enbank_transfer", "بانک اقتصاد نوین\nمبلغ انتقال: 15,000,000 ریال\nکد مرجع: 654321987012\nتاریخ: 1405/10/07", 15000000L, "654321987012"),
            CorpusCase("text:cbi_unique_id", "رسید تراکنش بانکی\nمبلغ واریز: 7,300,000 ریال\nشناسه یکتا: 1405100900123456789012\nتاریخ: 1405/10/09 10:12", 7300000L, "1405100900123456789012"),
            CorpusCase("text:cbi_unique_tx", "رسید پرداخت موفق\nمبلغ نهایی: 4,600,000 ریال\nمبلغ کل: 5,000,000 ریال\nتخفیف: 400,000 ریال\nشناسه یکتای تراکنش: 987654321098765432\nتاریخ: 1405/10/09", 4600000L, "987654321098765432"),
            CorpusCase("text:ap_asanpardakht", "آپ (آسان پرداخت)\nکارت به کارت موفق\nمبلغ: 1,100,000 تومان\nکارمزد: 1,100 تومان\nکد پیگیری تراکنش: 22334455\nشماره مرجع: 600112233445", 11000000L, "22334455"),
            CorpusCase("text:app_724_c2c", "رسید پرداخت ۷۲۴\nمبلغ: ۳٬۲۵۰٬۰۰۰ ریال\nکد ارجاع شاپرک: 700112233445\nتاریخ: ۱۴۰۵/۱۰/۰۸ ۰۸:۴۴", 3250000L, "700112233445"),
            CorpusCase("text:app_780_charge", "هف‌هشتاد (780)\nخرید شارژ موفق\nمبلغ شارژ: 100,000 ریال\nمالیات بر ارزش افزوده: 10,000 ریال\nمبلغ قابل پرداخت: 110,000 ریال\nشماره پیگیری: 667788\nتاریخ: 1405/10/03", 110000L, "667788"),
            CorpusCase("text:digipay_receipt", "رسید دیجیتال دیجی‌پی\nجمع کل فاکتور: 2,500,000 تومان\nتخفیف: 250,000 تومان\nمبلغ پرداختی: 2,250,000 تومان\nکد پیگیری: 4455667788", 22500000L, "4455667788"),
            CorpusCase("text:wepod_text_share", "ویپاد | تراکنش دیجیتال پاسارگاد\nانتقال وجه موفق\nمبلغ\n6,000,000 ریال\nشماره پیگیری (RRN)\n889900112233\nزمان: 1405/10/09 12:30", 6000000L, "889900112233"),
            CorpusCase("text:blubank_text_share", "بلوبانک\nانتقال موفق\nمبلغ انتقال: 1,300,000 ریال\nکارت مبدا: 6219 86** **** 0001\nشماره مرجع: 811189021916\nزمان: 15:01 پنجشنبه, 3 دی, 1405", 1300000L, "811189021916"),
            CorpusCase("text:sina_equivalent", "بانک سینا\nواریز وجه\nمبلغ: 50,000,000 ریال\nمعادل: 5,000,000 تومان\nمبلغ اصلی: 50,000,000 ریال\nشماره پیگیری: 1020304050", 50000000L, "1020304050"),
            CorpusCase("text:postbank_zwnj", "پست‌بانک ایران\nرسید واریز وجه\nمبلغ(تومان): ۷۵۰٬۰۰۰\nشماره پیگیری بانک مرکزی: 140510090210000000112233\nتاریخ: ۱۴۰۵/۱۰/۰۹", 7500000L, "140510090210000000112233"),
            CorpusCase("text:shaparak_pos_stamp", "خرید موفق\nمبلغ: 1,450,000 ریال\n1405/10/03-14:22/00123456\nکارت: 603799******0001\nپیگیری/مرجع: 601234567890/001234567", 1450000L, "601234567890/001234567"),
            CorpusCase("text:stacked_paya_long_label", "رسید انتقال پایا\nمبلغ انتقال\n18,500,000 ریال\nشماره پیگیری انتقال بین بانکی\n14051009012200000077889900", 18500000L, "14051009012200000077889900"),
        )
        var passedAmt = 0
        var passedTrk = 0
        var totalTrk = 0
        val misses = mutableListOf<String>()
        for (c in cases) {
            val r = ReceiptOcrParser.parse(c.raw)
            if (r.amountRials == c.expectedAmountRials) {
                passedAmt++
            } else {
                misses.add("[${c.id}] AMT exp=${c.expectedAmountRials} got=${r.amountRials}")
            }
            if (c.expectedTracking != null) {
                totalTrk++
                if (r.trackingCode == c.expectedTracking) {
                    passedTrk++
                } else {
                    misses.add("[${c.id}] TRK exp=${c.expectedTracking} got=${r.trackingCode}")
                }
            }
        }
        println("CORPUS_AMT=$passedAmt/${cases.size} CORPUS_TRK=$passedTrk/$totalTrk")
        misses.forEach { println("  MISS: $it") }
        assertEquals("Misses:\n${misses.joinToString("\n")}", 0, misses.size)
    }
}
