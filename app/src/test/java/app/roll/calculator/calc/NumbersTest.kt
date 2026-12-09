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
    fun `an answer carried on keeps every digit it has`() {
        // Shown rounded, carried exactly: a third reads back as exactly the same number.
        assertEquals("0.333333333333", Numbers.format(1.0 / 3))
        assertEquals(1.0 / 3, exact(1.0 / 3).toDouble(), 0.0)
        // A tidy answer is carried just as it was shown.
        assertEquals("220", exact(220.0))
        assertEquals("0.5", exact(0.5))
        val r = java.util.Random(5)
        repeat(20000) {
            val v = r.nextDouble() * Math.pow(10.0, r.nextInt(600) - 300.0) * (if (r.nextBoolean()) 1 else -1)
            assertEquals(v, Evaluator.evaluate(exact(v)), 0.0)
        }
    }
}
