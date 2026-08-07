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

    // Standalone (spacing) display glyphs for the combining marks above - only for showing on
    // the key face/preview, since drawing a bare combining mark alone looks broken/invisible.
    // Same display characters DeadKeyCombiner itself uses elsewhere in the app.
    private val COMBINING_DISPLAY_GLYPH = mapOf(
        COMBINING_GRAVE to 'ˋ',      // ˋ MODIFIER LETTER GRAVE ACCENT
        COMBINING_ACUTE to '´',      // ´ ACUTE ACCENT
        COMBINING_CIRCUMFLEX to 'ˆ', // ˆ MODIFIER LETTER CIRCUMFLEX ACCENT
    )

    // Opinionated grid9 layout: every letter key taps to its primary letter, the 3 remaining
    // letters are on up/left/right, and swiping down always gives the digit itself (moved off
    // center, since digits are rare). [up, down, left, right]. Center tap is [CENTER_OVERRIDES].
    //
    // Letter keys (7): 1=ABCD 3=EFGH 4=IJKL 6=MNOP 7=QRST 8=UVWX 9=YZ,.
    // Key 9 is a special case (only Y/Z left after the other 6 took 4 each): center=Y, left=Z,
    // up=comma, right=period.
    // Key 5: punctuation - center=? up=! left=( right=). Shifted: left=[ right=] instead.
    // Key 2: accent dead-keys - up=circumflex, left=acute, right=grave, center='/" (see
    // CENTER_OVERRIDES). These aren't the accent characters themselves - they're Unicode
    // COMBINING diacritical marks, which KeyboardActionListenerImpl.onCodeInput already
    // auto-detects (any code in `combiningRange`) and routes through the existing
    // DeadKeyCombiner: press the accent, then a letter, and they combine into e.g. é/è/ê. This
    // reuses HeliBoard's real dead-key system, not something built from scratch for T9.
    // Key 0 is not part of the 3x3 grid.
    val MAPPING = mapOf(
        '1' to intArrayOf('c'.code, '1'.code, 'b'.code, 'd'.code),
        '2' to intArrayOf(COMBINING_CIRCUMFLEX, '2'.code, COMBINING_ACUTE, COMBINING_GRAVE),
        '3' to intArrayOf('g'.code, '3'.code, 'f'.code, 'h'.code),
        '4' to intArrayOf('k'.code, '4'.code, 'j'.code, 'l'.code),
        '5' to intArrayOf('!'.code, '5'.code, '('.code, ')'.code),
        '6' to intArrayOf('o'.code, '6'.code, 'n'.code, 'p'.code),
        '7' to intArrayOf('s'.code, '7'.code, 'r'.code, 't'.code),
        '8' to intArrayOf('w'.code, '8'.code, 'v'.code, 'x'.code),
        '9' to intArrayOf(','.code, '9'.code, 'z'.code, '.'.code),
        '0' to intArrayOf('+'.code, '0'.code, ' '.code, '-'.code),
        // Bottom-left key: intentionally blank for now (content TBD) - still a structural T9 key
        // (isT9Key() stays true via this entry existing) but with nothing assigned to any
        // direction, and no CENTER_OVERRIDE, so it's inert and isT9Prototyped() stays false (no
        // cross-preview bubble). Rendered with no visible label - see T9Mapping.isBlankLabel -
        // and colored like the action/Enter key - see TextKeyData.getDefaultBackground.
        '⌨' to intArrayOf(KeyCode.NOT_SPECIFIED, KeyCode.NOT_SPECIFIED, KeyCode.NOT_SPECIFIED, KeyCode.NOT_SPECIFIED),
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
    )

    // Shifted state - currently just the uppercase equivalents of the letter keys, everything
    // else (punctuation, modes key) duplicated unchanged. Edit these independently of the
    // unshifted tables above whenever specific keys need different (not just cased) content
    // while shifted.
    val MAPPING_SHIFTED = mapOf(
        '1' to intArrayOf('C'.code, '1'.code, 'B'.code, 'D'.code),
        '2' to intArrayOf(COMBINING_CIRCUMFLEX, '2'.code, COMBINING_ACUTE, COMBINING_GRAVE),
        '3' to intArrayOf('G'.code, '3'.code, 'F'.code, 'H'.code),
        '4' to intArrayOf('K'.code, '4'.code, 'J'.code, 'L'.code),
        '5' to intArrayOf('!'.code, '5'.code, '['.code, ']'.code), // brackets instead of parens while shifted
        '6' to intArrayOf('O'.code, '6'.code, 'N'.code, 'P'.code),
        '7' to intArrayOf('S'.code, '7'.code, 'R'.code, 'T'.code),
        '8' to intArrayOf('W'.code, '8'.code, 'V'.code, 'X'.code),
        '9' to intArrayOf(','.code, '9'.code, 'Z'.code, '.'.code),
        '0' to intArrayOf('+'.code, '0'.code, ' '.code, '-'.code),
        '⌨' to intArrayOf(KeyCode.NOT_SPECIFIED, KeyCode.NOT_SPECIFIED, KeyCode.NOT_SPECIFIED, KeyCode.NOT_SPECIFIED),
    )

    private val CENTER_OVERRIDES_SHIFTED = mapOf(
        '1' to 'A'.code,
        '2' to '"'.code, // apostrophe becomes a double-quote while shifted
        '3' to 'E'.code,
        '4' to 'I'.code,
        '5' to '?'.code,
        '6' to 'M'.code,
        '7' to 'Q'.code,
        '8' to 'U'.code,
        '9' to 'Y'.code,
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
    fun toDisplayChar(code: Int): Char = COMBINING_DISPLAY_GLYPH[code] ?: code.toChar()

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

    // Keys that are structurally T9 keys (present in MAPPING, so isT9Key() is true) but should
    // render with no visible label at all - e.g. a currently-unassigned key kept as a T9 key for
    // future content. See KeyboardView.onDrawKeyTopVisuals and TextKeyData.getDefaultBackground
    // (the latter also gives these action-key coloring, since the bottom-left blank key is meant
    // to visually match the Enter key for now).
    private val BLANK_LABELS = setOf('⌨')

    fun isBlankLabel(label: Char): Boolean = label in BLANK_LABELS
}
