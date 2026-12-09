package app.roll.calculator.calc

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs

/** How many digits of an answer are shown. More than this never fits on a phone's display. */
private const val DIGITS = 12

/**
 * How numbers are written: whole answers with no ".0", decimals trimmed of trailing zeros, and an
 * exponent once a number is too long to read. Thousands aren't grouped here, so an answer can be
 * typed on with; [pretty] groups them for the screen.
 */
object Numbers {

    /** [value] as the display shows it, e.g. "14", "0.5", "1234.5678" or "1.5E-7". */
    fun format(value: Double): String {
        if (!value.isFinite()) throw CalculationException(Problem.NoAnswer)
        if (value == 0.0) return "0"
        val size = abs(value)
        if (size >= 1e12 || size < 1e-9) {
            // Too long for the display in full, so it goes in exponent form.
            val rounded = BigDecimal(value).round(MathContext(DIGITS - 2)).stripTrailingZeros().toString()
                .replace("E+", "E")
            // Rounding an answer at the very top of what a Double holds can tip it over into
            // infinity, which isn't a number the display can show. The unrounded answer is a
            // shade longer, but it still reads back.
            if (rounded.toDoubleOrNull()?.isFinite() == false) {
                return BigDecimal(value).stripTrailingZeros().toString().replace("E+", "E")
            }
            return rounded
        }
        // toPlainString rather than toString: BigDecimal says 1000 as "1E+3".
        return BigDecimal(value).round(MathContext(DIGITS)).stripTrailingZeros().toPlainString()
    }
}

/**
 * [value] written with every digit it needs to read back as exactly the same number, for carrying
 * an answer on into the next sum. [Numbers.format] rounds to fit the display, and carrying that
 * rounding on is how 1÷3 then ×3 came out as 0.999999999999. The shortest writing that reads back
 * exactly is used, so a tidy answer like 220 or 0.5 is carried on just as it was shown.
 */
fun exact(value: Double): String {
    if (!value.isFinite()) throw CalculationException(Problem.NoAnswer)
    val shown = Numbers.format(value)
    if (shown.toDouble() == value) return shown
    val size = abs(value)
    // 17 significant digits always read back as the same Double, so the loop always returns.
    for (digits in 13..17) {
        val rounded = BigDecimal(value).round(MathContext(digits)).stripTrailingZeros()
        if (rounded.toDouble() != value) continue
        return if (size >= 1e12 || size < 1e-9) rounded.toString().replace("E+", "E") else rounded.toPlainString()
    }
    return BigDecimal(value).toString()
}

/**
 * [text] as the display draws it: the signs people expect (× ÷ −) in place of the ones the
 * evaluator reads, √ for sqrt, and thousands separators in each number so a long sum stays
 * readable. The typed text itself is left alone, so this only ever changes what is shown.
 */
fun pretty(text: String): String =
    // Grouped first, while an exponent's sign is still the '-' the grouping looks for.
    withGroups(text)
        .replace("sqrt", "√")
        .replace('*', '×')
        .replace('/', '÷')
        .replace('-', '−')

/** [text] with a comma every three digits of each whole number. */
private fun withGroups(text: String): String {
    val out = StringBuilder(text.length + text.length / 4)
    var at = 0
    while (at < text.length) {
        if (text[at].isDigit()) {
            val start = at
            while (at < text.length && (text[at].isDigit() || text[at] == '.')) at++
            // An exponent on the end (1.5E-7) is part of the number, but isn't grouped.
            if (at < text.length && (text[at] == 'E' || text[at] == 'e')) {
                val mark = at
                at++
                if (at < text.length && (text[at] == '+' || text[at] == '-')) at++
                val digits = at
                while (at < text.length && text[at].isDigit()) at++
                if (at == digits) at = mark
            }
            // Only the part before an exponent is grouped: 1E12 stays 1E12, not 1,E12.
            val number = text.substring(start, at)
            val mark = number.indexOfFirst { it == 'E' || it == 'e' }
            if (mark < 0) out.append(grouped(number)) else out.append(grouped(number.substring(0, mark))).append(number.substring(mark))
        } else {
            out.append(text[at])
            at++
        }
    }
    return out.toString()
}

/** One number, [number], with its whole part grouped: "12345.678" becomes "12,345.678". */
private fun grouped(number: String): String {
    val point = number.indexOf('.')
    val whole = if (point < 0) number else number.substring(0, point)
    if (whole.length <= 3) return number
    val rest = if (point < 0) "" else number.substring(point)
    val out = StringBuilder(whole.length + whole.length / 3 + rest.length)
    for ((index, digit) in whole.withIndex()) {
        if (index > 0 && (whole.length - index) % 3 == 0) out.append(',')
        out.append(digit)
    }
    return out.toString() + rest
}
