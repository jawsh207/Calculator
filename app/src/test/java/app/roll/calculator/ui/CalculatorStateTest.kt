package app.roll.calculator.ui

import app.roll.calculator.calc.PercentMode
import app.roll.calculator.calc.Problem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Uses the basic and scientific pads the way a thumb does: a key is found by the label the pad
 * shows, pressed in order, and the display is read back. Both pads share [CalculatorState], so a
 * sum here is the sum the phone works out.
 */
class CalculatorStateTest {

    /** One pad, with every finished sum written down in [kept]. */
    private class Pad {
        val state = CalculatorState()
        val kept = mutableListOf<Pair<String, String>>()

        init {
            state.keeper = SumKeeper { sum, answer -> kept += sum to answer }
        }

        /** Taps the keys labelled [labels], in that order, on [layout]'s pad. */
        fun tap(layout: Layout = Layout.Basic, vararg labels: String): Pad {
            for (label in labels) state.press(key(layout, label))
            return this
        }
    }

    @Test
    fun `the basic pad multiplies before it adds and keeps the sum`() {
        val pad = Pad().tap(Layout.Basic, "2", "+", "3", "×", "4")
        assertEquals("2+3*4", pad.state.expression)
        // The answer so far is on the display before "=" is pressed.
        assertEquals("14", pad.state.result)
        pad.tap(Layout.Basic, "=")
        assertEquals("14", pad.state.result)
        assertEquals(listOf("2+3*4" to "14"), pad.kept)
    }

    @Test
    fun `an answer of a thousand or more still carries into the next sum`() {
        val pad = Pad().tap(Layout.Basic, "1", "0", "0", "0", "+", "1", "=")
        assertEquals("1001", pad.state.result)
        pad.tap(Layout.Basic, "+", "2")
        assertEquals("1001+2", pad.state.expression)
        pad.tap(Layout.Basic, "=")
        assertEquals("1003", pad.state.result)
    }

    @Test
    fun `a digit starts a new sum after equals and an operator carries the answer`() {
        val typed = Pad().tap(Layout.Basic, "5", "+", "5", "=")
        typed.tap(Layout.Basic, "7")
        assertEquals("7", typed.state.expression)

        val carried = Pad().tap(Layout.Basic, "5", "+", "5", "=")
        carried.tap(Layout.Basic, "+", "3", "=")
        assertEquals("10+3", carried.state.expression)
        assertEquals("13", carried.state.result)
    }

    @Test
    fun `delete takes back one key, or a whole function name`() {
        val digits = Pad().tap(Layout.Scientific, "sin", "3", "0")
        assertEquals("sin(30", digits.state.expression)
        digits.tap(Layout.Scientific, "⌫")
        assertEquals("sin(3", digits.state.expression)

        val whole = Pad().tap(Layout.Scientific, "sin")
        assertEquals("sin(", whole.state.expression)
        whole.tap(Layout.Scientific, "⌫")
        assertEquals("", whole.state.expression)
    }

    @Test
    fun `delete after equals clears the sum`() {
        val pad = Pad().tap(Layout.Basic, "2", "+", "2", "=")
        pad.tap(Layout.Basic, "⌫")
        assertEquals("", pad.state.expression)
        assertEquals("0", pad.state.result)
        pad.tap(Layout.Basic, "AC")
        assertEquals("", pad.state.expression)
    }

    @Test
    fun `a dot goes in once and a second operator replaces the first`() {
        val dot = Pad().tap(Layout.Basic, "1", ".", "2", ".")
        assertEquals("1.2", dot.state.expression)

        val operators = Pad().tap(Layout.Basic, "2", "+", "×")
        assertEquals("2*", operators.state.expression)
    }

    @Test
    fun `a minus straight after an operator is a negative number`() {
        val pad = Pad().tap(Layout.Basic, "2", "×", "−", "3")
        assertEquals("2*-3", pad.state.expression)
        assertEquals("-6", pad.state.result)
    }

    @Test
    fun `percent, powers and brackets work from the pads`() {
        assertEquals("0.5", Pad().tap(Layout.Basic, "5", "0", "%").state.result)
        assertEquals("512", Pad().tap(Layout.Scientific, "2", "^", "3", "^", "2", "=").state.result)
        assertEquals("20", Pad().tap(Layout.Scientific, "(", "2", "+", "3", ")", "×", "4", "=").state.result)
        assertEquals("4", Pad().tap(Layout.Scientific, "√", "9", ")", "+", "1", "=").state.result)
    }

    @Test
    fun `the scientific pad reads degrees until the angle unit is switched`() {
        val pad = Pad().tap(Layout.Scientific, "sin", "3", "0", ")", "=")
        assertEquals("0.5", pad.state.result)
        pad.state.toggleAngles()
        assertEquals("-0.988031624093", pad.state.result)
        pad.state.toggleAngles()
        assertEquals("0.5", pad.state.result)
        assertEquals("2", Pad().tap(Layout.Scientific, "log", "1", "0", "0", ")", "=").state.result)
    }

    @Test
    fun `a sum that can't be worked out says why and is not kept`() {
        val divide = Pad().tap(Layout.Basic, "1", "÷", "0")
        assertEquals(Problem.DivideByZero, divide.state.problem)
        divide.tap(Layout.Basic, "=")
        assertEquals(Problem.DivideByZero, divide.state.problem)
        assertEquals(emptyList<Pair<String, String>>(), divide.kept)

        val tangent = Pad().tap(Layout.Scientific, "tan", "9", "0", ")", "=")
        assertEquals(Problem.TanUndefined, tangent.state.problem)
        assertEquals(emptyList<Pair<String, String>>(), tangent.kept)
    }

    @Test
    fun `a half-typed sum is not a mistake and equals on nothing says so`() {
        val half = Pad().tap(Layout.Basic, "2", "+")
        assertNull(half.state.problem)
        assertEquals("2", half.state.result)
        assertEquals(Problem.NothingTyped, Pad().tap(Layout.Basic, "=").state.problem)
    }

    @Test
    fun `loading a kept sum puts it back as it was left`() {
        val pad = Pad()
        pad.state.load("2+3*4")
        assertEquals("2+3*4", pad.state.expression)
        assertEquals("14", pad.state.result)
        pad.state.load("50%")
        assertEquals("0.5", pad.state.result)
    }

    @Test
    fun `a negative answer raised to a power is squared whole`() {
        // 2-7 is -5, and -5 squared is 25; typed on as -5^2 it would read as -(5^2), -25.
        val pad = Pad().tap(Layout.Scientific, "2", "−", "7", "=", "^", "2")
        assertEquals("(-5)^2", pad.state.expression)
        assertEquals("25", pad.state.result)
        // Any other operator carries it on as it is.
        val plus = Pad().tap(Layout.Basic, "2", "−", "7", "=", "+", "1")
        assertEquals("-5+1", plus.state.expression)
        assertEquals("-4", plus.state.result)
    }

    @Test
    fun `an operator replaces the whole run of operators before it`() {
        val pad = Pad().tap(Layout.Scientific, "2", "^", "−", "×", "3")
        assertEquals("2*3", pad.state.expression)
        assertEquals("6", pad.state.result)
        // A minus still joins on, since it can make the next number negative.
        assertEquals("2*-3", Pad().tap(Layout.Basic, "2", "×", "−", "3").state.expression)
        // With nothing before it to work on, an operator does nothing.
        assertEquals("(-", Pad().tap(Layout.Scientific, "(", "−", "×").state.expression)
        assertEquals("-", Pad().tap(Layout.Basic, "−", "+").state.expression)
    }

    @Test
    fun `the percent key works out tax and discounts, and the setting switches it`() {
        val pad = Pad().tap(Layout.Basic, "2", "0", "0", "+", "1", "0", "%")
        assertEquals("220", pad.state.result)
        // Switching the setting works the sum on the display out again.
        pad.state.usePercent(PercentMode.Hundredth)
        assertEquals("200.1", pad.state.result)
        pad.tap(Layout.Basic, "=")
        assertEquals(listOf("200+10%" to "200.1"), pad.kept)
        assertEquals("180", Pad().tap(Layout.Basic, "2", "0", "0", "−", "1", "0", "%", "=").state.result)
    }

    @Test
    fun `carrying an answer on doesn't round it`() {
        val third = Pad().tap(Layout.Basic, "1", "÷", "3", "=", "×", "3", "=")
        assertEquals("1", third.state.result)
        val nothing = Pad().tap(Layout.Basic, "2", "÷", "3", "=", "−", "2", "÷", "3", "=")
        assertEquals("0", nothing.state.result)
        // The sum shows the answer as it was shown, though every digit is carried.
        assertEquals("0.333333333333*3", third.state.expression)
        // Delete into the carried answer, and what's left is the digits on screen.
        val nibbled = Pad().tap(Layout.Basic, "1", "÷", "3", "=", "×", "⌫", "⌫")
        assertEquals("0.33333333333", nibbled.state.expression)
        assertEquals("0.33333333333", nibbled.state.result)
    }

    @Test
    fun `keys that could never make the sum readable do nothing`() {
        // A ")" with no bracket open, or with nothing inside it.
        assertEquals("5", Pad().tap(Layout.Scientific, "5", ")").state.expression)
        assertEquals("(", Pad().tap(Layout.Scientific, "(", ")").state.expression)
        assertEquals("(5)", Pad().tap(Layout.Scientific, "(", "5", ")", ")").state.expression)
        // An operator or a percent with nothing before it to work on.
        assertEquals("", Pad().tap(Layout.Basic, "×").state.expression)
        assertEquals("sin(", Pad().tap(Layout.Scientific, "sin", "÷").state.expression)
        assertEquals("5%", Pad().tap(Layout.Basic, "5", "+", "%").state.expression)
        // A key that does nothing after "=" leaves the answer where it was.
        val answered = Pad().tap(Layout.Scientific, "2", "+", "2", "=", ")")
        assertEquals("4", answered.state.result)
        // and an operator still carries it on.
        assertEquals("5", answered.tap(Layout.Scientific, "+", "1").state.result)
        // A point being typed on its own is waited for, not called a mistake.
        val point = Pad().tap(Layout.Basic, "2", "+", ".")
        assertNull(point.state.problem)
        // Only a digit can follow a point on its own.
        assertEquals("2+.", point.tap(Layout.Basic, "%").state.expression)
        assertEquals("2.5", point.tap(Layout.Basic, "5").state.result)
    }
}

/** The key labelled [label] on [layout]'s pad, as the screen draws it. */
private fun key(layout: Layout, label: String): CalcKey =
    keypadRows(layout).flatten().first { it.label == label }
