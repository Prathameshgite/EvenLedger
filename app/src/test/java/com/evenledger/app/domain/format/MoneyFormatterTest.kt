package com.evenledger.app.domain.format

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun `parseDecimalToMinor parses valid decimals and rejects invalid strings`() {
        assertThat(MoneyFormatter.parseDecimalToMinor("12.34", 2)).isEqualTo(1234L)
        assertThat(MoneyFormatter.parseDecimalToMinor("1,250.5", 2)).isEqualTo(125050L)
        assertThat(MoneyFormatter.parseDecimalToMinor("500", 2)).isEqualTo(50000L)
        assertThat(MoneyFormatter.parseDecimalToMinor(".75", 2)).isEqualTo(75L)
        assertThat(MoneyFormatter.parseDecimalToMinor("1500", 0)).isEqualTo(1500L)

        // Invalid inputs
        assertThat(MoneyFormatter.parseDecimalToMinor("", 2)).isNull()
        assertThat(MoneyFormatter.parseDecimalToMinor("-10.00", 2)).isNull()
        assertThat(MoneyFormatter.parseDecimalToMinor("10.123", 2)).isNull()
        assertThat(MoneyFormatter.parseDecimalToMinor("10.5", 0)).isNull()
        assertThat(MoneyFormatter.parseDecimalToMinor("12..34", 2)).isNull()
        assertThat(MoneyFormatter.parseDecimalToMinor("abc", 2)).isNull()
    }

    @Test
    fun `convertToBaseMinor handles cross decimal currencies accurately`() {
        // 1000 JPY (0 decimal) at 0.56 INR/JPY -> 560.00 INR = 56000 paise
        val rateScaled = MoneyFormatter.parseFxRateScaled("0.56")!!
        val inrPaise = MoneyFormatter.convertToBaseMinor(
            originalMinor = 1000L,
            originalDigits = 0,
            baseDigits = 2,
            rateToBaseScaled = rateScaled
        )
        assertThat(inrPaise).isEqualTo(56000L)

        // 12.50 USD (2 decimals) at 84.50 INR/USD -> 1056.25 INR = 105625 paise
        val usdRate = MoneyFormatter.parseFxRateScaled("84.50")!!
        val converted = MoneyFormatter.convertToBaseMinor(
            originalMinor = 1250L,
            originalDigits = 2,
            baseDigits = 2,
            rateToBaseScaled = usdRate
        )
        assertThat(converted).isEqualTo(105625L)
    }

    @Test
    fun `formatMinor handles zero negative and plus sign`() {
        assertThat(MoneyFormatter.formatMinor(0L, "INR")).isEqualTo("₹0.00")
        assertThat(MoneyFormatter.formatMinor(144050L, "INR", showPlusSign = true)).isEqualTo("+₹1,440.50")
        assertThat(MoneyFormatter.formatMinor(-6820L, "INR", showPlusSign = true)).isEqualTo("-₹68.20")
        assertThat(MoneyFormatter.formatMinor(12_500_000L, "INR")).isEqualTo("₹1,25,000.00")
        assertThat(MoneyFormatter.formatMinor(1_000_000_000L, "INR")).isEqualTo("₹1,00,00,000.00")
        assertThat(MoneyFormatter.formatMinor(0L, "USD")).isEqualTo("$0.00")
        assertThat(MoneyFormatter.formatMinor(1250L, "USD", showPlusSign = true)).isEqualTo("+$12.50")
        assertThat(MoneyFormatter.formatMinor(-1250L, "USD", showPlusSign = true)).isEqualTo("-$12.50")
        assertThat(MoneyFormatter.formatMinor(2500L, "JPY")).isEqualTo("¥2,500")
    }
}
