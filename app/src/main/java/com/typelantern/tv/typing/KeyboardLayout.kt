package com.typelantern.tv.typing

enum class Finger(val displayName: String) {
    LeftPinky("left pinky"),
    LeftRing("left ring finger"),
    LeftMiddle("left middle finger"),
    LeftIndex("left index finger"),
    RightIndex("right index finger"),
    RightMiddle("right middle finger"),
    RightRing("right ring finger"),
    RightPinky("right pinky"),
    Thumb("thumb");

    val isLeft: Boolean get() = ordinal <= LeftIndex.ordinal
}

/** One physical key. [base]/[shifted] are the characters it types (null for modifiers). */
class KeySpec(
    val id: Int,
    val row: Int,
    val label: String,
    val base: Char?,
    val shifted: Char?,
    val finger: Finger,
    val width: Float,
    val homeBump: Boolean = false,
)

class KeyRow(val offset: Float, val keys: List<KeySpec>)

/** Where to find a character: the key, plus the Shift key to hold (or -1). */
class KeyTarget(val keyId: Int, val shiftKeyId: Int)

/**
 * Layout abstraction. Add UK, Colemak, etc. by implementing this interface; the engine and the
 * visualizer only depend on it.
 */
interface KeyboardLayout {
    val id: String
    val name: String
    val rows: List<KeyRow>
    val keys: List<KeySpec>
    val unitsWide: Float
    fun locate(c: Char): KeyTarget?
}
