package app.roll.calculator.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import app.roll.calculator.calc.AngleUnit
import app.roll.calculator.calc.Base
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What survives turning the phone or the app being closed: both pads' state through their
 * [Saver]s, mid-sum and just after "=", and the history as it's written down and read back.
 */
class SavingTest {

    /** [state] saved by [saver] and restored, as rotation does. */
    private fun <T> roundTrip(saver: Saver<T, Any>, state: T): T {
        val saved = with(saver) { SaverScope { true }.save(state) }!!
        return saver.restore(saved)!!
    }

    private fun CalculatorState.tap(layout: Layout, vararg labels: String) =
        apply { for (label in labels) press(keypadRows(layout).flatten().first { it.label == label }) }

    private fun ProgrammerState.tap(vararg labels: String) =
        apply { for (label in labels) press(keypadRows(Layout.Programmer).flatten().first { it.label == label }) }

    @Test
    fun `a sum part-way through comes back as it was`() {
        val before = CalculatorState().tap(Layout.Scientific, "sin", "3", "0", ")", "+")
        before.toggleAngles()
        val after = roundTrip(CalculatorState.Saver, before)
        assertEquals(before.expression, after.expression)
        assertEquals(before.result, after.result)
        assertEquals(AngleUnit.Radians, after.angles)
        assertEquals(before.tap(Layout.Scientific, "1").result, after.tap(Layout.Scientific, "1").result)
    }

    @Test
    fun `an answer carried on keeps every digit through a rotation`() {
        val before = CalculatorState().tap(Layout.Basic, "1", "÷", "3", "=")
        val after = roundTrip(CalculatorState.Saver, before)
        // Still just answered, so × carries it on, unrounded.
        assertEquals("1", after.tap(Layout.Basic, "×", "3", "=").result)
        val carrying = roundTrip(CalculatorState.Saver, CalculatorState().tap(Layout.Basic, "2", "÷", "3", "=", "−"))
        assertEquals("0", carrying.tap(Layout.Basic, "2", "÷", "3", "=").result)
    }

    @Test
    fun `the programmer pad keeps its sum and its base`() {
        val before = ProgrammerState().tap("HEX", "F", "F", "AND", "0", "F")
        val after = roundTrip(ProgrammerState.Saver, before)
        assertEquals(Base.Hex, after.base)
        assertEquals("FF&0F", after.expression)
        assertEquals(15L, after.value)
    }

    @Test
    fun `a save from an older version of the app still restores`() {
        // Five parts, from before the unrounded answer was kept.
        val old = CalculatorState.Saver.restore(listOf("2+3", "5", "", "Degrees", "true"))!!
        assertEquals("5", old.result)
        assertEquals("8", old.tap(Layout.Basic, "+", "3", "=").result)
    }

    @Test
    fun `history is written down and read back whole`() {
        val kept = listOf(
            Memory("10+10", "100", "Programmer", "Bin"),
            Memory("sin(1)", "0.841470984808", "Scientific", "Radians"),
            Memory("2+2", "4", "Basic"),
        )
        assertEquals(kept, HistoryStore.decode(HistoryStore.encode(kept)))
        // History kept before the setting was, three parts a line, still reads.
        assertEquals(listOf(Memory("2*3", "6", "Basic")), HistoryStore.decode("2*3\u001F6\u001FBasic"))
        assertEquals(emptyList<Memory>(), HistoryStore.decode(""))
    }

    @Test
    fun `a recalled sum comes back in the base or unit it was worked out in`() {
        val pad = ProgrammerState().tap("DEC")
        pad.load("10+10", Base.Bin)
        assertEquals(Base.Bin, pad.base)
        assertEquals(4L, pad.value)
        val sums = CalculatorState()
        sums.load("sin(90)", AngleUnit.Radians)
        assertEquals(AngleUnit.Radians, sums.angles)
        assertEquals("0.893996663601", sums.result)
    }

    @Test
    fun `switching DEG or RAD after equals changes the answer that carries on`() {
        val pad = CalculatorState().tap(Layout.Scientific, "sin", "9", "0", ")", "=")
        assertEquals("1", pad.result)
        pad.toggleAngles()
        assertEquals("0.893996663601", pad.result)
        assertEquals("0.893996663601", pad.tap(Layout.Scientific, "+", "0", "=").result)
    }
}
