package app.roll.calculator.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.roll.calculator.R
import app.roll.calculator.calc.AngleUnit
import app.roll.calculator.calc.Base

/**
 * The whole app: the search bar, with the settings button inside it, at the top; the display above
 * the keypad; and the bottom bar, as in Gallery and Siphon. The settings button opens a settings
 * page in place of all of it. The three pads — basic, scientific and
 * programmer — sit side by side as pages, so they can be swiped between or chosen from the bottom
 * bar, as the tabs are in Notes and Contacts: the display and the keys slide with the finger, the
 * bar follows it, and the first and last pads stop rather than wrap round.
 *
 * The search bar is the history: touching it puts the history on screen in place of the pager, and
 * typing narrows it. Going back while the history is up closes it and returns to the pad that was
 * there before. On a tablet, or a phone on its side, there is room for the display and the keypad
 * side by side instead of one above the other.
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
    val preferences = remember(context) { Preferences(context) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    val pads = Layout.entries
    val pager = rememberPagerState(initialPage = layout.ordinal) { pads.size }
    // targetPage, not currentPage, so the bar shows where a swipe is heading as soon as it's let go.
    val shown = pads[pager.targetPage]

    // Each pad hands its finished sums to the history, tagged with the pad that worked them out,
    // so a sum from the history opens on the pad that made it.
    SideEffect {
        state.keeper = SumKeeper { sum, answer ->
            history.record(sum, answer, layout.name, state.angleSetting()?.name.orEmpty())
        }
        programmer.keeper = SumKeeper { sum, answer ->
            history.record(sum, answer, Layout.Programmer.name, programmer.base.name)
        }
    }

    // The percent choice on the settings page decides how the pads read a percent.
    LaunchedEffect(preferences.percent) { state.usePercent(preferences.percent) }

    val browsing = searching || query.isNotEmpty()

    // A swipe that settles on a pad is choosing it, so the bottom bar follows the swipe.
    LaunchedEffect(pager.settledPage) { layout = pads[pager.settledPage] }
    // A tab tapped, or a sum recalled from the history, slides the pad over to it. The pager is
    // only on screen while the history is away, so the slide waits until then.
    LaunchedEffect(layout, browsing) {
        if (!browsing && pager.targetPage != layout.ordinal) pager.animateScrollToPage(layout.ordinal)
    }

    // The history takes the place of the pad, so going back from it is going back to the pad that
    // was on screen before, rather than leaving the app.
    BackHandler(enabled = browsing) {
        query = ""
        searching = false
        focus.clearFocus()
        keyboard?.hide()
    }

    // Settings is a page of its own, as in Contacts, so it takes the whole screen while it's open.
    // The pads' sums live in their saved state above, so they are still there on the way back.
    if (settingsOpen) {
        SettingsScreen(history, preferences, onBack = { settingsOpen = false })
        return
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
                    for (entry in pads) {
                        val chosen = entry == shown && !browsing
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
                        val entry = pads.firstOrNull { it.name == memory.layout } ?: Layout.Basic
                        layout = entry
                        // Back in the base or angle unit it was worked out in, so it gives the
                        // answer the history shows.
                        if (entry == Layout.Programmer) {
                            programmer.load(memory.sum, Base.entries.firstOrNull { it.name == memory.setting })
                        } else {
                            state.load(memory.sum, AngleUnit.entries.firstOrNull { it.name == memory.setting })
                        }
                        query = ""
                        searching = false
                    },
                    modifier = content,
                )
            } else {
                // The pads side by side, one to a page: swiping left brings the next one in, and
                // the ends stop where they are.
                HorizontalPager(state = pager, modifier = content, key = { pads[it] }) { page ->
                    val padLayout = pads[page]
                    val display: @Composable (Modifier) -> Unit = { area ->
                        if (padLayout == Layout.Programmer) {
                            ProgrammerDisplay(programmer, area)
                        } else {
                            Display(state, padLayout == Layout.Scientific, area)
                        }
                    }
                    val pad: @Composable (Modifier) -> Unit = { area ->
                        if (padLayout == Layout.Programmer) {
                            Keypad(Layout.Programmer, programmer.base, programmer::press, area)
                        } else {
                            Keypad(padLayout, null, state::press, area)
                        }
                    }
                    if (twoPanes) {
                        Row(Modifier.fillMaxSize()) {
                            display(Modifier.weight(1f).fillMaxHeight())
                            pad(Modifier.weight(1f).fillMaxHeight())
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            display(Modifier.weight(1f).fillMaxWidth())
                            // The pad gets the larger share, since that's what the thumb works in.
                            pad(Modifier.weight(1.5f).fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

/** The icon for [this] keypad: filled when it's the one on screen, outlined otherwise. */
private fun Layout.icon(chosen: Boolean): ImageVector = when (this) {
    Layout.Basic -> if (chosen) Icons.Filled.Calculate else Icons.Outlined.Calculate
    Layout.Scientific -> if (chosen) Icons.Filled.Functions else Icons.Outlined.Functions
    Layout.Programmer -> if (chosen) Icons.Filled.Code else Icons.Outlined.Code
}
