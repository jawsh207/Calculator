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
import app.roll.calculator.calc.exactText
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

    /** The answer "=" gave, to every digit it was worked out to, which an operator carries on. */
    private var answerExact = "0"

    /**
     * The carried answer at the start of [expression] as the screen shows it (rounded, as the
     * answer was shown) and as it is worked out with ([carriedExact], every digit), so 1÷3 then
     * ×3 is exactly 1 while the sum still reads 0.333333333333×3. Null once nothing is carried, or
     * once Delete has eaten into it and what's left is just the digits on screen.
     */
    private var carriedShown: String? = null
    private var carriedExact: String? = null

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
        carriedShown = null
        carriedExact = null
    }

    /**
     * Puts a sum from the history back on the display, as it was left, in [angleUnit] when the
     * history kept one.
     */
    fun load(sum: String, angleUnit: AngleUnit? = null) {
        clear()
        // A sum with sin, cos or tan in it comes back in the unit it was worked out in, so it
        // gives the answer the history shows for it.
        if (angleUnit != null) angles = angleUnit
        expression = sum
        preview()
    }

    /** The unit worth keeping with the sum on screen: the angle unit if it uses one, else none. */
    fun angleSetting(): AngleUnit? =
        if (listOf("sin(", "cos(", "tan(").any { it in expression }) angles else null

    /** Takes back the last key, a whole function name at a time. */
    private fun delete() {
        if (answered) {
            // After "=", the first press takes the answer away rather than nibbling at it.
            clear()
            return
        }
        if (expression.isEmpty()) return
        expression = withoutLastKey(expression)
        // Once Delete reaches the carried answer, the digits on screen are what's left of it.
        if (carriedShown?.let { expression.startsWith(it) } != true) {
            carriedShown = null
            carriedExact = null
        }
        preview()
    }

    /**
     * [expression] as it is worked out: the same, except that a carried answer at its start is
     * read with every digit rather than as rounded on screen.
     */
    private fun workedOut(): String {
        val shown = carriedShown
        val exact = carriedExact
        return if (shown != null && exact != null && expression.startsWith(shown)) {
            exact + expression.substring(shown.length)
        } else {
            expression
        }
    }

    /** Works the sum out for good; an operator pressed next carries the answer on. */
    private fun equals() {
        if (expression.isEmpty()) {
            problem = Problem.NothingTyped
            return
        }
        try {
            val sum = workedOut()
            result = Numbers.format(Evaluator.evaluate(sum, angles, percent))
            answerExact = exactText(Evaluator.exactly(sum, angles, percent))
            problem = null
            answered = true
            keeper?.keep(expression, result)
        } catch (refused: CalculationException) {
            problem = refused.problem
        }
    }

    /**
     * Puts [typed] on the end of the sum, tidying the everyday slips as it goes. A key that can't
     * go where the sum has got to (see [typedOnto]) does nothing at all, so the display is left
     * as it was.
     */
    private fun insert(typed: String) {
        // An operator right after "=" carries the answer on; anything else starts afresh.
        val carrying = answered && problem == null && typed.length == 1 && typed[0] in "+-*/^%"
        if (carrying) {
            // A negative answer raised to a power goes in brackets: a minus in front binds looser
            // than ^, so -5^2 is -25, while the answer -5 squared is 25.
            val bracketed = typed == "^" && result.startsWith("-")
            val shown = if (bracketed) "($result)" else result
            val exact = if (bracketed) "($answerExact)" else answerExact
            expression = typedOnto(shown, typed) ?: return
            carriedShown = shown
            carriedExact = exact
        } else {
            val start = if (answered) "" else expression
            expression = typedOnto(start, typed) ?: return
            if (answered) {
                carriedShown = null
                carriedExact = null
            }
        }
        answered = false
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
            result = Numbers.format(Evaluator.evaluate(workedOut(), angles, percent))
            // After "=", switching DEG/RAD or the percent setting changes the answer, and the
            // answer an operator carries on has to change with it.
            if (answered) answerExact = exactText(Evaluator.exactly(workedOut(), angles, percent))
            problem = null
        } catch (refused: CalculationException) {
            // A half-typed sum is normal, so only real mistakes get a sentence.
            problem = if (refused.problem == Problem.Unfinished) null else refused.problem
        }
    }

    companion object {
        /** The operators that sit between two numbers, which a second one pressed replaces. */
        private const val OPERATORS = "+-*/^"

        /**
         * [text] with [typed] put on the end, or null when that key can't go there because no
         * key typed afterwards could make the sum readable: anything but a digit after a point
         * with no digit before it, a second point in one number, a ")"
         * with no bracket open or nothing inside it, or an operator with nothing before it to work
         * on (at the start, or just after a bracket). A new operator replaces the operators it
         * follows, so 2^- then × is 2×, except a minus, which joins on because it can make the
         * next number negative: 2×-3 is a sum worth typing.
         */
        internal fun typedOnto(text: String, typed: String): String? {
            val last = text.lastOrNull()
            // A point with no digit before it ("2+.") needs one after it before anything else.
            val barePoint = last == '.' && text.getOrNull(text.length - 2)?.isDigit() != true
            return when {
                barePoint && !typed.first().isDigit() -> null

                typed == "." && endsInNumberWithDot(text) -> null

                typed == ")" ->
                    if (openBrackets(text) > 0 && last != null && last !in OPERATORS && last != '(') text + typed else null

                typed.length == 1 && typed[0] in "+*/^%" -> {
                    val kept = text.trimEnd { it in OPERATORS }
                    if (kept.isEmpty() || kept.last() == '(') null else kept + typed
                }

                else -> text + typed
            }
        }

        /** How many brackets in [text] are open and not yet closed. */
        private fun openBrackets(text: String): Int = text.count { it == '(' } - text.count { it == ')' }

        /** True when the number [text] ends in already has a decimal point in it. */
        private fun endsInNumberWithDot(text: String): Boolean {
            var at = text.length
            while (at > 0 && (text[at - 1].isDigit() || text[at - 1] == '.')) at--
            return text.substring(at).contains('.')
        }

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
                    state.answerExact,
                    state.carriedShown.orEmpty(),
                    state.carriedExact.orEmpty(),
                )
            },
            restore = { parts ->
                CalculatorState(AngleUnit.entries.firstOrNull { it.name == parts[3] } ?: AngleUnit.Degrees).apply {
                    expression = parts[0]
                    result = parts[1]
                    problem = parts[2].takeIf { it.isNotEmpty() }
                        ?.let { name -> Problem.entries.firstOrNull { it.name == name } }
                    answered = parts[4].toBoolean()
                    // A save from before these were kept falls back to the answer as shown.
                    answerExact = parts.getOrNull(5)?.takeIf { it.isNotEmpty() } ?: parts[1]
                    carriedShown = parts.getOrNull(6)?.takeIf { it.isNotEmpty() }
                    carriedExact = parts.getOrNull(7)?.takeIf { it.isNotEmpty() }
                }
            },
        )
    }
}
