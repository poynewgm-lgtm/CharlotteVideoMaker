package com.charlotte.videomaker

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.VideoEncoderSettings

import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

@OptIn(UnstableApi::class)
class VideoExportEngine(private val context: Context) {

    interface Listener {
        fun onProgress(completed: Int, total: Int)
        fun onEta(remainingMillis: Long) {}
        fun onComplete()
        fun onError(message: String)
    }

    companion object {
        private const val FRAME_WIDTH = 1080
        private const val FRAME_HEIGHT = 1920
        private const val PRODUCT_SIZE = 400
        private const val TOP_MARGIN = 40
        private val pastelColors = intArrayOf(
            0xFFF6B8C8.toInt(),
            0xFFAFCBFA.toInt(),
            0xFFC9B8F0.toInt(),
            0xFFB5E5D2.toInt(),
            0xFFF8E3A1.toInt(),
            0xFFFFC6A8.toInt(),
            0xFFDDBBEA.toInt(),
            0xFFB9E3F5.toInt(),
            0xFFC9DDBB.toInt(),
            0xFFF5B5AE.toInt()
        )
    }

    private var transformer: Transformer? = null
    private var completed = 0
    private var total = 0
    private var cancelled = false
    private var currentOutputUri: Uri? = null
    private var currentOutputFile: File? = null
    private var currentOverlayBitmap: Bitmap? = null
    private var assignments: List<VideoBatchProcessor.ClipAssignment> = emptyList()
    private var callback: Listener? = null
    private var brightnessValue = 0f
    private var sharpnessValue = 0f
    private var batchStartTime = 0L

    fun export(
        clips: List<VideoBatchProcessor.ClipAssignment>,
        listener: Listener,
        brightness: Float = 0f,
        sharpness: Float = 0f
    ) {
        if (clips.isEmpty() || clips.size > 50) {
            listener.onError("เลือกคลิป 1–50 คลิป")
            return
        }

        if (brightness !in -1f..1f) {
            listener.onError("ค่าความสว่างไม่ถูกต้อง")
            return
        }
        if (sharpness !in 0f..1f) {
            listener.onError("ค่าความคมชัดไม่ถูกต้อง")
            return
        }

        assignments = clips
        callback = listener
        brightnessValue = brightness
        sharpnessValue = sharpness
        completed = 0
        total = clips.size
        batchStartTime = SystemClock.elapsedRealtime()
        callback?.onEta(0L)
        cancelled = false
        exportNext()
    }

    private fun createOverlay(clip: VideoBatchProcessor.ClipAssignment): Bitmap? {
        if (clip.png == null && clip.product == null &&
            clip.overlayText.isNullOrBlank() && clip.secondOverlayText.isNullOrBlank()) {
            return null
        }

        var png: Bitmap? = null
        var product: Bitmap? = null

        try {
            clip.png?.let { uri ->
                png = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: throw Exception("อ่านไฟล์ PNG ไม่สำเร็จ")

                if (png!!.width != FRAME_WIDTH || png!!.height != FRAME_HEIGHT) {
                    throw Exception("PNG ต้องมีขนาด 1080×1920 พิกเซล")
                }
            }

            clip.product?.let { uri ->
                product = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                } ?: throw Exception("อ่านรูปสินค้าไม่สำเร็จ")
            }

            val result = Bitmap.createBitmap(
                FRAME_WIDTH,
                FRAME_HEIGHT,
                Bitmap.Config.ARGB_8888
            )

            try {
                val canvas = Canvas(result)

                png?.let {
                    canvas.drawBitmap(it, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                }

                product?.let { image ->
                    val left = (FRAME_WIDTH - PRODUCT_SIZE) / 2f
                    val top = TOP_MARGIN.toFloat()
                    val bounds = RectF(left, top, left + PRODUCT_SIZE, top + PRODUCT_SIZE)
                    val radius = 28f
                    val color = pastelColors.random()

                    val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = color
                        style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(bounds, radius, radius, backgroundPaint)

                    val scale = minOf(
                        bounds.width() / image.width,
                        bounds.height() / image.height
                    )
                    val drawWidth = image.width * scale
                    val drawHeight = image.height * scale
                    val destination = RectF(
                        bounds.centerX() - drawWidth / 2f,
                        bounds.centerY() - drawHeight / 2f,
                        bounds.centerX() + drawWidth / 2f,
                        bounds.centerY() + drawHeight / 2f
                    )

                    val clipPath = Path().apply {
                        addRoundRect(bounds, radius, radius, Path.Direction.CW)
                    }
                    val saveCount = canvas.save()
                    canvas.clipPath(clipPath)
                    canvas.drawBitmap(
                        image,
                        null,
                        destination,
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    )
                    canvas.restoreToCount(saveCount)

                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        this.color = color
                        style = Paint.Style.STROKE
                        strokeWidth = 14f
                    }
                    val borderBounds = RectF(bounds).apply { inset(7f, 7f) }
                    canvas.drawRoundRect(
                        borderBounds,
                        radius - 7f,
                        radius - 7f,
                        borderPaint
                    )
                }

                val allTextPresent = !clip.overlayText.isNullOrBlank() ||
                    !clip.secondOverlayText.isNullOrBlank()

                if (allTextPresent) {
                    fun resolveFont(index: Int, fileName: String?): Typeface {
                        val custom = fileName?.let {
                            File(File(context.filesDir, "fonts"), it)
                        }
                        if (custom != null && custom.isFile) {
                            try {
                                return Typeface.createFromFile(custom)
                            } catch (_: Exception) {
                            }
                        }
                        val fonts = arrayOf(
                            Typeface.DEFAULT_BOLD,
                            Typeface.SANS_SERIF,
                            Typeface.SERIF,
                            Typeface.MONOSPACE,
                            Typeface.create("sans-serif-rounded", Typeface.BOLD)
                        )
                        return fonts.getOrElse(index.coerceIn(0, 4)) {
                            Typeface.DEFAULT_BOLD
                        }
                    }

                    fun drawText(
                        text: String?,
                        centerX: Float,
                        centerY: Float,
                        scale: Float,
                        rotation: Float,
                        strokeWidth: Float,
                        fontIndex: Int,
                        fontFileName: String?,
                        fillColor: Int,
                        outlineColor: Int
                    ) {
                        if (text.isNullOrBlank()) return
                        val x = centerX.coerceIn(0f, 1f) * FRAME_WIDTH
                        val y = centerY.coerceIn(0f, 1f) * FRAME_HEIGHT
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            typeface = resolveFont(fontIndex, fontFileName)
                            textSize = 76f * scale.coerceIn(0.3f, 3f)
                            textAlign = Paint.Align.CENTER
                            style = Paint.Style.STROKE
                            this.strokeWidth = strokeWidth.coerceIn(2f, 40f)
                            strokeJoin = Paint.Join.ROUND
                            color = outlineColor
                        }
                        val save = canvas.save()
                        canvas.rotate(rotation, x, y)
                        OverlayTextRenderer.draw(
                            canvas, text, x, y, paint, fillColor, outlineColor,
                            clip.glossyDepth, clip.glossyShine,
                            clip.glossyHighlight, clip.glossyShadow
                        )
                        canvas.restoreToCount(save)
                    }

                    drawText(
                        clip.overlayText,
                        clip.textCenterX, clip.textCenterY,
                        clip.textScale, clip.textRotation,
                        clip.textStrokeWidth, clip.textFontIndex,
                        clip.textFontFileName,
                        clip.textFillColor, clip.textStrokeColor
                    )

                    drawText(
                        clip.secondOverlayText,
                        clip.secondTextCenterX, clip.secondTextCenterY,
                        clip.secondTextScale, clip.secondTextRotation,
                        clip.secondTextStrokeWidth, clip.secondTextFontIndex,
                        clip.secondTextFontFileName,
                        clip.secondTextFillColor, clip.secondTextStrokeColor
                    )
                }

                  return result
            } catch (e: Exception) {
                result.recycle()
                throw e
            }
        } finally {
            png?.recycle()
            product?.recycle()
        }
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

            val outputFile = File(
                context.cacheDir,
                "charlotte_export_$index.mp4"
            )
            currentOutputFile = outputFile

            val overlay = createOverlay(clip)
            currentOverlayBitmap = overlay

            val videoEffects = mutableListOf<androidx.media3.common.Effect>()

            videoEffects.add(
                Presentation.createForWidthAndHeight(
                    FRAME_WIDTH,
                    FRAME_HEIGHT,
                    Presentation.LAYOUT_SCALE_TO_FIT
                )
            )

            if (brightnessValue != 0f) {
                videoEffects.add(Brightness(brightnessValue))
            }
            if (sharpnessValue > 0f) {
                videoEffects.add(SharpnessEffect(sharpnessValue))
            }

            overlay?.let {
                videoEffects.add(
                    OverlayEffect(
                        listOf(BitmapOverlay.createStaticBitmapOverlay(it))
                    )
                )
            }

            val clip15Seconds = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(0)
                .setEndPositionMs(8_000)
                .build()

            val videoMediaItem = MediaItem.Builder()
                .setUri(clip.video)
                .setClippingConfiguration(clip15Seconds)
                .build()

            val videoItem = EditedMediaItem.Builder(
                videoMediaItem
            )
                .setRemoveAudio(true)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            val videoSequence =
                EditedMediaItemSequence.withVideoFrom(listOf(videoItem))

            val sequences = mutableListOf(videoSequence)

            clip.voice?.let { voiceUri ->
                val voiceMediaItem = MediaItem.Builder()
                    .setUri(voiceUri)
                    .setClippingConfiguration(clip15Seconds)
                    .build()

                val voiceItem = EditedMediaItem.Builder(
                    voiceMediaItem
                ).build()

                sequences.add(
                    EditedMediaItemSequence.withAudioFrom(listOf(voiceItem))
                )
            }

            val composition = Composition.Builder(
                sequences
            ).build()

            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(14_000_000)
                        .build()
                )
                .build()

            transformer = Transformer.Builder(context)
                .setEncoderFactory(encoderFactory)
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
                            currentOverlayBitmap?.recycle()
                            currentOverlayBitmap = null
                            transformer = null

                            completed++
                            callback?.onProgress(completed, total)
                            val elapsed = SystemClock.elapsedRealtime() - batchStartTime
                            val average = if (completed > 0) elapsed / completed else 0L
                            val remaining = average * (total - completed)
                            callback?.onEta(remaining)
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

        currentOverlayBitmap?.recycle()
        currentOverlayBitmap = null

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

        currentOverlayBitmap?.recycle()
        currentOverlayBitmap = null

        currentOutputUri?.let {
            try {
                context.contentResolver.delete(it, null, null)
            } catch (_: Exception) {
            }
        }
        currentOutputUri = null
    }
}
