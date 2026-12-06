package app.roll.calculator.calc

import kotlin.math.E
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Which unit sin, cos and tan take their angle in. */
enum class AngleUnit { Degrees, Radians }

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

    /** A character that has no place in a sum. */
    UnknownSymbol,
}

/** A sum that can't be worked out, and [problem] the reason why. */
class CalculationException(val problem: Problem) : Exception(problem.name)

/**
 * Reads a typed sum and works it out in the order arithmetic expects: brackets first, then
 * powers, then multiplication and division (and a number written beside a bracket, as in `2(3)`),
 * then addition and subtraction. A minus before the sum negates its answer, so `-3^2` is -9 while
 * `(-3)^2` is 9, and powers are worked out right to left, so `2^3^2` is 512.
 *
 * Everything is in plain Kotlin with no Android types, so the whole thing is unit tested on the
 * computer (app/src/test) rather than on a phone.
 */
object Evaluator {

    /**
     * Works out [text], for example "2+3*4". [angles] decides the unit sin, cos and tan read
     * their angle in. Throws [CalculationException] if the sum can't be worked out.
     */
    fun evaluate(text: String, angles: AngleUnit = AngleUnit.Degrees): Double {
        val tokens = tokenize(text)
        if (tokens.isEmpty()) throw CalculationException(Problem.NothingTyped)
        return Parser(tokens, angles).sum()
    }

    /** One piece of a typed sum. */
    private sealed interface Token {
        /** A number, or one of the constants already turned into one (π, e). */
        data class Number(val value: Double) : Token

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
                    tokens += Token.Number(
                        text.substring(start, at).toDoubleOrNull()
                            ?: throw CalculationException(Problem.NumberMissing)
                    )
                }

                character == 'π' || character == 'Π' -> {
                    tokens += Token.Number(PI)
                    at++
                }

                character.isLetter() -> {
                    val start = at
                    while (at < text.length && text[at].isLetter()) at++
                    when (val word = text.substring(start, at).lowercase()) {
                        "e" -> tokens += Token.Number(E)
                        "pi" -> tokens += Token.Number(PI)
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
     */
    private class Parser(private val tokens: List<Token>, private val angles: AngleUnit) {
        private var at = 0

        /** The whole sum. Anything left over after it is a mistake. */
        fun sum(): Double {
            val value = expression()
            if (at != tokens.size) throw CalculationException(Problem.LeftOver)
            return limited(value)
        }

        /** Addition and subtraction, the loosest binding, left to right. */
        private fun expression(): Double {
            var value = term()
            while (true) {
                val token = peek()
                if (token is Token.Symbol && token.symbol == '+') {
                    at++
                    value += term()
                } else if (token is Token.Symbol && token.symbol == '-') {
                    at++
                    value -= term()
                } else {
                    return value
                }
            }
        }

        /**
         * Multiplication and division, left to right. A number or bracket written straight after
         * something multiplies it, which is how "2π", "3(4+5)" and "2sin(30)" are read.
         */
        private fun term(): Double {
            var value = unary()
            while (true) {
                val token = peek()
                when {
                    token is Token.Symbol && token.symbol == '*' -> {
                        at++
                        value *= unary()
                    }

                    token is Token.Symbol && token.symbol == '/' -> {
                        at++
                        val divisor = unary()
                        if (divisor == 0.0) throw CalculationException(Problem.DivideByZero)
                        value /= divisor
                    }

                    token is Token.Number || token is Token.Function || token is Token.Open -> value *= unary()

                    else -> return value
                }
            }
        }

        /** A leading minus or plus: "-3" and "--3" without needing brackets. */
        private fun unary(): Double {
            val token = peek()
            if (token is Token.Symbol && token.symbol == '-') {
                at++
                return -unary()
            }
            if (token is Token.Symbol && token.symbol == '+') {
                at++
                return unary()
            }
            return power()
        }

        /** Powers, right to left: 2^3^2 is 2^(3^2). The exponent may carry a minus: 2^-2. */
        private fun power(): Double {
            val base = postfix()
            val token = peek()
            if (token is Token.Symbol && token.symbol == '^') {
                at++
                return limited(base.pow(unary()))
            }
            return base
        }

        /** A percent sign after something takes a hundredth of it: 50% is 0.5. */
        private fun postfix(): Double {
            var value = primary()
            while (true) {
                val token = peek()
                if (token is Token.Symbol && token.symbol == '%') {
                    at++
                    value /= 100.0
                } else {
                    return value
                }
            }
        }

        /** A number, a bracket, or a function with the value it applies to. */
        private fun primary(): Double {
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
         * "sin(30)^2" squares the sine rather than the angle.
         */
        private fun function(name: String): Double {
            val argument = postfix()
            return when (name) {
                "sin" -> limited(sin(radians(argument)))
                "cos" -> limited(cos(radians(argument)))
                "tan" -> {
                    // tan runs off to infinity at a right angle plus each half turn; there's no
                    // answer to give, rather than a huge one. Which angle that is depends on the
                    // unit it was typed in.
                    if (rightAngle(argument)) throw CalculationException(Problem.TanUndefined)
                    limited(tan(radians(argument)))
                }
                "ln" -> if (argument <= 0) {
                    throw CalculationException(Problem.LogNeedsPositive)
                } else {
                    limited(ln(argument))
                }
                "log" -> if (argument <= 0) {
                    throw CalculationException(Problem.LogNeedsPositive)
                } else {
                    limited(log10(argument))
                }
                "sqrt" -> if (argument < 0) {
                    throw CalculationException(Problem.RootNeedsPositive)
                } else {
                    limited(sqrt(argument))
                }
                else -> throw CalculationException(Problem.UnknownFunction)
            }
        }

        /** [angle] in radians, which is what the maths functions want. */
        private fun radians(angle: Double): Double =
            if (angles == AngleUnit.Degrees) Math.toRadians(angle) else angle

        /**
         * True when [angle], read in the unit being used, is a right angle plus a whole number of
         * half turns, which is exactly where tan has no answer.
         */
        private fun rightAngle(angle: Double): Boolean =
            if (angles == AngleUnit.Degrees) {
                abs(abs(angle % 180.0) - 90.0) < 1e-9
            } else {
                // In radians the right angles sit half a turn apart too: π/2, 3π/2, and back
                // through -π/2, so a whole number of half turns after π/2 is where they are.
                val halfTurns = angle / PI - 0.5
                abs(halfTurns - round(halfTurns)) < 1e-12
            }

        /** [value] if it's a number the display can write, otherwise why it isn't. */
        private fun limited(value: Double): Double {
            if (!value.isFinite()) throw CalculationException(Problem.NoAnswer)
            return value
        }

        private fun peek(): Token? = tokens.getOrNull(at)

        private fun next(): Token? = if (at < tokens.size) tokens[at++] else null
    }
}
