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
        android.graphics.Color.rgb(246, 175, 203), // Pastel pink
        android.graphics.Color.rgb(255, 196, 155), // Peach
        android.graphics.Color.rgb(255, 240, 168), // Lemon
        android.graphics.Color.rgb(174, 232, 197), // Mint
        android.graphics.Color.rgb(169, 217, 245), // Baby blue
        android.graphics.Color.rgb(185, 181, 236), // Lavender blue
        android.graphics.Color.rgb(215, 181, 237)  // Lilac
    )

    fun randomTextColors(
        usedPairs: MutableSet<String>,
        forbiddenColors: Set<Int> = emptySet()
    ): Pair<Int, Int> {
        val available = textColorPalette.filter { it !in forbiddenColors }
        val pool = available.ifEmpty { textColorPalette }
        val usedFills = usedPairs.mapNotNull {
            it.substringBefore(":").toIntOrNull()
        }.toSet()
        val fresh = pool.filterNot { it in usedFills }
        val fill = (fresh.ifEmpty { pool }).random()
        val stroke = android.graphics.Color.BLACK
        usedPairs.add("$fill:$stroke")
        return fill to stroke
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
