// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.LocaleUtils.localizedDisplayName
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.T9Layout
import helium314.keyboard.latin.utils.T9LayoutUtils
import helium314.keyboard.latin.utils.T9Layouts
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.settings.SearchScreen
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.SettingsDestination
import helium314.keyboard.settings.initPreview
import helium314.keyboard.latin.utils.previewDark

/**
 * Layout-first entry point (see T9LayoutUtils.kt): lists the available T9 layouts, each with an
 * on/off toggle, rather than listing languages first. Tapping a layout opens
 * [T9LayoutLanguagesScreen] to pick which language(s) it's used for.
 */
@Composable
fun T9LayoutsScreen(
    onClickBack: () -> Unit,
) {
    val b = (LocalContext.current.getActivity() as? SettingsActivity)?.prefChanged?.collectAsState()
    if ((b?.value ?: 0) < 0)
        Log.v("irrelevant", "stupid way to trigger recomposition on preference change")
    SearchScreen(
        onClickBack = onClickBack,
        title = {
            Column {
                Text(stringResource(R.string.language_and_layouts_title))
                Text(stringResource(R.string.text_tap_layouts),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        filteredItems = { term -> T9Layouts.ALL.filter { it.displayName.startsWith(term, true) } },
        itemContent = { T9LayoutRow(it) }
    )
}

@Composable
private fun T9LayoutRow(layout: T9Layout) {
    val ctx = LocalContext.current
    val enabledLocales = T9LayoutUtils.getEnabledLocales(layout.internalName)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                SettingsDestination.navigateTo(SettingsDestination.T9LayoutLanguages + layout.internalName)
            }
            .padding(vertical = 6.dp, horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(layout.displayName, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = enabledLocales.joinToString(", ") { it.localizedDisplayName(ctx.resources) }
                    .ifEmpty { stringResource(R.string.action_none) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = enabledLocales.isNotEmpty(),
            onCheckedChange = { T9LayoutUtils.setLayoutEnabled(ctx, layout.internalName, it) }
        )
    }
}

@Preview
@Composable
private fun Preview() {
    initPreview(LocalContext.current)
    Theme(previewDark) {
        Surface {
            T9LayoutsScreen { }
        }
    }
}
