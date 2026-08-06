package helium314.keyboard.keyboard.internal.keyboard_parser.floris

/**
 * T9 directional code mapping. Each T9 key has 5 possible outputs:
 * [0]=up, [1]=down, [2]=left, [3]=right. Center tap uses mCode.
 * NOT_SPECIFIED means that direction is disabled.
 */
object T9Mapping {
    // Classic T9 phone mapping: digit -> [up, down, left, right]
    // Center tap emits the digit itself (mCode)
    val MAPPING = mapOf(
        '2' to intArrayOf('b'.code, '2'.code, 'a'.code, 'c'.code),
        '3' to intArrayOf('e'.code, '3'.code, 'd'.code, 'f'.code),
        '4' to intArrayOf('h'.code, '4'.code, 'g'.code, 'i'.code),
        '5' to intArrayOf('k'.code, '5'.code, 'j'.code, 'l'.code),
        '6' to intArrayOf('n'.code, '6'.code, 'm'.code, 'o'.code),
        '7' to intArrayOf('q'.code, '7'.code, 'p'.code, 'r'.code),
        '8' to intArrayOf('u'.code, '8'.code, 't'.code, 'v'.code),
        '9' to intArrayOf('x'.code, '9'.code, 'w'.code, 'y'.code),
        '1' to intArrayOf('!'.code, '1'.code, '.'.code, ','.code),
        '0' to intArrayOf('+'.code, '0'.code, ' '.code, '-'.code),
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
}