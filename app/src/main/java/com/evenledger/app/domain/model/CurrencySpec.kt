package com.evenledger.app.domain.model

import java.util.Currency

data class CurrencySpec(
    val code: String,
    val symbol: String,
    val name: String,
    val minorDigits: Int
) {
    val factor: Long
        get() = when (minorDigits) {
            0 -> 1L
            1 -> 10L
            2 -> 100L
            3 -> 1000L
            else -> 100L
        }
}

object CurrencyCatalog {
    val commonCurrencies: List<CurrencySpec> = listOf(
        CurrencySpec("INR", "₹", "Indian Rupee", 2),
        CurrencySpec("USD", "$", "US Dollar", 2),
        CurrencySpec("EUR", "€", "Euro", 2),
        CurrencySpec("GBP", "£", "British Pound", 2),
        CurrencySpec("JPY", "¥", "Japanese Yen", 0),
        CurrencySpec("AUD", "A$", "Australian Dollar", 2),
        CurrencySpec("CAD", "C$", "Canadian Dollar", 2),
        CurrencySpec("SGD", "S$", "Singapore Dollar", 2),
        CurrencySpec("AED", "AED", "UAE Dirham", 2),
        CurrencySpec("CHF", "CHF", "Swiss Franc", 2),
        CurrencySpec("THB", "฿", "Thai Baht", 2),
        CurrencySpec("VND", "₫", "Vietnamese Dong", 0),
        CurrencySpec("IDR", "Rp", "Indonesian Rupiah", 0),
        CurrencySpec("MYR", "RM", "Malaysian Ringgit", 2),
        CurrencySpec("KRW", "₩", "South Korean Won", 0),
        CurrencySpec("HKD", "HK$", "Hong Kong Dollar", 2),
        CurrencySpec("TWD", "NT$", "Taiwan Dollar", 2),
        CurrencySpec("PHP", "₱", "Philippine Peso", 2),
        CurrencySpec("MXN", "MX$", "Mexican Peso", 2),
        CurrencySpec("BRL", "R$", "Brazilian Real", 2),
        CurrencySpec("ZAR", "R", "South African Rand", 2),
        CurrencySpec("NZD", "NZ$", "New Zealand Dollar", 2),
        CurrencySpec("TRY", "₺", "Turkish Lira", 2),
        CurrencySpec("PLN", "zł", "Polish Zloty", 2),
        CurrencySpec("SEK", "kr", "Swedish Krona", 2),
        CurrencySpec("NOK", "kr", "Norwegian Krone", 2),
        CurrencySpec("DKK", "kr", "Danish Krone", 2)
    )

    private val byCode = commonCurrencies.associateBy { it.code }

    fun of(code: String): CurrencySpec {
        val normalized = code.uppercase()
        byCode[normalized]?.let { return it }
        return runCatching {
            val javaCurrency = Currency.getInstance(normalized)
            val digits = javaCurrency.defaultFractionDigits.coerceIn(0, 3)
            CurrencySpec(
                code = javaCurrency.currencyCode,
                symbol = javaCurrency.symbol,
                name = javaCurrency.displayName,
                minorDigits = digits
            )
        }.getOrElse {
            CurrencySpec(normalized, normalized, normalized, 2)
        }
    }
}
