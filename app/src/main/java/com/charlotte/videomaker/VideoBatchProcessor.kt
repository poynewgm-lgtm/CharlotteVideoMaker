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
}
