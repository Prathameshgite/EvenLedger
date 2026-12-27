package com.evenledger.app.domain.format

import com.evenledger.app.domain.model.CurrencyCatalog
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object MoneyFormatter {

    const val FX_SCALE = 1_000_000L
    private const val MAX_MINOR_VALUE = 100_000_000_000L // 1 billion major units at 2 decimals

    fun formatMinor(
        amountMinor: Long,
        currencyCode: String,
        showPlusSign: Boolean = false
    ): String {
        val spec = CurrencyCatalog.of(currencyCode)
        val isNegative = amountMinor < 0L
        val absMinor = if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountMinor)

        val decimalValue = BigDecimal.valueOf(absMinor).movePointLeft(spec.minorDigits)
        val formattedNumber = if (spec.code == "INR") {
            formatIndianGrouping(decimalValue, spec.minorDigits)
        } else {
            val symbols = DecimalFormatSymbols(Locale.US)
            val pattern = if (spec.minorDigits == 0) {
                "#,##0"
            } else {
                "#,##0.${"0".repeat(spec.minorDigits)}"
            }
            DecimalFormat(pattern, symbols).format(decimalValue)
        }

        val prefix = when {
            isNegative -> "-"
            showPlusSign && amountMinor > 0L -> "+"
            else -> ""
        }
        return "$prefix${spec.symbol}$formattedNumber"
    }

    private fun formatIndianGrouping(value: BigDecimal, minorDigits: Int): String {
        val plain = value.setScale(minorDigits, RoundingMode.UNNECESSARY).toPlainString()
        val dotIndex = plain.indexOf('.')
        val intPart = if (dotIndex >= 0) plain.substring(0, dotIndex) else plain
        val fracPart = if (dotIndex >= 0) plain.substring(dotIndex) else ""

        if (intPart.length <= 3) return intPart + fracPart

        val lastThree = intPart.substring(intPart.length - 3)
        val remaining = intPart.substring(0, intPart.length - 3)
        val groupedPrefix = buildString {
            var idx = remaining.length
            while (idx > 0) {
                val start = maxOf(0, idx - 2)
                if (isNotEmpty()) insert(0, ',')
                insert(0, remaining.substring(start, idx))
                idx = start
            }
        }
        return "$groupedPrefix,$lastThree$fracPart"
    }

    fun minorToEditableDecimal(amountMinor: Long, minorDigits: Int): String {
        if (amountMinor == 0L) return ""
        val decimal = BigDecimal.valueOf(amountMinor).movePointLeft(minorDigits)
        return decimal.stripTrailingZeros().let { stripped ->
            if (stripped.scale() <= 0) stripped.toPlainString()
            else decimal.setScale(minorDigits, RoundingMode.UNNECESSARY).toPlainString()
        }
    }

    fun parseDecimalToMinor(rawInput: String, minorDigits: Int): Long? {
        val cleaned = rawInput.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty() || cleaned.startsWith("-")) return null
        if (!cleaned.matches(Regex("^\\d+(\\.\\d*)?$|^\\.\\d+$"))) return null

        val parts = cleaned.split('.')
        if (parts.size > 2) return null
        val fracPart = parts.getOrNull(1).orEmpty()
        if (fracPart.length > minorDigits) return null

        return runCatching {
            val bd = BigDecimal(cleaned)
            val scaled = bd.movePointRight(minorDigits).longValueExact()
            if (scaled < 0L || scaled > MAX_MINOR_VALUE) null else scaled
        }.getOrNull()
    }

    fun parseFxRateScaled(rawRate: String): Long? {
        val cleaned = rawRate.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty() || cleaned.startsWith("-")) return null
        if (!cleaned.matches(Regex("^\\d+(\\.\\d*)?$|^\\.\\d+$"))) return null
        return runCatching {
            val bd = BigDecimal(cleaned)
            if (bd <= BigDecimal.ZERO) return null
            val scaled = bd.multiply(BigDecimal.valueOf(FX_SCALE))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (scaled <= 0L) null else scaled
        }.getOrNull()
    }

    fun formatFxRate(rateScaled: Long): String {
        val bd = BigDecimal.valueOf(rateScaled).divide(BigDecimal.valueOf(FX_SCALE))
        val stripped = bd.stripTrailingZeros()
        return if (stripped.scale() <= 0) stripped.setScale(2, RoundingMode.UNNECESSARY).toPlainString()
        else stripped.toPlainString()
    }

    fun convertToBaseMinor(
        originalMinor: Long,
        originalDigits: Int,
        baseDigits: Int,
        rateToBaseScaled: Long
    ): Long {
        if (originalMinor == 0L) return 0L
        require(rateToBaseScaled > 0L) { "FX rate must be positive" }
        val originalMajor = BigDecimal.valueOf(originalMinor).movePointLeft(originalDigits)
        val rate = BigDecimal.valueOf(rateToBaseScaled).divide(BigDecimal.valueOf(FX_SCALE))
        val baseMajor = originalMajor.multiply(rate)
        return baseMajor.movePointRight(baseDigits)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }
}
