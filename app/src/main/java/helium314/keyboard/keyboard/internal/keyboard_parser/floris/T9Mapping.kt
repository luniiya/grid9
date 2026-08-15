package helium314.keyboard.keyboard.internal.keyboard_parser.floris

/**
 * T9 directional code mapping. Each T9 key has 5 possible outputs:
 * [0]=up, [1]=down, [2]=left, [3]=right. Center tap uses [getCenterCode] (defaults to the
 * digit itself, unless overridden - see [CENTER_OVERRIDES]).
 * NOT_SPECIFIED means that direction is disabled.
 *
 * Two full, independent tables exist - [MAPPING]/[CENTER_OVERRIDES] for the unshifted
 * (lowercase) state, and [MAPPING_SHIFTED]/[CENTER_OVERRIDES_SHIFTED] for the shifted state.
 * They're not required to just be case-swapped copies of each other - any key's shifted
 * content can be assigned independently (e.g. different punctuation, not just a capital
 * letter). Which table is used is decided once, when the key is built for the current
 * keyboard element (see Key.java's KeyParams constructor) - same mechanism HeliBoard already
 * uses to rebuild the whole keyboard on every shift-state change, so this doesn't need any
 * separate shift-tracking of its own.
 */
object T9Mapping {
    // Unicode COMBINING diacritical marks (not the standalone accent glyphs) - anything in this
    // range is auto-detected as a dead key by KeyboardActionListenerImpl (see `combiningRange`).
    private const val COMBINING_GRAVE = 0x0300
    private const val COMBINING_ACUTE = 0x0301
    private const val COMBINING_CIRCUMFLEX = 0x0302
    private const val COMBINING_TILDE = 0x0303

    // Standalone (spacing) display glyphs for the combining marks above - only for showing on
    // the key face/preview, since drawing a bare combining mark alone looks broken/invisible.
    // Same display characters DeadKeyCombiner itself uses elsewhere in the app.
    private val COMBINING_DISPLAY_GLYPH = mapOf(
        COMBINING_GRAVE to 'ˋ',      // ˋ MODIFIER LETTER GRAVE ACCENT
        COMBINING_ACUTE to '´',      // ´ ACUTE ACCENT
        COMBINING_CIRCUMFLEX to 'ˆ', // ˆ MODIFIER LETTER CIRCUMFLEX ACCENT
        COMBINING_TILDE to '~',      // standalone tilde, for é/è/ê-style key face display
    )

    // Same idea as COMBINING_DISPLAY_GLYPH above, but for action codes (emoji picker, clipboard,
    // app-layout cycling) on the bottom-left "modes" key - these aren't real characters, so
    // toDisplayChar needs a representative glyph to show in the idle label and cross-preview
    // bubble instead of garbage from casting a negative code straight to Char.
    private val ACTION_DISPLAY_GLYPH = mapOf(
        KeyCode.EMOJI to '☺',
        KeyCode.CLIPBOARD to '⎘', // clipboard/paste-register symbol - Char can't hold the real 📋 emoji (outside the BMP)
        KeyCode.T9_NEXT_LAYOUT to '▲',
        KeyCode.T9_PREV_LAYOUT to '▼',
    )

    // Opinionated grid9 layout: every letter key taps to its primary letter, the 3 remaining
    // letters are on up/left/right, and swiping down always gives the digit itself (moved off
    // center, since digits are rare). [up, down, left, right]. Center tap is [CENTER_OVERRIDES].
    //
    // Letter keys (7): 1=ABCD 3=EFGH 4=IJKL 6=MNOP 7=QRST 8=UVWX 9=YZ,.
    // Key 9 is a special case (only Y/Z left after the other 6 took 4 each): center=Y, left=Z,
    // up=comma, right=period.
    // Key 5: punctuation - center=? up== left=( right=). Shifted: center=¿ up=≠ left=[ right=]
    // instead.
    // Key 2: accent dead-keys - up=circumflex, left=acute, right=grave, center='/" (see
    // CENTER_OVERRIDES). Shifted swaps in a 4th accent instead of duplicating unshifted: up=
    // tilde (for ñ/ã/õ), left={, right=}. These direction values aren't the accent characters
    // themselves - they're Unicode COMBINING diacritical marks, which
    // KeyboardActionListenerImpl.onCodeInput already auto-detects (any code in
    // `combiningRange`) and routes through the existing DeadKeyCombiner: press the accent, then
    // a letter, and they combine into e.g. é/è/ê/ñ. This reuses HeliBoard's real dead-key
    // system, not something built from scratch for T9.
    // Key 0 is not part of the 3x3 grid.
    // Digit keys' bottom/down slot is the digit itself while unshifted, but a symbol while
    // shifted (1!, 2@, 3#, 4$, 5%, 6€, 7&, 8*, 9¥) - see MAPPING_SHIFTED below.
    val MAPPING = mapOf(
        '1' to intArrayOf('c'.code, '1'.code, 'b'.code, 'd'.code),
        '2' to intArrayOf(COMBINING_CIRCUMFLEX, '2'.code, COMBINING_ACUTE, COMBINING_GRAVE),
        '3' to intArrayOf('g'.code, '3'.code, 'f'.code, 'h'.code),
        '4' to intArrayOf('k'.code, '4'.code, 'j'.code, 'l'.code),
        '5' to intArrayOf('='.code, '5'.code, '('.code, ')'.code),
        '6' to intArrayOf('o'.code, '6'.code, 'n'.code, 'p'.code),
        '7' to intArrayOf('s'.code, '7'.code, 'r'.code, 't'.code),
        '8' to intArrayOf('w'.code, '8'.code, 'v'.code, 'x'.code),
        '9' to intArrayOf(','.code, '9'.code, 'z'.code, '.'.code),
        '0' to intArrayOf('+'.code, '0'.code, ' '.code, '-'.code),
        // Bottom-left "modes" key: center=emoji picker, up=next app T9 layout, down=previous app
        // T9 layout (grid9's own Latin Normal/Latin Computer/etc, NOT Android's system IME/
        // language switcher - see KeyCode.T9_NEXT_LAYOUT), right=clipboard history. Left unused.
        '⌨' to intArrayOf(KeyCode.T9_NEXT_LAYOUT, KeyCode.T9_PREV_LAYOUT, KeyCode.NOT_SPECIFIED, KeyCode.CLIPBOARD),
        // Symbol key at the same spot on every Latin T9 layout (functional_keys_t9*.json, 3rd
        // row right side): center=- up=+ left=/ right=° down=:
        ':' to intArrayOf('+'.code, ':'.code, '/'.code, '°'.code),
    )

    /**
     * What a plain tap on a T9 key sends, when it should be something other than the digit
     * itself (which is the case for every key that has been assigned real content - see
     * [isPrototyped]). Keys without an override here still tap to their own digit.
     */
    private val CENTER_OVERRIDES = mapOf(
        '1' to 'a'.code,
        '2' to '\''.code,
        '3' to 'e'.code,
        '4' to 'i'.code,
        '5' to '?'.code,
        '6' to 'm'.code,
        '7' to 'q'.code,
        '8' to 'u'.code,
        '9' to 'y'.code,
        '⌨' to KeyCode.EMOJI,
        ':' to '-'.code,
    )

    // Shifted state - currently just the uppercase equivalents of the letter keys, everything
    // else (punctuation, modes key) duplicated unchanged. Edit these independently of the
    // unshifted tables above whenever specific keys need different (not just cased) content
    // while shifted.
    val MAPPING_SHIFTED = mapOf(
        // down/bottom becomes a symbol instead of the digit while shifted (see comment above
        // MAPPING) - everything else about the letter keys (1,3,4,6,7,8) stays plain uppercase
        '1' to intArrayOf('C'.code, '!'.code, 'B'.code, 'D'.code),
        // up=tilde (new 4th accent), left={, right=} - center stays " via CENTER_OVERRIDES_SHIFTED
        '2' to intArrayOf(COMBINING_TILDE, '@'.code, '{'.code, '}'.code),
        '3' to intArrayOf('G'.code, '#'.code, 'F'.code, 'H'.code),
        '4' to intArrayOf('K'.code, '$'.code, 'J'.code, 'L'.code),
        '5' to intArrayOf('≠'.code, '%'.code, '['.code, ']'.code), // brackets instead of parens while shifted
        '6' to intArrayOf('O'.code, '€'.code, 'N'.code, 'P'.code),
        '7' to intArrayOf('S'.code, '&'.code, 'R'.code, 'T'.code),
        '8' to intArrayOf('W'.code, '*'.code, 'V'.code, 'X'.code),
        '9' to intArrayOf('<'.code, '¥'.code, 'Z'.code, '>'.code), // comma/period become </> while shifted
        '0' to intArrayOf('+'.code, '0'.code, ' '.code, '-'.code),
        '⌨' to intArrayOf(KeyCode.T9_NEXT_LAYOUT, KeyCode.T9_PREV_LAYOUT, KeyCode.NOT_SPECIFIED, KeyCode.CLIPBOARD),
        // shifted: center=_ up=× left=\ right=| down=;
        ':' to intArrayOf('×'.code, ';'.code, '\\'.code, '|'.code),
    )

    private val CENTER_OVERRIDES_SHIFTED = mapOf(
        '1' to 'A'.code,
        '2' to '"'.code, // apostrophe becomes a double-quote while shifted
        '3' to 'E'.code,
        '4' to 'I'.code,
        '5' to '¿'.code,
        '6' to 'M'.code,
        '7' to 'Q'.code,
        '8' to 'U'.code,
        '9' to 'Y'.code,
        '⌨' to KeyCode.EMOJI,
        ':' to '_'.code,
    )

    fun getDirectionalCodes(label: Char, shifted: Boolean = false): IntArray? {
        val table = if (shifted) MAPPING_SHIFTED else MAPPING
        // Try single char label directly
        table[label]?.let { return it }
        // Also try first char of multi-char label
        if (label.isLetterOrDigit()) {
            return table[label]
        }
        return null
    }

    /** What to actually show for a given code on the key face/preview - the real character for
     *  almost everything, but a standalone display glyph instead of a bare combining mark
     *  (which would render broken/invisible on its own - it needs a base character to combine
     *  with, which doesn't exist in a label/preview). */
    fun toDisplayChar(code: Int): Char = COMBINING_DISPLAY_GLYPH[code] ?: ACTION_DISPLAY_GLYPH[code] ?: code.toChar()

    /** What a plain tap on this T9 key should emit. Defaults to the digit itself. */
    fun getCenterCode(label: Char, shifted: Boolean = false): Int =
        (if (shifted) CENTER_OVERRIDES_SHIFTED else CENTER_OVERRIDES)[label] ?: label.code

    /**
     * Whether this key has been assigned real content and should get the full treatment:
     * 2-line label, cross-layout hold preview, live swipe-direction indicator, tap = center
     * content instead of the digit. True for the 7 letter keys; false for 2, 5 and 0, which
     * are still plain digit keys until their content is decided. Same set regardless of shift
     * state - only the content differs, not which keys are prototyped.
     */
    fun isPrototyped(label: Char): Boolean = CENTER_OVERRIDES.containsKey(label)

    // Keys where the auto-generated positional letters line (see KeyboardView.drawT9KeyLabel)
    // should be suppressed - the key still gets the cross-layout hold preview and swipe
    // behavior, just no letters line drawn on the key face itself. Empty by default: every
    // currently defined T9 key wants its label shown. Add a char here to opt a specific key
    // out, instead of hardcoding a one-off label string for it.
    private val LABEL_DISABLED = setOf<Char>()

    /** Whether [label]'s auto-generated positional letters line (center, left, top, right -
     *  see KeyboardView.drawT9KeyLabel) should be drawn on the key face. */
    fun isLabelEnabled(label: Char): Boolean = label !in LABEL_DISABLED

    // Keys whose idle face shows a single dedicated icon instead of the normal T9 label
    // (letters line + digit hint) entirely - e.g. the bottom-left "modes" key, whose 4 swipe
    // directions are actions (emoji/clipboard/layout-cycle) rather than characters, so a plain
    // "+" reads better than any auto-generated glyph line. See KeyboardView.onDrawKeyTopVisuals.
    private val FACE_ICON = mapOf(
        '⌨' to helium314.keyboard.latin.R.drawable.sym_keyboard_t9_modes_key,
    )

    fun getFaceIconResId(label: Char): Int? = FACE_ICON[label]

    // Icon names (resolved via KeyboardIconsSet, same theme-aware lookup every other icon in the
    // app uses) for action codes shown in the cross-preview bubble instead of a display glyph -
    // see KeyPreviewView.resolveIconOrChar.
    private val ACTION_ICON_NAME = mapOf(
        KeyCode.EMOJI to "emoji",
        KeyCode.CLIPBOARD to "clipboard",
    )

    // Same idea, but a direct drawable resource instead of a KeyboardIconsSet name - for icons
    // that are dedicated to this one spot rather than shared/themed like the rest of the app's
    // icons (the existing DPAD up/down icons read as thin outline chevrons, not the bold
    // arrowhead wanted here).
    private val ACTION_ICON_RES = mapOf(
        KeyCode.T9_NEXT_LAYOUT to helium314.keyboard.latin.R.drawable.sym_keyboard_t9_arrow_up,
        KeyCode.T9_PREV_LAYOUT to helium314.keyboard.latin.R.drawable.sym_keyboard_t9_arrow_down,
    )

    fun getActionIconResId(code: Int): Int? = ACTION_ICON_RES[code]

    fun getActionIconName(code: Int): String? = ACTION_ICON_NAME[code]

    // Keys that are structurally T9 keys (present in MAPPING, so isT9Key() is true) but should
    // render with no visible label at all - e.g. a currently-unassigned key kept as a T9 key for
    // future content. Empty for now - the bottom-left key used to be in here, but it's assigned
    // real content now (emoji/clipboard/layout-cycling) and draws its own idle icon instead
    // (see KeyboardView.drawT9KeyLabel).
    private val BLANK_LABELS = setOf<Char>()

    fun isBlankLabel(label: Char): Boolean = label in BLANK_LABELS
}
