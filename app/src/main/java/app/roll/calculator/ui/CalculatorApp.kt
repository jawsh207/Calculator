package app.roll.calculator.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.roll.calculator.R

/**
 * The whole app: the display above the keypad, and the bottom bar, as in Gallery and Contacts,
 * switching between the basic and the scientific keypad. On a tablet, or a phone on its side,
 * there is room for the display and the keypad side by side instead of one above the other, and
 * the display gets the extra width to show a long sum.
 *
 * Both the chosen keypad and the sum are kept with [rememberSaveable], so turning the phone
 * neither loses the sum nor moves the pad.
 */
@Composable
fun CalculatorApp() {
    var layout by rememberSaveable { mutableStateOf(Layout.Basic) }
    val state = rememberSaveable(saver = CalculatorState.Saver) { CalculatorState() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Material's medium breakpoint: wide enough for two panes rather than one above the other.
        val twoPanes = maxWidth > 600.dp
        Scaffold(
            bottomBar = {
                // As in Gallery: Material 3's short navigation bar, handling the gesture-bar inset
                // itself.
                ShortNavigationBar(
                    windowInsets = ShortNavigationBarDefaults.windowInsets.union(WindowInsets.ime),
                ) {
                    for (entry in Layout.entries) {
                        val chosen = layout == entry
                        ShortNavigationBarItem(
                            selected = chosen,
                            onClick = { layout = entry },
                            icon = { Icon(entry.icon(chosen), contentDescription = null) },
                            label = { Text(stringResource(entry.label)) },
                        )
                    }
                }
            },
        ) { inset ->
            val content = Modifier.fillMaxSize().padding(inset)
            val showAngles = layout == Layout.Scientific
            if (twoPanes) {
                Row(content) {
                    Display(state, showAngles, Modifier.weight(1f).fillMaxHeight())
                    Keypad(layout, state, Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(content) {
                    Display(state, showAngles, Modifier.weight(1f).fillMaxWidth())
                    // The pad gets the larger share, since that's what the thumb works in.
                    Keypad(layout, state, Modifier.weight(1.5f).fillMaxWidth())
                }
            }
        }
    }
}

/** The icon for [this] keypad: filled when it's the one on screen, outlined otherwise. */
private fun Layout.icon(chosen: Boolean): ImageVector = when (this) {
    Layout.Basic -> if (chosen) Icons.Filled.Calculate else Icons.Outlined.Calculate
    Layout.Scientific -> if (chosen) Icons.Filled.Functions else Icons.Outlined.Functions
}
