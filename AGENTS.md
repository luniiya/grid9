# AGENTS.md

## Project Identity
**grid9** — a T9 predictive keyboard app for Android, forked from [HeliBoard](https://github.com/HeliBorg/HeliBoard).

## Goal
Replace the standard QWERTY keyboard with a classic T9-style multi-directional key input system:
- **T9 keys**: 5 actions per key (tap center, swipe up/down/left/right)
- **5×4 grid** layout with spacebar spanning 3 columns at the bottom row
- Classic T9 phone mapping: `2→abc`, `3→def`, `4→ghi`, `5→jkl`, `6→mno`, `7→pqrs`, `8→tuv`, `9→wxyz`

## Architecture Philosophy
**Layout → Language**, not Language → Layout.
- The old HeliBoard model: pick a language, then pick a layout for that language
- The new grid9 model: the T9 layout is the keyboard, and each key can be assigned a dictionary/language
- Only one main layout exists: `t9.txt`. Sublayouts (emoji, symbols, clipboard) are preserved.
- The "Language" section in settings will be replaced with per-key dictionary configuration.

## Build & Environment
- Project root: `/home/ayaya/dev/grid9`
- SDK: `~/Android/Sdk-avd` (`ANDROID_SDK_ROOT` + `ANDROID_HOME`)
- AVD: `~/.config/.android/avd` (`ANDROID_AVD_HOME`), name: `grid9test` (android-35/google_apis/x86_64)
- JDK: `/usr/lib/jvm/java-21-openjdk` (Gradle 9.x requires Java 21)
- Package: `grid9.keyboard` / `grid9.keyboard.debug`
- Quick install: `./install.sh` (builds + installs debug APK via adb)

## Architecture
Forked from HeliBoard (AOSP Keyboard → OpenBoard → HeliBoard). Key areas:

### T9 Key Implementation
- **`Key.java`** (`app/src/main/java/helium314/keyboard/keyboard/Key.java`): Added `mT9DirectionalCodes` int[4] field (up, down, left, right). Center tap uses existing `mCode`.
- **`T9Mapping.kt`** (`keyboard/internal/keyboard_parser/floris/T9Mapping.kt`): Classic T9 phone mapping (digit → [up, down, left, right]).
- **`PointerTracker.java`** (`app/src/main/java/helium314/keyboard/keyboard/PointerTracker.java`): Extended `isT9Swiper()` and `onT9KeySwipe()` for directional swipe detection. Direction locked on first detection.

### Keyboard Layouts
- **Main layout**: Only `app/src/main/assets/layouts/main/t9.txt` (3 rows × 5 columns T9 keys)
- **T9 functional row**: `functional/functional_keys_t9.json` (spacebar spanning 3 cols)
- **Symbol/emoji/clipboard layouts**: preserved from HeliBoard, fully functional
- **All old main layouts removed**: 82 layout files deleted, only `t9.txt` remains

### Settings UI
- Jetpack Compose navigation in `settings/SettingsNavHost.kt`
- "Language" renamed from "Languages & Layouts" (string: `language_and_layouts_title`)
- Future: "Language" section to be replaced with per-key dictionary configuration
- Future: new "Keyboard" settings tab for keyboard type selection

### Layout Parser
- `KeyboardParser.kt`: Routes to T9 functional layout when main layout is `"t9"`
- `LayoutParser.kt`: Added `parseT9FunctionalLayout()` for loading T9-specific functional keys
- `method.xml`: All subtypes changed from `MAIN:qwerty` to `MAIN:t9`

## Testing
The user does interactive testing on the emulator. After each install run `./install.sh` and the user will manually test keyboard behavior (tap keys, swipe directions, etc.).

## Common Tasks
- **Build & install**: `./install.sh`
- **Check logs**: `adb logcat -d | grep grid9`
- **Uninstall**: `adb uninstall grid9.keyboard.debug`
- **Reinstall clean**: delete app data in emulator settings, then `./install.sh`

## Key File Paths
| Area | Path |
|------|------|
| Key class | `app/src/main/java/helium314/keyboard/keyboard/Key.java` |
| T9 mapping | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/floris/T9Mapping.kt` |
| Touch handling | `app/src/main/java/helium314/keyboard/keyboard/PointerTracker.java` |
| Action listener | `app/src/main/java/helium314/keyboard/keyboard/KeyboardActionListenerImpl.kt` |
| Keyboard parser | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/KeyboardParser.kt` |
| Layout parser | `app/src/main/java/helium314/keyboard/keyboard/internal/keyboard_parser/LayoutParser.kt` |
| T9 text layout | `app/src/main/assets/layouts/main/t9.txt` |
| T9 functional row | `app/src/main/assets/layouts/functional/functional_keys_t9.json` |
| Subtype definitions | `app/src/main/res/xml/method.xml` |
| Settings UI | `app/src/main/java/helium314/keyboard/settings/` |
| Build config | `app/build.gradle.kts` |
| Default layout name | `app/src/main/java/helium314/keyboard/latin/utils/SubtypeLocaleUtils.kt` (QWERTY → t9) |
| Install script | `install.sh` |