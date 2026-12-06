package app.roll.calculator.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Checks that sums are worked out in the order arithmetic expects, and that bad ones are refused. */
class EvaluatorTest {

    private fun value(expression: String, angles: AngleUnit = AngleUnit.Degrees) =
        Evaluator.evaluate(expression, angles)

    /** The reason [expression] can't be worked out. */
    private fun problem(expression: String, angles: AngleUnit = AngleUnit.Degrees): Problem =
        assertThrows(CalculationException::class.java) { value(expression, angles) }.problem

    @Test
    fun `multiplication and division come before addition and subtraction`() {
        assertEquals(14.0, value("2+3*4"), 1e-12)
        assertEquals(20.0, value("2*3+4*2+6"), 1e-12)
        assertEquals(5.0, value("10-2-3"), 1e-12) // left to right, not 10-(2-3)
        assertEquals(2.0, value("8/2/2"), 1e-12)
        assertEquals(20.0, value("(2+3)*4"), 1e-12)
    }

    @Test
    fun `powers bind tighter than multiplication and go right to left`() {
        assertEquals(18.0, value("2*3^2"), 1e-12)
        assertEquals(512.0, value("2^3^2"), 1e-12)
        assertEquals(0.25, value("2^-2"), 1e-12)
    }

    @Test
    fun `a minus before a power applies to the answer`() {
        assertEquals(-9.0, value("-3^2"), 1e-12)
        assertEquals(9.0, value("(-3)^2"), 1e-12)
        assertEquals(-5.0, value("-2-3"), 1e-12)
    }

    @Test
    fun `a number or bracket beside another multiplies it`() {
        assertEquals(14.0, value("2(3+4)"), 1e-12)
        assertEquals(9.0, value("6/2(1+2)"), 1e-12)
        assertEquals(2 * Math.PI, value("2π"), 1e-12)
        assertEquals(3.0, value("2(1)+1"), 1e-12)
    }

    @Test
    fun `functions read degrees by default and radians when asked`() {
        assertEquals(0.5, value("sin(30)"), 1e-12)
        assertEquals(0.5, value("cos(60)"), 1e-12)
        assertEquals(1.0, value("tan(45)"), 1e-12)
        assertEquals(0.5, value("sin(0.5235987755982988)", AngleUnit.Radians), 1e-12)
        assertEquals(2.0, value("log(100)"), 1e-12)
        assertEquals(1.0, value("ln(e)"), 1e-12)
        assertEquals(4.0, value("sqrt(9)+1"), 1e-12)
        assertEquals(2.0, value("sqrt 9 - 1"), 1e-12)
        // The square applies to the sine, not to the angle.
        assertEquals(0.25, value("sin(30)^2"), 1e-12)
    }

    @Test
    fun `a percent is a hundredth`() {
        assertEquals(0.5, value("50%"), 1e-12)
        assertEquals(20.0, value("200*10%"), 1e-12)
    }

    @Test
    fun `sums that can't be worked out say why`() {
        assertEquals(Problem.DivideByZero, problem("1/0"))
        assertEquals(Problem.DivideByZero, problem("5/(3-3)"))
        assertEquals(Problem.RootNeedsPositive, problem("sqrt(-1)"))
        assertEquals(Problem.LogNeedsPositive, problem("log(0)"))
        assertEquals(Problem.LogNeedsPositive, problem("ln(-2)"))
        assertEquals(Problem.TanUndefined, problem("tan(90)"))
        assertEquals(Problem.TanUndefined, problem("tan(270)"))
        assertEquals(Problem.Unfinished, problem("2+"))
        assertEquals(Problem.Unfinished, problem("sin("))
        assertEquals(Problem.BracketOpen, problem("(2+3"))
        assertEquals(Problem.LeftOver, problem("2+3)"))
        assertEquals(Problem.NumberMissing, problem("."))
        assertEquals(Problem.UnknownFunction, problem("foo(2)"))
        assertEquals(Problem.UnknownSymbol, problem("2#3"))
        assertEquals(Problem.NothingTyped, problem("   "))
    }
}
