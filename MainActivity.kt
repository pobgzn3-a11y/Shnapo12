package com.example.chessai

import androidx.activity.ComponentActivity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private lateinit var fenInput: EditText
    private lateinit var analyzeButton: Button
    private var selectedImage: Bitmap? = null

    private val camera = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) showImage(bitmap)
    }
    private val gallery = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                contentResolver.openInputStream(it)?.use { stream ->
                    val bitmap = android.graphics.BitmapFactory.decodeStream(stream)
                    if (bitmap != null) showImage(bitmap)
                }
            } catch (e: Exception) { status.text = "تعذر فتح الصورة: ${e.message}" }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 20)
            setBackgroundColor(0xFFF5F5F5.toInt())
        }
        val title = TextView(this).apply {
            text = "♟ Chess AI"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(0xFF172554.toInt())
        }
        root.addView(title, lp(-1, -2))
        val subtitle = TextView(this).apply {
            text = "محلل الشطرنج — التقط الرقعة أو ارفع صورة"
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 16)
        }
        root.addView(subtitle, lp(-1, -2))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val cam = Button(this).apply { text = "📷 الكاميرا"; setOnClickListener { camera.launch(null) } }
        val pick = Button(this).apply { text = "🖼 رفع صورة"; setOnClickListener { gallery.launch("image/*") } }
        actions.addView(cam, LinearWeight())
        actions.addView(pick, LinearWeight())
        root.addView(actions, lp(-1, -2))

        preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(0xFFE5E7EB.toInt())
            contentDescription = "صورة رقعة الشطرنج"
        }
        root.addView(preview, LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(0, 12, 0, 12) })

        val hint = TextView(this).apply {
            text = "ملاحظة: التعرف الآلي على القطع من الصورة قيد التطوير. حالياً أدخل FEN للوضعية لتحليلها بدقة."
            textSize = 13f
            setTextColor(0xFF475569.toInt())
        }
        root.addView(hint, lp(-1, -2))
        fenInput = EditText(this).apply {
            hint = "أدخل FEN (اتركه فارغاً للوضعية الابتدائية)"
            setText("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
            textSize = 12f
            maxLines = 3
        }
        root.addView(fenInput, lp(-1, -2))
        analyzeButton = Button(this).apply {
            text = "تحليل أفضل نقلة"
            setOnClickListener { analyze() }
        }
        root.addView(analyzeButton, lp(-1, -2))
        status = TextView(this).apply {
            text = "جاهز للتحليل"
            textSize = 15f
            setTextColor(0xFF0F172A.toInt())
            setPadding(4, 12, 4, 4)
        }
        root.addView(status, lp(-1, -2))
        setContentView(root)
    }

    private fun showImage(bitmap: Bitmap) {
        selectedImage = bitmap
        preview.setImageBitmap(bitmap)
        status.text = "تم تحميل الصورة. راجع الوضعية وأدخل FEN للتحليل."
    }

    private fun analyze() {
        val fen = fenInput.text.toString().trim().ifEmpty {
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
        }
        analyzeButton.isEnabled = false
        status.text = "جارٍ تشغيل محرك التحليل…"
        thread {
            val result = StockfishEngine(this).analyze(fen, 20)
            runOnUiThread {
                status.text = result
                analyzeButton.isEnabled = true
            }
        }
    }

    private fun lp(w: Int, h: Int) = LinearLayout.LayoutParams(w, h)
    private fun LinearWeight() = LinearLayout.LayoutParams(0, -2, 1f)
}
