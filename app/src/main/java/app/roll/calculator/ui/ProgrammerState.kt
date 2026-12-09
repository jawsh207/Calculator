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

    /** Puts a sum from the history back on the pad, as it was left. */
    fun load(sum: String) {
        clear()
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

    /** Puts [typed] on the end of the sum, tidying the everyday slips as it goes. */
    private fun insert(typed: String) {
        // An operator right after "=" carries the answer on; anything else starts afresh.
        if (answered) {
            val carriesOn = typed.length == 1 && typed[0] in "+-*/&|~)" && problem == null
            // NOT goes in front of what it applies to, so carrying the answer on with it is
            // "~answer"; written after, as "answer~", the sum can't be read.
            if (carriesOn && typed == "~") {
                expression = "~$result"
                problem = null
                answered = false
                preview()
                return
            }
            expression = if (carriesOn) result else ""
            problem = null
            answered = false
        }
        // A key can type a digit this base doesn't have (A in decimal, 8 in binary): it does nothing,
        // rather than making the sum refuse itself.
        val digit = typed.singleOrNull()?.uppercaseChar()
        if (digit != null && digit in ALL_DIGITS && digit !in base.digits) return
        when {
            // A new operator replaces the ones it follows, unless it's a minus, which can be
            // unary. The whole run goes, so 5&- then + is 5+, not 5&+.
            typed.length == 1 && typed[0] != '-' && typed[0] in "+-*/&|" &&
                expression.isNotEmpty() && expression.last() in "+-*/&|" -> {
                val kept = expression.trimEnd { it in "+-*/&|" }
                // Nothing before it to work on: the key does nothing rather than leaving a sum
                // that can't be read.
                if (kept.isEmpty() || kept.last() == '(') return
                expression = kept + typed
            }

            else -> expression += typed
        }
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
