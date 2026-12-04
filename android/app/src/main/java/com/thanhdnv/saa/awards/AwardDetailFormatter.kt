package com.thanhdnv.saa.awards

import com.thanhdnv.saa.language.AppLanguage

/** Pure display formatting for the award detail (F004 BR-005, BR-006). Independent of the device locale. */
object AwardDetailFormatter {
    private const val MIN_QUANTITY_DIGITS = 2

    /** Award count padded with leading zeros to at least two digits: 1 -> "01", 120 -> "120". */
    fun quantity(count: Int): String = count.toString().padStart(MIN_QUANTITY_DIGITS, '0')

    /** Whole-VND amount grouped per language: VN "15.000.000 VNĐ", EN/JA "15,000,000 VND". */
    fun money(amountVnd: Long, language: AppLanguage): String = when (language) {
        AppLanguage.VN -> "${grouped(amountVnd, '.')} VNĐ"
        AppLanguage.EN, AppLanguage.JA -> "${grouped(amountVnd, ',')} VND"
    }

    private fun grouped(value: Long, separator: Char): String {
        val digits = value.toString()
        val start = if (value < 0) 1 else 0
        val out = StringBuilder(digits.length + digits.length / 3)
        out.append(digits, 0, start)
        for ((i, ch) in digits.substring(start).withIndex()) {
            if (i > 0 && (digits.length - start - i) % 3 == 0) out.append(separator)
            out.append(ch)
        }
        return out.toString()
    }
}
