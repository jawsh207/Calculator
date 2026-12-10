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
        // A point at the very end is a number still being typed; one stranded mid-sum is a mistake.
        assertEquals(Problem.Unfinished, problem("2+."))
        assertEquals(Problem.NumberMissing, problem("2+.*3"))
        assertEquals(Problem.UnknownFunction, problem("foo(2)"))
        assertEquals(Problem.UnknownSymbol, problem("2#3"))
        assertEquals(Problem.NothingTyped, problem("   "))
    }

    @Test
    fun `a percent added or taken away is a share of what comes before it`() {
        assertEquals(220.0, value("200+10%"), 1e-12)
        assertEquals(180.0, value("200-10%"), 1e-12)
        assertEquals(180.0, value("200+-10%"), 1e-12)
        // A share of everything before it, step by step: 50+50% is 75, and 10% more is 82.5.
        assertEquals(82.5, value("50+50%+10%"), 1e-12)
        // Everything before the plus counts, so here it is 10% of 2*3.
        assertEquals(6.6, value("2*3+10%"), 1e-12)
        assertEquals(220.0, value("200+(5+5)%"), 1e-12)
        assertEquals(220.0, value("(200+10%)"), 1e-12)
        // Multiplying by a percent, or a percent on its own, is the same either way.
        assertEquals(20.0, value("200*10%"), 1e-12)
        assertEquals(0.5, value("50%"), 1e-12)
    }

    @Test
    fun `a percent that is part of a bigger term is only a hundredth`() {
        // Brackets round the percent, or anything worked into it, make it a number like any other.
        assertEquals(200.1, value("200+(10%)"), 1e-12)
        assertEquals(200.2, value("200+10%*2"), 1e-12)
        assertEquals(200.2, value("200+2*10%"), 1e-12)
        assertEquals(200.2, value("200+2(10%)"), 1e-12)
        assertEquals(200.01, value("200+10%^2"), 1e-12)
        assertEquals(200.5, value("200+sin(30)%*100"), 1e-12)
        // The percent belongs to the sine, not its angle: a hundredth of sin 30°, not sin 0.3°.
        assertEquals(0.005, value("sin(30)%"), 1e-12)
    }

    @Test
    fun `the hundredth rule reads every percent as a hundredth`() {
        val strict = { expression: String -> Evaluator.evaluate(expression, percent = PercentMode.Hundredth) }
        assertEquals(200.1, strict("200+10%"), 1e-12)
        assertEquals(199.9, strict("200-10%"), 1e-12)
        assertEquals(20.0, strict("200*10%"), 1e-12)
        assertEquals(105.0, strict("100*(1+5%)"), 1e-12)
    }

    @Test
    fun `sums are worked out in decimal, so they come out as written`() {
        assertEquals("0", Numbers.format(value("0.1+0.2-0.3")))
        assertEquals("0.3", Numbers.format(value("0.1+0.2")))
        assertEquals("1E-13", Numbers.format(value("1.0000000000001-1")))
        assertEquals("0.01", Numbers.format(value("0.1^2")))
        assertEquals("1", Numbers.format(value("1/3*3")))
        assertEquals("4", Numbers.format(value("sqrt(16)")))
        assertEquals("2", Numbers.format(value("sqrt(2)^2")))
        // A whole power of a decimal is exact too; a fractional one is a close Double.
        assertEquals("1.21", Numbers.format(value("1.1^2")))
        assertEquals("2", Numbers.format(value("8^(1/3)")))
    }

    @Test
    fun `whole quarter turns give exact answers`() {
        for ((sum, answer) in listOf(
            "sin(180)" to "0", "sin(360)" to "0", "cos(90)" to "0", "cos(270)" to "0", "cos(-90)" to "0",
            "tan(180)" to "0", "sin(90)" to "1", "sin(270)" to "-1", "cos(180)" to "-1", "sin(-90)" to "-1",
            "sin(30)" to "0.5", "cos(60)" to "0.5", "tan(45)" to "1", "sin(450)" to "1",
        )) assertEquals(sum, answer, Numbers.format(value(sum)))
        for ((sum, answer) in listOf("sin(π)" to "0", "cos(π/2)" to "0", "tan(π)" to "0", "sin(3π/2)" to "-1", "cos(2π)" to "1")) {
            assertEquals("$sum rad", answer, Numbers.format(value(sum, AngleUnit.Radians)))
        }
        // π/2 typed out to a Double's 16 digits is still a right angle.
        assertEquals(Problem.TanUndefined, problem("tan(1.5707963267948966)", AngleUnit.Radians))
        // A huge angle in degrees is brought within one turn exactly first: 1E20 is 280 more than
        // a whole number of turns.
        assertEquals(Numbers.format(value("sin(280)")), Numbers.format(value("sin(1E20)")))
    }

    @Test
    fun `huge and deep sums answer quickly or say why`() {
        // Thousands of brackets or signs can't crash the app.
        assertEquals(Problem.TooDeep, problem("(".repeat(3000) + "1" + ")".repeat(3000)))
        assertEquals(Problem.TooDeep, problem("-".repeat(5000) + "1"))
        assertEquals(42.0, value("(".repeat(100) + "42" + ")".repeat(100)), 0.0)
        // A logarithm of a number too big for a Double is still a perfectly good answer.
        assertEquals(500.0, value("log(1" + "0".repeat(500) + ")"), 1e-9)
        assertEquals(-300.0, value("log(1E-300)"), 1e-9)
        assertEquals(Math.log(10.0) * 500, value("ln(1" + "0".repeat(500) + ")"), 1e-9)
        // An enormous angle in degrees is brought within a turn instantly: 10^n is 280 past a
        // whole number of turns for every n of 3 or more.
        assertEquals(value("sin(280)"), value("sin(1E999999)"), 0.0)
        assertEquals(value("cos(80)"), value("cos(-1E99999999)"), 0.0)
    }

    @Test
    fun `logarithms close to 1 keep their digits`() {
        assertEquals("1E-13", Numbers.format(value("ln(1.0000000000001)")))
        assertEquals("-1E-13", Numbers.format(value("ln(0.9999999999999)")))
        assertEquals("4.342944819E-14", Numbers.format(value("log(1.0000000000001)")))
        // Exact powers of ten still come out whole.
        assertEquals("3", Numbers.format(value("log(1000)")))
        assertEquals("-2", Numbers.format(value("log(0.01)")))
        assertEquals("1", Numbers.format(value("ln(e)")))
    }
}
