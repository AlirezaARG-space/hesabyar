package ir.hesabyar.app.domain.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class NobitexStatsParserTest {

    @Test
    fun `parses string-quoted stats`() {
        val body = """
            {"status":"ok","stats":{
              "btc-rls":{"dayChange":"-1.5","dayOpen":"46000000000","latest":"45000000000","dayHigh":"1"},
              "usdt-rls":{"dayChange":"0.2","latest":"600000"}
            }}
        """.trimIndent()

        val stats = NobitexStatsParser.parse(body)

        assertEquals(2, stats.size)
        assertEquals(BigDecimal("45000000000"), stats["btc-rls"]!!.latest)
        // dayChange is a percentage in the Nobitex response.
        assertEquals(-1.5, stats["btc-rls"]!!.dayChangePercent!!, 0.001)
        assertEquals(BigDecimal("600000"), stats["usdt-rls"]!!.latest)
        assertEquals(0.2, stats["usdt-rls"]!!.dayChangePercent!!, 0.001)
    }

    @Test
    fun `prefers dayChange over dayChangePercent and dayOpen`() {
        val body = """{"stats":{"btc-rls":{"latest":"110","dayOpen":"100","dayChange":"5","dayChangePercent":"7.5"}}}"""
        val stat = NobitexStatsParser.parse(body)["btc-rls"]!!
        assertEquals(5.0, stat.dayChangePercent!!, 0.0001)
    }

    @Test
    fun `implausible dayChange falls back to dayOpen`() {
        // A raw absolute change would be far outside the plausible percentage range.
        val body = """{"stats":{"btc-rls":{"latest":"110","dayOpen":"100","dayChange":"250"}}}"""
        val stat = NobitexStatsParser.parse(body)["btc-rls"]!!
        assertEquals(10.0, stat.dayChangePercent!!, 0.0001)
    }

    @Test
    fun `parses numeric (unquoted) latest and change`() {
        val body = """{"stats":{"eth-usdt":{"latest":3500.25,"dayChange":2.5,"dayChangePercent":-1.25}}}"""
        val stats = NobitexStatsParser.parse(body)
        assertEquals(BigDecimal("3500.25"), stats["eth-usdt"]!!.latest)
        assertEquals(2.5, stats["eth-usdt"]!!.dayChangePercent!!, 0.0001)
    }

    @Test
    fun `keys are lowercased`() {
        val body = """{"stats":{"BTC-RLS":{"latest":"1"}}}"""
        assertTrue(NobitexStatsParser.parse(body).containsKey("btc-rls"))
    }

    @Test
    fun `block without latest is skipped`() {
        val body = """{"stats":{"doge-rls":{"dayChange":"1.0"}}}"""
        assertTrue(NobitexStatsParser.parse(body).isEmpty())
    }

    @Test
    fun `missing dayOpen and percent is null`() {
        val body = """{"stats":{"ada-rls":{"latest":"123"}}}"""
        assertNull(NobitexStatsParser.parse(body)["ada-rls"]!!.dayChangePercent)
    }

    @Test
    fun `zero dayOpen does not divide by zero`() {
        val body = """{"stats":{"ada-rls":{"latest":"123","dayOpen":"0"}}}"""
        assertNull(NobitexStatsParser.parse(body)["ada-rls"]!!.dayChangePercent)
    }

    @Test
    fun `blank and malformed bodies return empty`() {
        assertTrue(NobitexStatsParser.parse("").isEmpty())
        assertTrue(NobitexStatsParser.parse("not json at all").isEmpty())
        assertTrue(NobitexStatsParser.parse("""{"status":"ok"}""").isEmpty())
    }
}
