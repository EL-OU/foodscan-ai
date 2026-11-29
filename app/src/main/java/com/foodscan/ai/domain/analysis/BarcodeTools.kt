package com.foodscan.ai.domain.analysis

object BarcodeTools {

    /** GS1 check digit validation for EAN-8, UPC-A (12), EAN-13 and GTIN-14. */
    fun isValidGtin(code: String): Boolean {
        if (!code.all { it.isDigit() } || code.length !in setOf(8, 12, 13, 14)) return false
        val digits = code.map { it - '0' }
        val body = digits.dropLast(1).reversed()
        val sum = body.withIndex().sumOf { (i, d) -> if (i % 2 == 0) d * 3 else d }
        return (10 - sum % 10) % 10 == digits.last()
    }

    /** Expands an 8-digit UPC-E code to its 12-digit UPC-A form (number system 0 or 1). */
    fun expandUpcE(code: String): String? {
        if (code.length != 8 || !code.all { it.isDigit() } || code[0] !in "01") return null
        val ns = code[0]
        val d = code.substring(1, 7)
        val check = code[7]
        val body = when (d[5]) {
            '0', '1', '2' -> "${d[0]}${d[1]}${d[5]}0000${d[2]}${d[3]}${d[4]}"
            '3' -> "${d[0]}${d[1]}${d[2]}00000${d[3]}${d[4]}"
            '4' -> "${d[0]}${d[1]}${d[2]}${d[3]}00000${d[4]}"
            else -> "${d[0]}${d[1]}${d[2]}${d[3]}${d[4]}0000${d[5]}"
        }
        val upcA = "$ns$body$check"
        return upcA.takeIf { isValidGtin(it) }
    }

    /**
     * Turns raw scanner output into a product code suitable for Open Food Facts, or null.
     * Accepts plain GTINs, UPC-E, and QR codes that contain a GTIN or a GS1 Digital Link / OFF URL.
     */
    fun toProductCode(raw: String, isUpcE: Boolean = false): String? {
        val value = raw.trim()
        if (isUpcE) return expandUpcE(value) ?: value.takeIf { it.all(Char::isDigit) }
        if (value.all { it.isDigit() }) {
            return when {
                isValidGtin(value) -> value
                value.length == 8 -> expandUpcE(value)
                else -> null
            }
        }
        // GS1 Digital Link: https://example.com/01/03017620422003
        Regex("/01/(\\d{8,14})").find(value)?.let { m ->
            val gtin = m.groupValues[1]
            val trimmed = if (gtin.length == 14 && gtin.startsWith("0")) gtin.drop(1) else gtin
            if (isValidGtin(trimmed)) return trimmed
        }
        Regex("openfoodfacts\\.org/product/(\\d{8,14})").find(value)?.let { return it.groupValues[1] }
        return null
    }
}
