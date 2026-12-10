package app.roll.calculator.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** The programmer pad's arithmetic: its order of operations, its bases, and what it refuses. */
class ProgrammerTest {

    @Test
    fun `the everyday order of operations holds`() {
        assertEquals(7L, Programmer.evaluate("1+2*3", Base.Dec))
        assertEquals(9L, Programmer.evaluate("(1+2)*3", Base.Dec))
        assertEquals(-5L, Programmer.evaluate("2-3-4", Base.Dec))
        assertEquals(3L, Programmer.evaluate("7/2", Base.Dec))
    }

    @Test
    fun `bitwise operators bind the way C binds them`() {
        assertEquals(3L, Programmer.evaluate("1+2&3", Base.Dec))
        assertEquals(3L, Programmer.evaluate("1|2&3", Base.Dec))
        assertEquals(4L, Programmer.evaluate("1<<2&5", Base.Dec))
        assertEquals(16L, Programmer.evaluate("1<<4", Base.Dec))
        assertEquals(16L, Programmer.evaluate("256>>4", Base.Dec))
        assertEquals(6L, Programmer.evaluate("12 xor 10", Base.Dec))
        assertEquals(-1L, Programmer.evaluate("~0", Base.Dec))
        assertEquals(3L, Programmer.evaluate("1|1<<1", Base.Dec))
    }

    @Test
    fun `numbers are read in the base being typed`() {
        assertEquals(255L, Programmer.evaluate("FF", Base.Hex))
        assertEquals(256L, Programmer.evaluate("FF+1", Base.Hex))
        assertEquals(511L, Programmer.evaluate("777", Base.Oct))
        assertEquals(10L, Programmer.evaluate("1010", Base.Bin))
        assertEquals(15L, Programmer.evaluate("f", Base.Hex))
    }

    @Test
    fun `answers are written in the base asked for`() {
        assertEquals("FF", Programmer.format(255, Base.Hex))
        assertEquals("377", Programmer.format(255, Base.Oct))
        assertEquals("1010", Programmer.format(10, Base.Bin))
        // Hex, octal and binary show all 64 bits of a negative number; decimal is signed.
        assertEquals("FFFFFFFFFFFFFFFF", Programmer.format(-1, Base.Hex))
        assertEquals("1777777777777777777777", Programmer.format(-1, Base.Oct))
        assertEquals("1".repeat(64), Programmer.format(-1, Base.Bin))
        assertEquals("-1", Programmer.format(-1, Base.Dec))
        assertEquals("0", Programmer.format(0, Base.Bin))
    }

    @Test
    fun `switching base rewrites the numbers and leaves the operators alone`() {
        assertEquals("255+1", Programmer.rebase("FF+1", Base.Hex, Base.Dec))
        assertEquals("FF+1", Programmer.rebase("255+1", Base.Dec, Base.Hex))
        assertEquals("2<<1", Programmer.rebase("10<<1", Base.Bin, Base.Dec))
        assertEquals("12 xor 10", Programmer.rebase("12 xor 10", Base.Dec, Base.Dec))
    }

    @Test
    fun `sixty four bits wrap round rather than refusing`() {
        assertEquals(-1L, Programmer.evaluate("FFFFFFFFFFFFFFFF", Base.Hex))
        assertEquals(0L, Programmer.evaluate("FFFFFFFFFFFFFFFF+1", Base.Hex))
    }

    @Test
    fun `sums that can't be worked out say why`() {
        assertEquals(
            Problem.NothingTyped,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("", Base.Dec) }.problem,
        )
        assertEquals(
            Problem.Unfinished,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("2+", Base.Dec) }.problem,
        )
        assertEquals(
            Problem.LeftOver,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("2)", Base.Dec) }.problem,
        )
        assertEquals(
            Problem.BracketOpen,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("(2+3", Base.Dec) }.problem,
        )
        assertEquals(
            Problem.DivideByZero,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("1/0", Base.Dec) }.problem,
        )
        assertEquals(
            Problem.UnknownFunction,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("sin(3)", Base.Dec) }.problem,
        )
        assertEquals(
            Problem.UnknownSymbol,
            assertThrows(CalculationException::class.java) { Programmer.evaluate("2$3", Base.Dec) }.problem,
        )
    }

    @Test
    fun `a bracket written straight after a value multiplies it`() {
        assertEquals(6L, Programmer.evaluate("2(3)", Base.Dec))
        assertEquals(10L, Programmer.evaluate("(2+3)2", Base.Dec))
        assertEquals(0x1EL, Programmer.evaluate("F(1+1)", Base.Hex))
    }

    @Test
    fun `answers are grouped for reading`() {
        assertEquals("FFFF FFFF FFFF FFFF", Programmer.grouped("FFFFFFFFFFFFFFFF", Base.Hex))
        assertEquals("1 0000", Programmer.grouped("10000", Base.Bin))
        assertEquals("1 777", Programmer.grouped("1777", Base.Oct))
        assertEquals("-1,234,567", Programmer.grouped("-1234567", Base.Dec))
        assertEquals("FF", Programmer.grouped("FF", Base.Hex))
    }

    @Test
    fun `a shift of the whole width moves every bit out`() {
        assertEquals(0L, Programmer.evaluate("1<<64", Base.Dec))
        assertEquals(0L, Programmer.evaluate("1<<100", Base.Dec))
        assertEquals(0L, Programmer.evaluate("8>>64", Base.Dec))
        // A right shift keeps the sign, so a negative number ends as all ones.
        assertEquals(-1L, Programmer.evaluate("-8>>64", Base.Dec))
        assertEquals(-4L, Programmer.evaluate("-8>>1", Base.Dec))
        // A negative count shifts the other way.
        assertEquals(4L, Programmer.evaluate("1<<-2*-1", Base.Dec))
        assertEquals(2L, Programmer.evaluate("8<<(0-2)", Base.Dec))
    }

    @Test
    fun `thousands of brackets or signs say so rather than crash`() {
        val deep = assertThrows(CalculationException::class.java) {
            Programmer.evaluate("(".repeat(3000) + "1" + ")".repeat(3000), Base.Dec)
        }
        assertEquals(Problem.TooDeep, deep.problem)
        assertEquals(-1L, Programmer.evaluate("~".repeat(100) + "~0", Base.Dec))
    }
}
