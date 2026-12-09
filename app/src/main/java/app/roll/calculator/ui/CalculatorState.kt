package app.roll.calculator.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import app.roll.calculator.calc.AngleUnit
import app.roll.calculator.calc.CalculationException
import app.roll.calculator.calc.Evaluator
import app.roll.calculator.calc.Numbers
import app.roll.calculator.calc.PercentMode
import app.roll.calculator.calc.Problem

/**
 * What has been typed ([expression]), what it comes to ([result]) and, when a sum can't be worked
 * out, why ([problem]). The answer is worked out again after every key, so the display always
 * shows what the sum is worth so far rather than only after "=".
 *
 * The state is a plain class rather than a ViewModel: there is one screen and one sum, and keeping
 * it here lets [Saver] carry it through rotation and process death without a coroutine in sight.
 */
class CalculatorState(angles: AngleUnit = AngleUnit.Degrees) {

    /** The sum as typed, in the evaluator's spelling ("2*3", not "2×3"). */
    var expression by mutableStateOf("")
        private set

    /** The answer to [expression] so far, as the display writes it. */
    var result by mutableStateOf("0")
        private set

    /** Why the sum can't be worked out, or null while it can. */
    var problem by mutableStateOf<Problem?>(null)
        private set

    /** The unit sin, cos and tan read their angle in. */
    var angles by mutableStateOf(angles)
        private set

    /** What a percent added or taken away means; the screen sets it from the settings page. */
    var percent by mutableStateOf(PercentMode.OfBefore)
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
            else -> insert(key.typed)
        }
    }

    /** Switches the angle unit and works the sum out again, since the answer changes with it. */
    fun toggleAngles() {
        angles = if (angles == AngleUnit.Degrees) AngleUnit.Radians else AngleUnit.Degrees
        preview()
    }

    /** Switches what a percent added or taken away means, and works the sum out again with it. */
    fun usePercent(mode: PercentMode) {
        if (mode == percent) return
        percent = mode
        preview()
    }

    /** Starts again with nothing typed. */
    fun clear() {
        expression = ""
        result = "0"
        problem = null
        answered = false
    }

    /** Puts a sum from the history back on the display, as it was left. */
    fun load(sum: String) {
        clear()
        expression = sum
        preview()
    }

    /** Takes back the last key, a whole function name at a time. */
    private fun delete() {
        if (answered) {
            // After "=", the first press takes the answer away rather than nibbling at it.
            clear()
            return
        }
        if (expression.isEmpty()) return
        expression = withoutLastKey(expression)
        preview()
    }

    /** Works the sum out for good; an operator pressed next carries the answer on. */
    private fun equals() {
        if (expression.isEmpty()) {
            problem = Problem.NothingTyped
            return
        }
        try {
            result = Numbers.format(Evaluator.evaluate(expression, angles, percent))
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
            val carriesOn = typed.length == 1 && typed[0] in "+-*/^)%"
            expression = if (carriesOn && problem == null) carried(result, typed) else ""
            problem = null
            answered = false
        }
        when {
            // A dot can only sit once in a number.
            typed == "." && endsInNumberWithDot() -> return

            // A new operator replaces the ones it follows, unless it's a minus, which can be
            // unary: 2*-3 is a sum worth typing. The whole run goes, so 2^- then × is 2×, not 2^×.
            typed.length == 1 && typed[0] != '-' && typed[0] in OPERATORS &&
                expression.isNotEmpty() && expression.last() in OPERATORS -> {
                val kept = expression.trimEnd { it in OPERATORS }
                // Nothing before it to work on (an empty sum, or just after a bracket): the key
                // does nothing rather than leaving a sum that can't be read.
                if (kept.isEmpty() || kept.last() == '(') return
                expression = kept + typed
            }

            else -> expression += typed
        }
        preview()
    }

    /** Works out what has been typed so far for the display, without committing to it. */
    private fun preview() {
        if (expression.isEmpty()) {
            result = "0"
            problem = null
            return
        }
        try {
            result = Numbers.format(Evaluator.evaluate(expression, angles, percent))
            problem = null
        } catch (refused: CalculationException) {
            // A half-typed sum is normal, so only real mistakes get a sentence.
            problem = if (refused.problem == Problem.Unfinished) null else refused.problem
        }
    }

    /** True when the number being typed already has a decimal point in it. */
    private fun endsInNumberWithDot(): Boolean {
        var at = expression.length
        while (at > 0 && (expression[at - 1].isDigit() || expression[at - 1] == '.')) at--
        return expression.substring(at).contains('.')
    }

    companion object {
        /** The operators that sit between two numbers, which a second one pressed replaces. */
        private const val OPERATORS = "+-*/^"

        /**
         * [answer] as the start of a new sum carried on with [typed]. A negative answer raised to
         * a power goes in brackets: a minus in front binds looser than ^, so -5^2 is -25, while
         * the answer -5 squared is 25.
         */
        private fun carried(answer: String, typed: String): String =
            if (typed == "^" && answer.startsWith("-")) "($answer)" else answer

        /** The names that are typed as one key, so Delete takes the whole of one back. */
        private val wholeKeys = listOf("sqrt(", "sin(", "cos(", "tan(", "log(", "ln(")

        /** [text] without its last key: a function name goes whole, anything else one character. */
        private fun withoutLastKey(text: String): String {
            val whole = wholeKeys.firstOrNull { text.endsWith(it) }
            return if (whole != null) text.dropLast(whole.length) else text.dropLast(1)
        }

        /**
         * Carries the sum through rotation and process death, so turning the phone keeps it.
         * listSaver hands back a Saver whose saved side is Any (the plain list of strings), and
         * an unreadable save is restored as a fresh sum rather than a crash.
         */
        val Saver: Saver<CalculatorState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.expression,
                    state.result,
                    state.problem?.name.orEmpty(),
                    state.angles.name,
                    state.answered.toString(),
                )
            },
            restore = { parts ->
                CalculatorState(AngleUnit.entries.firstOrNull { it.name == parts[3] } ?: AngleUnit.Degrees).apply {
                    expression = parts[0]
                    result = parts[1]
                    problem = parts[2].takeIf { it.isNotEmpty() }
                        ?.let { name -> Problem.entries.firstOrNull { it.name == name } }
                    answered = parts[4].toBoolean()
                }
            },
        )
    }
}
