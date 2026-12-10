package app.roll.calculator.calc

/** Every digit there is, capitals, in counting order; each base takes the front of it. */
internal const val ALL_DIGITS = "0123456789ABCDEF"

/**
 * The bases the programmer pad works in. [radix] is what its numbers are read and written in, and
 * [digits] is what can be typed while that base is chosen.
 */
enum class Base(val radix: Int) {
    Hex(16),
    Dec(10),
    Oct(8),
    Bin(2);

    /** The characters that count as digits in this base, capitals, in counting order. */
    val digits: String get() = ALL_DIGITS.substring(0, radix)
}

/**
 * Works out a programmer's sum: whole numbers in the base being typed, with the bitwise operators
 * beside the everyday ones. The order is the one C uses, from the loosest to the tightest: `|`,
 * then xor, then `&`, then the shifts, then `+` and `-`, then `*` and `/` (and a bracket written
 * straight after a value, which multiplies it). So `1+2&3` is 3, not 1.
 * Numbers are 64-bit and wrap round rather than refusing to answer, as a programmer's calculator
 * should.
 *
 * Like [Evaluator] it is plain Kotlin with no Android types, so it is unit tested on the computer
 * (app/src/test) rather than on a phone.
 */
object Programmer {

    /** Works out [text], whose numbers are written in [base]. Throws [CalculationException]. */
    fun evaluate(text: String, base: Base): Long {
        val tokens = tokenize(text, base)
        if (tokens.isEmpty()) throw CalculationException(Problem.NothingTyped)
        return try {
            Parser(tokens).sum()
        } catch (tooDeep: StackOverflowError) {
            // A backstop: the parser stops at MAX_DEPTH long before this, but a sum must never
            // be able to crash the app.
            throw CalculationException(Problem.TooDeep)
        }
    }

    /**
     * [value] written in [base], in capitals. Decimal is signed, with a minus in front of a
     * negative number; hex, octal and binary show all 64 bits as they are stored, the way
     * programmer calculators do, so -1 is FFFFFFFFFFFFFFFF in hex. Both read back as the same
     * number, since a 64-bit pattern typed in is read the same way.
     */
    fun format(value: Long, base: Base): String =
        if (base == Base.Dec) value.toString() else value.toULong().toString(base.radix).uppercase()

    /**
     * [text], an answer written by [format] in [base], split into groups for reading: hex and
     * binary in fours (a nibble each), octal in threes with spaces, and decimal in thousands with
     * commas. Only for the screen; the answer itself is kept without them so it can be typed on.
     */
    fun grouped(text: String, base: Base): String {
        val negative = text.startsWith("-")
        val digits = if (negative) text.substring(1) else text
        val size = if (base == Base.Hex || base == Base.Bin) 4 else 3
        val gap = if (base == Base.Dec) "," else " "
        val out = StringBuilder()
        for ((index, digit) in digits.withIndex()) {
            if (index > 0 && (digits.length - index) % size == 0) out.append(gap)
            out.append(digit)
        }
        return (if (negative) "-" else "") + out
    }

    /**
     * [text] with every number rewritten from [from] to [to], so switching base keeps the sum that
     * has been typed instead of emptying the display. Operators are left alone.
     */
    fun rebase(text: String, from: Base, to: Base): String {
        if (from == to) return text
        val out = StringBuilder(text.length + 8)
        var at = 0
        while (at < text.length) {
            if (text[at].uppercaseChar() in from.digits) {
                val start = at
                while (at < text.length && text[at].uppercaseChar() in from.digits) at++
                val number = text.substring(start, at).toULongOrNull(from.radix)
                out.append(if (number == null) text.substring(start, at) else number.toString(to.radix).uppercase())
            } else {
                out.append(text[at])
                at++
            }
        }
        return out.toString()
    }

    /** One piece of a typed sum: a number already read in the pad's base, or an operator. */
    private sealed interface Token {
        data class Number(val value: Long) : Token
        data class Symbol(val symbol: String) : Token
    }

    /**
     * Splits [text] into the pieces the parser reads. Spaces are ignored; a run of digits of [base]
     * is one number, read as unsigned so FFFFFFFFFFFFFFFF is -1 rather than a refusal; and the word
     * xor is the only letters a sum can hold.
     */
    private fun tokenize(text: String, base: Base): List<Token> {
        val tokens = mutableListOf<Token>()
        var at = 0
        while (at < text.length) {
            val character = text[at]
            when {
                character.isWhitespace() -> at++

                character.uppercaseChar() in base.digits -> {
                    val start = at
                    while (at < text.length && text[at].uppercaseChar() in base.digits) at++
                    val number = text.substring(start, at).toULongOrNull(base.radix)
                        ?: throw CalculationException(Problem.NumberMissing)
                    tokens += Token.Number(number.toLong())
                }

                character == '(' -> {
                    tokens += Token.Symbol("(")
                    at++
                }

                character == ')' -> {
                    tokens += Token.Symbol(")")
                    at++
                }

                character == '<' && text.getOrNull(at + 1) == '<' -> {
                    tokens += Token.Symbol("<<")
                    at += 2
                }

                character == '>' && text.getOrNull(at + 1) == '>' -> {
                    tokens += Token.Symbol(">>")
                    at += 2
                }

                character in "+-*/&|~" -> {
                    tokens += Token.Symbol(character.toString())
                    at++
                }

                // The display's own signs, in case they ever arrive already drawn.
                character == '×' || character == '÷' || character == '−' -> {
                    tokens += Token.Symbol(if (character == '×') "*" else if (character == '÷') "/" else "-")
                    at++
                }

                character.isLetter() -> {
                    val start = at
                    while (at < text.length && text[at].isLetter()) at++
                    if (!text.substring(start, at).equals("xor", ignoreCase = true)) {
                        throw CalculationException(Problem.UnknownFunction)
                    }
                    tokens += Token.Symbol("xor")
                }

                else -> throw CalculationException(Problem.UnknownSymbol)
            }
        }
        return tokens
    }

    /**
     * Reads the tokens back to front of a sum, one function per level of binding, so the order of
     * operations comes out of the shape of the parser rather than a table to keep in step with the
     * keypad. See [Evaluator]'s parser for the same idea with decimals.
     */
    private class Parser(private val tokens: List<Token>) {
        private var at = 0

        /** The whole sum; anything left over is a mistake. */
        fun sum(): Long {
            val value = or()
            if (at != tokens.size) throw CalculationException(Problem.LeftOver)
            return value
        }

        /** or, the loosest binding. */
        private fun or(): Long {
            var value = xor()
            while (symbolIs("|")) {
                at++
                value = value or xor()
            }
            return value
        }

        /** xor, which binds tighter than or and looser than and. */
        private fun xor(): Long {
            var value = and()
            while (symbolIs("xor")) {
                at++
                value = value xor and()
            }
            return value
        }

        /** and. */
        private fun and(): Long {
            var value = shift()
            while (symbolIs("&")) {
                at++
                value = value and shift()
            }
            return value
        }

        /**
         * Shifts, left to right. A shift of 64 or more moves every bit out, so 1<<64 is 0, rather
         * than the machine's habit of reading only the low six bits of the count (which would make
         * it 1<<0, 1). A negative count shifts the other way.
         */
        private fun shift(): Long {
            var value = additive()
            while (true) {
                when {
                    symbolIs("<<") -> {
                        at++
                        value = shiftLeft(value, additive())
                    }

                    symbolIs(">>") -> {
                        at++
                        value = shiftRight(value, additive())
                    }

                    else -> return value
                }
            }
        }

        /** [value] moved [count] bits left, zeros coming in at the right. */
        private fun shiftLeft(value: Long, count: Long): Long = when {
            count >= 64 -> 0L
            count <= -64 -> if (value < 0) -1L else 0L
            count < 0 -> value shr (-count).toInt()
            else -> value shl count.toInt()
        }

        /**
         * [value] moved [count] bits right, keeping its sign (an arithmetic shift, as programmer
         * calculators do by default), so a negative number stays negative and -8>>1 is -4.
         */
        private fun shiftRight(value: Long, count: Long): Long = when {
            count >= 64 -> if (value < 0) -1L else 0L
            count <= -64 -> 0L
            count < 0 -> value shl (-count).toInt()
            else -> value shr count.toInt()
        }

        /** Addition and subtraction. */
        private fun additive(): Long {
            var value = product()
            while (true) {
                when {
                    symbolIs("+") -> {
                        at++
                        value += product()
                    }

                    symbolIs("-") -> {
                        at++
                        value -= product()
                    }

                    else -> return value
                }
            }
        }

        /**
         * Multiplication and division, whole numbers, so 7/2 is 3. A bracket or number written
         * straight after a value multiplies it, as on the decimal pads: 2(3) is 6.
         */
        private fun product(): Long {
            var value = unary()
            while (true) {
                when {
                    symbolIs("(") || tokens.getOrNull(at) is Token.Number -> value *= unary()

                    symbolIs("*") -> {
                        at++
                        value *= unary()
                    }

                    symbolIs("/") -> {
                        at++
                        val divisor = unary()
                        if (divisor == 0L) throw CalculationException(Problem.DivideByZero)
                        value /= divisor
                    }

                    else -> return value
                }
            }
        }

        /** How many brackets and signs the parser is inside. */
        private var depth = 0

        /** A leading minus, plus or not, which bind tighter than anything but a bracket. */
        private fun unary(): Long {
            // Each level is a call inside a call; thousands would run out of stack and crash.
            if (++depth > MAX_DEPTH) throw CalculationException(Problem.TooDeep)
            try {
                return signed()
            } finally {
                depth--
            }
        }

        /** The value [unary] reads, after any signs in front of it. */
        private fun signed(): Long {
            when {
                symbolIs("~") -> {
                    at++
                    return unary().inv()
                }

                symbolIs("-") -> {
                    at++
                    return -unary()
                }

                symbolIs("+") -> {
                    at++
                    return unary()
                }
            }
            return primary()
        }

        /** A number, or a bracket with a whole sum inside it. */
        private fun primary(): Long {
            val token = next() ?: throw CalculationException(Problem.Unfinished)
            return when {
                token is Token.Number -> token.value
                token is Token.Symbol && token.symbol == "(" -> {
                    val value = or()
                    val close = next()
                    if (close !is Token.Symbol || close.symbol != ")") {
                        throw CalculationException(Problem.BracketOpen)
                    }
                    value
                }

                else -> throw CalculationException(Problem.Unfinished)
            }
        }

        /** True when the next token is [symbol]. */
        private fun symbolIs(symbol: String): Boolean {
            val token = tokens.getOrNull(at)
            return token is Token.Symbol && token.symbol == symbol
        }

        /** The next token, or null at the end of the sum. */
        private fun next(): Token? = if (at < tokens.size) tokens[at++] else null
    }

    /** How deeply brackets and signs may nest: far more than any sum anyone types. */
    private const val MAX_DEPTH = 1000
}
