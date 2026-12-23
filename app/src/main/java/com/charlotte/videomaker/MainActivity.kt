package com.charlotte.videomaker

import android.content.Intent
import android.net.Uri
import android.graphics.Paint
import android.graphics.Canvas
import android.view.MotionEvent
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File

class MainActivity : ComponentActivity() {

    private val videos = mutableListOf<Uri>()
    private val audios = mutableListOf<Uri>()
    private val pngs = mutableListOf<Uri>()
    private val products = mutableListOf<Uri>()
    private val textLines = mutableListOf<String>()
    private var textCenterX = 0.5f
    private var textCenterY = 0.72f
    private var textScale = 1f
    private var textRotation = 0f
    private var textStrokeWidth = 14f
    private var textFontIndex = 0
    private var textFontFileName: String? = null
    private var previewReturnView: View? = null
    private var previewScrollLocked = false

    private inner class PreviewScrollView(context: android.content.Context) : ScrollView(context) {
        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            return if (previewScrollLocked) false else super.onInterceptTouchEvent(event)
        }
        override fun onTouchEvent(event: MotionEvent): Boolean {
            return if (previewScrollLocked) false else super.onTouchEvent(event)
        }
    }

    private var assignments: List<VideoBatchProcessor.ClipAssignment> = emptyList()
    private var editingIndex = -1
    private lateinit var homeView: ScrollView
    private var exportEngine: VideoExportEngine? = null

    private lateinit var videoCount: TextView
    private lateinit var audioCount: TextView
    private lateinit var pngCount: TextView
    private lateinit var productCount: TextView

    private val purple = Color.rgb(139, 92, 246)
    private val dark = Color.rgb(73, 50, 79)
    private val gold = Color.rgb(212, 175, 55)
    private val pink = Color.rgb(236, 72, 153)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun grantRead(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
    }

    private val pickVideos =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            if (it.size <= 50) {
                videos.clear()
                videos.addAll(it)
                it.forEach { uri -> grantRead(uri) }
            } else {
                Toast.makeText(this, "เลือกได้สูงสุด 50 คลิป", Toast.LENGTH_LONG).show()
            }
            updateCounts()
        }

    private val pickAudios =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            if (it.size <= 50) {
                audios.clear()
                audios.addAll(it)
                it.forEach { uri -> grantRead(uri) }
            } else {
                Toast.makeText(this, "เลือกได้สูงสุด 50 ไฟล์", Toast.LENGTH_LONG).show()
            }
            updateCounts()
        }

    private val pickPngs =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            if (it.size <= 50) {
                pngs.clear()
                pngs.addAll(it)
                it.forEach { uri -> grantRead(uri) }
            } else {
                Toast.makeText(this, "เลือกได้สูงสุด 50 ไฟล์", Toast.LENGTH_LONG).show()
            }
            updateCounts()
        }

    private val pickProducts =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            if (it.size <= 50) {
                products.clear()
                products.addAll(it)
                it.forEach { uri -> grantRead(uri) }
            } else {
                Toast.makeText(this, "เลือกได้สูงสุด 50 รูป", Toast.LENGTH_LONG).show()
            }
            updateCounts()
        }

    private val replaceVoicePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null && editingIndex in assignments.indices) {
                try {
                    grantRead(uri)
                    assignments = VideoBatchProcessor.replaceVoice(assignments, editingIndex, uri)
                    refreshReviewScreen()
                } catch (e: Exception) {
                    showMessage(e.message ?: "เปลี่ยนเสียงไม่สำเร็จ")
                }
            }
        }

    private val replacePngPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null && editingIndex in assignments.indices) {
                try {
                    grantRead(uri)
                    assignments = VideoBatchProcessor.replacePng(assignments, editingIndex, uri)
                    refreshReviewScreen()
                } catch (e: Exception) {
                    showMessage(e.message ?: "เปลี่ยน PNG ไม่สำเร็จ")
                }
            }
        }

    private val replaceProductPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null && editingIndex in assignments.indices) {
                try {
                    grantRead(uri)
                    assignments = VideoBatchProcessor.replaceProduct(assignments, editingIndex, uri)
                    refreshReviewScreen()
                } catch (e: Exception) {
                    showMessage(e.message ?: "เปลี่ยนรูปสินค้าไม่สำเร็จ")
                }
            }
        }


    private val pickCustomFont =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    grantRead(uri)
                    val file = importCustomFont(uri)
                    textFontFileName = file.name
                    textFontIndex = 0
                    getSharedPreferences("charlotte_fonts", MODE_PRIVATE)
                        .edit().putString("selected_font", file.name).apply()
                    showTextPreview(previewReturnView ?: homeView)
                    Toast.makeText(this, "นำเข้าฟอนต์ ${file.nameWithoutExtension} แล้ว", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    showMessage(e.message ?: "นำเข้าฟอนต์ไม่สำเร็จ")
                }
            }
        }

    private fun importedFontFiles(): List<File> {
        return File(filesDir, "fonts").listFiles()
            ?.filter { it.isFile && (it.extension.equals("ttf", true) || it.extension.equals("otf", true)) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    private fun importCustomFont(uri: Uri): File {
        val dir = File(filesDir, "fonts")
        if (!dir.exists() && !dir.mkdirs()) error("สร้างโฟลเดอร์ฟอนต์ไม่ได้")

        val displayName = contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)
            } else null
        } ?: "custom_${System.currentTimeMillis()}.ttf"

        val ext = displayName.substringAfterLast('.', "").lowercase()
        require(ext == "ttf" || ext == "otf") {
            "รองรับเฉพาะไฟล์ฟอนต์ .ttf และ .otf"
        }

        val safeName = displayName.substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(45).ifBlank { "custom_font" }

        val target = File(dir, "${safeName}_${System.currentTimeMillis()}.$ext")
        contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("อ่านไฟล์ฟอนต์ไม่ได้")

        try {
            Typeface.createFromFile(target)
        } catch (e: Exception) {
            target.delete()
            throw IllegalArgumentException("ไฟล์นี้ไม่ใช่ฟอนต์ที่รองรับ")
        }
        return target
    }

    private fun selectedTextTypeface(): Typeface {
        val custom = textFontFileName?.let { File(File(filesDir, "fonts"), it) }
        if (custom != null && custom.isFile) {
            try {
                return Typeface.createFromFile(custom)
            } catch (_: Exception) {
            }
        }
        val builtIns = arrayOf(
            Typeface.DEFAULT_BOLD,
            Typeface.SANS_SERIF,
            Typeface.SERIF,
            Typeface.MONOSPACE,
            Typeface.create("sans-serif-rounded", Typeface.BOLD)
        )
        return builtIns.getOrElse(textFontIndex.coerceIn(0, 4)) { Typeface.DEFAULT_BOLD }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textFontFileName = getSharedPreferences("charlotte_fonts", MODE_PRIVATE)
            .getString("selected_font", null)
        if (textFontFileName != null &&
            importedFontFiles().none { it.name == textFontFileName }) {
            textFontFileName = null
        }

        val scroll = ScrollView(this)
        scroll.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.rgb(35, 15, 75), Color.rgb(130, 45, 145), Color.rgb(20, 80, 125), Color.rgb(85, 35, 115)))

        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(18), dp(24), dp(18), dp(28))

        val title = TextView(this)
        title.text = "Charlotte Video Maker"
        title.textSize = 25f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        content.addView(title)

        val subtitle = TextView(this)
        subtitle.text = "✦ Magic Rainbow Nebula ✦\nสร้างคลิปสินค้าแบบ Batch"
        subtitle.textSize = 15f
        subtitle.setTextColor(Color.rgb(255, 225, 250))
        subtitle.gravity = Gravity.CENTER
        subtitle.setPadding(0, dp(8), 0, dp(20))
        content.addView(subtitle)

        videoCount = TextView(this)
        audioCount = TextView(this)
        pngCount = TextView(this)
        productCount = TextView(this)

        addCard(
            content,
            "🎬 วิดีโอต้นฉบับ",
            "เลือกวิดีโอได้ 1–50 คลิป",
            videoCount,
            "เลือกวิดีโอ"
        ) {
            pickVideos.launch(arrayOf("video/*"))
        }

        addCard(
            content,
            "🎤 เสียงพากย์",
            "เลือกไฟล์เสียงได้สูงสุด 50 ไฟล์",
            audioCount,
            "เลือกเสียง"
        ) {
            pickAudios.launch(arrayOf("audio/*"))
        }

        addCard(
            content,
            "✨ ข้อความ PNG",
            "เลือกภาพข้อความพื้นหลังโปร่งใส",
            pngCount,
            "เลือก PNG"
        ) {
            pickPngs.launch(arrayOf("image/png"))
        }

        addCard(
            content,
            "🛍️ รูปสินค้า",
            "เลือกภาพสินค้าได้สูงสุด 50 รูป",
            productCount,
            "เลือกรูปสินค้า"
        ) {
            pickProducts.launch(arrayOf("image/*"))
        }

        val note = TextView(this)
        note.text = "เสียงสุ่มใช้ซ้ำได้ | PNG และรูปสินค้าเลือกหรือไม่เลือกก็ได้ แต่ถ้าเลือกต้องมีจำนวนเท่ากับวิดีโอ"
        note.textSize = 13f
        note.setTextColor(Color.rgb(255, 225, 250))
        note.setPadding(dp(8), dp(12), dp(8), dp(12))
        content.addView(note)

        val textButton = makeButton("✍️ สร้างข้อความบนคลิป")
        textButton.setTextColor(Color.rgb(55, 42, 18))
        textButton.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0xFFFFD76A.toInt(), 0xFFFFC247.toInt())
        ).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), 0xFFFFE7A0.toInt())
        }
        textButton.setOnClickListener {
            showTextEditor()
        }
        content.addView(
            textButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        val checkButton = makeButton("ตรวจสอบความพร้อม")
        checkButton.setOnClickListener {
            checkReady()
        }

        content.addView(
            checkButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        scroll.addView(content)
        homeView = scroll
        setContentView(scroll)
        updateCounts()
    }

    private fun showTextEditor() {
        val scroll = ScrollView(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(18), dp(22), dp(18), dp(24))

        val title = TextView(this)
        title.text = "✍️ ข้อความสำหรับคลิป"
        title.textSize = 23f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(Color.WHITE)
        content.addView(title)

        val hint = TextView(this)
        hint.text = "พิมพ์ข้อความแยกบรรทัดละ 1 ชุด ระบบจะสุ่มเลือก 1 บรรทัดต่อคลิป"
        hint.textSize = 14f
        hint.setTextColor(Color.WHITE)
        hint.setPadding(0, dp(10), 0, dp(14))
        content.addView(hint)

        val editor = EditText(this)
        editor.setText(textLines.joinToString("\n"))
        editor.hint = "ตัวอย่าง\nลดราคา วันนี้เท่านั้น\nของดีต้องบอกต่อ\nกดตะกร้าได้เลย"
        editor.setTextSize(17f)
        editor.setTextColor(Color.DKGRAY)
        editor.setHintTextColor(Color.GRAY)
        editor.gravity = Gravity.TOP or Gravity.START
        editor.minLines = 8
        editor.maxLines = 20
        editor.setPadding(dp(14), dp(14), dp(14), dp(14))
        editor.inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES

        val editorBackground = GradientDrawable()
        editorBackground.setColor(Color.WHITE)
        editorBackground.cornerRadius = dp(16).toFloat()
        editor.background = editorBackground
        content.addView(
            editor,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(230)
            )
        )

        val previewButton = makeButton("ดูตัวอย่างและจัดตำแหน่ง")
        previewButton.setOnClickListener {
            val lines = editor.text.toString()
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            textLines.clear()
            textLines.addAll(lines)
            showTextPreview(scroll)
        }
        content.addView(
            previewButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        val saveButton = makeButton("บันทึกข้อความ")
        saveButton.setOnClickListener {
            val lines = editor.text.toString()
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            textLines.clear()
            textLines.addAll(lines)
            setContentView(homeView)
            showMessage("บันทึกข้อความแล้ว ${textLines.size} ชุด")
        }
        content.addView(
            saveButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        val backButton = makeButton("กลับหน้าแรก")
        backButton.setOnClickListener {
            setContentView(homeView)
        }
        content.addView(
            backButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        scroll.addView(content)
        setContentView(scroll)
    }


    private inner class TextOverlayPreviewView(
        context: android.content.Context,
        private val previewText: String
    ) : View(context) {
        var fillColor: Int = Color.WHITE
        var strokeColor: Int = Color.BLACK

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val cx = textCenterX.coerceIn(0.02f, 0.98f) * width
            val cy = textCenterY.coerceIn(0.02f, 0.98f) * height
            val ratio = width / 1080f
            val save = canvas.save()
            canvas.rotate(textRotation, cx, cy)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = selectedTextTypeface()
                textSize = 76f * textScale.coerceIn(0.3f, 3f) * ratio
                textAlign = Paint.Align.CENTER
                strokeWidth = textStrokeWidth.coerceIn(2f, 40f) * ratio
                strokeJoin = Paint.Join.ROUND
            }

            OverlayTextRenderer.draw(
                canvas, previewText, cx, cy, paint, fillColor, strokeColor
            )
            canvas.restoreToCount(save)
        }
    }

    private fun showTextPreview(returnView: View) {
        previewReturnView = returnView
        if (videos.isEmpty()) {
            showMessage("กรุณาเลือกวิดีโอก่อนดูตัวอย่าง")
            return
        }

        val bitmap = try {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this, videos.first())
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } finally {
                retriever.release()
            }
        } catch (_: Exception) {
            null
        }

        if (bitmap == null) {
            showMessage("อ่านภาพตัวอย่างจากวิดีโอไม่ได้")
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(18))
            setBackgroundColor(Color.rgb(35, 15, 75))
        }
        val scroll = PreviewScrollView(this)

        val title = TextView(this).apply {
            text = "✦ ตัวอย่างข้อความบนคลิป ✦"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(title)

        val previewFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        val image = ImageView(this).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        previewFrame.addView(
            image,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val sampleText = textLines.firstOrNull() ?: "ตัวอย่างข้อความ"
        val overlay = TextOverlayPreviewView(this, sampleText)
        assignments.firstOrNull()?.let {
            overlay.fillColor = it.textFillColor
            overlay.strokeColor = it.textStrokeColor
        }
        previewFrame.addView(
            overlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        root.addView(
            previewFrame,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(500)
            ).apply {
                topMargin = dp(14)
                bottomMargin = dp(12)
            }
        )

        var lastX = 0f
        var lastY = 0f
        var startDistance = 0f
        var startAngle = 0f
        var startScale = textScale
        var startRotation = textRotation

        fun distance(event: MotionEvent): Float {
            val dx = event.getX(0) - event.getX(1)
            val dy = event.getY(0) - event.getY(1)
            return kotlin.math.sqrt(dx * dx + dy * dy)
        }

        fun angle(event: MotionEvent): Float {
            return Math.toDegrees(
                kotlin.math.atan2(
                    (event.getY(1) - event.getY(0)).toDouble(),
                    (event.getX(1) - event.getX(0)).toDouble()
                )
            ).toFloat()
        }

        overlay.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                    true
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    if (event.pointerCount >= 2) {
                        startDistance = distance(event).coerceAtLeast(1f)
                        startAngle = angle(event)
                        startScale = textScale
                        startRotation = textRotation
                    }
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (event.pointerCount >= 2) {
                        val currentDistance = distance(event)
                        textScale = (startScale * currentDistance / startDistance.coerceAtLeast(1f))
                            .coerceIn(0.3f, 3f)
                        textRotation = startRotation + angle(event) - startAngle
                    } else {
                        textCenterX = (textCenterX + (event.x - lastX) / overlay.width)
                            .coerceIn(0.02f, 0.98f)
                        textCenterY = (textCenterY + (event.y - lastY) / overlay.height)
                            .coerceIn(0.02f, 0.98f)
                        lastX = event.x
                        lastY = event.y
                    }
                    overlay.invalidate()
                    true
                }
                MotionEvent.ACTION_POINTER_UP -> {
                    lastX = event.getX(0)
                    lastY = event.getY(0)
                    startScale = textScale
                    startRotation = textRotation
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }

        val instruction = TextView(this).apply {
            text = "ลาก 1 นิ้วเพื่อย้ายข้อความ • ใช้ 2 นิ้วเพื่อย่อ–ขยายและหมุน"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(instruction)

        val lockScrollButton = makeButton("🔒 ล็อกหน้าจอไม่ให้เลื่อน")
        lockScrollButton.setOnClickListener {
            previewScrollLocked = !previewScrollLocked
            lockScrollButton.text = if (previewScrollLocked) {
                "🔒 ล็อกหน้าจอแล้ว • แตะเพื่อปลดล็อก"
            } else {
                "🔓 ปลดล็อกหน้าจอ • เลื่อนหน้าได้"
            }
        }
        root.addView(lockScrollButton)

        val strokeLabel = TextView(this).apply {
            text = "ความหนาเส้นขอบ: ${textStrokeWidth.toInt()}"
            textSize = 14f
            setTextColor(Color.WHITE)
        }
        root.addView(strokeLabel)

        val strokeBar = SeekBar(this).apply {
            max = 38
            progress = (textStrokeWidth.toInt() - 2).coerceIn(0, 38)
        }
        strokeBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                textStrokeWidth = (progress + 2).toFloat()
                strokeLabel.text = "ความหนาเส้นขอบ: ${textStrokeWidth.toInt()}"
                overlay.invalidate()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        root.addView(strokeBar)

        val fontLabel = TextView(this).apply {
            text = "รูปแบบตัวอักษร"
            textSize = 14f
            setTextColor(Color.WHITE)
        }
        root.addView(fontLabel)

        val fontSpinner = Spinner(this)
        val builtInNames = listOf("หนา", "Sans", "Serif", "Monospace", "มนกลม")
        val customFonts = importedFontFiles()
        val fontNames = builtInNames + customFonts.map { "นำเข้า: ${it.nameWithoutExtension}" }
        fontSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            fontNames
        )
        val savedFontPosition = textFontFileName?.let { name ->
            customFonts.indexOfFirst { it.name == name }.takeIf { it >= 0 }?.plus(5)
        } ?: textFontIndex.coerceIn(0, 4)
        fontSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position < 5) {
                    textFontIndex = position
                    textFontFileName = null
                    getSharedPreferences("charlotte_fonts", MODE_PRIVATE)
                        .edit().remove("selected_font").apply()
                } else {
                    textFontFileName = customFonts.getOrNull(position - 5)?.name
                    getSharedPreferences("charlotte_fonts", MODE_PRIVATE)
                        .edit().putString("selected_font", textFontFileName).apply()
                }
                overlay.invalidate()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        fontSpinner.setSelection(savedFontPosition.coerceIn(0, fontNames.lastIndex))
        root.addView(fontSpinner)

        val randomFontButton = makeButton("🎲 สุ่มฟอนต์")
        randomFontButton.setOnClickListener {
            if (fontNames.isNotEmpty()) {
                fontSpinner.setSelection(fontNames.indices.random())
            }
        }
        root.addView(randomFontButton)

        val importFontButton = makeButton("นำเข้าฟอนต์ .TTF / .OTF")
        importFontButton.setOnClickListener {
            pickCustomFont.launch(arrayOf("*/*"))
        }
        root.addView(importFontButton)

        val deleteFontButton = makeButton("ลบฟอนต์ที่เลือก")
        deleteFontButton.setOnClickListener {
            val selected = textFontFileName
            if (selected == null) {
                showMessage("เลือกฟอนต์ที่นำเข้าก่อนจึงจะลบได้")
            } else {
                val file = File(File(filesDir, "fonts"), selected)
                if (file.exists()) file.delete()
                textFontFileName = null
                textFontIndex = 0
                getSharedPreferences("charlotte_fonts", MODE_PRIVATE)
                    .edit().remove("selected_font").apply()
                showTextPreview(returnView)
                showMessage("ลบฟอนต์ที่เลือกแล้ว")
            }
        }
        root.addView(deleteFontButton)

        val randomColorButton = makeButton("🎨 สุ่มสีข้อความและสีขอบ")
        randomColorButton.setOnClickListener {
            val previewPair = VideoBatchProcessor.randomTextColors()
            if (assignments.isNotEmpty()) {
                assignments = assignments.map { clip ->
                    val pair = VideoBatchProcessor.randomTextColors()
                    clip.copy(textFillColor = pair.first, textStrokeColor = pair.second)
                }
            }
            overlay.fillColor = if (assignments.isNotEmpty()) assignments.first().textFillColor else previewPair.first
            overlay.strokeColor = if (assignments.isNotEmpty()) assignments.first().textStrokeColor else previewPair.second
            overlay.invalidate()
        }
        root.addView(randomColorButton)

        val saveButton = makeButton("บันทึกตำแหน่งและรูปแบบ")
        saveButton.setOnClickListener {
            setContentView(returnView)
            showMessage("บันทึกตำแหน่ง ขนาด มุมหมุน และฟอนต์แล้ว")
        }
        root.addView(
            saveButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply { topMargin = dp(12) }
        )

        val backButton = makeButton("กลับไปแก้ข้อความ")
        backButton.setOnClickListener {
            setContentView(returnView)
        }
        root.addView(
            backButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply { topMargin = dp(8) }
        )

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun addCard(
        parent: LinearLayout,
        heading: String,
        description: String,
        countView: TextView,
        buttonText: String,
        action: () -> Unit
    ) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(14), dp(16), dp(14))

        val background = GradientDrawable()
        background.setColor(Color.WHITE)
        background.cornerRadius = dp(18).toFloat()
        background.setStroke(dp(1), Color.rgb(218, 197, 245))
        card.background = background

        val title = TextView(this)
        title.text = heading
        title.textSize = 18f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(dark)
        card.addView(title)

        val desc = TextView(this)
        desc.text = description
        desc.textSize = 13f
        desc.setTextColor(Color.DKGRAY)
        desc.setPadding(0, dp(5), 0, dp(8))
        card.addView(desc)

        countView.textSize = 14f
        countView.setTextColor(purple)
        card.addView(countView)

        val button = makeButton(buttonText)
        button.setOnClickListener { action() }

        card.addView(
            button,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
            )
        )

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = dp(14)
        parent.addView(card, params)
    }

    private fun makeButton(text: String): Button {
        val button = Button(this)
        button.text = text
        button.textSize = 15f
        val isMediaButton = text.contains("วิดีโอ") || text.contains("เสียง") ||
            text.contains("PNG") || text.contains("สินค้า")
        button.setTextColor(if (isMediaButton) Color.WHITE else Color.rgb(48, 48, 58))
        button.isAllCaps = false

        val background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            when {
            text.contains("วิดีโอ") -> intArrayOf(Color.rgb(166, 105, 0), Color.rgb(225, 155, 25))
            text.contains("เสียง") -> intArrayOf(Color.rgb(220, 35, 125), Color.rgb(245, 105, 175))
            text.contains("PNG") -> intArrayOf(Color.rgb(20, 105, 185), Color.rgb(65, 185, 240))
            text.contains("สินค้า") -> intArrayOf(Color.rgb(20, 125, 75), Color.rgb(65, 190, 115))
            text.contains("สุ่ม") -> intArrayOf(0xFFC8F7D2.toInt(), 0xFFA9EBC0.toInt())
            text.contains("ล็อก") || text.contains("ปลดล็อก") || text.contains("นำเข้าฟอนต์") ->
                intArrayOf(0xFFBFE8FF.toInt(), 0xFFA5DDF7.toInt())
            text.contains("ลบฟอนต์") -> intArrayOf(0xFFFFD2B8.toInt(), 0xFFFFB98F.toInt())
            else -> intArrayOf(0xFFFFD9C7.toInt(), 0xFFFFC5A8.toInt())
        }
        )
        background.cornerRadius = dp(14).toFloat()
        background.setStroke(dp(1), gold)
        button.background = background

        return button
    }

    private fun updateCounts() {
        if (!::videoCount.isInitialized) return

        videoCount.text = "เลือกแล้ว ${videos.size}/50 คลิป"
        audioCount.text = "เลือกแล้ว ${audios.size}/50 ไฟล์"
        pngCount.text = "เลือกแล้ว ${pngs.size}/50 ไฟล์"
        productCount.text = "เลือกแล้ว ${products.size}/50 รูป"
    }

private fun checkReady() {
        val count = videos.size
        if (count !in 1..50) {
            showMessage("กรุณาเลือกวิดีโอ 1–50 คลิป")
            return
        }
        if (pngs.isNotEmpty() && pngs.size != count) {
            showMessage("จำนวน PNG ต้องเท่ากับจำนวนวิดีโอ หรือไม่เลือก PNG เลย")
            return
        }
        if (products.isNotEmpty() && products.size != count) {
            showMessage("จำนวนรูปสินค้าต้องเท่ากับจำนวนวิดีโอ หรือไม่เลือกรูปสินค้าเลย")
            return
        }
        try {
            assignments = VideoBatchProcessor.createAssignments(
                videos, audios, pngs, products, textLines
            ).map { clip ->
                clip.copy(
                    textCenterX = textCenterX,
                    textCenterY = textCenterY,
                    textScale = textScale,
                    textRotation = textRotation,
                    textStrokeWidth = textStrokeWidth,
                    textFontIndex = textFontIndex,
                    textFontFileName = textFontFileName
                )
            }
            refreshReviewScreen()
        } catch (e: Exception) {
            showMessage(e.message ?: "จับคู่ไฟล์ไม่สำเร็จ")
        }
    }

        private fun refreshReviewScreen() {
        val scroll = ScrollView(this)
        val root = FrameLayout(this)
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(12), dp(20), dp(12), dp(80))

        scroll.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.rgb(35, 15, 75),
                Color.rgb(130, 45, 145),
                Color.rgb(20, 80, 125),
                Color.rgb(85, 35, 115)
            )
        )

        val heading = TextView(this)
        heading.text = "✦ ตรวจสอบรายการคลิป ✦"
        heading.textSize = 23f
        heading.typeface = Typeface.DEFAULT_BOLD
        heading.setTextColor(Color.WHITE)
        heading.gravity = Gravity.CENTER
        content.addView(heading)

        val info = TextView(this)
        info.text = "ทั้งหมด ${assignments.size} คลิป | เสียงสุ่มใช้ซ้ำได้ | PNG และรูปสินค้าเป็นตัวเลือกเสริม"
        info.textSize = 13f
        info.setTextColor(Color.WHITE)
        info.gravity = Gravity.CENTER
        info.setPadding(0, dp(8), 0, dp(16))
        content.addView(info)

        for (rowStart in assignments.indices step 2) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.TOP

            for (index in rowStart until minOf(rowStart + 2, assignments.size)) {
                val item = assignments[index]
                val card = LinearLayout(this)
                card.orientation = LinearLayout.VERTICAL
                card.setPadding(dp(9), dp(10), dp(9), dp(10))

                val bg = GradientDrawable()
                bg.setColor(Color.WHITE)
                bg.cornerRadius = dp(14).toFloat()
                bg.setStroke(dp(1), gold)
                card.background = bg

                val title = TextView(this)
                title.text = "คลิปที่ ${index + 1}"
                title.textSize = 16f
                title.typeface = Typeface.DEFAULT_BOLD
                title.setTextColor(dark)
                card.addView(title)

                fun addFileLine(label: String, uri: Uri?) {
                    val line = TextView(this)
                    line.text = if (uri == null) {
                        "$label: ไม่ใช้"
                    } else {
                        "$label: ${uri.lastPathSegment ?: "ไฟล์ที่เลือก"}"
                    }
                    line.textSize = 10f
                    line.setTextColor(Color.DKGRAY)
                    line.setPadding(0, dp(4), 0, dp(4))
                    card.addView(line)
                }

                addFileLine("วิดีโอ", item.video)
                addFileLine("เสียง", item.voice)
                addFileLine("PNG", item.png)
                addFileLine("สินค้า", item.product)

                fun addEditButton(label: String, action: () -> Unit) {
                    val button = makeButton(label)
                    button.textSize = 10f
                    button.setPadding(dp(3), dp(5), dp(3), dp(5))
                    button.minHeight = dp(36)
                    button.setOnClickListener { action() }
                    card.addView(button)
                }

                addEditButton("เปลี่ยนเสียง") {
                    editingIndex = index
                    replaceVoicePicker.launch(arrayOf("audio/*"))
                }
                addEditButton("เปลี่ยน PNG") {
                    editingIndex = index
                    replacePngPicker.launch(arrayOf("image/png"))
                }
                addEditButton("เปลี่ยนรูปสินค้า") {
                    editingIndex = index
                    replaceProductPicker.launch(arrayOf("image/*"))
                }

                val cardParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
                if (index == rowStart) {
                    cardParams.marginEnd = dp(5)
                } else {
                    cardParams.marginStart = dp(5)
                }
                row.addView(card, cardParams)
            }

            val rowParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            rowParams.bottomMargin = dp(10)
            content.addView(row, rowParams)
        }

        var selectedBrightness = 0f
        var selectedSharpness = 0f

        val brightnessLabel = TextView(this)
        brightnessLabel.text = "ความสว่าง: 0"
        brightnessLabel.textSize = 15f
        brightnessLabel.setTextColor(Color.WHITE)
        content.addView(brightnessLabel)

        val brightnessSlider = SeekBar(this)
        brightnessSlider.max = 200
        brightnessSlider.progress = 100
        brightnessSlider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    selectedBrightness = (progress - 100) / 100f
                    brightnessLabel.text = "ความสว่าง: ${progress - 100}"
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )
        content.addView(brightnessSlider)

        val sharpnessLabel = TextView(this)
        sharpnessLabel.text = "ความคมชัด: 0"
        sharpnessLabel.textSize = 15f
        sharpnessLabel.setTextColor(Color.WHITE)
        content.addView(sharpnessLabel)

        val sharpnessSlider = SeekBar(this)
        sharpnessSlider.max = 100
        sharpnessSlider.progress = 0
        sharpnessSlider.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    selectedSharpness = progress / 100f
                    sharpnessLabel.text = "ความคมชัด: $progress"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            }
        )
        content.addView(sharpnessSlider)


        val progressText = TextView(this)
        progressText.text = "พร้อมสร้าง ${assignments.size} คลิป"
        progressText.textSize = 14f
        progressText.setTextColor(Color.WHITE)
        progressText.gravity = Gravity.CENTER
        progressText.setPadding(0, dp(14), 0, dp(6))
        content.addView(progressText)

        val etaCapsule = TextView(this)
        etaCapsule.text = "⏱ เวลาที่เหลือจะแสดงระหว่างประมวลผล"
        etaCapsule.textSize = 12f
        etaCapsule.gravity = Gravity.CENTER
        etaCapsule.setTextColor(Color.WHITE)
        etaCapsule.setPadding(dp(14), dp(9), dp(14), dp(9))
        etaCapsule.background = GradientDrawable().apply {
            setColor(Color.rgb(73, 50, 100))
            cornerRadius = dp(24).toFloat()
            setStroke(dp(1), Color.rgb(205, 170, 245))
        }
        content.addView(
            etaCapsule,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        )

        val progressBar = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        )
        progressBar.max = assignments.size
        progressBar.progress = 0
        content.addView(
            progressBar,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(14)
            )
        )

        val exportButton = makeButton("เริ่มสร้างคลิป ${assignments.size} คลิป")
        exportButton.setOnClickListener {
            exportButton.isEnabled = false
            exportButton.text = "กำลังเริ่ม Export..."
            progressText.text = "กำลังเตรียมไฟล์..."
            etaCapsule.text = "⏱ กำลังประเมินเวลาที่เหลือ..."
            progressBar.progress = 0

            val engine = VideoExportEngine(this)
            exportEngine = engine
            engine.export(
                assignments,
                object : VideoExportEngine.Listener {
                    override fun onProgress(completed: Int, total: Int) {
                        progressBar.max = total
                        progressBar.progress = completed
                        val percent = completed * 100 / total
                        progressText.text =
                            "กำลังประมวลผล $completed/$total คลิป ($percent%)"
                        exportButton.text = "กำลังสร้าง $completed/$total"
                    }

                    override fun onEta(remainingMillis: Long) {
                        if (remainingMillis <= 0L) {
                            etaCapsule.text = "⏱ กำลังประเมินเวลาที่เหลือ..."
                        } else {
                            val minutes = remainingMillis / 60000
                            val seconds = (remainingMillis % 60000) / 1000
                            etaCapsule.text =
                                if (minutes > 0) {
                                    "⏱ เหลือประมาณ $minutes นาที $seconds วินาที"
                                } else {
                                    "⏱ เหลือประมาณ $seconds วินาที"
                                }
                        }
                    }

                    override fun onComplete() {
                        progressBar.progress = progressBar.max
                        progressText.text =
                            "สร้างคลิปครบ ${assignments.size}/${assignments.size} คลิป (100%)"
                        etaCapsule.text = "✓ ประมวลผลเสร็จสมบูรณ์"
                        exportButton.text = "สร้างเสร็จแล้ว"
                        showMessage("Export เสร็จแล้ว ตรวจสอบใน Movies/CharlotteVideoMaker")
                        exportEngine = null
                    }

                    override fun onError(message: String) {
                        progressText.text = "Export หยุดทำงาน: $message"
                        etaCapsule.text = "การประมวลผลหยุดแล้ว"
                        exportButton.text = "ลองเริ่มสร้างใหม่"
                        exportButton.isEnabled = true
                        exportEngine = null
                        showMessage(message)
                    }
                },
                selectedBrightness,
                selectedSharpness
            )
        }
        content.addView(exportButton)

        val backButton = makeButton("กลับไปหน้าเลือกไฟล์")
        backButton.setOnClickListener {
            setContentView(homeView)
        }
        content.addView(backButton)

        scroll.addView(content)
        root.addView(
            scroll,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val bottomButton = TextView(this)
        bottomButton.text = "↓ ลงล่างสุด"
        bottomButton.textSize = 13f
        bottomButton.typeface = Typeface.DEFAULT_BOLD
        bottomButton.setTextColor(Color.WHITE)
        bottomButton.gravity = Gravity.CENTER
        bottomButton.setPadding(dp(18), dp(12), dp(18), dp(12))
        bottomButton.background = GradientDrawable().apply {
            setColor(Color.rgb(139, 92, 246))
            cornerRadius = dp(28).toFloat()
            setStroke(dp(1), Color.WHITE)
        }
        bottomButton.elevation = dp(8).toFloat()
        bottomButton.setOnClickListener {
            scroll.post {
                scroll.fullScroll(View.FOCUS_DOWN)
            }
        }

        val floatingParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END
        )
        floatingParams.setMargins(dp(8), dp(8), dp(16), dp(16))
        root.addView(bottomButton, floatingParams)

        setContentView(root)
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
