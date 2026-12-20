package com.charlotte.videomaker

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

@OptIn(UnstableApi::class)
class VideoExportEngine(private val context: Context) {

    interface Listener {
        fun onProgress(completed: Int, total: Int)
        fun onComplete()
        fun onError(message: String)
    }

    private var transformer: Transformer? = null
    private var completed = 0
    private var total = 0
    private var cancelled = false
    private var currentOutputUri: Uri? = null
    private var currentOutputFile: File? = null
    private var assignments: List<VideoBatchProcessor.ClipAssignment> = emptyList()
    private var callback: Listener? = null

    fun export(
        clips: List<VideoBatchProcessor.ClipAssignment>,
        listener: Listener
    ) {
        if (clips.isEmpty() || clips.size > 50) {
            listener.onError("เลือกคลิป 1–50 คลิป")
            return
        }

        assignments = clips
        callback = listener
        completed = 0
        total = clips.size
        cancelled = false
        exportNext()
    }

    private fun exportNext() {
        if (cancelled) return

        if (completed >= total) {
            callback?.onComplete()
            return
        }

        val clip = assignments[completed]
        val index = completed

        try {
            val values = ContentValues().apply {
                put(
                    MediaStore.Video.Media.DISPLAY_NAME,
                    "Charlotte_${(index + 1).toString().padStart(3, '0')}.mp4"
                )
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "Movies/CharlotteVideoMaker"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }

            val outputUri = context.contentResolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: throw Exception("สร้างไฟล์ปลายทางไม่สำเร็จ")

            currentOutputUri = outputUri
            val outputFile = File(context.cacheDir, "charlotte_export_$index.mp4")
            currentOutputFile = outputFile

            val videoItem = EditedMediaItem.Builder(
                MediaItem.fromUri(clip.video)
            )
                .setRemoveAudio(true)
                .build()

            val voiceItem = EditedMediaItem.Builder(
                MediaItem.fromUri(clip.voice)
            ).build()

            val videoSequence =
                EditedMediaItemSequence.withVideoFrom(listOf(videoItem))

            val voiceSequence =
                EditedMediaItemSequence.withAudioFrom(listOf(voiceItem))

            val composition = Composition.Builder(
                videoSequence,
                voiceSequence
            ).build()

            transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {

                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult
                    ) {
                        try {
                            if (cancelled) return

                            context.contentResolver.openOutputStream(outputUri)?.use { out ->
                                outputFile.inputStream().use { input ->
                                    input.copyTo(out)
                                }
                            } ?: throw Exception("เปิดไฟล์ปลายทางไม่ได้")

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val update = ContentValues().apply {
                                    put(MediaStore.Video.Media.IS_PENDING, 0)
                                }
                                context.contentResolver.update(
                                    outputUri,
                                    update,
                                    null,
                                    null
                                )
                            }

                            outputFile.delete()
                            currentOutputFile = null
                            currentOutputUri = null
                            transformer = null

                            completed++
                            callback?.onProgress(completed, total)
                            exportNext()

                        } catch (e: Exception) {
                            fail(e.message ?: "บันทึกคลิปไม่สำเร็จ")
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        fail(exportException.message ?: "Export ไม่สำเร็จ")
                    }
                })
                .build()

            transformer?.start(composition, outputFile.absolutePath)

        } catch (e: Exception) {
            fail(e.message ?: "เตรียม Export ไม่สำเร็จ")
        }
    }

    private fun fail(message: String) {
        currentOutputFile?.delete()
        currentOutputFile = null

        currentOutputUri?.let {
            try {
                context.contentResolver.delete(it, null, null)
            } catch (_: Exception) {
            }
        }
        currentOutputUri = null
        transformer = null

        if (!cancelled) {
            callback?.onError(message)
        }
    }

    fun cancel() {
        cancelled = true
        transformer?.cancel()
        transformer = null
        currentOutputFile?.delete()
        currentOutputFile = null

        currentOutputUri?.let {
            try {
                context.contentResolver.delete(it, null, null)
            } catch (_: Exception) {
            }
        }
        currentOutputUri = null
    }
}
