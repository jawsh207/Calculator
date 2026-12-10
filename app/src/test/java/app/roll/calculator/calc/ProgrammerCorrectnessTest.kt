package app.roll.calculator.calc

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * Checks the programmer's answers against the machine's own whole-number operators: every result is
 * compared with what this computer's `+`, `*`, `&`, `<<` and `/` give for the same pair of numbers,
 * so sixty-four-bit wrapping is checked rather than assumed. The numbers include both ends of the
 * sixty-four bits and a fixed-seed run of random ones, so a failure can be looked at again.
 */
class ProgrammerCorrectnessTest {

    private val random = Random(20261206)

    /** Numbers to try every base and operator on, including both ends of sixty-four bits. */
    private val numbers = listOf(
        0L, 1L, -1L, 2L, 7L, 10L, 255L, 256L, -256L, 4096L,
        Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE - 1, Long.MIN_VALUE + 1,
    ) + List(40) { random.nextLong() }

    /** [sum] worked out with its numbers written in [base]. */
    private fun value(sum: String, base: Base = Base.Dec) = Programmer.evaluate(sum, base)

    @Test
    fun `every answer is written in every base and read back as the same number`() {
        for (base in Base.entries) {
            for (number in numbers) {
                val written = Programmer.format(number, base)
                assertEquals("$written in ${base.name}", number, value(written, base))
            }
        }
    }

    @Test
    fun `switching base keeps the number`() {
        for (from in Base.entries) for (to in Base.entries) {
            for (number in numbers) {
                val sum = Programmer.rebase(Programmer.format(number, from), from, to)
                assertEquals("$number from ${from.name} to ${to.name}", number, value(sum, to))
            }
        }
    }

    @Test
    fun `the everyday operators match the machine's own`() {
        for (a in numbers) for (b in numbers) {
            assertEquals("$a+$b", a + b, value("$a+$b"))
            assertEquals("$a-$b", a - b, value("$a-$b"))
            assertEquals("$a*$b", a * b, value("$a*$b"))
            assertEquals("$a&$b", a and b, value("$a&$b"))
            assertEquals("$a|$b", a or b, value("$a|$b"))
            assertEquals("$a xor $b", a xor b, value("$a xor $b"))
            if (b != 0L) assertEquals("$a/$b", a / b, value("$a/$b"))
        }
    }

    @Test
    fun `shifts match the machine's within the width and move every bit out past it`() {
        for (a in numbers) for (shift in listOf(0, 1, 3, 63)) {
            assertEquals("$a<<$shift", a shl shift, value("$a<<$shift"))
            assertEquals("$a>>$shift", a shr shift, value("$a>>$shift"))
        }
        for (a in numbers) for (shift in listOf(64, 65, 130)) {
            assertEquals("$a<<$shift", 0L, value("$a<<$shift"))
            assertEquals("$a>>$shift", if (a < 0) -1L else 0L, value("$a>>$shift"))
        }
    }

    @Test
    fun `not flips every one of the sixty four bits`() {
        for (a in numbers) assertEquals("~$a", a.inv(), value("~$a"))
        assertEquals(-1L, value("~0"))
        assertEquals(0L, value("~FFFFFFFFFFFFFFFF", Base.Hex))
    }

    @Test
    fun `the operators bind in the order C binds them`() {
        // Each expected value is written with brackets saying which pairing is meant, and worked
        // out with the machine's own operators rather than by reading the sum.
        assertEquals(1L + 2 * 3L, value("1+2*3"))
        assertEquals(2L * 3 and 4L, value("2*3&4"))
        assertEquals(5L or (1L and 3L), value("5|1&3"))
        // In C, and here, + binds tighter than a shift: 1<<2+1 is 1<<3, which is 8.
        assertEquals(1L shl (2 + 1), value("1<<2+1"))
        assertEquals((1L + 2) shl 3, value("1+2<<3"))
        // The multiplication is done first, so 16>>1*2 is 16>>2, which is 4.
        assertEquals(16L shr (1 * 2), value("16>>1*2"))
        assertEquals(7L xor (3L and 1L), value("7 xor 3&1"))
        assertEquals((1L + 2) or 4L, value("1+2|4"))
        assertEquals(0L, value("~-1"))
        assertEquals(0xFFL and 0x0FL or 0xF0L, value("FF&0F|F0", Base.Hex))
        assertEquals(-1L shl 1, value("-1<<1"))
        assertEquals(-1L shr 1, value("-1>>1"))
    }

    @Test
    fun `the same number written in any base starts a sum`() {
        // A sum that mixes the base's digits with the operators keeps working at the ends of the
        // range, rather than overflowing while it is being read.
        assertEquals(Long.MIN_VALUE, value("-8000000000000000", Base.Hex))
        assertEquals(Long.MAX_VALUE, value("7FFFFFFFFFFFFFFF", Base.Hex))
        assertEquals(Long.MIN_VALUE, value("-1" + "0".repeat(63), Base.Bin))
        assertEquals(-1L, value("-1", Base.Hex))
        assertEquals(0L, value("0", Base.Oct))
    }
}
