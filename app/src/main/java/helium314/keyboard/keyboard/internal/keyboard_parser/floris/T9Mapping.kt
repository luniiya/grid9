package helium314.keyboard.keyboard.internal.keyboard_parser.floris

/**
 * T9 directional code mapping. Each T9 key has 5 possible outputs:
 * [0]=up, [1]=down, [2]=left, [3]=right. Center tap uses [getCenterCode] (defaults to the
 * digit itself, unless overridden - see [CENTER_OVERRIDES]).
 * NOT_SPECIFIED means that direction is disabled.
 */
object T9Mapping {
    // Classic T9 phone mapping: digit -> [up, down, left, right]
    // Center tap emits the digit itself (mCode) unless overridden below.
    val MAPPING = mapOf(
        '2' to intArrayOf('b'.code, '2'.code, 'a'.code, 'c'.code),
        '3' to intArrayOf('e'.code, '3'.code, 'd'.code, 'f'.code),
        '4' to intArrayOf('h'.code, '4'.code, 'g'.code, 'i'.code),
        '5' to intArrayOf('k'.code, '5'.code, 'j'.code, 'l'.code),
        '6' to intArrayOf('n'.code, '6'.code, 'm'.code, 'o'.code),
        '7' to intArrayOf('q'.code, '7'.code, 'p'.code, 'r'.code),
        '8' to intArrayOf('u'.code, '8'.code, 't'.code, 'v'.code),
        '9' to intArrayOf('x'.code, '9'.code, 'w'.code, 'y'.code),
        // PROTOTYPE (key 1 only, for now): tap = center letter, up/left/right = other letters,
        // down swipe = the digit. Dummy A/B/C/D letters, not final content - see CENTER_OVERRIDES.
        '1' to intArrayOf('c'.code, '1'.code, 'b'.code, 'd'.code),
        '0' to intArrayOf('+'.code, '0'.code, ' '.code, '-'.code),
    )

    /**
     * What a plain tap on a T9 key sends, when it should be something other than the digit
     * itself. Currently only key '1' is prototyped this way (tap = 'a'); every other key still
     * taps to its own digit, with letters reachable only via swipe (classic T9 behavior).
     */
    private val CENTER_OVERRIDES = mapOf(
        '1' to 'a'.code,
    )

    fun getDirectionalCodes(label: Char): IntArray? {
        // Try single char label directly
        MAPPING[label]?.let { return it }
        // Also try first char of multi-char label
        if (label.isLetterOrDigit()) {
            return MAPPING[label]
        }
        return null
    }

    /** What a plain tap on this T9 key should emit. Defaults to the digit itself. */
    fun getCenterCode(label: Char): Int = CENTER_OVERRIDES[label] ?: label.code

    /**
     * Whether this key is part of the current UX prototype (2-line label, cross-layout hold
     * preview, tap = center letter). Only key '1' for now - every other T9 key keeps its plain
     * digit label and no preview, same as before this prototype started.
     */
    fun isPrototyped(label: Char): Boolean = CENTER_OVERRIDES.containsKey(label)
}