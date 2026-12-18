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
    private val products = mutableListOf<Uri>()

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
        note.setTextColor(dark)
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

        showMessage("ข้อมูลครบ $count คลิป พร้อมสำหรับขั้นตอนถัดไป")
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
