package com.typelantern.tv.typing

import com.typelantern.tv.typing.Finger.LeftIndex as LI
import com.typelantern.tv.typing.Finger.LeftMiddle as LM
import com.typelantern.tv.typing.Finger.LeftPinky as LP
import com.typelantern.tv.typing.Finger.LeftRing as LR
import com.typelantern.tv.typing.Finger.RightIndex as RI
import com.typelantern.tv.typing.Finger.RightMiddle as RM
import com.typelantern.tv.typing.Finger.RightPinky as RP
import com.typelantern.tv.typing.Finger.RightRing as RR

object UsQwertyLayout : KeyboardLayout {
    override val id = "us-qwerty"
    override val name = "US QWERTY"
    override val unitsWide = 15f
    override val rows: List<KeyRow> = buildRows()
    override val keys: List<KeySpec> = rows.flatMap { it.keys }

    private val lookup: Map<Char, KeyTarget> = buildLookup()

    override fun locate(c: Char): KeyTarget? = lookup[c]

    private fun buildRows(): List<KeyRow> {
        var id = 0
        fun key(row: Int, label: String, base: Char?, shifted: Char?, f: Finger, w: Float = 1f, bump: Boolean = false) =
            KeySpec(id++, row, label, base, shifted, f, w, bump)
        fun sym(row: Int, pair: String, f: Finger) = key(row, pair[0].toString(), pair[0], pair[1], f)
        fun letter(row: Int, c: Char, f: Finger, bump: Boolean = false) =
            key(row, c.uppercaseChar().toString(), c, c.uppercaseChar(), f, 1f, bump)

        val r0 = listOf(
            sym(0, "`~", LP), sym(0, "1!", LP), sym(0, "2@", LR), sym(0, "3#", LM), sym(0, "4$", LI),
            sym(0, "5%", LI), sym(0, "6^", RI), sym(0, "7&", RI), sym(0, "8*", RM), sym(0, "9(", RR),
            sym(0, "0)", RP), sym(0, "-_", RP), sym(0, "=+", RP), key(0, "Back", null, null, RP, 2f),
        )
        val r1 = listOf(
            key(1, "Tab", null, null, LP, 1.5f),
            letter(1, 'q', LP), letter(1, 'w', LR), letter(1, 'e', LM), letter(1, 'r', LI), letter(1, 't', LI),
            letter(1, 'y', RI), letter(1, 'u', RI), letter(1, 'i', RM), letter(1, 'o', RR), letter(1, 'p', RP),
            sym(1, "[{", RP), sym(1, "]}", RP), key(1, "\\", '\\', '|', RP, 1.5f),
        )
        val r2 = listOf(
            key(2, "Caps", null, null, LP, 1.75f),
            letter(2, 'a', LP), letter(2, 's', LR), letter(2, 'd', LM), letter(2, 'f', LI, bump = true),
            letter(2, 'g', LI), letter(2, 'h', RI), letter(2, 'j', RI, bump = true), letter(2, 'k', RM),
            letter(2, 'l', RR), sym(2, ";:", RP), sym(2, "'\"", RP), key(2, "Enter", null, null, RP, 2.25f),
        )
        val r3 = listOf(
            key(3, "Shift", null, null, LP, 2.25f),
            letter(3, 'z', LP), letter(3, 'x', LR), letter(3, 'c', LM), letter(3, 'v', LI), letter(3, 'b', LI),
            letter(3, 'n', RI), letter(3, 'm', RI), sym(3, ",<", RM), sym(3, ".>", RR), sym(3, "/?", RP),
            key(3, "Shift", null, null, RP, 2.75f),
        )
        val r4 = listOf(key(4, "Space", ' ', null, Finger.Thumb, 6.25f))
        return listOf(KeyRow(0f, r0), KeyRow(0f, r1), KeyRow(0f, r2), KeyRow(0f, r3), KeyRow(3.75f, r4))
    }

    private fun buildLookup(): Map<Char, KeyTarget> {
        val shifts = keys.filter { it.label == "Shift" }
        val leftShift = shifts.first().id
        val rightShift = shifts.last().id
        val map = HashMap<Char, KeyTarget>()
        for (k in keys) {
            k.base?.let { map[it] = KeyTarget(k.id, -1) }
            // Hold Shift with the opposite hand.
            k.shifted?.let { map[it] = KeyTarget(k.id, if (k.finger.isLeft) rightShift else leftShift) }
        }
        return map
    }
}
