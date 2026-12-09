package app.roll.calculator.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.roll.calculator.calc.PercentMode

/**
 * The choices on the settings page that change how sums are worked out, held in the app's own
 * preferences so they last between visits. The history's switch lives with the history in
 * [HistoryStore]; this holds the rest.
 */
class Preferences(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /**
     * What a percent added or taken away means. Phone-calculator style ([PercentMode.OfBefore])
     * unless it has been switched off, since that is what most people expect of a % key.
     */
    var percent by mutableStateOf(
        if (prefs.getBoolean(PERCENT_OF_BEFORE, true)) PercentMode.OfBefore else PercentMode.Hundredth
    )
        private set

    /** Chooses [mode] for percents and remembers it. */
    fun choosePercent(mode: PercentMode) {
        percent = mode
        prefs.edit().putBoolean(PERCENT_OF_BEFORE, mode == PercentMode.OfBefore).apply()
    }

    private companion object {
        const val PERCENT_OF_BEFORE = "percent_of_before"
    }
}
