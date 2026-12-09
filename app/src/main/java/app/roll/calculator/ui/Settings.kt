package app.roll.calculator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.roll.calculator.R
import app.roll.calculator.calc.PercentMode

/**
 * The settings page behind the search bar's button, laid out as Contacts' and Dialtone's are: a
 * back arrow and title along the top, then grouped rows under primary-coloured headings. It holds
 * what a percent added or taken away means, whether sums are kept for the search bar to find, a
 * way to forget the ones kept already, and a line saying what the app is. Going back returns to the pad; the sum stays where it was, since
 * the pads keep their own state.
 */
@Composable
fun SettingsScreen(history: HistoryStore, preferences: Preferences, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            // Opaque in the page colour (status bar included), so the list scrolls behind it.
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).statusBarsPadding()
                    .height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.settings),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(SEGMENT_GAP),
        ) {
            item(key = "sums-header") { SectionHeader(stringResource(R.string.settings_sums)) }
            item(key = "percent") {
                val ofBefore = preferences.percent == PercentMode.OfBefore
                val choose: (Boolean) -> Unit = { on ->
                    preferences.choosePercent(if (on) PercentMode.OfBefore else PercentMode.Hundredth)
                }
                ListRow(
                    icon = Icons.Outlined.Percent,
                    title = stringResource(R.string.settings_percent),
                    summary = stringResource(if (ofBefore) R.string.settings_percent_on else R.string.settings_percent_off),
                    shape = segmentShape(0, 1),
                    onClick = { choose(!ofBefore) },
                    trailing = { Switch(checked = ofBefore, onCheckedChange = choose) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "history-header") { SectionHeader(stringResource(R.string.settings_history)) }
            item(key = "keep") {
                ListRow(
                    icon = Icons.Outlined.History,
                    title = stringResource(R.string.settings_keep_history),
                    summary = stringResource(R.string.settings_keep_history_body),
                    shape = segmentShape(0, 2),
                    onClick = { history.keepSums(!history.keep) },
                    trailing = { Switch(checked = history.keep, onCheckedChange = history::keepSums) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item(key = "clear") {
                ListRow(
                    icon = Icons.Outlined.DeleteSweep,
                    title = stringResource(R.string.settings_clear_history),
                    summary = stringResource(R.string.settings_clear_history_body),
                    shape = segmentShape(1, 2),
                    enabled = history.entries.isNotEmpty(),
                    onClick = history::clear,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            item(key = "about-header") { SectionHeader(stringResource(R.string.settings_about_header)) }
            item(key = "about") {
                ListRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.app_name),
                    summary = stringResource(R.string.settings_about),
                    shape = segmentShape(0, 1),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}
