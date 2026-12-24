package com.charlotte.videomaker

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader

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

            // เงาตกกระทบแบบนุ่ม
            if (shadow > 0f) {
                val shadowPaint = Paint(basePaint).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.BLACK
                    alpha = (shadow * 175f).toInt().coerceIn(0, 175)
                    shader = null
                }
                canvas.drawText(
                    run.text,
                    x + depth * 0.48f + 1.5f,
                    baselineY + depth * 0.72f + 2f,
                    shadowPaint
                )
            }

            // เนื้อเจลลี่ด้านข้าง: ซ้อนหลายชั้นเพื่อให้เห็นความหนาจริง
            if (depth > 0f) {
                val layers = (depth * 2.2f).toInt().coerceIn(2, 22)
                for (layer in layers downTo 1) {
                    val fraction = layer.toFloat() / layers
                    val depthPaint = Paint(basePaint).apply {
                        style = Paint.Style.FILL
                        color = darker(fillColor, 0.34f + 0.20f * (1f - fraction))
                        shader = null
                    }
                    canvas.drawText(
                        run.text,
                        x + depth * 0.72f * fraction,
                        baselineY + depth * 0.88f * fraction,
                        depthPaint
                    )
                }
            }

            // สีเนื้อหลักแบบลูกกวาดเคลือบเงา
            val brightAlpha = (shine * highlight * 225f).toInt().coerceIn(0, 225)
            val fillPaint = Paint(basePaint).apply {
                style = Paint.Style.FILL
                color = fillColor
                shader = if (shine > 0f || highlight > 0f) android.graphics.LinearGradient(
                    0f,
                    baselineY - basePaint.textSize * 0.95f,
                    0f,
                    baselineY + basePaint.textSize * 0.08f,
                    intArrayOf(
                        android.graphics.Color.argb(brightAlpha, 255, 255, 255),
                        fillColor,
                        darker(fillColor, 0.82f),
                        darker(fillColor, 0.58f)
                    ),
                    floatArrayOf(0f, 0.22f, 0.72f, 1f),
                    android.graphics.Shader.TileMode.CLAMP
                ) else null
            }
            // สร้างรูปทรงตัวอักษรจาก Glyph Path เพื่อทำมิติ Puffy
            val glyphPath = Path()
            basePaint.getTextPath(run.text, 0, run.text.length, x, baselineY, glyphPath)

            // ชั้น extrusion ด้านข้าง: ซ้อน Path หลายระดับให้เห็นความหนา
            val extrusion = (depth * 0.9f).coerceIn(1f, 9f)
            val layers = (extrusion * 2.5f).toInt().coerceIn(3, 22)

            for (layer in layers downTo 1) {
                val fraction = layer.toFloat() / layers
                val sidePaint = Paint(basePaint).apply {
                    style = Paint.Style.FILL
                    color = darker(fillColor, 0.38f + 0.22f * (1f - fraction))
                    shader = null
                    isAntiAlias = true
                }
                canvas.save()
                canvas.translate(
                    extrusion * fraction,
                    extrusion * 0.82f * fraction
                )
                canvas.drawPath(glyphPath, sidePaint)
                canvas.restore()
            }

            // ขอบเนื้อพองมนรอบรูปทรง
            val puffyPaint = Paint(basePaint).apply {
                style = Paint.Style.STROKE
                color = darker(fillColor, 0.72f)
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                strokeWidth = basePaint.textSize * 0.18f
                shader = null
                isAntiAlias = true
            }
            canvas.drawPath(glyphPath, puffyPaint)

            // ขอบนอกสีดำเท่านั้น
            val strokePaint = Paint(basePaint).apply {
                style = Paint.Style.STROKE
                color = android.graphics.Color.BLACK
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                strokeWidth = sourcePaint.strokeWidth
                shader = null
                isAntiAlias = true
            }
            canvas.drawPath(glyphPath, strokePaint)

            // ผิวหน้าตัวอักษรสีพาสเทลแบบเจลลี่
            canvas.drawPath(glyphPath, fillPaint)

            // จำกัดแสงสะท้อนให้อยู่ภายในรูปทรงตัวอักษร
            if (shine > 0f || highlight > 0f) {
                canvas.save()
                canvas.clipPath(glyphPath)

                // แถบสะท้อนแสงหลักแบบผิวลิปกลอส
                val glossAlpha = (shine * highlight * 205f).toInt().coerceIn(0, 205)
                val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = android.graphics.LinearGradient(
                        0f,
                        baselineY - basePaint.textSize * 0.92f,
                        0f,
                        baselineY - basePaint.textSize * 0.42f,
                        intArrayOf(
                            android.graphics.Color.argb(glossAlpha, 255, 255, 255),
                            android.graphics.Color.argb((glossAlpha * 0.48f).toInt(), 255, 255, 255),
                            android.graphics.Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                val band = RectF(
                    x + width * 0.08f,
                    baselineY - basePaint.textSize * 0.91f,
                    x + width * 0.88f,
                    baselineY - basePaint.textSize * 0.48f
                )
                canvas.drawRoundRect(
                    band,
                    basePaint.textSize * 0.20f,
                    basePaint.textSize * 0.20f,
                    glossPaint
                )

                // จุดสะท้อนแสงโค้งมนเหมือนผิวเจล
                val spotAlpha = (shine * highlight * 175f).toInt().coerceIn(0, 175)
                val spotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        x + width * 0.30f,
                        baselineY - basePaint.textSize * 0.69f,
                        (width * 0.30f).coerceAtLeast(1f),
                        intArrayOf(
                            android.graphics.Color.argb(spotAlpha, 255, 255, 255),
                            android.graphics.Color.argb((spotAlpha * 0.30f).toInt(), 255, 255, 255),
                            android.graphics.Color.TRANSPARENT
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawOval(
                    RectF(
                        x + width * 0.08f,
                        baselineY - basePaint.textSize * 0.84f,
                        x + width * 0.66f,
                        baselineY - basePaint.textSize * 0.54f
                    ),
                    spotPaint
                )

                // เส้นสะท้อนแสงเล็กด้านบน เพิ่มความรู้สึกเหมือนเคลือบเรซิน
                val edgePaint = Paint(basePaint).apply {
                    style = Paint.Style.FILL
                    color = android.graphics.Color.argb(
                        (highlight * 105f).toInt().coerceIn(0, 105),
                        255, 255, 255
                    )
                    shader = null
                }
                canvas.drawText(
                    run.text,
                    x,
                    baselineY - basePaint.textSize * 0.018f,
                    edgePaint
                )
                canvas.restore()
            }
            x += width
        }
    }
}
