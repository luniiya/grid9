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

## Testing
**The user does all interactive testing on the emulator themselves** (clicking/tapping/swiping) — don't try to drive touch input via `adb shell input tap` for actual UX verification, and **don't trust screenshot-based visual review as the source of truth** (the user has flagged this tool as unreliable for this project) — describe what logs/code say, and let the user's own eyes on the emulator be the check. `adb logcat` is fine and useful for diagnosing.

## Key File Paths
| Area | Path |
|------|------|
| Key class (incl. T9 swipe fields) | `app/src/main/java/helium314/keyboard/keyboard/Key.java` |
| T9 letter mapping | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/floris/T9Mapping.kt` |
| Touch/swipe handling | `app/src/main/java/helium314/keyboard/keyboard/PointerTracker.java` |
| Keyboard parser (row-building, merge logic) | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/KeyboardParser.kt` |
| Layout file loader | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/LayoutParser.kt` |
| Main T9 layout (digit grid) | `app/src/main/assets/layouts/main/t9.json` |
| T9 functional layout (grid frame + spacebar) | `app/src/main/assets/layouts/functional/functional_keys_t9.json` |
| Subtype definitions | `app/src/main/res/xml/method.xml` |
| Layout name resolution (has the fallback gotcha) | `app/src/main/java/helium314/keyboard/latin/RichInputMethodSubtype.kt` |
| Default values (incl. key borders) | `app/src/main/java/helium314/keyboard/latin/settings/Defaults.kt` |
| Settings UI | `app/src/main/java/helium314/keyboard/settings/` |
| Install script | `install.sh` |
