package app.roll.calculator.ui

import androidx.annotation.StringRes
import app.roll.calculator.R

/** A keypad the app offers, named in the bottom bar. Basic is home. */
enum class Layout(@param:StringRes val label: Int) {
    Basic(R.string.layout_basic),
    Scientific(R.string.layout_scientific),
}

/** What a key does, which also decides its colour. */
enum class KeyKind { Digit, Operator, Function, Clear, Delete, Equals }

/**
 * One key: what it says ([label]) and what tapping it types ([typed], spelled the way the
 * evaluator reads it). [span] is how many columns wide the key is, which is how 0 sits under 1
 * and 2.
 */
data class CalcKey(
    val label: String,
    val typed: String = "",
    val kind: KeyKind = KeyKind.Digit,
    val span: Int = 1,
)

private val clear = CalcKey("AC", kind = KeyKind.Clear)
private val delete = CalcKey("⌫", kind = KeyKind.Delete)
private val equals = CalcKey("=", kind = KeyKind.Equals)

private val zero = CalcKey("0", "0", span = 2)
private val one = CalcKey("1", "1")
private val two = CalcKey("2", "2")
private val three = CalcKey("3", "3")
private val four = CalcKey("4", "4")
private val five = CalcKey("5", "5")
private val six = CalcKey("6", "6")
private val seven = CalcKey("7", "7")
private val eight = CalcKey("8", "8")
private val nine = CalcKey("9", "9")
private val dot = CalcKey(".", ".")

private val plus = CalcKey("+", "+", KeyKind.Operator)
private val minus = CalcKey("−", "-", KeyKind.Operator)
private val times = CalcKey("×", "*", KeyKind.Operator)
private val divide = CalcKey("÷", "/", KeyKind.Operator)
private val power = CalcKey("^", "^", KeyKind.Operator)
private val percent = CalcKey("%", "%", KeyKind.Operator)

private val openBracket = CalcKey("(", "(", KeyKind.Function)
private val closeBracket = CalcKey(")", ")", KeyKind.Function)
private val pi = CalcKey("π", "π", KeyKind.Function)
private val sine = CalcKey("sin", "sin(", KeyKind.Function)
private val cosine = CalcKey("cos", "cos(", KeyKind.Function)
private val tangent = CalcKey("tan", "tan(", KeyKind.Function)
private val naturalLog = CalcKey("ln", "ln(", KeyKind.Function)
private val tenLog = CalcKey("log", "log(", KeyKind.Function)
private val root = CalcKey("√", "sqrt(", KeyKind.Function)

/**
 * The rows of [layout]'s keypad, top to bottom. Every row is the same number of columns wide once
 * each key's [CalcKey.span] is counted, which is what keeps the keys lined up.
 *
 * Basic is the everyday pad. Scientific adds functions in the rows above it and keeps the same
 * digits, operators and 0 . = at the bottom, so switching pads doesn't move the keys the thumb
 * knows.
 */
fun keypadRows(layout: Layout): List<List<CalcKey>> = when (layout) {
    Layout.Basic -> listOf(
        listOf(clear, delete, percent, divide),
        listOf(seven, eight, nine, times),
        listOf(four, five, six, minus),
        listOf(one, two, three, plus),
        listOf(zero, dot, equals),
    )

    Layout.Scientific -> listOf(
        listOf(sine, cosine, tangent, openBracket, closeBracket),
        listOf(naturalLog, tenLog, root, power, percent),
        listOf(seven, eight, nine, divide, clear),
        listOf(four, five, six, times, delete),
        listOf(one, two, three, minus, pi),
        listOf(zero, dot, plus, equals),
    )
}
