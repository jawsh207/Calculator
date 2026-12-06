package app.roll.calculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.roll.calculator.R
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
        Text(
            text = stringResource(if (entries.isEmpty()) R.string.history_empty else R.string.history_no_match),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.fillMaxSize().padding(24.dp),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(shown) { memory -> HistoryRow(memory, onPick) }
    }
}

/** One kept sum: the sum above, its answer below, the whole row opening it again when tapped. */
@Composable
private fun HistoryRow(memory: Memory, onPick: (Memory) -> Unit) {
    Surface(
        onClick = { onPick(memory) },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(
                text = pretty(memory.sum),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = memory.answer,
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
