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
        val textStrokeColor: Int = android.graphics.Color.BLACK
    )

    fun randomTextColors(): Pair<Int, Int> {
        val pairs = listOf(
            android.graphics.Color.BLACK to android.graphics.Color.WHITE,
            android.graphics.Color.WHITE to android.graphics.Color.BLACK,
            0xFFFFD6E7.toInt() to 0xFF176B45.toInt(),
            0xFF176B45.toInt() to 0xFFFFD6E7.toInt(),
            0xFFFFE680.toInt() to 0xFF59318F.toInt(),
            0xFF59318F.toInt() to 0xFFFFE680.toInt(),
            0xFF9EDCFF.toInt() to 0xFFB84A16.toInt(),
            0xFFB84A16.toInt() to 0xFF9EDCFF.toInt(),
            0xFFFFB58A.toInt() to 0xFF263B8C.toInt(),
            0xFF263B8C.toInt() to 0xFFFFB58A.toInt(),
            0xFFC8F7D2.toInt() to 0xFF713B9B.toInt(),
            0xFF713B9B.toInt() to 0xFFC8F7D2.toInt()
        )
        return pairs.random()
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

        return videos.mapIndexed { index, video ->
            val textColors = randomTextColors()
            val secondTextColors = randomTextColors()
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
