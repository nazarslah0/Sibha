package com.tasbeeh
import android.graphics.*

private val SEG = arrayOf("abcdef","bc","abged","abgcd","fgbc","afgcd","afgedc","abc","abcdefg","abfgcd")

fun drawDigits(c: Canvas, n: Int, w: Float, h: Float) {
    val left = 0.2092f * w; val top = 0.2784f * h; val right = 0.7959f * w; val bottom = 0.4254f * h
    val slot = (right - left) / 5; val dw = slot * .62f; val dh = minOf((bottom - top) * .8f, dw * 2)
    val y = (top + bottom - dh) / 2; val m = y + dh / 2
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = dw * .2f; strokeCap = Paint.Cap.ROUND }
    val text = n.coerceIn(0, 99999).toString().padStart(5)
    for (i in 0..4) {
        val x = left + i * slot + (slot - dw) / 2; val e = x + dw
        for (s in "abcdefg") {
            p.color = if (text[i] != ' ' && s in SEG[text[i] - '0']) Color.BLACK else 0x14000000
            val l = when (s) {
                'a' -> floatArrayOf(x, y, e, y); 'b' -> floatArrayOf(e, y, e, m); 'c' -> floatArrayOf(e, m, e, y + dh)
                'd' -> floatArrayOf(x, y + dh, e, y + dh); 'e' -> floatArrayOf(x, m, x, y + dh); 'f' -> floatArrayOf(x, y, x, m)
                else -> floatArrayOf(x, m, e, m)
            }
            c.drawLines(l, p)
        }
    }
}
