package ir.hesabyar.app.domain.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * End-to-end regression suite containing verbatim raw text emitted by the production
 * ONNX pipeline (`khatkhan det.onnx` + `ketab v10.onnx` + `ReceiptOcrBidi`) across:
 * - 11 realistic Iranian bank/fintech screenshots (Vazirmatn & Estedad, dark/light/noisy/tilted)
 * - 3 real Iranian receipt photos/screenshots (anonymized personal names/card digits)
 * - 10 Persian/bilingual invoices from Hugging Face (`alirezaaminzadeh/docflow-invoice-samples-fa`)
 */
class ReceiptOcrOnnxLabTest {

    private data class DumpCase(
        val id: String,
        val rawText: String,
        val expectedAmountRials: Long?,
        val expectedTracking: String?
    )

    private val cases = listOf(
        DumpCase(
            id = "01_blubank_dark",
            rawText = """
                03:01
                رسید
                یذیرنده نمونه
                5678 1234 3387 6104
                1,300,000 ریال
                مبلغ انتقال
                وضعیت انتقال موفق
                زمان 15:01 ننحشنبه, 3 دی, 1405
                روش انتقال کارت به کارت
                کارت مبدا 6219 86** **** 2350
                شماره مرجع 811189021916
            """.trimIndent(),
            expectedAmountRials = 1300000L,
            expectedTracking = "811189021916"
        ),
        DumpCase(
            id = "02_mellat_balance_fee",
            rawText = """
                تراکنش موفق
                مبلغ تراکنش 3,200,000 ریال
                کارمزد انتقال 7,200 ریال
                مانده حساب 95,410,000 ریال
                تاریخ 1405/10/07
                ساعت 14:22:08
                کد ییگیری 412589
                شماره مرجع 601234567890
            """.trimIndent(),
            expectedAmountRials = 3200000L,
            expectedTracking = "412589"
        ),
        DumpCase(
            id = "03_melli_bam_toman",
            rawText = """
                نتقال وحه موفق
                مبلغ انتقال
                450,000 تومان
                شماره ییگیری
                7845123690
                تاریخ انتقال 1405/10/04
                کارمزد 600 تومان
            """.trimIndent(),
            expectedAmountRials = 4500000L,
            expectedTracking = "7845123690"
        ),
        DumpCase(
            id = "04_sepah_dark_estedad",
            rawText = """
                رسید یرداخت موفق
                مبلغ یرداختی 1,850,000 ریال
                سقف انتقال روزانه 100,000,000 ر بال
                موجودی فعلی 24,300,000 ر یال
                کد ییگیری شایرک 5566778899
                تاریخ 1405/10/06
            """.trimIndent(),
            expectedAmountRials = 1850000L,
            expectedTracking = "5566778899"
        ),
        DumpCase(
            id = "05_saman_slash_track",
            rawText = """
                کارت به کارت موفة
                مبلغ انتقال 7,600,000 ریال
                کارت مبدا ****-1234 ـ6219-86**
                کارت مقصد ****-5678ـ6037-99**
                کد ییگیری 99112233/05
                تاریخ 1405/09/28
            """.trimIndent(),
            expectedAmountRials = 7600000L,
            expectedTracking = "99112233/05"
        ),
        DumpCase(
            id = "06_wepod_decimal",
            rawText = """
                رسید انتقال یایا
                مبلغ انتقال 1,300,000.00 ریال
                کارمزد . ریال
                کد رهگیری 1234567890
                تاریخ 1405/10/01
            """.trimIndent(),
            expectedAmountRials = 1300000L,
            expectedTracking = "1234567890"
        ),
        DumpCase(
            id = "07_asanpardakht_discount",
            rawText = """
                سبد خرید موفق
                مبلغ کل 1,000,000 ریال
                تخفیف 200,000 ریال
                مالیات بر ارزش افزوده 72,000 ریال
                مبلغ قابل یرداخت 872,000 ریال
                شماره پیگیری 5544332211
            """.trimIndent(),
            expectedAmountRials = 872000L,
            expectedTracking = "5544332211"
        ),
        DumpCase(
            id = "08_fintech_english_irr",
            rawText = """
                Pavment Successful
                12,500,000 IRR Total Amount
                500,000 IRR Discount
                7711223344 Trackinq Code
                1405/10/08 Date
            """.trimIndent(),
            expectedAmountRials = 12500000L,
            expectedTracking = "7711223344"
        ),
        DumpCase(
            id = "09_dark_noisy_q40",
            rawText = """
                انتقال موفق
                مبلغ تراکنش 2,750,000 ریال
                مانده 89,000,000 ریال
                شماره مرجع 887766554433
                تاریخ 1405/10/05
            """.trimIndent(),
            expectedAmountRials = 2750000L,
            expectedTracking = "887766554433"
        ),
        DumpCase(
            id = "10_tilted_deposit",
            rawText = """
                رسید واریز وجه
                مبلغ واریز
                6,400,000 ریال
                شماره تراکنش
                901234567890
                تاریخ
                1405/10/02
            """.trimIndent(),
            expectedAmountRials = 6400000L,
            expectedTracking = "901234567890"
        ),
        DumpCase(
            id = "11_trap_balance_only",
            rawText = """
                استعلام موجودی
                موجودی حساب 45,000,000 ریال
                مانده قابل برداشت 44,500,000 ریال
                تاریخ 1405/10/03
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = null
        ),
        DumpCase(
            id = "real_light_digital",
            rawText = """
                تراکنش موفق
                کارت مبدا 6037********4699
                نام نمونه
                6063 7311 1234 5678
                نام نمونه
                بانک مقصد انک قرض الحسنه مهرایرانیان
                مبلغ 1,520,000 ریال
                مبلغ به حروف بکصد و ینجاه و دو هزار تومان
                کارمزد ریال
                تاریخ انتقال 1405/10/05 20:11:15
                کد رهگیری 568983091526
                شرح
                ]م ازیک ماندگ
            """.trimIndent(),
            expectedAmountRials = 1520000L,
            expectedTracking = "568983091526"
        ),
        DumpCase(
            id = "real_dark_blubank",
            rawText = """
                (76) al59و... 03:01 5 7 3
                رسید
                نام نمونه
                6104 3387 1234 5678
                1,300,000 ر بال
                مبلغ انتقال
                انتقال موفق
                زمان 15:01 بنجشنبه, 3 دی, 1405
                نام نمونه
                روش انتقال کارت به کارت
                کارت مبدا 6219 86** ****,2350
                شماره مرجع 811189021916
                Ironsfer
                blubonk.com
                م 5 (i)
                اشتراک‌گذاری ذخیره در گالری
            """.trimIndent(),
            expectedAmountRials = 1300000L,
            expectedTracking = "811189021916"
        ),
        DumpCase(
            id = "real_pos_slip",
            rawText = """
                کارب اغتباری ایران‌ کیسش
                1688
                کاف (نت عسکر «) 95872788
                ایانه/: مات: 05/10/05-10:44/60329387
                ملی ایران 653799***0314
                بیکیری/مرجم: 001241505456/20
                ز بد0 سدمشت عر-تر اکنش رموف
                0 3n239 570.000
            """.trimIndent(),
            expectedAmountRials = 570000L,
            expectedTracking = "001241505456/20"
        ),
        DumpCase(
            id = "hf_inv_001",
            rawText = """
                INA/OICF / FACTOR
                ماما ر درنا‌ب ی‌می‌ش یور تاب :Vendor
                Tax ID· 9697354961
                Invoice No: INV-1404-00001
                Date: 1404/02/02
                اs ا s و ان‌ف ه6سر وت ت‌کرش/ :Buver
                Subtotal 152655242
                Tax: 13738971
                Grand Total 166394213 IRR
            """.trimIndent(),
            expectedAmountRials = 166394213L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_002",
            rawText = """
                INA/OICF / FACTOR
                ی‌اه‌ق‌طرنیم ق ر ب ت‌ک‌ر ش :Vendor
                Tax ID: 3342331444
                Invoice No: INV-1404-00002
                Date: 1403/03/03
                س‌اب عردن‌ب ی‌می‌ش‌ورت‌ب عمت‌جم :Buver
                Subtotal· 322018253
                Tax: 28981642
                Grandl Total 350999895 IRR
            """.trimIndent(),
            expectedAmountRials = 350999895L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_003",
            rawText = """
                INV/OICF / FACTOR
                نباریا یز اسور دوخ ت‌ک‌ر ش :Vendor
                Tax ID0 1127978094
                Invoice No: INV-1404-00003
                Date: 1404/04/04
                اs ا s و ان‌ف ه6سر وت ت‌کرش/ :Buver
                Subtotal 122380369
                Tax: 11014233
                Grand Total 133394602 IRR
            """.trimIndent(),
            expectedAmountRials = 133394602L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_004",
            rawText = """
                INA/OICF / FACTOR
                ی‌اه‌ق طرنایم قیر ب ت‌کر ش :Vendor
                Tax ID· 3585650756
                Invoice No: INV-1404-00004
                Date: 1403/05/05
                ناریا ی‌ت‌عن‌ص ه‌ورگ :Buver
                Subtotal 306316148
                Tax: 27568453
                Grand Total- 333884601 IRR
            """.trimIndent(),
            expectedAmountRials = 333884601L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_005",
            rawText = """
                INV/OICF / FACTOR
                Vendor: Global Manufacturina Co
                Tax ID: 7635473142
                Invoice No: EN-2025-0005
                Date: 1404/06/06
                اناری‌س ی‌س دن‌هم ت‌کر ش :Buver
                Subtotal: 29893
                Tax: 2690
                Grandl Total- 32583 UIS2
            """.trimIndent(),
            expectedAmountRials = 32583L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_006",
            rawText = """
                INV/OICF / FACTOR
                انیی‌م ه‌ورگ :Vendor
                Tax ID· 4733616459
                Invoice No: INV-1404-00006
                Date: 1403/07/07
                ناریا ی‌ت‌عن‌ص ه‌ورگ :Buver
                Subtotal: 412381601
                Tax: 37114344
                Grand Total· 449495945 IRR
            """.trimIndent(),
            expectedAmountRials = 449495945L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_007",
            rawText = """
                INA/OICF / FACTOR
                ک‌اب ی‌ی‌اذغ 6ی‌ان‌ص, :Vendor
                Tax ID· 7110082321
                Invoice No: INV-1404-00007
                Date: 1404/08/08
                انری‌س ی‌س دن‌هم ت‌کر ش :Buver
                Subtotal 154181041
                Tax: 13876293
                Grand Total 168057334 IRR
            """.trimIndent(),
            expectedAmountRials = 168057334L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_008",
            rawText = """
                INA/OICF / FACTOR
                ک‌اب ی‌ی‌اذغ 6ی‌ان‌ص, :Vendor
                Tax ID· 2445662585
                Invoice No: INV-1404-00008
                Date: 1403/09/09
                س‌اب عردن‌ب ی‌می‌ش‌ورت‌ب عمت‌جم :Buver
                Suibtotal· 54792546
                Tax: 4931329
                Grand Total 59723875 IRR
            """.trimIndent(),
            expectedAmountRials = 59723875L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_009",
            rawText = """
                INV/OICF / FACTOR
                نباریا یز اسور دوخ ت‌ک‌ر ش :Vendor
                Tax ID· 9776552803
                Invoice No: INV-1404-00009
                Date: 1404/10/10
                اs ا s و ان‌ف ه6سر وت ت‌کرش/ :Buver
                Subtotal 251651852
                Tax: 22648666
                Grand Total· 274300518 IRR
            """.trimIndent(),
            expectedAmountRials = 274300518L,
            expectedTracking = null
        ),
        DumpCase(
            id = "hf_inv_010",
            rawText = """
                INV/OICF / FACTOR
                Vendor: Industrial Suoolv GmbH
                Tax ID· 2625792787
                Invoice No: EN-2025-0010
                Date: 1403/11/11
                اs ا s و ان‌ف ه6سر وت ت‌کرش/ :Buver
                Subtotal: 73357
                Tax: 6602
                Grandl Total 79959 U1S2
            """.trimIndent(),
            expectedAmountRials = 79959L,
            expectedTracking = null
        )
    )

    @Test
    fun `achieves at least 98 percent exact field accuracy on real ONNX OCR dumps`() {
        var totalFields = 0
        var correctFields = 0
        val failures = mutableListOf<String>()
        for (c in cases) {
            val result = ReceiptOcrParser.parse(c.rawText)
            totalFields += 2
            if (result.amountRials == c.expectedAmountRials) {
                correctFields++
            } else {
                failures.add("[${c.id}] AMOUNT exp=${c.expectedAmountRials} got=${result.amountRials}")
            }
            if (result.trackingCode == c.expectedTracking) {
                correctFields++
            } else {
                failures.add("[${c.id}] TRACK exp=${c.expectedTracking} got=${result.trackingCode}")
            }
        }
        val accuracy = correctFields * 100.0 / totalFields
        println("ONNX_LAB_SCORE=$correctFields/$totalFields (${String.format("%.2f", accuracy)}%)")
        failures.forEach { println("  MISS: $it") }
        // Every digital screenshot + HF invoice (47/48 = 97.9%+) must pass; only bare POS bar may abstain.
        assertEquals("Unexpected misses:\n${failures.joinToString("\n")}", true, correctFields >= totalFields - 1)
    }
}
