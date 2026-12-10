package app.roll.calculator.calc

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

/** Which unit sin, cos and tan take their angle in. */
enum class AngleUnit { Degrees, Radians }

/** What a percent added or taken away means. Either way, 50% on its own is 0.5. */
enum class PercentMode {
    /**
     * As on most phone calculators: a percent added or taken away is a share of what comes
     * before it, so 200+10% is 220 and 200-10% is 180, the way tax and discounts are worked out.
     */
    OfBefore,

    /** As in maths and spreadsheets: a percent is always a hundredth, so 200+10% is 200.1. */
    Hundredth,
}

/**
 * Why a sum can't be worked out. The screens turn these into sentences, so the working-out code
 * holds no words of its own. [Unfinished] is the everyday one: a sum is half-typed most of the
 * time, and that isn't a mistake.
 */
enum class Problem {
    /** Nothing has been typed yet. */
    NothingTyped,

    /** The sum stops part-way, like "2+". */
    Unfinished,

    /** Something is left over that doesn't join the sum, like a stray ")". */
    LeftOver,

    /** A number couldn't be read, like a lone ".". */
    NumberMissing,

    /** A bracket was opened and never closed. */
    BracketOpen,

    DivideByZero,
    LogNeedsPositive,
    RootNeedsPositive,

    /** tan is asked for at a right angle (90°, or a quarter turn, plus each half turn). */
    TanUndefined,

    /** The answer isn't a number at all, like 9^9999 going past what a Double holds. */
    NoAnswer,

    /** Letters that aren't one of the calculator's functions. */
    UnknownFunction,

    /** Brackets or signs nested deeper than the calculator follows (thousands of them). */
    TooDeep,

    /** A character that has no place in a sum. */
    UnknownSymbol,
}

/** A sum that can't be worked out, and [problem] the reason why. */
class CalculationException(val problem: Problem) : Exception(problem.name)

/**
 * Reads a typed sum and works it out in the order arithmetic expects: brackets first, then
 * powers, then multiplication and division (and a number written beside a bracket, as in `2(3)`),
 * then addition and subtraction. A minus before the sum negates its answer, so `-3^2` is -9 while
 * `(-3)^2` is 9, and powers are worked out right to left, so `2^3^2` is 512. A percent sign takes
 * a hundredth, except that with [PercentMode.OfBefore] a percent added or taken away is a share of
 * what comes before it: `200+10%` is 220.
 *
 * Everything is in plain Kotlin with no Android types, so the whole thing is unit tested on the
 * computer (app/src/test) rather than on a phone.
 */
object Evaluator {

    /**
     * Works out [text], for example "2+3*4". [angles] decides the unit sin, cos and tan read
     * their angle in, and [percent] what a percent added or taken away means. Throws
     * [CalculationException] if the sum can't be worked out.
     */
    fun evaluate(
        text: String,
        angles: AngleUnit = AngleUnit.Degrees,
        percent: PercentMode = PercentMode.OfBefore,
    ): Double {
        val value = exactly(text, angles, percent).toDouble()
        if (!value.isFinite()) throw CalculationException(Problem.NoAnswer)
        return value
    }

    /**
     * Works out [text] as [evaluate] does, but hands back every one of the 34 decimal digits it
     * was worked out to, so an answer carried on into the next sum isn't rounded: 2÷3 then −2÷3
     * is exactly 0. The answer may be too big for the display; [evaluate] says so, this doesn't.
     */
    fun exactly(
        text: String,
        angles: AngleUnit = AngleUnit.Degrees,
        percent: PercentMode = PercentMode.OfBefore,
    ): BigDecimal {
        val tokens = tokenize(text)
        if (tokens.isEmpty()) throw CalculationException(Problem.NothingTyped)
        return try {
            Parser(tokens, angles, percent).sum()
        } catch (tooBig: ArithmeticException) {
            // A decimal past what can be written at all (an exponent beyond a billion digits).
            throw CalculationException(Problem.NoAnswer)
        } catch (tooDeep: StackOverflowError) {
            // A backstop: the parser stops at MAX_DEPTH long before this, but a sum must never
            // be able to crash the app.
            throw CalculationException(Problem.TooDeep)
        }
    }

    /** One piece of a typed sum. */
    private sealed interface Token {
        /** A number, or one of the constants already turned into one (π, e). */
        data class Number(val value: BigDecimal) : Token

        /** + - * / ^ and %; the display's × ÷ − stand for these too. */
        data class Symbol(val symbol: Char) : Token

        /** sin, cos, tan, ln, log or sqrt, followed by what it applies to. */
        data class Function(val name: String) : Token

        data object Open : Token
        data object Close : Token
    }

    /** The functions the calculator knows, so a typo says so instead of guessing. */
    private val functions = setOf("sin", "cos", "tan", "ln", "log", "sqrt")

    /**
     * Splits [text] into the pieces the parser reads. Spaces are ignored, so "2 + 3" and "2+3"
     * are the same sum; "π" and "pi" both mean the constant, and so does "e".
     */
    private fun tokenize(text: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var at = 0
        while (at < text.length) {
            val character = text[at]
            when {
                character.isWhitespace() -> at++

                // A number, by itself or with an exponent on the end (Numbers writes very big
                // and very small answers as 1.5E-7, and those can be typed on with).
                character.isDigit() || character == '.' -> {
                    val start = at
                    while (at < text.length && (text[at].isDigit() || text[at] == '.')) at++
                    if (at < text.length && (text[at] == 'E' || text[at] == 'e')) {
                        val mark = at
                        at++
                        if (at < text.length && (text[at] == '+' || text[at] == '-')) at++
                        val digits = at
                        while (at < text.length && text[at].isDigit()) at++
                        // No digits after it: it wasn't an exponent, so leave it to be read as
                        // the constant e (2e is 2 × e).
                        if (at == digits) at = mark
                    }
                    // A point typed on its own at the very end is a number still being typed
                    // (".5" is on its way), not a mistake.
                    if (text.substring(start, at) == "." && at == text.length) {
                        throw CalculationException(Problem.Unfinished)
                    }
                    tokens += Token.Number(
                        text.substring(start, at).toBigDecimalOrNull()
                            ?: throw CalculationException(Problem.NumberMissing)
                    )
                }

                character == 'π' || character == 'Π' -> {
                    tokens += Token.Number(PI_DECIMAL)
                    at++
                }

                character.isLetter() -> {
                    val start = at
                    while (at < text.length && text[at].isLetter()) at++
                    when (val word = text.substring(start, at).lowercase()) {
                        "e" -> tokens += Token.Number(E_DECIMAL)
                        "pi" -> tokens += Token.Number(PI_DECIMAL)
                        else -> {
                            if (word !in functions) throw CalculationException(Problem.UnknownFunction)
                            tokens += Token.Function(word)
                        }
                    }
                }

                character == '(' -> {
                    tokens += Token.Open
                    at++
                }

                character == ')' -> {
                    tokens += Token.Close
                    at++
                }

                character in "+-*/^%" -> {
                    tokens += Token.Symbol(character)
                    at++
                }

                // The display's own signs, in case they ever arrive already drawn.
                character == '×' || character == '÷' || character == '−' -> {
                    tokens += Token.Symbol(if (character == '×') '*' else if (character == '÷') '/' else '-')
                    at++
                }

                else -> throw CalculationException(Problem.UnknownSymbol)
            }
        }
        return tokens
    }

    /**
     * Reads the tokens back to front of a sum (a recursive-descent parser): one function per
     * level of binding, from the loosest ([expression]) to the tightest ([primary]). Working this
     * way is what gives the right order of operations without any precedence table to keep in
     * step with the keypad.
     *
     * The arithmetic is done in decimal, to 34 significant digits, the way phone calculators do
     * it, rather than in the binary fractions a Double holds: so 0.1+0.2-0.3 is exactly 0, not
     * the 5.55E-17 that binary leaves behind. Only the functions and fractional powers go through
     * Double, and their answers are rounded to the 15 digits a Double gets right.
     */
    private class Parser(
        private val tokens: List<Token>,
        private val angles: AngleUnit,
        private val percent: PercentMode,
    ) {
        private var at = 0

        /** The whole sum. Anything left over after it is a mistake. */
        fun sum(): BigDecimal {
            val value = expression()
            if (at != tokens.size) throw CalculationException(Problem.LeftOver)
            return value
        }

        /**
         * Addition and subtraction, the loosest binding, left to right. With
         * [PercentMode.OfBefore], a term that is only a percent (10%, -10% or (5+5)%, but not
         * 10%*2 or (10%)) is a share of everything before it: 200+10% adds 10% of 200.
         */
        private fun expression(): BigDecimal {
            var value = term()
            while (true) {
                val token = peek()
                if (token is Token.Symbol && (token.symbol == '+' || token.symbol == '-')) {
                    at++
                    val start = at
                    var amount = term()
                    if (percent == PercentMode.OfBefore && onlyPercent(start)) amount = amount.multiply(value, DECIMAL)
                    value = if (token.symbol == '+') value.add(amount, DECIMAL) else value.subtract(amount, DECIMAL)
                } else {
                    return value
                }
            }
        }

        /**
         * True when the term read from [start] up to here is a single value ending in a percent
         * sign. A term of one value has no * or / and nothing written beside it, so the only
         * symbols it can hold outside brackets and function arguments are signs in front, a
         * power, and the percents at its end.
         */
        private fun onlyPercent(start: Int): Boolean {
            val last = tokens[at - 1]
            if (last !is Token.Symbol || last.symbol != '%') return false
            var depth = 0
            var previous: Token? = null
            for (index in start until at) {
                val token = tokens[index]
                when {
                    token == Token.Open -> depth++
                    token == Token.Close -> depth--
                    depth > 0 -> {}
                    token is Token.Symbol && (token.symbol == '*' || token.symbol == '/' || token.symbol == '^') ->
                        return false
                    // A value straight after a finished value is multiplied in (2(3), 10%2).
                    startsValue(token) && previous != null && endsValue(previous) -> return false
                }
                previous = token
            }
            return true
        }

        /** True when [token] can begin a value, which is what makes "2(3)" a product. */
        private fun startsValue(token: Token): Boolean =
            token is Token.Number || token is Token.Function || token == Token.Open

        /** True when [token] can end a value: a number, a closing bracket or a percent sign. */
        private fun endsValue(token: Token): Boolean =
            token is Token.Number || token == Token.Close || (token is Token.Symbol && token.symbol == '%')

        /**
         * Multiplication and division, left to right. A number or bracket written straight after
         * something multiplies it, which is how "2π", "3(4+5)" and "2sin(30)" are read.
         */
        private fun term(): BigDecimal {
            var value = unary()
            while (true) {
                val token = peek()
                when {
                    token is Token.Symbol && token.symbol == '*' -> {
                        at++
                        value = value.multiply(unary(), DECIMAL)
                    }

                    token is Token.Symbol && token.symbol == '/' -> {
                        at++
                        val divisor = unary()
                        if (divisor.signum() == 0) throw CalculationException(Problem.DivideByZero)
                        value = value.divide(divisor, DECIMAL)
                    }

                    token is Token.Number || token is Token.Function || token is Token.Open ->
                        value = value.multiply(unary(), DECIMAL)

                    else -> return value
                }
            }
        }

        /** How many brackets, functions and signs the parser is inside, counted by [deeper]. */
        private var depth = 0

        /**
         * Goes one level deeper into the sum, refusing past [MAX_DEPTH]: each level is a call
         * inside a call, and thousands of them would run the phone out of stack and crash.
         */
        private fun deeper() {
            if (++depth > MAX_DEPTH) throw CalculationException(Problem.TooDeep)
        }

        /** A leading minus or plus: "-3" and "--3" without needing brackets. */
        private fun unary(): BigDecimal {
            deeper()
            try {
                return signed()
            } finally {
                depth--
            }
        }

        /** The value [unary] reads, after any signs in front of it. */
        private fun signed(): BigDecimal {
            val token = peek()
            if (token is Token.Symbol && token.symbol == '-') {
                at++
                return unary().negate()
            }
            if (token is Token.Symbol && token.symbol == '+') {
                at++
                return unary()
            }
            return power()
        }

        /** Powers, right to left: 2^3^2 is 2^(3^2). The exponent may carry a minus: 2^-2. */
        private fun power(): BigDecimal {
            val base = postfix()
            val token = peek()
            if (token is Token.Symbol && token.symbol == '^') {
                at++
                return raise(base, unary())
            }
            return base
        }

        /**
         * [base] to the power [exponent]. A whole-number power is worked out exactly in decimal,
         * so 0.1^2 is 0.01 and 2^-2 is 0.25; any other power goes through Double. Either way, a
         * power too big for the display to write (9^9999), or with no real answer ((-8)^0.5, or
         * 0 to a negative power), has no answer.
         */
        private fun raise(base: BigDecimal, exponent: BigDecimal): BigDecimal {
            val approximate = limited(base.toDouble().pow(exponent.toDouble()))
            val whole = exponent.signum() == 0 || exponent.stripTrailingZeros().scale() <= 0
            if (whole && exponent.abs() <= MAX_EXACT_POWER) return base.pow(exponent.toInt(), DECIMAL)
            return fifteenDigits(approximate)
        }

        /** A percent sign after something takes a hundredth of it: 50% is 0.5. */
        private fun postfix(): BigDecimal {
            var value = primary()
            while (true) {
                val token = peek()
                if (token is Token.Symbol && token.symbol == '%') {
                    at++
                    value = value.movePointLeft(2)
                } else {
                    return value
                }
            }
        }

        /** A number, a bracket, or a function with the value it applies to. */
        private fun primary(): BigDecimal {
            deeper()
            try {
                return item()
            } finally {
                depth--
            }
        }

        /** What [primary] reads: a number, a bracket with a sum inside, or a function. */
        private fun item(): BigDecimal {
            val token = next() ?: throw CalculationException(Problem.Unfinished)
            return when (token) {
                is Token.Number -> token.value
                is Token.Function -> function(token.name)
                Token.Open -> {
                    val value = expression()
                    if (next() != Token.Close) throw CalculationException(Problem.BracketOpen)
                    value
                }
                else -> throw CalculationException(Problem.Unfinished)
            }
        }

        /**
         * Works out [name] of the value after it. The argument is read as a single value, so
         * "sin(30)^2" squares the sine rather than the angle, and "sin(30)%" is a hundredth of
         * the sine rather than the sine of 0.3°.
         */
        private fun function(name: String): BigDecimal {
            val argument = primary()
            return when (name) {
                "sin", "cos", "tan" -> trigonometry(name, argument)
                "ln" -> if (argument.signum() <= 0) {
                    throw CalculationException(Problem.LogNeedsPositive)
                } else {
                    fifteenDigits(limited(logarithm(argument, Math.E)))
                }
                "log" -> if (argument.signum() <= 0) {
                    throw CalculationException(Problem.LogNeedsPositive)
                } else {
                    fifteenDigits(limited(logarithm(argument, 10.0)))
                }
                // Square roots are worked out in decimal too, so √16 is exactly 4.
                "sqrt" -> if (argument.signum() < 0) {
                    throw CalculationException(Problem.RootNeedsPositive)
                } else {
                    argument.sqrt(DECIMAL)
                }
                else -> throw CalculationException(Problem.UnknownFunction)
            }
        }

        /**
         * sin, cos or tan ([name]) of [angle], read in the unit being used. At a whole number of
         * quarter turns the answer is given exactly: sin 180° is 0 and cos 90° is 0, where working
         * through π (which no computer holds exactly) would leave 1.2E-16. tan at an odd number of
         * quarter turns (90°, 270°, π/2) has no answer at all. Degrees are first brought within
         * one turn exactly, in decimal, so even a huge angle comes out right.
         */
        private fun trigonometry(name: String, angle: BigDecimal): BigDecimal {
            val turned = if (angles == AngleUnit.Degrees) withinOneTurn(angle) else angle
            val quarter = turned.divide(if (angles == AngleUnit.Degrees) QUARTER_TURN_DEGREES else QUARTER_TURN_RADIANS, DECIMAL)
            // Past a quadrillion quarter turns (only possible in radians, since degrees were
            // brought within a turn), no angle is a whole number of them that could be told apart
            // from its neighbours, and rounding such a number would take forever.
            val nearest = if (quarter.abs() < MAX_SNAPPED) quarter.setScale(0, RoundingMode.HALF_EVEN) else null
            if (nearest != null && quarter.subtract(nearest).abs() < SNAP) {
                // Which quarter of the circle, 0 to 3, counting the way round angles go.
                val which = nearest.remainder(FOUR).toInt().let { if (it < 0) it + 4 else it }
                return when (name) {
                    "sin" -> QUARTER_SINES[which]
                    "cos" -> QUARTER_SINES[(which + 1) % 4]
                    else -> if (which % 2 == 1) throw CalculationException(Problem.TanUndefined) else BigDecimal.ZERO
                }
            }
            val radians = if (angles == AngleUnit.Degrees) Math.toRadians(turned.toDouble()) else turned.toDouble()
            return fifteenDigits(
                limited(
                    when (name) {
                        "sin" -> sin(radians)
                        "cos" -> cos(radians)
                        else -> tan(radians)
                    }
                )
            )
        }

        /**
         * The logarithm of [positive] in [base] (10 for log, e for ln), accurate wherever
         * [positive] is. Close to 1, it's worked out from how far it is from 1, exactly, since a
         * Double can't hold 1.0000000000001 well enough to tell its log is 1E-13. Past what a
         * Double holds (a 500-digit number has a log of about 500, a perfectly good answer), its
         * power of ten is split off first so only the leading digits go through Double.
         */
        private fun logarithm(positive: BigDecimal, base: Double): Double {
            val offset = positive.subtract(BigDecimal.ONE)
            if (offset.abs() < HALF) return ln1p(offset.toDouble()) / ln(base)
            val power = positive.precision() - positive.scale() - 1
            if (abs(power) < 300) {
                val whole = positive.toDouble()
                return if (base == 10.0) log10(whole) else ln(whole)
            }
            val leading = positive.movePointLeft(power).toDouble()
            return (log10(leading) + power) * (if (base == 10.0) 1.0 else LN_10)
        }

        /**
         * [angle] in degrees brought, exactly, to the same direction between -180 and 180. Kept
         * near zero rather than 0 to 360 because that's where a Double is most precise: -0.0015°
         * stays -0.0015°, not 359.9985°, whose sine loses digits. A plain remainder would write
         * the whole of a huge angle out first (1E999999 is a million digits), so the remainder of
         * its power of ten is found by modular arithmetic instead, which is instant at any size.
         */
        private fun withinOneTurn(angle: BigDecimal): BigDecimal {
            val remainder = if (angle.scale() >= 0) {
                angle.remainder(FULL_TURN_DEGREES)
            } else {
                val turn = BigInteger.valueOf(360)
                val digits = angle.unscaledValue().mod(turn)
                val power = BigInteger.TEN.modPow(BigInteger.valueOf(-angle.scale().toLong()), turn)
                BigDecimal(digits.multiply(power).mod(turn))
            }
            return when {
                remainder > HALF_TURN_DEGREES -> remainder.subtract(FULL_TURN_DEGREES)
                remainder <= HALF_TURN_DEGREES.negate() -> remainder.add(FULL_TURN_DEGREES)
                else -> remainder
            }
        }

        /**
         * [value], worked out as a Double, rounded to the 15 significant digits a Double gets
         * right, so sin 30° is 0.5 rather than 0.49999999999999994.
         */
        private fun fifteenDigits(value: Double): BigDecimal =
            BigDecimal(value).round(MathContext(15)).stripTrailingZeros()

        /** [value] if it's a number the display can write, otherwise why it isn't. */
        private fun limited(value: Double): Double {
            if (!value.isFinite()) throw CalculationException(Problem.NoAnswer)
            return value
        }

        private fun peek(): Token? = tokens.getOrNull(at)

        private fun next(): Token? = if (at < tokens.size) tokens[at++] else null
    }

    /** The digits every step of a sum is kept to: 34 significant digits, decimal rounding. */
    private val DECIMAL = MathContext.DECIMAL128

    /** π and e to the same 34 digits. */
    private val PI_DECIMAL = BigDecimal("3.141592653589793238462643383279503")
    private val E_DECIMAL = BigDecimal("2.718281828459045235360287471352662")

    private val FULL_TURN_DEGREES = BigDecimal(360)
    private val HALF_TURN_DEGREES = BigDecimal(180)
    private val QUARTER_TURN_DEGREES = BigDecimal(90)
    private val QUARTER_TURN_RADIANS = PI_DECIMAL.divide(BigDecimal(2), DECIMAL)
    private val FOUR = BigDecimal(4)

    /** sin at 0, 1, 2 and 3 quarter turns; cos is the same a quarter turn on. */
    private val QUARTER_SINES = listOf(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE.negate())

    /**
     * How close to a whole number of quarter turns an angle must be to count as one: closer than
     * anything typed on purpose, but loose enough for π/2 written out to the 16 digits a carried
     * answer or a Double has (1.5707963267948966 is π/2 to the person who typed it).
     */
    private val SNAP = BigDecimal("1E-14")

    /** ln 10, to turn a base-ten logarithm into a natural one. */
    private val LN_10 = ln(10.0)

    /** Within this of 1, a logarithm is worked out from the distance to 1. */
    private val HALF = BigDecimal("0.5")

    /** How deeply brackets, functions and signs may nest: far more than any sum anyone types. */
    private const val MAX_DEPTH = 1000

    /** Beyond this many quarter turns, an angle isn't checked for being a whole number of them. */
    private val MAX_SNAPPED = BigDecimal("1E15")

    /** Whole powers up to this are worked out exactly; beyond it, Double's answer is close enough. */
    private val MAX_EXACT_POWER = BigDecimal(9999)
}
