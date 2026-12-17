package com.charlotte.videomaker

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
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
    private var product: Uri? = null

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

    private val pickVideos =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            videos.clear()
            videos.addAll(it)
            it.forEach { uri -> grantRead(uri) }
            updateCounts()
        }

    private val pickAudios =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            audios.clear()
            audios.addAll(it)
            it.forEach { uri -> grantRead(uri) }
            updateCounts()
        }

    private val pickPngs =
        registerForActivityResult(
            ActivityResultContracts.OpenMultipleDocuments()
        ) {
            pngs.clear()
            pngs.addAll(it)
            it.forEach { uri -> grantRead(uri) }
            updateCounts()
        }

    private val pickProduct =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) {
            if (it != null) {
                product = it
                grantRead(it)
                updateCounts()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(255, 240, 247),
                    Color.rgb(243, 232, 255),
                    Color.rgb(255, 247, 251)
                )
            )
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val title = TextView(this).apply {
            text = "👑 CHARLOTTE\nVIDEO MAKER ✨"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(dark)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(22), 0, dp(6))
        }
        content.addView(title)

        val subtitle = TextView(this).apply {
            text = "✨ ห้องสร้างคลิปวิเศษของเจ้าหญิง ✨"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(purple)
            setPadding(0, 0, 0, dp(22))
        }
        content.addView(subtitle)

        videoCount = addCard(
            content,
            "🎬 วิดีโอต้นฉบับ",
            "เลือกวิดีโอ 50 คลิป"
        ) {
            pickVideos.launch(arrayOf("video/*"))
        }

        audioCount = addCard(
            content,
            "🎵 เสียงพากย์",
            "เลือกเสียง 50 ไฟล์"
        ) {
            pickAudios.launch(arrayOf("audio/*"))
        }

        pngCount = addCard(
            content,
            "🖼️ ข้อความ PNG",
            "เลือก PNG 50 แบบ"
        ) {
            pickPngs.launch(arrayOf("image/png"))
        }

        productCount = addCard(
            content,
            "🎁 รูปสินค้า",
            "เลือกรูปสินค้าที่ต้องการ"
        ) {
            pickProduct.launch(arrayOf("image/*"))
        }

        val note = TextView(this).apply {
            text = "💫 เลือกไฟล์ให้ครบก่อนเริ่มสร้างคลิป"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(dark)
            setPadding(dp(8), dp(18), dp(8), dp(18))
        }
        content.addView(note)

        val check = Button(this).apply {
            text = "✨ ตรวจสอบความพร้อม ✨"
            textSize = 16f
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(pink, purple)
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(2), gold)
            }

            setOnClickListener {
                val ready =
                    videos.size == 50 &&
                    audios.size == 50 &&
                    pngs.size == 50 &&
                    product != null

                val message = if (ready) {
                    "เลือกไฟล์ครบแล้ว พร้อมสำหรับขั้นตอนถัดไป"
                } else {
                    "วิดีโอ ${videos.size}/50\n" +
                    "เสียง ${audios.size}/50\n" +
                    "PNG ${pngs.size}/50\n" +
                    "รูปสินค้า: " +
                    if (product != null) "พร้อม" else "ยังไม่ได้เลือก"
                }

                Toast.makeText(
                    this@MainActivity,
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        root.addView(
            check,
            LinearLayout.LayoutParams(-1, dp(58))
        )

        setContentView(root)
        updateCounts()
    }

    private fun addCard(
        parent: LinearLayout,
        heading: String,
        buttonText: String,
        action: () -> Unit
    ): TextView {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.rgb(233, 213, 255))
            }
        }

        val title = TextView(this).apply {
            text = heading
            textSize = 17f
            setTextColor(dark)
            setTypeface(null, Typeface.BOLD)
        }

        val status = TextView(this).apply {
            text = "ยังไม่ได้เลือกไฟล์"
            textSize = 13f
            setTextColor(Color.GRAY)
            setPadding(0, dp(5), 0, dp(8))
        }

        val button = Button(this).apply {
            text = buttonText
            textSize = 14f
            setTextColor(Color.WHITE)
            backgroundTintList = null
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(pink, purple)
            ).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), gold)
            }
            setOnClickListener { action() }
        }

        card.addView(title)
        card.addView(status)
        card.addView(button)

        parent.addView(
            card,
            LinearLayout.LayoutParams(
                -1,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        )

        return status
    }

    private fun updateCounts() {
        videoCount.text = "เลือกแล้ว ${videos.size}/50 ไฟล์"
        audioCount.text = "เลือกแล้ว ${audios.size}/50 ไฟล์"
        pngCount.text = "เลือกแล้ว ${pngs.size}/50 ไฟล์"
        productCount.text =
            if (product != null) {
                "เลือกสินค้าแล้ว"
            } else {
                "ยังไม่ได้เลือกรูปสินค้า"
            }
    }

    private fun grantRead(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
    }
}
