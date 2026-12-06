package app.roll.calculator.ui

import app.roll.calculator.calc.Base
import app.roll.calculator.calc.Evaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the pads themselves rather than a sum: that each one is a full grid, that it holds the
 * keys its kind of calculator needs, and that every key types something the working-out code reads.
 */
class KeypadLayoutsTest {

    /** Every key of [layout]'s pad, reading the rows top to bottom. */
    private fun keys(layout: Layout) = keypadRows(layout).flatten()

    @Test
    fun `every row of every pad is the same width`() {
        for (layout in Layout.entries) {
            val widths = keypadRows(layout).map { row -> row.sumOf { it.span } }.distinct()
            assertEquals("${layout.name}'s rows are different widths: $widths", 1, widths.size)
        }
    }

    @Test
    fun `every pad has clear, equals and the ten digits`() {
        for (layout in Layout.entries) {
            val labels = keys(layout).map { it.label }.toSet()
            assertTrue("${layout.name} has no clear key", "AC" in labels)
            assertTrue("${layout.name} has no equals key", "=" in labels)
            for (digit in '0'..'9') {
                assertTrue("${layout.name} has no $digit key", digit.toString() in labels)
            }
        }
    }

    @Test
    fun `no pad shows the same key twice`() {
        for (layout in Layout.entries) {
            val labels = keys(layout).map { it.label }
            assertEquals("${layout.name} repeats a key", labels.size, labels.toSet().size)
        }
    }

    @Test
    fun `basic is the everyday pad and scientific adds the functions`() {
        assertTrue(
            "the basic pad should hold no functions",
            keys(Layout.Basic).none { it.kind == KeyKind.Function },
        )
        val labels = keys(Layout.Scientific).map { it.label }.toSet()
        for (label in listOf("sin", "cos", "tan", "ln", "log", "√", "π", "(", ")", "^", "%")) {
            assertTrue("the scientific pad has no $label key", label in labels)
        }
    }

    @Test
    fun `the scientific functions sit above the digits the basic pad knows`() {
        val basic = keys(Layout.Basic).map { it.label }
        val scientific = keys(Layout.Scientific).map { it.label }
        assertTrue("the scientific pad lost a key the basic pad has", scientific.containsAll(basic))
    }

    @Test
    fun `programmer has the four bases, the hex digits and the bitwise keys`() {
        val pad = keys(Layout.Programmer)
        assertEquals(
            "the programmer pad should offer all four bases",
            setOf(Base.Hex, Base.Dec, Base.Oct, Base.Bin),
            pad.mapNotNull { it.base }.toSet(),
        )
        val labels = pad.map { it.label }.toSet()
        for (label in listOf("A", "B", "C", "D", "E", "F", "AND", "OR", "XOR", "NOT", "<<", ">>")) {
            assertTrue("the programmer pad has no $label key", label in labels)
        }
    }

    @Test
    fun `every operator on the decimal pads works in a sum`() {
        for (layout in listOf(Layout.Basic, Layout.Scientific)) {
            for (key in keys(layout).filter { it.kind == KeyKind.Operator }) {
                val sum = "6${key.typed}2"
                val answer = Evaluator.evaluate(sum)
                assertTrue("${layout.name}'s ${key.label} gave $answer for $sum", answer.isFinite())
            }
        }
    }

    @Test
    fun `every function on the scientific pad works in a sum`() {
        val functions = keys(Layout.Scientific).filter { it.kind == KeyKind.Function && '(' in it.typed }
        assertTrue("the scientific pad has no functions to check", functions.isNotEmpty())
        for (key in functions) {
            val sum = "${key.typed}4)"
            assertTrue("${key.label} gave no answer for $sum", Evaluator.evaluate(sum).isFinite())
        }
    }

    @Test
    fun `every digit on the programmer pad is one the current base can read`() {
        val digits = keys(Layout.Programmer).filter { it.kind == KeyKind.Digit }
        assertTrue(
            "every digit key should be a hex digit, since hex is the widest base",
            digits.all { it.typed.length == 1 && it.typed[0] in "0123456789ABCDEF" },
        )
    }
}
