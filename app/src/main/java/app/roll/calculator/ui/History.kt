package app.roll.calculator.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * A finished sum that has been kept: what was typed, what it came to, the pad that made it, and
 * the [setting] it was read in — the base for a programmer sum (so FF+1 comes back as hex), or
 * DEG or RAD for a sum with sin, cos or tan in it (so it comes back with the same answer) — or
 * empty when nothing else changes the answer.
 */
data class Memory(val sum: String, val answer: String, val layout: String = "", val setting: String = "")

/** Where a finished sum is kept, so a pad needn't know about screens or storage. */
fun interface SumKeeper {
    fun keep(sum: String, answer: String)
}

/**
 * The sums worked out so far, newest first, held in the app's own preferences so they are still
 * there when it is opened again. The search bar is the whole of the history screen, so there are
 * no dates, pictures or database to keep in step: a hundred sums is more than anyone scrolls and
 * small enough to load in one go.
 */
class HistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("history", Context.MODE_PRIVATE)

    /** The kept sums, newest first. */
    var entries by mutableStateOf(read())
        private set

    /** Whether new sums are kept at all; turning it off forgets the ones already here. */
    var keep by mutableStateOf(prefs.getBoolean(KEEP, true))
        private set

    /**
     * Keeps [sum] and [answer] from the pad called [layout], read in [setting] (see [Memory]),
     * newest first and never twice.
     */
    fun record(sum: String, answer: String, layout: String, setting: String = "") {
        if (!keep) return
        val memory = Memory(sum, answer, layout, setting)
        entries = (listOf(memory) + entries.filterNot { it == memory }).take(LIMIT)
        write()
    }

    /** Forgets every kept sum. */
    fun clear() {
        entries = emptyList()
        write()
    }

    /**
     * Turns keeping on or off. Turning it off forgets what is already kept rather than leaving old
     * sums behind, which is what turning it off is asking for.
     */
    fun keepSums(value: Boolean) {
        keep = value
        prefs.edit().putBoolean(KEEP, value).apply()
        if (!value) clear()
    }

    /** The sums written down, or none when nothing has been kept. */
    private fun read(): List<Memory> = decode(prefs.getString(SUMS, "").orEmpty())

    /** Writes every kept sum down, newest first. */
    private fun write() {
        prefs.edit().putString(SUMS, encode(entries)).apply()
    }

    internal companion object {
        /** [entries] as one piece of text: a line each, its parts split by [SEPARATOR]. */
        fun encode(entries: List<Memory>): String =
            entries.joinToString("\n") { listOf(it.sum, it.answer, it.layout, it.setting).joinToString(SEPARATOR) }

        /**
         * The sums in [text], written by [encode]. Sums kept before the setting was kept have
         * three parts and come back without one; a line that's neither is skipped.
         */
        fun decode(text: String): List<Memory> = text
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split(SEPARATOR)
                when (parts.size) {
                    3 -> Memory(parts[0], parts[1], parts[2])
                    4 -> Memory(parts[0], parts[1], parts[2], parts[3])
                    else -> null
                }
            }
            .toList()

        /** How many sums are kept. */
        private const val LIMIT = 100
        private const val KEEP = "keep"
        private const val SUMS = "sums"

        /** A character no sum can hold, so the parts of a line can't run together. */
        private const val SEPARATOR = "\u001F"
    }
}
