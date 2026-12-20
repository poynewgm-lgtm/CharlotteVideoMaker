
package com.charlotte.videomaker

import android.net.Uri

object VideoBatchProcessor {

    data class ClipAssignment(
        val video: Uri,
        val voice: Uri,
        val png: Uri,
        val product: Uri
    )

    fun createAssignments(
        videos: List<Uri>,
        voices: List<Uri>,
        pngs: List<Uri>,
        products: List<Uri>
    ): List<ClipAssignment> {

        val count = videos.size

        require(count in 1..50) {
            "เลือกวิดีโอได้ 1-50 คลิป"
        }

        require(voices.size == count) {
            "จำนวนเสียงไม่ตรงกับวิดีโอ"
        }

        require(pngs.size == count) {
            "จำนวน PNG ไม่ตรงกับวิดีโอ"
        }

        require(products.size == count) {
            "จำนวนสินค้าไม่ตรงกับวิดีโอ"
        }

        val shuffledVoices = voices.shuffled()
        val shuffledPngs = pngs.shuffled()

        return videos.mapIndexed { index, video ->
            ClipAssignment(
                video = video,
                voice = shuffledVoices[index],
                png = shuffledPngs[index],
                product = products[index]
            )
        }
    }

    fun replaceVoice(
        assignments: List<ClipAssignment>,
        index: Int,
        newVoice: Uri
    ): List<ClipAssignment> {
        require(index in assignments.indices)
        require(assignments.indices.none {
            it != index && assignments[it].voice == newVoice
        }) {
            "เสียงนี้ถูกใช้กับคลิปอื่นแล้ว"
        }

        return assignments.mapIndexed { i, item ->
            if (i == index) item.copy(voice = newVoice)
            else item
        }
    }

    fun replacePng(
        assignments: List<ClipAssignment>,
        index: Int,
        newPng: Uri
    ): List<ClipAssignment> {
        require(index in assignments.indices)
        require(assignments.indices.none {
            it != index && assignments[it].png == newPng
        }) {
            "PNG นี้ถูกใช้กับคลิปอื่นแล้ว"
        }

        return assignments.mapIndexed { i, item ->
            if (i == index) item.copy(png = newPng)
            else item
        }
    }

    fun replaceProduct(
        assignments: List<ClipAssignment>,
        index: Int,
        newProduct: Uri
    ): List<ClipAssignment> {
        require(index in assignments.indices)

        return assignments.mapIndexed { i, item ->
            if (i == index) item.copy(product = newProduct)
            else item
        }
    }
}
