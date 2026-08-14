// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.emoji

import android.content.Context
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import helium314.keyboard.latin.common.isEmoji
import java.util.concurrent.Executors

// Previously this determined support by probing every emoji against the active font with
// Paint.hasGlyph() once, then caching a single "max Android SDK tier" number in prefs forever -
// which never got re-checked (stale on font/app updates) and was known to under-detect complex
// ZWJ sequences (couples/families/profession+gender+skin-tone combos), silently hiding a lot of
// otherwise-fine emoji. EmojiCompat replaces both problems: getEmojiMatch() is a proper per-
// sequence check against real Unicode metadata (bundled offline via emoji2-bundled - grid9 has no
// Play Services/INTERNET dependency anywhere, so the downloadable-font variant isn't an option),
// evaluated on demand instead of cached forever.
object SupportedEmojis {

    fun load(context: Context) {
        if (!EmojiCompat.isConfigured()) {
            // no-op if the emoji2 androidx.startup auto-initializer already configured it first;
            // this is just a safety net in case that provider gets stripped somehow. Uses the
            // (Context, Executor) overload since the plain-Context one is deprecated in 1.6.0.
            EmojiCompat.init(BundledEmojiCompatConfig(context.applicationContext, Executors.newSingleThreadExecutor()))
        }
    }

    fun isUnsupported(emoji: String): Boolean {
        // callers also pass non-emoji sentinel strings through here (e.g. EmojiParser's
        // RECENTS_TEMPLATE_KEY_CODE_0/_1 placeholder keys, plain "0"/"1"), which were always a
        // safe no-op under the old minApi.txt-membership check (they'd never be a match, so
        // "unsupported" was always false for them) - EmojiCompat, unlike that check, will
        // correctly but unhelpfully say a plain digit isn't a supported emoji at all, so guard
        // here rather than filtering out keys/placeholders that were never emoji to begin with
        if (!isEmoji(emoji)) return false
        val compat = try {
            EmojiCompat.get()
        } catch (e: IllegalStateException) {
            return false // not initialized yet: don't hide everything, assume supported
        }
        if (compat.loadState != EmojiCompat.LOAD_STATE_SUCCEEDED)
            return false // metadata still loading: same reasoning as above
        // we only render via the system font (see KeyboardView/KeyboardTypeface), not through
        // EmojiCompat's own replacement glyphs, so EMOJI_FALLBACK (compat font supports it, but
        // the system font doesn't) must count as unsupported too - only EMOJI_SUPPORTED means the
        // system font can actually draw it
        return compat.getEmojiMatch(emoji, Int.MAX_VALUE) != EmojiCompat.EMOJI_SUPPORTED
    }
}
