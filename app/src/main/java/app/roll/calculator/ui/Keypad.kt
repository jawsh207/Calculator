package app.roll.calculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.roll.calculator.R
import app.roll.calculator.calc.Base

/**
 * The keypad for [layout], filling [modifier]: one [Row] per row of keys, every key sharing its
 * row's height and taking as many columns as its [CalcKey.span] asks for. Rows share the height
 * evenly, so the pad fits whatever room the display leaves it. [activeBase] is the base the
 * programmer pad is typing in, so its four base keys can show which one is chosen; the other pads
 * pass null.
 */
@Composable
fun Keypad(
    layout: Layout,
    activeBase: Base?,
    onPress: (CalcKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = remember(layout) { keypadRows(layout) }
    Column(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (row in rows) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (key in row) {
                    KeyButton(
                        key = key,
                        chosen = key.base != null && key.base == activeBase,
                        // A digit the chosen base doesn't have (8 in binary, A in decimal) is
                        // greyed out and can't be pressed, rather than looking like it works.
                        usable = key.kind != KeyKind.Digit || activeBase == null ||
                            key.typed.uppercase() in activeBase.digits,
                        onClick = { onPress(key) },
                        modifier = Modifier.weight(key.span.toFloat()).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/**
 * One key. Its colour says what it does, from the wallpaper's own palette: the digits are a
 * bright surface, the operators a primary container, the functions a secondary one, "=" the
 * primary colour, and Clear the error container so it reads as the one that undoes things. A base
 * key on the programmer pad goes solid in the primary colour while that base is the chosen one,
 * and a digit that isn't [usable] in it is greyed out and can't be pressed.
 */
@Composable
private fun KeyButton(
    key: CalcKey,
    chosen: Boolean,
    usable: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val container = when (key.kind) {
        KeyKind.Equals -> colors.primary
        KeyKind.Base -> if (chosen) colors.primary else colors.tertiaryContainer
        KeyKind.Operator -> colors.primaryContainer
        KeyKind.Function -> colors.secondaryContainer
        KeyKind.Clear -> colors.errorContainer
        KeyKind.Delete -> colors.surfaceContainerHighest
        KeyKind.Digit -> colors.surfaceBright
    }
    val content = when (key.kind) {
        KeyKind.Equals -> colors.onPrimary
        KeyKind.Base -> if (chosen) colors.onPrimary else colors.onTertiaryContainer
        KeyKind.Operator -> colors.onPrimaryContainer
        KeyKind.Function -> colors.onSecondaryContainer
        KeyKind.Clear -> colors.onErrorContainer
        KeyKind.Delete -> colors.onSurfaceVariant
        KeyKind.Digit -> colors.onSurface
    }
    // "AC" and "⌫" are symbols; a screen reader should say what they do instead.
    val spoken = when (key.kind) {
        KeyKind.Clear -> stringResource(R.string.key_clear)
        KeyKind.Delete -> stringResource(R.string.key_delete)
        KeyKind.Base -> stringResource(R.string.key_base, key.label)
        else -> key.label
    }
    Surface(
        onClick = onClick,
        enabled = usable,
        modifier = modifier.semantics { contentDescription = spoken },
        shape = RoundedCornerShape(24.dp),
        // Material's look for something that can't be used: a faint container, faded content.
        color = if (usable) container else colors.onSurface.copy(alpha = 0.06f),
        contentColor = if (usable) content else colors.onSurface.copy(alpha = 0.38f),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = key.label,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
        }
    }
}
