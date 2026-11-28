package com.typelantern.tv.typing

/** 4x4 numeric keypad (right hand: index 7/4/1, middle 8/5/2, ring 9/6/3/., pinky operators, thumb 0). */
object NumpadLayout : KeyboardLayout {
    override val id = "numpad"
    override val name = "Numeric keypad"
    override val unitsWide = 4f
    override val rows: List<KeyRow> = buildRows()
    override val keys: List<KeySpec> = rows.flatMap { it.keys }
    private val lookup: Map<Char, KeyTarget> = keys.mapNotNull { k -> k.base?.let { it to KeyTarget(k.id, -1) } }.toMap()

    override fun locate(c: Char): KeyTarget? = lookup[c]

    private fun buildRows(): List<KeyRow> {
        var id = 0
        fun k(row: Int, c: Char, f: Finger, w: Float = 1f, bump: Boolean = false) =
            KeySpec(id++, row, c.toString(), c, null, f, w, bump)
        return listOf(
            KeyRow(0f, listOf(k(0, '7', Finger.RightIndex), k(0, '8', Finger.RightMiddle), k(0, '9', Finger.RightRing), k(0, '/', Finger.RightPinky))),
            KeyRow(0f, listOf(k(1, '4', Finger.RightIndex), k(1, '5', Finger.RightMiddle, bump = true), k(1, '6', Finger.RightRing), k(1, '*', Finger.RightPinky))),
            KeyRow(0f, listOf(k(2, '1', Finger.RightIndex), k(2, '2', Finger.RightMiddle), k(2, '3', Finger.RightRing), k(2, '-', Finger.RightPinky))),
            KeyRow(0f, listOf(k(3, '0', Finger.Thumb, 2f), k(3, '.', Finger.RightRing), k(3, '+', Finger.RightPinky))),
        )
    }
}

object KeyboardLayouts {
    fun byId(id: String): KeyboardLayout = if (id == NumpadLayout.id) NumpadLayout else UsQwertyLayout
}
