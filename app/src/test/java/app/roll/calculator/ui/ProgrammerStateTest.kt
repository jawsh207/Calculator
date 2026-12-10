package app.roll.calculator.ui

import app.roll.calculator.calc.Base
import app.roll.calculator.calc.Problem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Uses the programmer pad the way a thumb does: a key is found by the label the pad shows, pressed
 * in order, and the readout is checked in the base being typed in.
 */
class ProgrammerStateTest {

    /** One programmer pad, with every finished sum written down in [kept]. */
    private class Pad {
        val state = ProgrammerState()
        val kept = mutableListOf<Pair<String, String>>()

        init {
            state.keeper = SumKeeper { sum, answer -> kept += sum to answer }
        }

        /** Taps the keys labelled [labels], in that order. */
        fun tap(vararg labels: String): Pad {
            for (label in labels) state.press(keypad(Layout.Programmer, label))
            return this
        }
    }

    @Test
    fun `the pad starts in decimal and refuses digits it has not got`() {
        val pad = Pad()
        assertEquals(Base.Dec, pad.state.base)
        pad.tap("A", "8")
        // A is not a decimal digit, so it types nothing rather than making the sum refuse itself.
        assertEquals("8", pad.state.expression)
        assertEquals("8", pad.state.result)
    }

    @Test
    fun `binary and octal keep to their own digits`() {
        val binary = Pad().tap("BIN", "2", "1", "0", "1")
        assertEquals("101", binary.state.expression)
        // The readout is written in the base being typed in.
        assertEquals("101", binary.state.result)
        assertEquals(5L, binary.state.value)

        val octal = Pad().tap("OCT", "8", "7", "7")
        assertEquals("77", octal.state.expression)
        assertEquals(63L, octal.state.value)
    }

    @Test
    fun `hex digits and the bitwise keys work in hex`() {
        val pad = Pad().tap("HEX")
        assertEquals(Base.Hex, pad.state.base)
        pad.tap("F", "F", "AND", "0", "F")
        assertEquals("FF&0F", pad.state.expression)
        pad.tap("=")
        assertEquals("F", pad.state.result)
        assertEquals(15L, pad.state.value)
        assertEquals(listOf("FF&0F" to "F"), pad.kept)
    }

    @Test
    fun `switching base rewrites the sum that is typed`() {
        val pad = Pad().tap("2", "5", "5", "HEX")
        assertEquals("FF", pad.state.expression)
        assertEquals("FF", pad.state.result)
        pad.tap("DEC")
        assertEquals("255", pad.state.expression)
        assertEquals("255", pad.state.result)
    }

    @Test
    fun `the answer carries on after equals`() {
        val pad = Pad().tap("HEX", "F", "F", "+", "1", "=")
        assertEquals("100", pad.state.result)
        assertEquals(256L, pad.state.value)
        pad.tap("+", "1", "=")
        assertEquals("100+1", pad.state.expression)
        assertEquals("101", pad.state.result)
    }

    @Test
    fun `shifts, not and whole number division`() {
        val shift = Pad().tap("1", "<<", "4", "=")
        assertEquals("1<<4", shift.state.expression)
        assertEquals(16L, shift.state.value)

        val inverted = Pad().tap("NOT", "0", "=")
        assertEquals("~0", inverted.state.expression)
        assertEquals(-1L, inverted.state.value)

        assertEquals("3", Pad().tap("7", "÷", "2", "=").state.result)
        assertEquals("-5", Pad().tap("2", "−", "3", "−", "4", "=").state.result)
    }

    @Test
    fun `delete takes back a whole shift or xor, and clears after equals`() {
        val shift = Pad().tap("1", "<<")
        assertEquals("1<<", shift.state.expression)
        shift.tap("⌫")
        assertEquals("1", shift.state.expression)

        val xor = Pad().tap("1", "2", "XOR", "1", "0")
        assertEquals("12 xor 10", xor.state.expression)
        xor.tap("⌫")
        assertEquals("12 xor 1", xor.state.expression)
        xor.tap("⌫")
        assertEquals("12 xor ", xor.state.expression)
        xor.tap("⌫")
        assertEquals("12", xor.state.expression)

        val answered = Pad().tap("6", "×", "7", "=")
        answered.tap("⌫")
        assertEquals("", answered.state.expression)
        assertEquals("0", answered.state.result)
    }

    @Test
    fun `a second operator replaces the first`() {
        val pad = Pad().tap("2", "+", "×")
        assertEquals("2*", pad.state.expression)
    }

    @Test
    fun `division by zero and half-typed sums`() {
        val divide = Pad().tap("1", "÷", "0")
        assertEquals(Problem.DivideByZero, divide.state.problem)
        divide.tap("=")
        assertEquals(Problem.DivideByZero, divide.state.problem)
        assertEquals(emptyList<Pair<String, String>>(), divide.kept)

        assertNull(Pad().tap("2", "+").state.problem)
        assertEquals(Problem.NothingTyped, Pad().tap("=").state.problem)
    }

    @Test
    fun `sixty four bits wrap round rather than refusing`() {
        val pad = Pad().tap("HEX")
        pad.tap(*Array(16) { "F" })
        // FFFFFFFFFFFFFFFF is all sixty-four bits set: -1, shown in hex as its bits.
        assertEquals("FFFFFFFFFFFFFFFF", pad.state.result)
        assertEquals(-1L, pad.state.value)
        // Adding one more wraps round to zero rather than refusing to answer.
        pad.tap("+", "1", "=")
        assertEquals("FFFFFFFFFFFFFFFF+1", pad.state.expression)
        assertEquals("0", pad.state.result)
        assertEquals(0L, pad.state.value)
    }

    @Test
    fun `NOT after equals applies to the answer`() {
        val pad = Pad().tap("5", "=", "NOT")
        assertEquals("~5", pad.state.expression)
        assertEquals("-6", pad.state.result)
        assertNull(pad.state.problem)
        // A negative answer reads the same way: NOT -6 is 5.
        assertEquals("5", pad.tap("=", "NOT").state.result)
    }

    @Test
    fun `an operator replaces the whole run of operators before it`() {
        val pad = Pad().tap("5", "AND", "−", "+", "3")
        assertEquals("5+3", pad.state.expression)
        assertEquals("8", pad.state.result)
    }

    @Test
    fun `digits stop at 64 bits so every base can still show the sum`() {
        val pad = Pad().tap("HEX")
        pad.tap(*Array(17) { "F" })
        assertEquals("FFFFFFFFFFFFFFFF", pad.state.expression)
        pad.tap("DEC")
        assertEquals("18446744073709551615", pad.state.expression)
        assertNull(pad.state.problem)
    }

    @Test
    fun `keys that could never make the sum readable do nothing`() {
        // A bracket after a number multiplies, as on the other pads.
        assertEquals("6", Pad().tap("2", "(", "3", ")").state.result)
        // NOT straight after a value, a ")" with nothing open, an operator at the start.
        assertEquals("5", Pad().tap("5", "NOT").state.expression)
        assertEquals("5", Pad().tap("5", ")").state.expression)
        assertEquals("", Pad().tap("AND").state.expression)
        // A new operator replaces a shift or xor too, not only the one-character operators.
        assertEquals("5|", Pad().tap("5", ">>", "OR").state.expression)
        assertEquals("5<<", Pad().tap("5", "XOR", "<<").state.expression)
        assertEquals("5&~", Pad().tap("5", "AND", "NOT").state.expression)
        assertEquals("5|", Pad().tap("5", "AND", "NOT", "OR").state.expression)
    }

    @Test
    fun `a negative answer in hex carries on as its bits`() {
        val pad = Pad().tap("HEX", "0", "−", "1", "=")
        assertEquals("FFFFFFFFFFFFFFFF", pad.state.result)
        assertEquals("0", pad.tap("+", "1", "=").state.result)
        // NOT of all ones is zero, and the decimal pad still says -1 for all ones.
        assertEquals("0", Pad().tap("HEX", "0", "−", "1", "=", "NOT", "=").state.result)
        assertEquals("-1", Pad().tap("HEX", "0", "−", "1", "=", "DEC").state.result)
    }
}

/** The key labelled [label] on [layout]'s pad, as the screen draws it. */
private fun keypad(layout: Layout, label: String): CalcKey =
    keypadRows(layout).flatten().first { it.label == label }
