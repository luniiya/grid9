// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.content.Context
import helium314.keyboard.latin.settings.SettingsSubtype
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.utils.ScriptUtils.script
import java.util.Locale

/**
 * A "T9 layout" is a key-to-character grouping scheme (see T9Mapping.kt) - a different concept
 * from HeliBoard's usual per-subtype "main layout" picker, since a single T9 layout is meant to
 * serve many languages at once (multiple locales enabled simultaneously), not one language
 * picking one layout. This is the layout-first counterpart to LanguageScreen/SubtypeScreen's
 * language-first model: pick a layout, then pick which language(s) use it, rather than picking a
 * language and then its one layout. See AGENTS.md.
 *
 * Underneath, this still rides on the existing subtype/dictionary/autocorrect machinery - each
 * enabled (layout, locale) pair is just a normal additional subtype whose main layout name is
 * this layout's [T9Layout.internalName], created/enabled/disabled through the same
 * SubtypeUtilsAdditional/SubtypeSettings functions the per-language screens use.
 */
data class T9Layout(val internalName: String, val displayName: String)

object T9Layouts {
    // Only one T9 layout exists so far - T9Mapping's key groupings are Latin-alphabet-specific.
    // Add more entries here once other scripts get their own T9Mapping variant.
    val ALL = listOf(T9Layout("t9", "Latin International"))
}

object T9LayoutUtils {
    /** Locales currently enabled under [layoutName], i.e. locales with an enabled subtype whose
     *  main layout is explicitly this layout. */
    fun getEnabledLocales(layoutName: String): List<Locale> =
        SubtypeSettings.getEnabledSubtypes()
            .filter { it.toSettingsSubtype().mainLayoutName() == layoutName }
            .map { it.locale() }

    fun isLayoutEnabled(layoutName: String): Boolean = getEnabledLocales(layoutName).isNotEmpty()

    /** Enables [locale] under [layoutName], creating the backing additional subtype if it
     *  doesn't exist yet. No-op if already enabled. */
    fun enableLocale(context: Context, layoutName: String, locale: Locale) {
        if (locale in getEnabledLocales(layoutName)) return
        val from = SettingsSubtype(locale, "")
        val to = from.withLayout(LayoutType.MAIN, layoutName)
        SubtypeUtilsAdditional.changeAdditionalSubtype(from, to, context)
        SubtypeSettings.addEnabledSubtype(context.prefs(), to.toAdditionalSubtype())
    }

    fun disableLocale(context: Context, layoutName: String, locale: Locale) {
        val subtype = SubtypeSettings.getEnabledSubtypes().firstOrNull {
            it.locale() == locale && it.toSettingsSubtype().mainLayoutName() == layoutName
        } ?: return
        SubtypeSettings.removeEnabledSubtype(context, subtype)
    }

    /** Layout-level toggle: turning off disables every locale currently enabled under this
     *  layout; turning on (when nothing is enabled yet) enables just the device's default
     *  language, per the "default should be device's default language" requirement. */
    fun setLayoutEnabled(context: Context, layoutName: String, enabled: Boolean) {
        if (enabled) {
            if (getEnabledLocales(layoutName).isEmpty())
                enableLocale(context, layoutName, defaultDeviceLocale())
        } else {
            getEnabledLocales(layoutName).forEach { disableLocale(context, layoutName, it) }
        }
    }

    fun defaultDeviceLocale(): Locale = SubtypeSettings.getSystemLocales().firstOrNull() ?: Locale.getDefault()

    /** Candidate locales offered on the per-layout language picker - Latin-script locales
     *  HeliBoard already knows about (has resource subtypes/dictionaries for), since T9Mapping's
     *  key groupings are Latin-alphabet-specific. */
    fun candidateLocales(): List<Locale> =
        SubtypeSettings.getAllAvailableSubtypes()
            .map { it.locale() }
            .distinct()
            .filter { it.script() == ScriptUtils.SCRIPT_LATIN }
}
