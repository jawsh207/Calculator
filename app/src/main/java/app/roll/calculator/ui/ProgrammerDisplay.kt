package app.roll.calculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.roll.calculator.calc.Base
import app.roll.calculator.calc.Programmer

/**
 * The programmer display: the sum across the top, the answer in the chosen base in the largest
 * type that fits (grouped for reading, and wrapping onto a few lines when it's a long binary), and
 * a card with the same answer written in all four bases, which is what the pad
 * is for. The base being typed in is picked out in the colour, so it's plain which one the digits
 * belong to.
 */
@Composable
fun ProgrammerDisplay(state: ProgrammerState, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = drawn(state.expression),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().heightIn(min = 28.dp),
        )
        // Grouped for reading (FFFF FFFF, 1,000), with a proper minus sign as the sum has.
        val answer = drawn(Programmer.grouped(state.result, state.base))
        // The answer shrinks as it gets longer; all 64 binary digits wrap onto a few lines at the
        // gaps between groups rather than being cut off.
        val answerStyle = when {
            answer.length <= 9 -> MaterialTheme.typography.displayMedium
            answer.length <= 13 -> MaterialTheme.typography.displaySmall
            answer.length <= 22 -> MaterialTheme.typography.headlineMedium
            answer.length <= 40 -> MaterialTheme.typography.titleLarge
            else -> MaterialTheme.typography.titleMedium
        }
        Text(
            text = answer,
            style = answerStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
        state.problem?.let { problem ->
            Text(
                text = stringResource(problem.sentence()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        Bases(state)
    }
}

/** The answer written in all four bases, with the one being typed in picked out. */
@Composable
private fun Bases(state: ProgrammerState) {
    Surface(
        // A card, so the same surfaceBright and 24dp corners as the other apps' cards.
        color = MaterialTheme.colorScheme.surfaceBright,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (base in Base.entries) {
                val chosen = base == state.base
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = base.name.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (chosen) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.width(52.dp),
                    )
                    val written = drawn(Programmer.grouped(Programmer.format(state.value, base), base))
                    Text(
                        text = written,
                        // A long binary is set smaller and wraps onto a second line at a gap
                        // between groups, so every bit is shown rather than cut off.
                        style = if (written.length > 40) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleSmall,
                        color = if (chosen) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** [text] as the display draws it: the signs people expect in place of the typed ones. */
internal fun drawn(text: String): String = text
    .replace('*', '×')
    .replace('/', '÷')
    .replace('-', '−')
