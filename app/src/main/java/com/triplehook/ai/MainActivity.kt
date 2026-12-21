
package com.triplehook.ai

import androidx.activity.ComponentActivity
import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val backendUrl =
        "https://triplehookai-3a1bc.containers.snapdeploy.app/generate"

    private val client = OkHttpClient.Builder()
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    private var selectedImage: Uri? = null

    private lateinit var description: EditText
    private lateinit var imageLabel: TextView
    private lateinit var generateButton: Button
    private lateinit var output: TextView
    private lateinit var progress: ProgressBar

    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImage = uri
                imageLabel.text = "Foto produk dipilih: ${fileName(uri)}"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 28)
            setBackgroundColor(Color.rgb(247, 247, 250))
        }

        scroll.addView(root)
        setContentView(scroll)

        val title = TextView(this).apply {
            text = "TRIPLE HOOK AI"
            textSize = 26f
            setTextColor(Color.rgb(35, 35, 45))
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        root.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "Product Prompt Generator • Semua kategori produk"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
            setPadding(0, 5, 0, 24)
        }
        root.addView(subtitle, matchWrap())

        val upload = Button(this).apply {
            text = "＋ PILIH GAMBAR PRODUK"
            setOnClickListener {
                imagePicker.launch("image/*")
            }
        }
        root.addView(upload, matchWrap())

        imageLabel = TextView(this).apply {
            text = "Belum ada gambar dipilih"
            textSize = 13f
            setPadding(4, 8, 4, 18)
            setTextColor(Color.DKGRAY)
        }
        root.addView(imageLabel, matchWrap())

        root.addView(TextView(this).apply {
            text = "DESKRIPSI PRODUK"
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.DKGRAY)
            setPadding(0, 4, 0, 8)
        }, matchWrap())

        description = EditText(this).apply {
            hint = "Masukkan nama, detail, bahan, warna, fungsi, dan keunggulan produk..."
            textSize = 14f
            minLines = 5
            gravity = Gravity.TOP
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.WHITE)
        }

        root.addView(
            description,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = 16
            }
        )

        generateButton = Button(this).apply {
            text = "✨ GENERATE 3 PROMPT"
            setOnClickListener {
                generate()
            }
        }
        root.addView(generateButton, matchWrap())

        progress = ProgressBar(this).apply {
            visibility = View.GONE
        }
        root.addView(
            progress,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = 12
            }
        )

        root.addView(TextView(this).apply {
            text = "HASIL TRIPLE HOOK"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.rgb(35, 35, 45))
            setPadding(0, 24, 0, 8)
        }, matchWrap())

        output = TextView(this).apply {
            text = "Hasil prompt akan muncul di sini."
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(14, 14, 14, 14)
            setBackgroundColor(Color.WHITE)
        }
        root.addView(output, matchWrap())

        val copy = Button(this).apply {
            text = "SALIN SEMUA PROMPT"
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager

                cm.setPrimaryClip(
                    android.content.ClipData.newPlainText(
                        "Triple Hook Prompts",
                        output.text
                    )
                )

                Toast.makeText(
                    this@MainActivity,
                    "Prompt disalin",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(copy, matchWrap())
    }

    private fun generate() {
        val uri = selectedImage
        val desc = description.text.toString().trim()

        if (uri == null) {
            toast("Pilih gambar produk terlebih dahulu.")
            return
        }

        if (desc.isBlank()) {
            toast("Masukkan deskripsi produk terlebih dahulu.")
            return
        }

        generateButton.isEnabled = false
        progress.visibility = View.VISIBLE
        output.text = "Sedang menganalisis gambar dan membuat 3 prompt..."

        lifecycleScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    callBackend(uri, desc)
                }
                output.text = result
            } catch (e: Exception) {
                output.text =
                    "Gagal membuat prompt: ${e.message ?: "Periksa koneksi dan backend."}"
            } finally {
                generateButton.isEnabled = true
                progress.visibility = View.GONE
            }
        }
    }

    private fun callBackend(uri: Uri, desc: String): String {
        val bytes = contentResolver.openInputStream(uri)?.use {
            it.readBytes()
        } ?: throw IOException("Tidak bisa membaca gambar.")

        val mime = contentResolver.getType(uri) ?: "image/jpeg"

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                fileName(uri),
                bytes.toRequestBody(mime.toMediaType())
            )
            .addFormDataPart("description", desc)
            .build()

        val request = Request.Builder()
            .url(backendUrl)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()

            if (!response.isSuccessful) {
                throw IOException("Server ${response.code}: $responseText")
            }

            return JSONObject(responseText).optString(
                "prompts",
                "Server tidak mengembalikan prompt."
            )
        }
    }

    private fun fileName(uri: Uri): String {
        var name = "product-image"

        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

            if (index >= 0 && cursor.moveToFirst()) {
                name = cursor.getString(index) ?: name
            }
        }

        return name
    }

    private fun matchWrap() =
        LinearLayout.LayoutParams(-1, -2)

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
