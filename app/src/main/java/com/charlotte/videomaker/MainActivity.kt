package com.charlotte.videomaker

import android.content.Intent
import android.net.Uri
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

class MainActivity : ComponentActivity() {

    private val videos = mutableListOf<Uri>()
    private val audios = mutableListOf<Uri>()
    private val pngs = mutableListOf<Uri>()
    private val products = mutableListOf<Uri>()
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
        note.text = "หมายเหตุ: จำนวนเสียง PNG และรูปสินค้าต้องเท่ากับจำนวนวิดีโอ"
        note.textSize = 13f
        note.setTextColor(Color.rgb(255, 225, 250))
        note.setPadding(dp(8), dp(12), dp(8), dp(12))
        content.addView(note)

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
        button.setTextColor(Color.WHITE)
        button.isAllCaps = false

        val background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            when {
            text.contains("วิดีโอ") -> intArrayOf(Color.rgb(166, 105, 0), Color.rgb(225, 155, 25))
            text.contains("เสียง") -> intArrayOf(Color.rgb(220, 35, 125), Color.rgb(245, 105, 175))
            text.contains("PNG") -> intArrayOf(Color.rgb(20, 105, 185), Color.rgb(65, 185, 240))
            text.contains("สินค้า") -> intArrayOf(Color.rgb(20, 125, 75), Color.rgb(65, 190, 115))
            else -> intArrayOf(pink, purple)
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

        if (audios.size != count) {
            showMessage("จำนวนเสียงต้องเท่ากับวิดีโอ")
            return
        }

        if (pngs.size != count) {
            showMessage("จำนวน PNG ต้องเท่ากับวิดีโอ")
            return
        }

        if (products.size != count) {
            showMessage("จำนวนรูปสินค้าต้องเท่ากับวิดีโอ")
            return
        }

        try {
            assignments = VideoBatchProcessor.createAssignments(videos, audios, pngs, products)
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
        info.text = "ทั้งหมด ${assignments.size} คลิป | เสียงและ PNG สุ่มจับคู่"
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

                fun addFileLine(label: String, uri: Uri) {
                    val line = TextView(this)
                    line.text = "$label: ${uri.lastPathSegment ?: "ไฟล์ที่เลือก"}"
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
