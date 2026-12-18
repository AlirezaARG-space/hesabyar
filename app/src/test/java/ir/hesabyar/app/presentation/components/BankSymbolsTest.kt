package ir.hesabyar.app.presentation.components

import ir.hesabyar.app.domain.bank.IranianBanks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BankSymbolsTest {

    @Test
    fun `every supported bank has its own emblem, never the generic fallback`() {
        val symbols = IranianBanks.all.map { bank -> BankSymbols.symbolFor(bank.nameFa) }

        assertEquals(IranianBanks.all.size, symbols.size)
        assertEquals(IranianBanks.all.size, symbols.toSet().size)
        assertTrue(symbols.none { it == BankSymbol.GENERIC })
    }

    @Test
    fun `blank or unknown bank names fall back to the generic bank building`() {
        assertEquals(BankSymbol.GENERIC, BankSymbols.symbolFor(null))
        assertEquals(BankSymbol.GENERIC, BankSymbols.symbolFor(""))
        assertEquals(BankSymbol.GENERIC, BankSymbols.symbolFor("   "))
        assertEquals(BankSymbol.GENERIC, BankSymbols.symbolFor("موسسه اعتباری نمونه"))
    }

    @Test
    fun `bank names outside the catalogue still match by keyword`() {
        assertEquals(BankSymbol.MELLI, BankSymbols.symbolFor("بانک ملی"))
        assertEquals(BankSymbol.BLUBANK, BankSymbols.symbolFor("بلو بانک"))
        assertEquals(BankSymbol.MELLAT, BankSymbols.symbolFor("Bank Mellat"))
        assertEquals(BankSymbol.PARSIAN, BankSymbols.symbolFor("پارسیان"))
        assertEquals(BankSymbol.REFAH, BankSymbols.symbolFor("بانک رفاه کارگران"))
        assertEquals(BankSymbol.REFAH, BankSymbols.symbolFor("Refah Bank"))
        assertEquals(BankSymbol.MIDDLE_EAST, BankSymbols.symbolFor("بانک خاورمیانه"))
        assertEquals(BankSymbol.MIDDLE_EAST, BankSymbols.symbolFor("Middle East Bank"))
    }
}
