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
/**
 * [internalName] doubles as the MAIN layout name (see assets/layouts/main/<internalName>.json) -
 * every T9 layout needs its own even if the digit grid content is identical to another one,
 * since it's the only thing that keeps enabled locales under different layouts from colliding
 * (see T9LayoutUtils.getEnabledLocales). Must start with "t9" - KeyboardParser.kt's
 * createRows() branches on that prefix to load the T9 functional-layout path at all.
 * [functionalLayoutName] is the FUNCTIONAL layout file to pair with it; null means the original
 * default ("functional_keys_t9").
 */
data class T9Layout(val internalName: String, val displayName: String, val functionalLayoutName: String? = null)

object T9Layouts {
    // T9Mapping's key groupings are Latin-alphabet-specific, so every layout here is a Latin
    // variant for now - they differ only in their functional keys, not the digit grid itself.
    // Add non-Latin entries once other scripts get their own T9Mapping variant.
    val ALL = listOf(
        T9Layout("t9", "Latin Normal"),
        T9Layout("t9computer", "Latin Computer", functionalLayoutName = "functional_keys_t9computer"),
    )
}

object T9LayoutUtils {
    /** Locales currently enabled under [layoutName], i.e. locales with an enabled subtype whose
     *  main layout is explicitly this layout. */
    fun getEnabledLocales(layoutName: String): List<Locale> =
        SubtypeSettings.getEnabledSubtypes()
            .filter { it.toSettingsSubtype().mainLayoutName() == layoutName }
            .map { it.locale() }

    fun isLayoutEnabled(layoutName: String): Boolean = getEnabledLocales(layoutName).isNotEmpty()

    /** Enables [locale] under [layout], creating the backing additional subtype if it doesn't
     *  exist yet (with [T9Layout.functionalLayoutName] set on it, if any). No-op if already
     *  enabled. */
    fun enableLocale(context: Context, layout: T9Layout, locale: Locale) {
        if (locale in getEnabledLocales(layout.internalName)) return
        val from = SettingsSubtype(locale, "")
        var to = from.withLayout(LayoutType.MAIN, layout.internalName)
        if (layout.functionalLayoutName != null) to = to.withLayout(LayoutType.FUNCTIONAL, layout.functionalLayoutName)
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
    fun setLayoutEnabled(context: Context, layout: T9Layout, enabled: Boolean) {
        if (enabled) {
            if (getEnabledLocales(layout.internalName).isEmpty())
                enableLocale(context, layout, defaultDeviceLocale())
        } else {
            getEnabledLocales(layout.internalName).forEach { disableLocale(context, layout.internalName, it) }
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
