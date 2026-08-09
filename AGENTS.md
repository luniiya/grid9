# AGENTS.md

## Project Identity
**grid9** — a T9 predictive keyboard app for Android, forked from [HeliBoard](https://github.com/Helium314/HeliBoard) (itself descended from AOSP Keyboard / OpenBoard). Full credit to the HeliBoard project — this is a heavy customization of their excellent codebase, not a from-scratch build.

## Goal
Replace the standard QWERTY keyboard with a custom grid keyboard:
- **5 columns × 4 rows** grid that dynamically fills the whole keyboard area (not a fixed/centered size)
- Bottom row: the middle 3 cells are replaced by a single spacebar (spans 3 columns)
- **3 uniform key types** (see "Key Types" below) — every button should look the same (bordered square), not a mix of HeliBoard's built-in special key styles
- Middle 3×3 of the grid = T9 digit keys (1-9), each with 5 possible outputs: tap = digit, swipe up/down/left/right = letters (classic phone T9 mapping)
- The exact assignment of what goes on the other 11 cells (left/right edge columns, bottom corners) is **not decided yet** — deliberately deferred, see "Current Status"

## Current Status (2026-08-07)
Picking this up after a prior session (via OpenCode + DeepSeek v4 Pro) left the repo in a broken, uncommitted, half-debugged state. See "Postmortem" below for what went wrong and why.

**Working / verified in emulator:**
- 5×4 grid renders and spans the full keyboard width (confirmed by user screenshot)
- All cells are uniform bordered squares (borders enabled by default now)
- Bottom-middle 3 cells correctly merge into one spacebar key
- T9 digit keys 1-9 render with correct labels

**Just fixed, not yet re-verified by user:**
- Digit keys (1-9) were rendering at a small fixed width instead of filling their column — root cause and fix documented below, rebuilt and installed, awaiting user confirmation

**Not yet started:**
- Deciding what actually goes on the 11 non-digit cells (left/right edge columns × 3 rows, bottom row corners). User's rough sketch has ideas (undo/redo, shift, backspace, modes, enter, conf) but explicitly said this comes *after* the grid geometry is solid — don't pre-build this.
- Wiring up swipe-direction actions beyond the digit itself (the T9 swipe *engine* exists and is generic, see below — just needs the grid to be finalized first)
- Removing now-unused legacy layouts/settings screens (deferred per user: "let's not delete all the useless layouts... they might not be that useless after all")

## Key Types (as specified by the user, this is the spec — build to this, not to HeliBoard's native key model)
1. **T9 key** — one key, 5 possible actions: tap (center) + swipe up/down/left/right. Most of the grid is made of these.
2. **Simple key** — single tap, single action. For things like backspace, shift, etc.
3. **Spacebar key** — the space bar, spans 3 grid columns at the bottom.

All 3 should be built as **one shared, reusable component/class** — not by hand-assembling ad hoc JSON blobs per key. "We want every button to be the same" (visually).

## Architecture Philosophy
**Layout → Language**, not Language → Layout.
- Old HeliBoard model: pick a language, then pick a layout for that language.
- grid9 model: the T9 grid *is* the keyboard; each key can eventually be assigned a dictionary/language.
- Only one main layout exists: `t9.json` (was `t9.txt`, converted to JSON — see Gotcha below). Sublayouts (emoji, symbols, clipboard, punctuation) are preserved and reachable, not deleted.
- "Language" settings tab will eventually be repurposed into per-key dictionary configuration — not done yet.

## T9 Swipe Engine (verified working, already committed — don't rebuild this)
This part of DeepSeek's work is solid and predates the broken layout work:
- **`Key.java`**: `mT9DirectionalCodes` (`int[4]`: up, down, left, right). Auto-detected in the `KeyParams` constructor — **any key whose label is a single digit character gets T9 directional codes automatically** via `T9Mapping.getDirectionalCodes()`, and its popup-key (long-press hint) generation is automatically skipped. You don't need to opt a key into this manually; just give it a single-digit label.
- **`T9Mapping.kt`** (`keyboard/internal/keyboard_parser/floris/T9Mapping.kt`): classic phone T9 mapping, digit → `[up, down, left, right]` letter/symbol codes. Center tap uses the key's normal `mCode` (the digit itself).
- **`PointerTracker.java`**: `isT9Swiper()` / `onT9KeySwipe()` handle the actual touch/swipe-direction detection and dispatch, alongside the pre-existing `isSwiper()` used for spacebar/delete swipe gestures.

## Keyboard Layout Merge Logic (the part DeepSeek never figured out — read this before touching layout files)
HeliBoard builds each keyboard row by merging two independently-defined layouts in `KeyboardParser.createRows()`:
- **MAIN layout** (`assets/layouts/main/t9.json`): the "content" keys — for us, the 3×3 digit grid.
- **FUNCTIONAL layout** (`assets/layouts/functional/functional_keys_t9.json`): keys that flank the main layout on the left/right of each row, plus rows with no main-layout content at all (like the bottom row).

**The alignment rule that matters:** functional-layout rows are matched to main-layout rows **by position, from the top**, based on row *count*. If you give the functional layout exactly as many rows as the main layout ends up with (main layout row count + 1, because an empty row is auto-appended at the bottom for `takesFunctionalKeys` elements), the rows align 1:1 from the top — row 0 of functional decorates row 0 of main, etc. This is why `functional_keys_t9.json` now has exactly 4 rows to match our 4 grid rows.

**Within a single functional row**, a `{"type": "placeholder"}` entry marks the split point between "goes on the left of the main-layout keys in this row" and "goes on the right". No placeholder in a row means everything in it goes to one side, in order — which is what we want for the bottom row (`blank | space | blank`, no main-layout content there to split around).

**Gotcha:** the plain `.txt` main-layout format (one key label per line, blank line = new row) has **no way to specify key width** — width silently falls back to a fixed default sized for a ~10-key QWERTY row, which will NOT fill a 3-key-per-row grid column. Use JSON format (`t9.json`) with explicit `"width": -1` (meaning "fill remaining space, split evenly among all -1 keys in the row") for any layout where keys need to size themselves to the grid, same as how the spacebar/blank keys already do.

**Key borders:** controlled by a global theme setting (`Settings.PREF_THEME_KEY_BORDERS`, default flipped to `true` in `Defaults.kt` for this project) — not something to hardcode per-key.

## Code Organization / Modularization
**Decision: don't restructure the big stock HeliBoard files (`Key.java`, `PointerTracker.java`, `KeyboardView.java`, `LatinIME.java`, etc.), even though they're huge (1000-1400+ lines each).** Reasoning:
- The vast majority of lines in those files are pre-existing, battle-tested AOSP/HeliBoard machinery we didn't write and don't conceptually own - splitting them apart is real risk (Java/Kotlin visibility rules, tightly-coupled nested classes like `Key.KeyParams`, private field access) for a codebase that mostly isn't ours to reorganize.
- Keeping their structure close to upstream makes it easier to compare against the original when debugging (done several times already - e.g. tracing how normal QWERTY shift-casing worked to find the `UniqueKeysCache` bug) and to pull upstream fixes later if ever wanted.
- We're still actively iterating on core T9 behavior - refactoring mid-flight is exactly the kind of thing that reintroduces subtle bugs like the `UniqueKeysCache` equals/hashCode one.

**What's reasonable, but deliberately not done yet either:** our own T9-specific additions are currently small methods/fields bolted onto those big stock files (`drawT9KeyLabel`/`drawT9SwipeIndicator` in `KeyboardView.java`, the swipe-selection logic in `PointerTracker.java`, the `mT9*` fields in `Key.java`) rather than pulled into their own dedicated files the way `T9Mapping.kt` already is. That *would* be lower-risk than touching the stock structure, since it's code we wrote from scratch and fully understand - but it's a cleanup pass for once the feature set settles down, not something to do while still actively building it.

## Postmortem: what went wrong in the prior session
(Recovered from the OpenCode/DeepSeek v4 Pro session DB at `~/.local/share/opencode/opencode-main.db` — worth re-reading if this happens again.)
- DeepSeek built a genuinely solid T9 swipe *engine* (see above) — that part should not be redone.
- It never understood the MAIN/FUNCTIONAL row-alignment merge logic above, and instead trial-and-error patched symptoms: a `mainLayoutName == "t9"` vs `"t9+"` string mismatch, then a *second*, independent hardcoded `"qwerty"` fallback in `RichInputMethodSubtype.mainLayoutName` that it found by accident while debugging phantom keys.
- It tried to force a "square key" look by directly overwriting `key.mHeight = key.mWidth * aspectRatio * 0.9f`, conflating a row-width fraction with a whole-panel-height fraction — this is almost certainly why the grid rendered tiny and centered instead of spanning the keyboard. Removed; normal row-height distribution logic handles this correctly on its own.
- It left the repo mid-fix, uncommitted, with debug `Log.d` calls still in place, having never gotten user confirmation that anything actually worked.
- **Lesson: when something in this codebase seems to require piling on more special-case patches, stop and go read the actual merge/alignment logic in `KeyboardParser.kt` instead — it almost always already supports what's needed if fed correctly.**

## Build & Environment
- Project root: `/home/ayaya/dev/grid9`
- SDK: `~/Android/Sdk-avd` (`ANDROID_SDK_ROOT` + `ANDROID_HOME`)
- AVD: `~/.config/.android/avd` (`ANDROID_AVD_HOME`), name: `grid9test` (android-35/google_apis/x86_64)
- JDK: `/usr/lib/jvm/java-21-openjdk` (Gradle requires Java 21)
- Package: `grid9.keyboard` / `grid9.keyboard.debug`
- Quick install: `./install.sh` (builds debug APK + installs via adb; requires emulator already running)
- Start emulator (background, don't use foreground `sleep` or it dies when the shell command returns):
  `setsid ~/Android/Sdk-avd/emulator/emulator -avd grid9test -no-snapshot-save > /tmp/opencode/emulator.log 2>&1 < /dev/null & disown`
- Set as active IME after install: `adb shell ime enable grid9.keyboard.debug/helium314.keyboard.latin.LatinIME && adb shell ime set grid9.keyboard.debug/helium314.keyboard.latin.LatinIME`
- To reset to fresh defaults (e.g. after changing a `Defaults.kt` value): `adb shell pm clear grid9.keyboard.debug`

## Key gap (equal horizontal/vertical spacing)
Took several rounds to nail down - three separate, stacked bugs, in order of how they were found
(all fixed now, keep them fixed):
1. **Theme padding**: the main keyboard (not the popup-keys panel, which was already zeroed)
   never had `keyboardLeftPadding`/`keyboardRightPadding` overridden, so it silently inherited a
   legacy 8%+8% side margin from the base `Keyboard` style (themes-common.xml) that top/bottom
   padding (~7% combined) didn't have an equivalent of. Zeroed in `Keyboard.Rounded_Base` /
   `Keyboard.LXX_Base` (themes-rounded-base.xml / themes-lxx-base.xml).
2. **Asymmetric vertical inset in `Key.java`**: horizontal key placement was correctly inset by
   half the gap on *both* sides (`mX = xPos + horizontalGapFloat/2`), but vertical placement had
   no equivalent (`mY = yPos`, no inset) - the entire vertical gap got squeezed below each key
   instead of split top/bottom, so the *real* on-screen vertical gap didn't match the declared
   `mVerticalGap` value at all. Fixed by adding the matching `+ verticalGapFloat/2` to `mY`.
3. **The actual root cause**: `KeyboardParser.kt` had a leftover hack (from earlier in the
   session, before the theme/gap system was understood) unconditionally hardcoding
   `params.mRelativeHorizontalGap = 0.03f` and `params.mRelativeVerticalGap = 0.03f` for any
   layout named `t9*` - blindly applying the same 3% to two very different base dimensions
   (width vs height), which is exactly what produced the visible mismatch, and silently
   overrode every other fix attempt. Removed entirely.

The actual fix, now in place: `KeyboardParams.readAttributes()` derives both relative gaps from a
single fixed dp target - `R.dimen.config_key_gap` in `config.xml` (currently 5dp) - divided by the
*real* width/height at parse time (`mRelativeHorizontalGap = targetGapPx/width`,
`mRelativeVerticalGap = targetGapPx/height`). Since both trace back to the same absolute px value,
they end up visually equal regardless of aspect ratio, orientation, or keyboard height scale - no
hand-tuned percentage needed. To change the gap size everywhere at once, just edit
`config_key_gap`; it also respects the existing `mKeyGapScale` user setting automatically since
that's multiplied in at the same point.

## Layout-first language management
HeliBoard's stock model is language-first: `LanguageScreen.kt` lists every known locale, and
tapping one opens `SubtypeScreen.kt` to pick that language's one main layout. We want the
opposite for grid9: pick a T9 *layout* (a key-to-character grouping scheme, see T9Mapping.kt),
toggle it on/off, and choose which language(s) use it - multiple languages can share one layout
at once, default = device's language. Two layouts exist so far, both Latin (T9Mapping's groupings
are Latin-alphabet-specific; a non-Latin script would need its own T9Mapping variant first):
"Latin Normal" (internal name `t9`, the original) and "Latin Computer" (`t9computer` - same digit
grid, different functional keys: esc/tab/alt/ctrl instead of undo/redo, via
`functional_keys_t9computer.json`). Every T9Layout needs its own MAIN layout name even when the
digit grid content is identical (`main/t9computer.json` is a byte-for-byte duplicate of
`main/t9.json`) - it's the only thing that keeps two layouts' enabled locales from colliding in
`T9LayoutUtils.getEnabledLocales`, and `KeyboardParser.kt`'s `mainLayout.startsWith("t9")` check
is what routes a layout through the T9-specific functional-layout-loading path at all, so any new
T9Layout's internal name must keep that prefix.

This is a thin layer on top of the existing subtype system, not a replacement for it - enabling a
language under a layout just creates/enables a normal additional subtype whose main layout name is
that layout's internal name, via the same `SubtypeUtilsAdditional`/`SubtypeSettings` functions
`SubtypeScreen.kt` already uses. Dictionaries, autocorrect, etc. all key off subtypes and keep
working unmodified.

- `T9LayoutUtils.kt` - the registry (`T9Layouts.ALL`) and enable/disable logic (`enableLocale`,
  `disableLocale`, `setLayoutEnabled`, `candidateLocales` - currently Latin-script locales
  HeliBoard already has resource subtypes for).
- `T9LayoutsScreen.kt` - top-level list of layouts, each with an on/off `Switch`. Off disables every
  locale enabled under that layout; on (from fully-off) enables just the device's default locale.
- `T9LayoutLanguagesScreen.kt` - per-layout language picker, multi-select `Switch` per locale.
- Wired in as the *main* entry point: `MainSettingsScreen`'s "Language" row now navigates to
  `SettingsDestination.T9Layouts` instead of the old `SettingsDestination.Languages`. The old
  `LanguageScreen`/`SubtypeScreen` screens and their routes are untouched and still reachable by
  route if ever needed (e.g. per-language popup-order/secondary-layout tweaks aren't exposed
  through the new screens yet) - just not the primary path anymore.
- Caution found while building this: our `main/t9.json` layout reuses the literal name `"t9"`,
  which collides with a handful of pre-existing stock HeliBoard resource subtypes in `method.xml`
  that also reference `MAIN:t9` or `MAIN:t9+` (e.g. Bengali khipro) - those are a different,
  legacy, phone-dialpad-predictive-text layout, not ours. `T9LayoutUtils` deliberately never reads
  from those resource subtypes - it only manages subtypes *it* created (explicit `MAIN:t9` in the
  additional-subtype extra value), so this collision shouldn't matter in practice, but don't
  assume "locale already has a `t9` resource subtype" means "already using our T9 layout."

## Shift+drag-select shouldn't touch shift/caps state
Holding shift while doing the space-drag gesture extends a selection (see
`KeyboardActionListenerImpl.onMoveCursorHorizontally`). Shift being *held* during this is
normally indistinguishable from a normal "shift + a letter" chord (`KeyboardState`'s
`ModifierKeyState.CHORDING`), which on release un-shifts and - separately - `InputLogic.java`'s
`handleFunctionalEvent` SHIFT case always calls `performRecapitalization()` if a selection
exists, cycling its case. Both fire for a shift-drag-select release too, which is wrong (the user
just wanted to select, not capitalize/recapitalize). Fixed by marking the hold the moment a drag
actually extends a selection (`KeyboardState.markShiftConsumedByDragSelect` +
`InputLogic.suppressNextRecapitalization`, both called from that one spot in
`KeyboardActionListenerImpl.kt`): on release, `KeyboardState.onReleaseShift` checks that mark and,
if set, skips the normal chord-release logic entirely and calls the existing
`restorePreviousShiftMode()` instead - snapping back to whatever was active *before* the press,
as if it never happened. Visual feedback during the hold (shift shows pressed/shifted) is
unaffected - this only changes what happens at release.

## Material You (Dynamic theme) key saturation
Normal keys (letters/digits/T9 digits/esc) looked washed-out/gray in the Dynamic (Material You,
wallpaper-driven) theme compared to Android's own default keyboard, while Enter and the T9
bottom-left plus/modes key already looked fine. Root cause: `Colors.kt`'s `DynamicColors` class
sources different key types from different Material You tonal families, which have very different
built-in chroma by spec - normal keys use `system_neutral1_*` (near-zero chroma, hence
washed-out), functional keys (backspace etc.) use `system_accent2_*` (more chroma), and the action
key (Enter + T9 plus key, both `BACKGROUND_TYPE_ACTION` - see `TextKeyData.kt`'s
`getDefaultBackground`, which explicitly routes the T9 face-icon key to Action styling to match
Enter) uses `system_accent1_*` (most chroma). Fixed by boosting only the neutral-sourced value:
`getKeyBackground()` now wraps its result in the new `saturate(color, factor)` helper
(`ColorUtil.kt`, HSL-based, multiplies the saturation channel and clamps), controlled by
`keyBackgroundSaturationBoost` in `DynamicColors`. Wrapping inside the `get*` function (rather than
saturating the field after assignment) keeps `haveColorsChanged()` correct for free, since it
just re-calls the same function to diff against. Everything that derives from `keyBackground`
(`adjustedKeyBackground`/`doubleAdjustedKeyBackground` via `brighten()`, which only touches
lightness so saturation carries through; `spaceBar`, which is literally `getKeyBackground(context)`
again; and the night-mode fallback where functional-key idle color and `EMOJI_SEARCH_BACKGROUND`
reuse `doubleAdjustedKeyBackground`) picks up the boost automatically. `accent`/`getAccent()` and
`functionalKey`/`getFunctionalKey()` are untouched, so Enter, the T9 plus key, and day-mode
functional keys are unaffected. Scoped to `DynamicColors` only - the static `DefaultColors`
light/dark themes don't use Material You palettes and weren't part of the complaint.

## Testing
**The user handles ALL interactive testing on the emulator/device themselves.** This has been stated multiple times and is not a soft preference — do not simulate taps/swipes via `adb shell input tap`/`input swipe` to check whether a feature "works" from the user's perspective, and do not treat a screenshot you took as verification (the user has explicitly flagged the screenshot-reading tool as unreliable for this project). It is fine, and often necessary for real debugging, to use `adb logcat` and to add/read targeted `Log.d` statements to trace *why* something is happening internally (this has found real bugs, e.g. the `UniqueKeysCache` equals/hashCode bug) — that's backend investigation, not UX verification, and is welcome. But the actual "does this look/feel right" call is always the user's, on real hardware/emulator interaction, not something to substitute with a synthetic tap sequence or a self-authored screenshot review. When in doubt, add logging and ask the user to trigger the interaction themselves, then read the logs afterward.

## Key File Paths
| Area | Path |
|------|------|
| Key class (incl. T9 swipe fields) | `app/src/main/java/helium314/keyboard/keyboard/Key.java` |
| T9 letter mapping | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/floris/T9Mapping.kt` |
| Touch/swipe handling | `app/src/main/java/helium314/keyboard/keyboard/PointerTracker.java` |
| Keyboard parser (row-building, merge logic) | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/KeyboardParser.kt` |
| Key gap derivation (`config_key_gap`) | `app/src/main/java/helium314/keyboard/keyboard/internal/KeyboardParams.java` |
| Layout file loader | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/LayoutParser.kt` |
| Main T9 layout (digit grid) | `app/src/main/assets/layouts/main/t9.json` |
| T9 functional layout (grid frame + spacebar) | `app/src/main/assets/layouts/functional/functional_keys_t9.json` |
| Subtype definitions | `app/src/main/res/xml/method.xml` |
| Layout name resolution (has the fallback gotcha) | `app/src/main/java/helium314/keyboard/latin/RichInputMethodSubtype.kt` |
| Default values (incl. key borders) | `app/src/main/java/helium314/keyboard/latin/settings/Defaults.kt` |
| Settings UI | `app/src/main/java/helium314/keyboard/settings/` |
| Install script | `install.sh` |
