package com.charlotte.videomaker

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface

object OverlayTextRenderer {
    private data class Run(val text: String, val emoji: Boolean)

    private fun isEmoji(cp: Int): Boolean {
        return cp in 0x1F000..0x1FAFF ||
            cp in 0x2600..0x27BF ||
            cp in 0x2300..0x23FF ||
            cp in 0x2B00..0x2BFF ||
            cp in 0x1F1E6..0x1F1FF
    }

    private fun isModifier(cp: Int): Boolean {
        return cp == 0xFE0E || cp == 0xFE0F ||
            cp in 0x1F3FB..0x1F3FF || cp == 0x20E3
    }

    private fun isKeycapBase(cp: Int): Boolean {
        return cp == 35 || cp == 42 || cp in 48..57
    }

    private fun startsEmoji(text: String, index: Int): Boolean {
        val cp = text.codePointAt(index)
        if (isEmoji(cp)) return true
        if (!isKeycapBase(cp)) return false

        val next = index + Character.charCount(cp)
        if (next >= text.length) return false

        val n = text.codePointAt(next)
        if (n == 0x20E3) return true

        return n == 0xFE0F &&
            next + Character.charCount(n) < text.length &&
            text.codePointAt(next + Character.charCount(n)) == 0x20E3
    }

    private fun readRuns(text: String): List<Run> {
        val result = mutableListOf<Run>()
        var i = 0

        while (i < text.length) {
            val start = i
            val emoji = startsEmoji(text, i)
            var cp = text.codePointAt(i)
            i += Character.charCount(cp)

            if (emoji) {
                if (cp in 0x1F1E6..0x1F1FF && i < text.length) {
                    val next = text.codePointAt(i)
                    if (next in 0x1F1E6..0x1F1FF) {
                        i += Character.charCount(next)
                    }
                }

                while (i < text.length) {
                    cp = text.codePointAt(i)
                    if (isModifier(cp)) {
                        i += Character.charCount(cp)
                    } else if (cp == 0x200D) {
                        i += Character.charCount(cp)
                        if (i < text.length) {
                            cp = text.codePointAt(i)
                            i += Character.charCount(cp)
                        }
                    } else {
                        break
                    }
                }
            } else {
                while (i < text.length && !startsEmoji(text, i)) {
                    cp = text.codePointAt(i)
                    i += Character.charCount(cp)
                }
            }

            result.add(Run(text.substring(start, i), emoji))
        }

        return result
    }

    fun draw(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baselineY: Float,
        sourcePaint: Paint,
        fillColor: Int,
        strokeColor: Int
    ) {
        if (text.isEmpty()) return

        val runs = readRuns(text)
        val paints = runs.map { run ->
            Paint(sourcePaint).apply {
                textAlign = Paint.Align.LEFT
                if (run.emoji) typeface = Typeface.DEFAULT
            }
        }

        val totalWidth = runs.indices.sumOf {
            paints[it].measureText(runs[it].text).toDouble()
        }.toFloat()

        val xStart = centerX - totalWidth / 2f

        // เส้นขอบเฉพาะข้อความปกติ
        var x = xStart
        for (i in runs.indices) {
            val paint = paints[i]
            if (!runs[i].emoji) {
                paint.style = Paint.Style.STROKE
                paint.color = strokeColor
                canvas.drawText(runs[i].text, x, baselineY, paint)
            }
            x += paint.measureText(runs[i].text)
        }

        // วาดสีข้อความและ Emoji โดยไม่มีเส้นขอบ Emoji
        x = xStart
        for (i in runs.indices) {
            val paint = paints[i]
            paint.style = Paint.Style.FILL
            paint.color = fillColor
            canvas.drawText(runs[i].text, x, baselineY, paint)
            x += paint.measureText(runs[i].text)
        }
    }
}
