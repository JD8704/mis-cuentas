package es.miscuentas.app

data class Payment(val cents: Long, val merchant: String)

/** Saca importe y comercio de una notificación de pago ("12,50 €", "€12.50", "1.234,56 EUR"...). */
object PaymentParser {
    private val AMOUNT = Regex(
        """(?:€|EUR)\s?(\d{1,3}(?:[.,\s  ]\d{3})*(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)""" +
            """|(\d{1,3}(?:[.\s  ]\d{3})*(?:,\d{1,2})?|\d+(?:[.,]\d{1,2})?)\s?(?:€|EUR)"""
    )
    private val NOT_PAYMENT = Regex("(?i)reembols|devoluci|refund|rechaz|declin|denegad|no se ha podido|failed")
    private val CARD = Regex("""(?i)\s*(con|with)?\s*(visa|mastercard|maestro|amex|tarjeta|card)?\s*[•·*.]{2,}\s*\d{2,4}""")
    private val EN = Regex("""(?i)\b(?:en|at|a)\s+(.+?)(?:\s+(?:con|with)\b|[.·•\n]|$)""")

    fun parse(title: String, text: String): Payment? {
        val all = "$title\n$text"
        if (NOT_PAYMENT.containsMatchIn(all)) return null
        val m = AMOUNT.find(all) ?: return null
        val raw = m.groupValues[1].ifEmpty { m.groupValues[2] }
        val cents = toCents(raw) ?: return null
        if (cents <= 0) return null

        var merchant = when {
            title.isNotBlank() && !title.contains(m.value) && !looksGeneric(title) -> title
            else -> {
                val rest = text.replace(m.value, " ").ifBlank { title.replace(m.value, " ") }
                EN.find(rest)?.groupValues?.get(1) ?: rest
            }
        }
        merchant = merchant.replace(CARD, " ")
            .replace(Regex("""(?i)^\s*(pago|compra|has pagado|pagado|payment|purchase)\b[:\s]*"""), "")
            .replace(Regex("""\s+"""), " ").trim(' ', '-', '·', ':', ',', '.')
        if (merchant.isBlank() || looksGeneric(merchant)) merchant = "Pago con Google Wallet"
        return Payment(cents, merchant.take(80))
    }

    private fun looksGeneric(s: String) =
        Regex("(?i)^(google( wallet| pay)?|wallet|pago( realizado)?|compra|payment|transacción|transaction)$").matches(s.trim())

    fun toCents(raw: String): Long? {
        var s = raw.replace(Regex("""[\s  ]"""), "")
        val lastComma = s.lastIndexOf(','); val lastDot = s.lastIndexOf('.')
        val decSep: Char? = when {
            lastComma >= 0 && lastDot >= 0 -> if (lastComma > lastDot) ',' else '.'
            lastComma >= 0 -> if (s.length - lastComma - 1 in 1..2) ',' else null
            lastDot >= 0 -> if (s.length - lastDot - 1 in 1..2) '.' else null
            else -> null
        }
        val intPart: String; val decPart: String
        if (decSep != null) {
            val i = s.lastIndexOf(decSep)
            intPart = s.substring(0, i).replace(".", "").replace(",", "")
            decPart = s.substring(i + 1).padEnd(2, '0')
        } else {
            intPart = s.replace(".", "").replace(",", ""); decPart = "00"
        }
        return try { intPart.toLong() * 100 + decPart.toLong() } catch (_: Exception) { null }
    }
}
