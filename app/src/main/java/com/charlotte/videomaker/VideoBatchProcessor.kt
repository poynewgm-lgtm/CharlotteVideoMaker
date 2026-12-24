package com.charlotte.videomaker

import android.net.Uri

object VideoBatchProcessor {

    data class ClipAssignment(
        val video: Uri,
        val voice: Uri?,
        val png: Uri?,
        val product: Uri?,
        val overlayText: String? = null,
        val secondOverlayText: String? = null,
        val secondTextCenterX: Float = 0.5f,
        val secondTextCenterY: Float = 0.52f,
        val secondTextScale: Float = 1f,
        val secondTextRotation: Float = 0f,
        val secondTextStrokeWidth: Float = 14f,
        val secondTextFontIndex: Int = 0,
        val secondTextFontFileName: String? = null,
        val secondTextFillColor: Int = android.graphics.Color.WHITE,
        val secondTextStrokeColor: Int = android.graphics.Color.BLACK,
        val textCenterX: Float = 0.5f,
        val textCenterY: Float = 0.72f,
        val textScale: Float = 1f,
        val textRotation: Float = 0f,
        val textStrokeWidth: Float = 14f,
        val textFontIndex: Int = 0,
        val textFontFileName: String? = null,
        val textFillColor: Int = android.graphics.Color.WHITE,
        val textStrokeColor: Int = android.graphics.Color.BLACK,
        val glossyDepth: Float = 5f,
        val glossyShine: Float = 0.75f,
        val glossyHighlight: Float = 0.7f,
        val glossyShadow: Float = 0.45f
    )

    private val textColorPalette = listOf(
        "#000000", "#FFFFFF", "#4169E1",
        "#0000FF", "#1E90FF", "#00BFFF", "#87CEEB",
        "#87CEFA", "#4682B4", "#B0C4DE", "#ADD8E6",
        "#B0E0E6", "#AFEEEE", "#00CED1", "#48D1CC",
        "#40E0D0", "#00FFFF", "#E0FFFF", "#5F9EA0",
        "#66CDAA", "#7FFFD4", "#006400", "#556B2F",
        "#8FBC8F", "#2E8B57", "#3CB371", "#20B2AA",
        "#98FB98", "#00FF7F", "#7CFC00", "#00FF00",
        "#7FFF00", "#00FA9A", "#ADFF2F", "#32CD32",
        "#9ACD32", "#228B22", "#6B8E23", "#BDB76B",
        "#EEE8AA", "#FAFAD2", "#FFFFE0", "#FFFF00",
        "#FFD700", "#EEDD82", "#DAA520", "#B8860B",
        "#BC8F8F", "#CD5C5C", "#8B4513", "#A0522D",
        "#CD853F", "#DEB887", "#F5F5DC", "#F5DEB3",
        "#F4A460"
    ).map { android.graphics.Color.parseColor(it) }

    private fun textColorLuminance(color: Int): Double {
        fun channel(value: Int): Double {
            val c = value / 255.0
            return if (c <= 0.04045) c / 12.92
            else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * channel(android.graphics.Color.red(color)) +
            0.7152 * channel(android.graphics.Color.green(color)) +
            0.0722 * channel(android.graphics.Color.blue(color))
    }

    private fun textColorHueDistance(first: Int, second: Int): Float {
        val hsv1 = FloatArray(3)
        val hsv2 = FloatArray(3)
        android.graphics.Color.colorToHSV(first, hsv1)
        android.graphics.Color.colorToHSV(second, hsv2)

        // สีดำและขาวไม่มีเฉดสี จึงไม่ใช้ hue เป็นตัวตัดสิน
        if (hsv1[1] < 0.18f || hsv2[1] < 0.18f) return 180f

        val difference = kotlin.math.abs(hsv1[0] - hsv2[0])
        return minOf(difference, 360f - difference)
    }

    fun randomTextColors(
        usedPairs: MutableSet<String>,
        forbiddenColors: Set<Int> = emptySet()
    ): Pair<Int, Int> {
        val candidates = mutableListOf<Pair<Int, Int>>()

        textColorPalette.forEach { fill ->
            if (fill in forbiddenColors) return@forEach

            textColorPalette.forEach { stroke ->
                if (stroke == fill || stroke in forbiddenColors) return@forEach

                val fillIsLight = textColorLuminance(fill) >= 0.42
                val strokeIsLight = textColorLuminance(stroke) >= 0.42

                // ต้องเป็นสีสว่างตัดกับสีเข้ม
                if (fillIsLight == strokeIsLight) return@forEach

                // ป้องกันสีที่อยู่ในโทนใกล้กัน
                if (textColorHueDistance(fill, stroke) < 18f) return@forEach

                candidates.add(fill to stroke)
            }
        }

        require(candidates.isNotEmpty()) {
            "ไม่พบคู่สีที่ตรงตามเงื่อนไข"
        }

        // เก็บลำดับสีพื้น:สีขอบ เพื่อกระจายสีขอบไม่ให้เขียวซ้ำบ่อย
        fun pairKey(pair: Pair<Int, Int>): String =
            "${pair.first}:${pair.second}"

        val previous = usedPairs.mapNotNull {
            val parts = it.split(":")
            if (parts.size == 2) {
                parts[0].toIntOrNull() to parts[1].toIntOrNull()
            } else null
        }
        val usedFills = previous.mapNotNull { it.first }.toSet()
        val usedStrokes = previous.mapNotNull { it.second }.toSet()
        val unusedPairs = candidates.filter { pairKey(it) !in usedPairs }

        // ให้ความสำคัญกับสีขอบที่ยังไม่เคยใช้ก่อน
        val freshStroke = unusedPairs.filter { it.second !in usedStrokes }
        val freshFill = unusedPairs.filter { it.first !in usedFills }
        val pool = freshStroke.ifEmpty {
            freshFill.ifEmpty {
                unusedPairs.ifEmpty { candidates }
            }
        }
        val chosen = pool.random()
        usedPairs.add(pairKey(chosen))
        return chosen
    }

    fun randomTextColors(): Pair<Int, Int> {
        return randomTextColors(mutableSetOf())
    }

    fun createAssignments(
        videos: List<Uri>,
        voices: List<Uri>,
        pngs: List<Uri>,
        products: List<Uri>,
        textLines: List<String> = emptyList(),
        secondTextLines: List<String> = emptyList()
    ): List<ClipAssignment> {

        val count = videos.size

        require(count in 1..50) {
            "เลือกวิดีโอได้ 1-50 คลิป"
        }

        require(pngs.isEmpty() || pngs.size == count) {
            "จำนวน PNG ต้องเท่ากับจำนวนวิดีโอ หรือไม่เลือก PNG เลย"
        }

        require(products.isEmpty() || products.size == count) {
            "จำนวนรูปสินค้าต้องเท่ากับจำนวนวิดีโอ หรือไม่เลือกรูปสินค้าเลย"
        }

        val cleanTexts = textLines.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanSecondTexts = secondTextLines.map { it.trim() }.filter { it.isNotEmpty() }

        val usedColorPairs = mutableSetOf<String>()
        return videos.mapIndexed { index, video ->
            val textColors = randomTextColors(usedColorPairs)
            val secondTextColors = randomTextColors(
                usedColorPairs,
                setOf(textColors.first, textColors.second)
            )
            ClipAssignment(
                video = video,
                voice = voices.randomOrNull(),
                png = pngs.shuffled().getOrNull(index),
                product = products.getOrNull(index),
                overlayText = cleanTexts.randomOrNull(),
                secondOverlayText = cleanSecondTexts.randomOrNull(),
                textFillColor = textColors.first,
                textStrokeColor = textColors.second,
                secondTextFillColor = secondTextColors.first,
                secondTextStrokeColor = secondTextColors.second
            )
        }
    }

    fun replaceVoice(
        assignments: List<ClipAssignment>,
        index: Int,
        newVoice: Uri
    ): List<ClipAssignment> {
        require(index in assignments.indices)
        return assignments.mapIndexed { i, item ->
            if (i == index) item.copy(voice = newVoice) else item
        }
    }

    fun replacePng(
        assignments: List<ClipAssignment>,
        index: Int,
        newPng: Uri
    ): List<ClipAssignment> {
        require(index in assignments.indices)
        return assignments.mapIndexed { i, item ->
            if (i == index) item.copy(png = newPng) else item
        }
    }

    fun replaceProduct(
        assignments: List<ClipAssignment>,
        index: Int,
        newProduct: Uri
    ): List<ClipAssignment> {
        require(index in assignments.indices)
        return assignments.mapIndexed { i, item ->
            if (i == index) item.copy(product = newProduct) else item
        }
    }
}
