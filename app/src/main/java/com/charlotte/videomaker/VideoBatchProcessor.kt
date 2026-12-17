package com.charlotte.videomaker

import android.net.Uri

object VideoBatchProcessor {

    data class ClipAssignment(
        val video: Uri,
        val voice: Uri,
        val png: Uri
    )

    fun createAssignments(
        videos: List<Uri>,
        voices: List<Uri>,
        pngs: List<Uri>
    ): List<ClipAssignment> {

        require(videos.size == 50) {
            "ต้องเลือกวิดีโอ 50 ไฟล์"
        }
        require(voices.size == 50) {
            "ต้องเลือกเสียงพากย์ 50 ไฟล์"
        }
        require(pngs.size == 50) {
            "ต้องเลือก PNG 50 ไฟล์"
        }

        val shuffledVoices = voices.shuffled()
        val shuffledPngs = pngs.shuffled()

        return videos.mapIndexed { index, video ->
            ClipAssignment(
                video = video,
                voice = shuffledVoices[index],
                png = shuffledPngs[index]
            )
        }
    }
}
