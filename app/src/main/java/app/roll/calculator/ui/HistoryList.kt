package app.roll.calculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.roll.calculator.R
import app.roll.calculator.calc.Base
import app.roll.calculator.calc.Programmer
import app.roll.calculator.calc.pretty

/**
 * The history, as the search bar shows it: every kept sum newest first while the bar is empty, and
 * only the ones [query] turns up in once something is typed. Tapping a sum puts it back on the pad
 * that worked it out.
 */
@Composable
fun HistoryList(
    entries: List<Memory>,
    query: String,
    onPick: (Memory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = remember(entries, query) {
        if (query.isBlank()) entries else entries.filter { it.matches(query) }
    }
    if (shown.isEmpty()) {
        val none = entries.isEmpty()
        EmptyState(
            icon = if (none) Icons.Rounded.History else Icons.Rounded.SearchOff,
            title = stringResource(if (none) R.string.history_empty_title else R.string.history_no_match_title),
            body = stringResource(if (none) R.string.history_empty else R.string.history_no_match),
            modifier = modifier.fillMaxSize(),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(SEGMENT_GAP),
    ) {
        itemsIndexed(shown) { index, memory -> HistoryRow(memory, segmentShape(index, shown.size), onPick) }
    }
}

/**
 * One kept sum, as a row of a grouped list in [shape]: the sum above, its answer below, the whole
 * row opening it again when tapped.
 */
@Composable
private fun HistoryRow(memory: Memory, shape: Shape, onPick: (Memory) -> Unit) {
    Surface(
        onClick = { onPick(memory) },
        color = MaterialTheme.colorScheme.surfaceBright,
        shape = shape,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(
                // A programmer sum keeps its digits together: binary isn't grouped in thousands.
                text = if (memory.layout == Layout.Programmer.name) drawn(memory.sum) else pretty(memory.sum),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                // Grouped like the display, except a programmer answer, whose digits stay together.
                text = if (memory.layout == Layout.Programmer.name) {
                    // In the base it was worked out in, grouped as the programmer display groups it.
                    Base.entries.firstOrNull { it.name == memory.setting }
                        ?.let { base -> drawn(Programmer.grouped(memory.answer, base)) } ?: memory.answer
                } else {
                    pretty(memory.answer)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** True when [query] turns up in this sum or its answer, ignoring capitals. */
private fun Memory.matches(query: String): Boolean =
    sum.contains(query, ignoreCase = true) ||
        answer.contains(query, ignoreCase = true) ||
        pretty(sum).contains(query, ignoreCase = true)
