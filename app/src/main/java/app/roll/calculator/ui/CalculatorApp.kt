package app.roll.calculator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.roll.calculator.R

/**
 * The whole app: the search bar, with the settings button inside it, at the top; the display above
 * the keypad; and the bottom bar, as in Gallery and Siphon. The bottom bar switches between three
 * pads — basic, scientific and programmer — and so does a sideways swipe across the display and the
 * keys. The search bar is the history: touching it puts the history on screen in place of the pad,
 * and typing narrows it. Going back while the history is up closes it and returns to the pad that
 * was there before. On a tablet, or a phone on its side, there is room for the display and the
 * keypad side by side instead of one above the other.
 *
 * The chosen pad, both sums and the search are kept with [rememberSaveable], so turning the phone
 * neither loses the sum nor moves the pad.
 */
@Composable
fun CalculatorApp() {
    var layout by rememberSaveable { mutableStateOf(Layout.Basic) }
    var query by rememberSaveable { mutableStateOf("") }
    // True while the search bar is open, when the history has the screen instead of the pad.
    var searching by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }

    val state = rememberSaveable(saver = CalculatorState.Saver) { CalculatorState() }
    val programmer = rememberSaveable(saver = ProgrammerState.Saver) { ProgrammerState() }
    val context = LocalContext.current
    val history = remember(context) { HistoryStore(context) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    // Each pad hands its finished sums to the history, tagged with the pad that worked them out,
    // so a sum from the history opens on the pad that made it.
    SideEffect {
        state.keeper = SumKeeper { sum, answer -> history.record(sum, answer, layout.name) }
        programmer.keeper = SumKeeper { sum, answer -> history.record(sum, answer, Layout.Programmer.name) }
    }

    val browsing = searching || query.isNotEmpty()

    // The history takes the place of the pad, so going back from it is going back to the pad that
    // was on screen before, rather than leaving the app.
    BackHandler(enabled = browsing) {
        query = ""
        searching = false
        focus.clearFocus()
        keyboard?.hide()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Material's medium breakpoint: wide enough for two panes rather than one above the other.
        val twoPanes = maxWidth > 600.dp
        Scaffold(
            topBar = {
                SearchPill(
                    query = query,
                    onQueryChange = { typed ->
                        query = typed
                        searching = true
                    },
                    onFocus = { searching = true },
                    onClear = {
                        query = ""
                        searching = false
                    },
                    onSettings = { settingsOpen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            },
            bottomBar = {
                // As in Gallery: Material 3's short navigation bar, handling the gesture-bar inset
                // itself.
                ShortNavigationBar(
                    windowInsets = ShortNavigationBarDefaults.windowInsets.union(WindowInsets.ime),
                ) {
                    for (entry in Layout.entries) {
                        val chosen = layout == entry && !browsing
                        ShortNavigationBarItem(
                            selected = chosen,
                            onClick = {
                                layout = entry
                                query = ""
                                searching = false
                            },
                            icon = { Icon(entry.icon(chosen), contentDescription = null) },
                            label = { Text(stringResource(entry.label)) },
                        )
                    }
                }
            },
        ) { inset ->
            val content = Modifier.fillMaxSize().padding(inset)
            if (browsing) {
                HistoryList(
                    entries = history.entries,
                    query = query,
                    onPick = { memory ->
                        layout = Layout.entries.firstOrNull { it.name == memory.layout } ?: Layout.Basic
                        if (layout == Layout.Programmer) programmer.load(memory.sum) else state.load(memory.sum)
                        query = ""
                        searching = false
                    },
                    modifier = content,
                )
            } else {
                // A sideways swipe across the display and the keys is the bottom bar's job done with
                // the thumb: it moves to the pad on that side.
                val swipeable = content.swipePads { step -> layout = layout.beside(step) }
                val display: @Composable (Modifier) -> Unit = { area ->
                    if (layout == Layout.Programmer) {
                        ProgrammerDisplay(programmer, area)
                    } else {
                        Display(state, layout == Layout.Scientific, area)
                    }
                }
                val pad: @Composable (Modifier) -> Unit = { area ->
                    if (layout == Layout.Programmer) {
                        Keypad(Layout.Programmer, programmer.base, programmer::press, area)
                    } else {
                        Keypad(layout, null, state::press, area)
                    }
                }
                if (twoPanes) {
                    Row(swipeable) {
                        display(Modifier.weight(1f).fillMaxHeight())
                        pad(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(swipeable) {
                        display(Modifier.weight(1f).fillMaxWidth())
                        // The pad gets the larger share, since that's what the thumb works in.
                        pad(Modifier.weight(1.5f).fillMaxWidth())
                    }
                }
            }
        }
    }

    if (settingsOpen) SettingsSheet(history, onClose = { settingsOpen = false })
}

/**
 * The keypad [step] places along from [this] one, wrapping round at either end, so a swipe left from
 * the last pad reaches the first.
 */
private fun Layout.beside(step: Int): Layout {
    val pads = Layout.entries
    return pads[(ordinal + step).mod(pads.size)]
}

/**
 * Reads a sideways swipe across the keys, reporting how many keypads along it went: 1 for a swipe to
 * the left, −1 for one to the right. Only a swipe longer than [SwipeDistance] counts, so a press on a
 * key that wanders a little stays a press.
 */
private fun Modifier.swipePads(onSwipe: (Int) -> Unit): Modifier = pointerInput(Unit) {
    var travelled = 0f
    detectHorizontalDragGestures(
        onDragStart = { travelled = 0f },
        onDragCancel = { travelled = 0f },
        onDragEnd = {
            if (travelled <= -SwipeDistance.toPx()) {
                onSwipe(1)
            } else if (travelled >= SwipeDistance.toPx()) {
                onSwipe(-1)
            }
        },
    ) { _, drag -> travelled += drag }
}

/** How far a finger has to travel sideways before it counts as a swipe rather than a press. */
private val SwipeDistance = 64.dp

/** The icon for [this] keypad: filled when it's the one on screen, outlined otherwise. */
private fun Layout.icon(chosen: Boolean): ImageVector = when (this) {
    Layout.Basic -> if (chosen) Icons.Filled.Calculate else Icons.Outlined.Calculate
    Layout.Scientific -> if (chosen) Icons.Filled.Functions else Icons.Outlined.Functions
    Layout.Programmer -> if (chosen) Icons.Filled.Code else Icons.Outlined.Code
}
