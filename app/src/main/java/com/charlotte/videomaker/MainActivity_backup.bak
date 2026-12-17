package com.charlotte.videomaker

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private val videoUris = mutableListOf<Uri>()
    private val audioUris = mutableListOf<Uri>()
    private val pngUris = mutableListOf<Uri>()
    private var productUri: Uri? = null

    private lateinit var videoStatus: TextView
    private lateinit var audioStatus: TextView
    private lateinit var pngStatus: TextView
    private lateinit var productStatus: TextView

    private val pickVideos = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        videoUris.clear()
        videoUris.addAll(uris)
        uris.forEach { grantRead(it) }
        videoStatus.text = "วิดีโอต้นฉบับ: ${videoUris.size}/50 ไฟล์"
    }

    private val pickAudios = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        audioUris.clear()
        audioUris.addAll(uris)
        uris.forEach { grantRead(it) }
        audioStatus.text = "เสียงพากย์: ${audioUris.size}/50 ไฟล์"
    }

    private val pickPngs = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        pngUris.clear()
        pngUris.addAll(uris)
        uris.forEach { grantRead(it) }
        pngStatus.text = "ข้อความ PNG: ${pngUris.size}/50 ไฟล์"
    }

    private val pickProduct = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            productUri = uri
            grantRead(uri)
            productStatus.text = "รูปสินค้า: เลือกแล้ว"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 28)
            setBackgroundColor(0xFFFFF7FB.toInt())
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 16)
        }
        scroll.addView(content)
        root.addView(scroll, ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0
        ).apply { height = 0 })
        (root.layoutParams as? LinearLayout.LayoutParams)?.weight = 1f

        val title = TextView(this).apply {
            text = "CHARLOTTE\nVIDEO MAKER"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(0xFF49324F.toInt())
            setPadding(0, 8, 0, 8)
        }
        content.addView(title)

        val subtitle = TextView(this).apply {
            text = "เตรียมไฟล์สำหรับสร้างคลิป TikTok 50 คลิป"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFF776B78.toInt())
            setPadding(0, 0, 0, 20)
        }
        content.addView(subtitle)

        videoStatus = addPicker(content, "1. เลือกวิดีโอต้นฉบับ 50 คลิป", "เลือกวิดีโอ") {
            pickVideos.launch(arrayOf("video/*"))
        }
        audioStatus = addPicker(content, "2. เลือกเสียงพากย์ 50 ไฟล์", "เลือกเสียง") {
            pickAudios.launch(arrayOf("audio/*"))
        }
        pngStatus = addPicker(content, "3. เลือกข้อความ PNG 50 แบบ", "เลือก PNG") {
            pickPngs.launch(arrayOf("image/png"))
        }
        productStatus = addPicker(content, "4. เลือกรูปสินค้า", "เลือกรูปสินค้า") {
            pickProduct.launch(arrayOf("image/*"))
        }

        val note = TextView(this).apply {
            text = "หมายเหตุ: รุ่นนี้เป็นต้นแบบสำหรับเลือกและตรวจนับไฟล์ ยังไม่ประมวลผลหรือส่งออกวิดีโอ"
            textSize = 13f
            setTextColor(0xFF9A5B19.toInt())
            setPadding(12, 16, 12, 16)
        }
        content.addView(note)

        val check = Button(this).apply {
            text = "ตรวจสอบความพร้อม 50 คลิป"
            setOnClickListener {
                val ready = videoUris.size == 50 &&
                    audioUris.size == 50 &&
                    pngUris.size == 50 &&
                    productUri != null
                val message = if (ready) {
                    "เลือกไฟล์ครบแล้ว ขั้นต่อไปคือเพิ่มระบบประมวลผลวิดีโอ"
                } else {
                    "วิดีโอ ${videoUris.size}/50 • เสียง ${audioUris.size}/50 • PNG ${pngUris.size}/50 • รูปสินค้า ${if (productUri != null) "พร้อม" else "ยังไม่เลือก"}"
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
            }
        }
        root.addView(check, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        setContentView(root)
    }

    private fun grantRead(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) { }
    }

    private fun addPicker(
        parent: LinearLayout,
        heading: String,
        buttonText: String,
        action: () -> Unit
    ): TextView {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 12)
        }
        val label = TextView(this).apply {
            text = heading
            textSize = 16f
            setTextColor(0xFF332A35.toInt())
        }
        val status = TextView(this).apply {
            text = "ยังไม่ได้เลือกไฟล์"
            textSize = 13f
            setTextColor(0xFF776B78.toInt())
            setPadding(0, 4, 0, 6)
        }
        val button = Button(this).apply {
            text = buttonText
            setOnClickListener { action() }
        }
        section.addView(label)
        section.addView(status)
        section.addView(button)
        parent.addView(section)
        return status
    }
}
