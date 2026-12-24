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

    private fun darker(color: Int, factor: Float): Int {
        return android.graphics.Color.argb(
            android.graphics.Color.alpha(color),
            (android.graphics.Color.red(color) * factor).toInt().coerceIn(0, 255),
            (android.graphics.Color.green(color) * factor).toInt().coerceIn(0, 255),
            (android.graphics.Color.blue(color) * factor).toInt().coerceIn(0, 255)
        )
    }

    fun draw(
        canvas: Canvas,
        text: String,
        centerX: Float,
        baselineY: Float,
        sourcePaint: Paint,
        fillColor: Int,
        strokeColor: Int,
        glossyDepth: Float = 0f,
        glossyShine: Float = 0f,
        glossyHighlight: Float = 0f,
        glossyShadow: Float = 0f
    ) {
        if (text.isEmpty()) return

        val depth = glossyDepth.coerceIn(0f, 10f)
        val shine = glossyShine.coerceIn(0f, 1f)
        val highlight = glossyHighlight.coerceIn(0f, 1f)
        val shadow = glossyShadow.coerceIn(0f, 1f)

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
        var x = xStart

        for (i in runs.indices) {
            val run = runs[i]
            val basePaint = paints[i]
            val width = basePaint.measureText(run.text)

            if (run.emoji) {
                // Emoji ยังคงสีเดิม ไม่มีเส้นขอบและไม่มีเอฟเฟกต์ 3D
                basePaint.style = Paint.Style.FILL
                basePaint.color = fillColor
                basePaint.shader = null
                canvas.drawText(run.text, x, baselineY, basePaint)
                x += width
                continue
            }

            // เงาตกกระทบ
            if (shadow > 0f) {
                val shadowPaint = Paint(basePaint).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.BLACK
                    alpha = (shadow * 150f).toInt().coerceIn(0, 150)
                    shader = null
                }
                canvas.drawText(
                    run.text,
                    x + depth * 0.35f + 1f,
                    baselineY + depth * 0.55f + 1f,
                    shadowPaint
                )
            }

            // ชั้นความลึกด้านหลังตัวอักษร
            if (depth > 0f) {
                val layers = kotlin.math.ceil(depth.toDouble()).toInt().coerceIn(1, 10)
                val depthPaint = Paint(basePaint).apply {
                    style = Paint.Style.FILL
                    color = darker(fillColor, 0.48f)
                    shader = null
                }
                for (layer in layers downTo 1) {
                    val fraction = layer.toFloat() / layers
                    canvas.drawText(
                        run.text,
                        x + depth * 0.38f * fraction,
                        baselineY + depth * 0.62f * fraction,
                        depthPaint
                    )
                }
            }

            // เส้นขอบข้อความปกติเท่านั้น
            val strokePaint = Paint(basePaint).apply {
                style = Paint.Style.STROKE
                color = strokeColor
                shader = null
            }
            canvas.drawText(run.text, x, baselineY, strokePaint)

            // สีหลักคงสีที่สุ่มได้ พร้อมไล่เฉดเงาและประกายเงาด้านบน
            val fillPaint = Paint(basePaint).apply {
                style = Paint.Style.FILL
                color = fillColor
                shader = if (shine > 0f || highlight > 0f) {
                    val brightAlpha = (shine * highlight * 190f).toInt()
                        .coerceIn(0, 190)
                    val bottom = darker(fillColor, 1f - 0.18f * shine)
                    android.graphics.LinearGradient(
                        0f,
                        baselineY - basePaint.textSize,
                        0f,
                        baselineY,
                        intArrayOf(
                            android.graphics.Color.argb(brightAlpha, 255, 255, 255),
                            fillColor,
                            bottom
                        ),
                        floatArrayOf(0f, 0.42f, 1f),
                        android.graphics.Shader.TileMode.CLAMP
                    )
                } else null
            }
            canvas.drawText(run.text, x, baselineY, fillPaint)
            fillPaint.shader = null

            x += width
        }
    }
}
