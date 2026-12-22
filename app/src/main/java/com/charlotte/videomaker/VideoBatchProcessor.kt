package com.charlotte.videomaker

import android.net.Uri

object VideoBatchProcessor {

    data class ClipAssignment(
        val video: Uri,
        val voice: Uri?,
        val png: Uri?,
        val product: Uri?,
        val overlayText: String? = null,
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

    fun createAssignments(
        videos: List<Uri>,
        voices: List<Uri>,
        pngs: List<Uri>,
        products: List<Uri>,
        textLines: List<String> = emptyList()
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

        return videos.mapIndexed { index, video ->
            ClipAssignment(
                video = video,
                voice = voices.randomOrNull(),
                png = pngs.shuffled().getOrNull(index),
                product = products.getOrNull(index),
                overlayText = cleanTexts.randomOrNull(),
                textFillColor = listOf(
                    android.graphics.Color.WHITE,
                    android.graphics.Color.YELLOW,
                    android.graphics.Color.CYAN,
                    android.graphics.Color.MAGENTA,
                    android.graphics.Color.GREEN,
                    0xFFFFA07A.toInt()
                ).random(),
                textStrokeColor = listOf(
                    android.graphics.Color.BLACK,
                    android.graphics.Color.WHITE,
                    0xFF202020.toInt()
                ).random()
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
