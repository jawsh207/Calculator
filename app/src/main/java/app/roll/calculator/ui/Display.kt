package app.roll.calculator.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.roll.calculator.R
import app.roll.calculator.calc.AngleUnit
import app.roll.calculator.calc.Problem
import app.roll.calculator.calc.pretty

/**
 * The display: the sum as typed across the top, the answer to it in the largest type that fits
 * (both with thousands grouped and the signs people write),
 * and a sentence underneath when the sum can't be worked out. With [showAngles] (the scientific
 * keypad), a chip switches between degrees and radians, since its trigonometry keys change answer
 * with the unit.
 */
@Composable
fun Display(state: CalculatorState, showAngles: Boolean, modifier: Modifier = Modifier) {
    // Read once here: semantics {} isn't composable, so the words come from a composable read.
    val angleSwitch = stringResource(R.string.angle_switch)
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (showAngles) {
                FilterChip(
                    selected = true,
                    onClick = state::toggleAngles,
                    label = {
                        Text(
                            stringResource(
                                if (state.angles == AngleUnit.Degrees) {
                                    R.string.angle_degrees_short
                                } else {
                                    R.string.angle_radians_short
                                }
                            )
                        )
                    },
                    // Read out as what it does, not just as "DEG".
                    modifier = Modifier.semantics { contentDescription = angleSwitch },
                )
            }
        }
        Text(
            text = pretty(state.expression),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp),
        )
        // Grouped and with a proper minus sign, like the sum above it.
        val answer = pretty(state.result)
        // The answer shrinks as it gets longer, so a dozen digits stay on one line.
        val answerStyle = when {
            answer.length <= 9 -> MaterialTheme.typography.displayMedium
            answer.length <= 13 -> MaterialTheme.typography.displaySmall
            else -> MaterialTheme.typography.headlineMedium
        }
        Text(
            text = answer,
            style = answerStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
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
    }
}

/** The sentence shown under the answer for [this] reason. */
@StringRes
fun Problem.sentence(): Int = when (this) {
    Problem.NothingTyped -> R.string.problem_nothing_typed
    Problem.Unfinished -> R.string.problem_unfinished
    Problem.LeftOver -> R.string.problem_left_over
    Problem.NumberMissing -> R.string.problem_number_missing
    Problem.BracketOpen -> R.string.problem_bracket_open
    Problem.DivideByZero -> R.string.problem_divide_by_zero
    Problem.LogNeedsPositive -> R.string.problem_log_needs_positive
    Problem.RootNeedsPositive -> R.string.problem_root_needs_positive
    Problem.TanUndefined -> R.string.problem_tan_undefined
    Problem.NoAnswer -> R.string.problem_no_answer
    Problem.UnknownFunction -> R.string.problem_unknown_function
    Problem.UnknownSymbol -> R.string.problem_unknown_symbol
    Problem.TooDeep -> R.string.problem_too_deep
}
