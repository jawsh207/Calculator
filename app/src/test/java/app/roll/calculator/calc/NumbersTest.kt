package app.roll.calculator.calc

import org.junit.Assert.assertEquals
import org.junit.Test

/** Checks how answers and typed sums are written on the display. */
class NumbersTest {

    @Test
    fun `answers are written without needless zeros`() {
        assertEquals("0", Numbers.format(0.0))
        assertEquals("14", Numbers.format(14.0))
        assertEquals("-7.25", Numbers.format(-7.25))
        assertEquals("0.5", Numbers.format(0.5))
        assertEquals("1000", Numbers.format(1000.0))
        assertEquals("0.333333333333", Numbers.format(1.0 / 3))
        assertEquals("0.5", Numbers.format(0.49999999999999994))
    }

    @Test
    fun `very big and very small answers use an exponent`() {
        assertEquals("1E12", Numbers.format(1e12))
        assertEquals("1E-12", Numbers.format(1e-12))
        // Plain while it still fits the display's twelve digits, an exponent once it doesn't.
        assertEquals("0.00000015", Numbers.format(1.5e-7))
        assertEquals("1.5E-10", Numbers.format(1.5e-10))
    }

    @Test
    fun `the display groups digits and draws the signs people expect`() {
        assertEquals("1,234,567", pretty("1234567"))
        assertEquals("12,345.678", pretty("12345.678"))
        assertEquals("0.125", pretty("0.125"))
        assertEquals("2×3", pretty("2*3"))
        assertEquals("2÷4", pretty("2/4"))
        assertEquals("−5", pretty("-5"))
        assertEquals("√(9)+1", pretty("sqrt(9)+1"))
        assertEquals("2×sin(30)", pretty("2*sin(30)"))
    }

    @Test
    fun `an exponent is never grouped`() {
        assertEquals("1E12", pretty("1E12"))
        assertEquals("2^1E15", pretty("2^1E15"))
        assertEquals("−1.5E−7", pretty("-1.5E-7"))
        assertEquals("12,345×1.5E12", pretty("12345*1.5E12"))
    }

    @Test
    fun `an answer carried on is written with every digit and reads back the same`() {
        val third = Evaluator.exactly("1/3")
        assertEquals("0.3333333333333333333333333333333333", exactText(third))
        assertEquals(third, Evaluator.exactly(exactText(third)))
        assertEquals("220", exactText(Evaluator.exactly("200+10%")))
        assertEquals("1.5E-12", exactText(Evaluator.exactly("1.5/1E12")))
        assertEquals("2.5E15", exactText(Evaluator.exactly("2.5E15")))
        assertEquals("0", exactText(Evaluator.exactly("0.1+0.2-0.3")))
    }
}
