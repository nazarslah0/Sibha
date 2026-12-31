package com.tasbeeh
import android.graphics.*

private val SEG = arrayOf("abcdef","bc","abged","abgcd","fgbc","afgcd","afgedc","abc","abcdefg","abfgcd")

fun drawDigits(c: Canvas, n: Int, w: Float, h: Float) {
    val left = 0.2092f * w; val top = 0.2784f * h; val right = 0.7959f * w; val bottom = 0.4254f * h
    val text = n.coerceIn(0, 99999).toString()
    var dh = (bottom - top) * .78f
    var dw = dh * .54f
    val room = (right - left) * .9f
    val need = text.length * dw * 1.28f
    if (need > room) { dw *= room / need; dh *= room / need }
    val t = dw * .24f; val g = t * .12f; val half = t / 2
    val y = (top + bottom - dh) / 2; val m = y + dh / 2; val end = y + dh
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0A0A0A.toInt() }
    fun poly(vararg v: Float) {
        val path = Path().apply { moveTo(v[0], v[1]); for (i in 2 until v.size step 2) lineTo(v[i], v[i + 1]); close() }
        c.drawPath(path, paint)
    }
    fun flat(x: Float, e: Float, cy: Float) = poly(x + g, cy, x + half + g, cy - half, e - half - g, cy - half,
        e - g, cy, e - half - g, cy + half, x + half + g, cy + half)
    fun tall(cx: Float, a: Float, b: Float) = poly(cx, a + g, cx + half, a + half + g, cx + half, b - half - g,
        cx, b - g, cx - half, b - half - g, cx - half, a + half + g)
    c.save()
    c.skew(-.07f, 0f)
    c.translate(.07f * m, 0f)
    text.forEachIndexed { i, ch ->
        val x = right - (right - left) * .05f - (text.length - i) * dw * 1.28f + dw * .14f
        val e = x + dw
        for (s in SEG[ch - '0']) when (s) {
            'a' -> flat(x, e, y + half); 'g' -> flat(x, e, m); 'd' -> flat(x, e, end - half)
            'f' -> tall(x + half, y, m); 'b' -> tall(e - half, y, m)
            'e' -> tall(x + half, m, end); 'c' -> tall(e - half, m, end)
        }
    }
    c.restore()
}
