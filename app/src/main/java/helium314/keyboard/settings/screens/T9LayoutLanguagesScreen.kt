// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.common.LocaleUtils.localizedDisplayName
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.T9Layout
import helium314.keyboard.latin.utils.T9LayoutUtils
import helium314.keyboard.latin.utils.T9Layouts
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.settings.SearchScreen
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.initPreview
import helium314.keyboard.latin.utils.previewDark
import java.util.Locale

/** Per-layout language picker (see T9LayoutUtils.kt) - multi-select, several languages can be
 *  enabled for the same layout simultaneously. */
@Composable
fun T9LayoutLanguagesScreen(
    layoutName: String,
    onClickBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val b = (ctx.getActivity() as? SettingsActivity)?.prefChanged?.collectAsState()
    if ((b?.value ?: 0) < 0)
        Log.v("irrelevant", "stupid way to trigger recomposition on preference change")
    val layout = remember { T9Layouts.ALL.first { it.internalName == layoutName } }
    val sortedLocales = remember {
        T9LayoutUtils.candidateLocales().sortedBy { it.localizedDisplayName(ctx.resources) }
    }
    val enabledLocales = T9LayoutUtils.getEnabledLocales(layoutName)
    SearchScreen(
        onClickBack = onClickBack,
        title = { Text(layout.displayName) },
        filteredItems = { term ->
            sortedLocales.filter { it.localizedDisplayName(ctx.resources).startsWith(term, true) }
        },
        itemContent = { LocaleRow(it, it in enabledLocales, layout) }
    )
}

@Composable
private fun LocaleRow(locale: Locale, isEnabled: Boolean, layout: T9Layout) {
    val ctx = LocalContext.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp, horizontal = 16.dp)
    ) {
        Text(
            locale.localizedDisplayName(ctx.resources),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = isEnabled,
            onCheckedChange = {
                if (it) T9LayoutUtils.enableLocale(ctx, layout, locale)
                else T9LayoutUtils.disableLocale(ctx, layout.internalName, locale)
            }
        )
    }
}

@Preview
@Composable
private fun Preview() {
    initPreview(LocalContext.current)
    Theme(previewDark) {
        Surface {
            T9LayoutLanguagesScreen("t9") { }
        }
    }
}
