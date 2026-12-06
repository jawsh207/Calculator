package app.roll.calculator.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.random.Random

/**
 * Checks the answers themselves against the same sum worked out a second, independent way: sums of
 * products are compared with the products added up here, powers with [Double.pow] folded from the
 * right, and the functions with the same [Math] calls. The random sums come from a fixed seed, so a
 * failure can be looked at again.
 */
class ArithmeticCorrectnessTest {

    private val random = Random(20261206)

    /** [sum] worked out the way the pad types it. */
    private fun value(sum: String, angles: AngleUnit = AngleUnit.Degrees) = Evaluator.evaluate(sum, angles)

    /** The reason [sum] can't be worked out. */
    private fun problem(sum: String, angles: AngleUnit = AngleUnit.Degrees): Problem =
        assertThrows(CalculationException::class.java) { value(sum, angles) }.problem

    @Test
    fun `sums of products match the products added up here`() {
        repeat(200) {
            val a = random.nextInt(-50, 50)
            val b = random.nextInt(-20, 20)
            val c = random.nextInt(-20, 20)
            val d = random.nextInt(-20, 20)
            val e = random.nextInt(1, 20) * (if (random.nextBoolean()) 1 else -1)
            val f = random.nextInt(-50, 50)
            val sum = "$a+$b*$c-$d/$e+$f"
            // a + b*c - d/e + f, worked out a term at a time rather than by reading the sum.
            val expected = a + (b * c).toDouble() - (d.toDouble() / e) + f
            assertEquals(sum, expected, value(sum), abs(expected) * 1e-12 + 1e-12)
        }
    }

    @Test
    fun `powers are worked out from the right, as the same fold does`() {
        repeat(100) {
            val base = random.nextInt(2, 10)
            val second = random.nextInt(1, 4)
            val third = random.nextInt(1, 4)
            val expected = base.toDouble().pow(second.toDouble().pow(third))
            val sum = "$base^$second^$third"
            assertEquals(sum, expected, value(sum), abs(expected) * 1e-12)
        }
    }

    @Test
    fun `operators of one strength are worked left to right`() {
        assertEquals(5.0, value("100/10/2"), 1e-12)
        assertEquals(3.0, value("10-3-4"), 1e-12)
        assertEquals(24.0, value("2*3*4"), 1e-12)
        assertEquals(100.0, value("1000/10/1"), 1e-12)
        repeat(100) {
            var running = random.nextInt(1, 100).toDouble()
            var sum = running.toInt().toString()
            repeat(3) {
                val next = random.nextInt(1, 20)
                if (random.nextBoolean()) {
                    running /= next
                    sum += "/$next"
                } else {
                    running *= next
                    sum += "*$next"
                }
            }
            assertEquals(sum, running, value(sum), abs(running) * 1e-12)
        }
    }

    @Test
    fun `brackets group exactly as they do here`() {
        repeat(100) {
            val a = random.nextInt(-20, 20)
            val b = random.nextInt(-20, 20)
            val c = random.nextInt(-20, 20)
            val d = random.nextInt(-20, 20)
            val sum = "($a+($b*($c-$d)))"
            assertEquals(sum, (a + (b * (c - d))).toDouble(), value(sum), 1e-12)
        }
    }

    @Test
    fun `the functions agree with the same maths called directly`() {
        for (angle in listOf(-720, -270, -90, -45, -30, 0, 30, 45, 60, 89, 91, 135, 180, 270, 360, 999)) {
            val radians = Math.toRadians(angle.toDouble())
            assertEquals("sin($angle)", sin(radians), value("sin($angle)"), 1e-12)
            assertEquals("cos($angle)", cos(radians), value("cos($angle)"), 1e-12)
            // tan has no answer at a right angle, so it is checked away from one.
            if (abs(abs(angle % 180.0) - 90.0) > 1e-9) {
                assertEquals("tan($angle)", tan(radians), value("tan($angle)"), abs(tan(radians)) * 1e-9 + 1e-9)
            }
        }
        for (angle in listOf(0.0, 0.5, 1.0, 1.5707, 2.0, 3.0, -1.0, 90.0)) {
            assertEquals("sin($angle)", sin(angle), value("sin($angle)", AngleUnit.Radians), 1e-12)
            assertEquals("cos($angle)", cos(angle), value("cos($angle)", AngleUnit.Radians), 1e-12)
            val halfTurns = angle / PI - 0.5
            if (abs(halfTurns - round(halfTurns)) > 1e-9) {
                assertEquals("tan($angle)", tan(angle), value("tan($angle)", AngleUnit.Radians), abs(tan(angle)) * 1e-9 + 1e-9)
            }
        }
        for (number in listOf(0.5, 1.0, 2.0, 10.0, 100.0, 12345.678, Math.E)) {
            assertEquals("ln($number)", ln(number), value("ln($number)"), 1e-12)
            assertEquals("log($number)", log10(number), value("log($number)"), 1e-12)
            assertEquals("sqrt($number)", sqrt(number), value("sqrt($number)"), 1e-12)
        }
    }

    @Test
    fun `tan has no answer at a right angle in either unit`() {
        for (angle in listOf(90, 270, -90, 450, 810)) {
            assertEquals("tan($angle)°", Problem.TanUndefined, problem("tan($angle)"))
        }
        for (halfTurns in listOf(1, 3, -1, 5, 11)) {
            val angle = PI * halfTurns / 2
            assertEquals("tan($angle) rad", Problem.TanUndefined, problem("tan($angle)", AngleUnit.Radians))
        }
        // A right angle in degrees is nothing special in radians, and the other way round: 90
        // radians is a perfectly good angle, and 90° is π/2.
        assertEquals(tan(90.0), value("tan(90)", AngleUnit.Radians), abs(tan(90.0)) * 1e-9)
        // The same right angle in radians is refused.
        assertEquals(Problem.TanUndefined, problem("tan(${PI / 2})", AngleUnit.Radians))
    }

    @Test
    fun `a percent is a hundredth and a number beside a bracket multiplies`() {
        assertEquals(0.5, value("50%"), 1e-12)
        assertEquals(0.005, value("50%%"), 1e-12)
        assertEquals(20.0, value("200*10%"), 1e-12)
        assertEquals(105.0, value("100*(1+5%)"), 1e-12)
        assertEquals(6.0, value("2(3)"), 1e-12)
        assertEquals(6.0, value("(2)(3)"), 1e-12)
        assertEquals(2 * PI, value("2π"), 1e-12)
        assertEquals(2 * Math.E, value("2e"), 1e-12)
        assertEquals(1.5, value("3sin(30)"), 1e-12)
        assertEquals(6.0, value("2 3"), 1e-12) // a space doesn't end the sum
    }

    @Test
    fun `every answer the display writes can be read back as the same number`() {
        val answers = listOf(
            0.0, 1.0, -1.0, 0.5, -0.25, 1.0 / 3, 2.0 / 3, 1e12, -1e12, 1e-10,
            123456789.123456, 0.00000015, 999999999999.9999, 1.7976931348623157e308, -7.25,
        )
        for (answer in answers) {
            val written = Numbers.format(answer)
            // Ten digits of a very large answer is as much as the exponent form keeps, so the
            // reading back is compared to within that.
            assertEquals(written, answer, value(written), abs(answer) * 1e-9 + 1e-9)
        }
    }
}
