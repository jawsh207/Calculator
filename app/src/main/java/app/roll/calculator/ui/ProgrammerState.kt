package app.roll.calculator.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import app.roll.calculator.calc.ALL_DIGITS
import app.roll.calculator.calc.Base
import app.roll.calculator.calc.CalculationException
import app.roll.calculator.calc.Problem
import app.roll.calculator.calc.Programmer

/**
 * What has been typed on the programmer pad ([expression]), the base it is being typed in
 * ([base]) and the answer so far, both as a number ([value]) and written out ([result]).
 *
 * It is a plain class like [CalculatorState], kept with [Saver], so turning the phone keeps the
 * sum and the base without a ViewModel or a coroutine.
 */
class ProgrammerState(base: Base = Base.Dec) {

    /** The sum as typed, in the programmer spelling ("FF&0F", "1<<4"). */
    var expression by mutableStateOf("")
        private set

    /** The answer so far, written in [base]. */
    var result by mutableStateOf("0")
        private set

    /** Why the sum can't be worked out, or null while it can. */
    var problem by mutableStateOf<Problem?>(null)
        private set

    /** The base being typed in, which the keys and the readout follow. */
    var base by mutableStateOf(base)
        private set

    /** The answer so far as a 64-bit number, which is what the readout in every base shows. */
    var value by mutableStateOf(0L)
        private set

    /** Where finished sums go; set by the screen, so this class needs no storage of its own. */
    var keeper: SumKeeper? = null

    /** True just after "=", so a digit starts a new sum and an operator carries this answer on. */
    private var answered by mutableStateOf(false)

    /** Does what [key] does. Every tap comes through here. */
    fun press(key: CalcKey) {
        when (key.kind) {
            KeyKind.Clear -> clear()
            KeyKind.Delete -> delete()
            KeyKind.Equals -> equals()
            KeyKind.Base -> key.base?.let(::choose)
            else -> insert(key.typed)
        }
    }

    /** Switches to [chosen], rewriting what is typed into it so the sum survives the switch. */
    fun choose(chosen: Base) {
        if (chosen == base) return
        expression = Programmer.rebase(expression, base, chosen)
        base = chosen
        preview()
    }

    /**
     * Puts a sum from the history back on the pad, as it was left. [typedIn] is the base it was
     * typed in, which the pad switches to, since the same digits mean another number in another
     * base; a sum kept without one is read in the base the pad is on.
     */
    fun load(sum: String, typedIn: Base? = null) {
        clear()
        if (typedIn != null) base = typedIn
        expression = sum
        preview()
    }

    /** Starts again with nothing typed. */
    fun clear() {
        expression = ""
        result = "0"
        problem = null
        value = 0L
        answered = false
    }

    /** Takes back the last key, a whole shift or xor at a time. */
    private fun delete() {
        if (answered) {
            // After "=", the first press takes the answer away rather than nibbling at it.
            clear()
            return
        }
        if (expression.isEmpty()) return
        expression = when {
            expression.endsWith(" xor ") -> expression.dropLast(5)
            expression.endsWith("<<") || expression.endsWith(">>") -> expression.dropLast(2)
            else -> expression.dropLast(1)
        }
        preview()
    }

    /** Works the sum out for good; an operator pressed next carries the answer on. */
    private fun equals() {
        if (expression.isEmpty()) {
            problem = Problem.NothingTyped
            return
        }
        try {
            value = Programmer.evaluate(expression, base)
            result = Programmer.format(value, base)
            problem = null
            answered = true
            keeper?.keep(expression, result)
        } catch (refused: CalculationException) {
            problem = refused.problem
        }
    }

    /**
     * Puts [typed] on the end of the sum, tidying the everyday slips as it goes. A key that can't
     * go where the sum has got to (see [typedOnto]) does nothing at all.
     */
    private fun insert(typed: String) {
        // An operator right after "=" carries the answer on; anything else starts afresh. NOT goes
        // in front of what it applies to, so carrying the answer on with it is "~answer"; written
        // after, as "answer~", the sum couldn't be read.
        val carrying = answered && problem == null && typed in OPERATOR_KEYS
        val next = when {
            carrying && typed == "~" -> "~$result"
            carrying -> typedOnto(result, typed, base)
            answered -> typedOnto("", typed, base)
            else -> typedOnto(expression, typed, base)
        } ?: return
        expression = next
        answered = false
        preview()
    }

    /** Works out what has been typed so far, without committing to it. */
    private fun preview() {
        if (expression.isEmpty()) {
            value = 0L
            result = "0"
            problem = null
            return
        }
        try {
            value = Programmer.evaluate(expression, base)
            result = Programmer.format(value, base)
            problem = null
        } catch (refused: CalculationException) {
            // A half-typed sum is normal, so only real mistakes get a sentence.
            problem = if (refused.problem == Problem.Unfinished) null else refused.problem
        }
    }

    companion object {
        /** The keys that put an operator into the sum, in the way they are typed. */
        private val OPERATOR_KEYS = setOf("+", "-", "*", "/", "&", "|", " xor ", "<<", ">>", "~")

        /** The operators that sit between two values, which a new one pressed replaces. */
        private val BINARY = listOf("+", "-", "*", "/", "&", "|", " xor ", "<<", ">>")

        /**
         * [text] with [typed] put on the end while typing in [base], or null when that key can't
         * go there because no key typed afterwards could make the sum readable: a digit this base
         * doesn't have, or one that would take the number past 64 bits (it couldn't be switched to
         * another base); a ")" with no bracket open or nothing inside it; NOT straight after a
         * value; or an operator with nothing before it to work on. A new operator replaces the
         * operators (and any NOT) it follows, so 5&- then + is 5+, except a minus, which joins on
         * because it can make the next number negative.
         */
        internal fun typedOnto(text: String, typed: String, base: Base): String? {
            val last = text.lastOrNull()
            val afterValue = last != null && (last.uppercaseChar() in ALL_DIGITS || last == ')')
            val digit = typed.singleOrNull()?.uppercaseChar()
            return when {
                digit != null && digit in ALL_DIGITS -> {
                    if (digit !in base.digits) return null
                    val number = text.takeLastWhile { it.uppercaseChar() in base.digits } + digit
                    if (number.toULongOrNull(base.radix) == null) null else text + typed
                }

                typed == ")" ->
                    if (text.count { it == '(' } > text.count { it == ')' } && afterValue) text + typed else null

                typed == "~" -> if (afterValue) null else text + typed

                typed in BINARY && typed != "-" -> {
                    val kept = withoutTrailingOperators(text)
                    if (kept.isEmpty() || kept.last() == '(') null else kept + typed
                }

                else -> text + typed
            }
        }

        /** [text] without the run of operators and NOTs at its end. */
        private fun withoutTrailingOperators(text: String): String {
            var kept = text
            while (true) {
                val operator = (BINARY + "~").firstOrNull { kept.endsWith(it) } ?: return kept
                kept = kept.dropLast(operator.length)
            }
        }

        /**
         * Carries the sum and the base through rotation and process death. listSaver's saved side
         * is Any (the plain list of strings), and an unreadable save comes back as a fresh sum
         * rather than a crash.
         */
        val Saver: Saver<ProgrammerState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.expression,
                    state.result,
                    state.problem?.name.orEmpty(),
                    state.base.name,
                    state.answered.toString(),
                    state.value.toString(),
                )
            },
            restore = { parts ->
                ProgrammerState(Base.entries.firstOrNull { it.name == parts[3] } ?: Base.Dec).apply {
                    expression = parts[0]
                    result = parts[1]
                    problem = parts[2].takeIf { it.isNotEmpty() }
                        ?.let { name -> Problem.entries.firstOrNull { it.name == name } }
                    answered = parts[4].toBoolean()
                    value = parts[5].toLongOrNull() ?: 0L
                }
            },
        )
    }
}
