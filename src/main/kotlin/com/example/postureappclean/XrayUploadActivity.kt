package com.example.postureappclean

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog

class XrayUploadActivity : ComponentActivity() {

    private lateinit var layout: LinearLayout
    private lateinit var previewImage: ImageView
    private lateinit var uploadButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private var analyzeButton: Button? = null

    private val picker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri == null) {
                Toast.makeText(this, "No X-ray selected", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }

            XraySessionStore.xrayImageUri = uri.toString()
            XraySessionStore.medGemmaXraySummary = ""

            previewImage.setImageURI(uri)
            previewImage.visibility = View.VISIBLE

            uploadButton.text = "CHANGE X-RAY IMAGE"

            hideLoading()
            showAnalyzeButton()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 64, 48, 64)
            setBackgroundColor(Color.rgb(245, 249, 252))
        }

        val title = TextView(this).apply {
            text = "X-ray Review"
            textSize = 32f
            setTextColor(Color.rgb(22, 45, 70))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Upload an X-ray image for AI-assisted educational scoliosis screening."
            textSize = 16f
            setTextColor(Color.rgb(90, 105, 120))
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 32)
        }

        previewImage = ImageView(this).apply {
            visibility = View.GONE
            adjustViewBounds = true
            maxHeight = 850
            setPadding(0, 0, 0, 28)
        }

        uploadButton = Button(this).apply {
            text = "SELECT X-RAY IMAGE"
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 118, 210))
            setPadding(0, 12, 0, 12)

            setOnClickListener {
                picker.launch("image/*")
            }
        }

        val note = TextView(this).apply {
            text = "Educational support only. Not a medical diagnosis."
            textSize = 13f
            setTextColor(Color.rgb(120, 130, 140))
            gravity = Gravity.CENTER
            setPadding(0, 30, 0, 0)
        }

        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
            isIndeterminate = true
            setPadding(0, 30, 0, 10)
        }

        statusText = TextView(this).apply {
            visibility = View.GONE
            text = "Analyzing X-ray...\nThis may take 1–3 minutes.\nPlease keep the app open."
            textSize = 14f
            setTextColor(Color.rgb(90, 105, 120))
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 20)
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(previewImage)
        layout.addView(uploadButton, buttonParams())
        layout.addView(note)
        layout.addView(progressBar)
        layout.addView(statusText)

        setContentView(
            ScrollView(this).apply {
                isFillViewport = true
                addView(layout)
            }
        )
    }

    private fun showAnalyzeButton() {
        if (analyzeButton != null) return

        analyzeButton = Button(this).apply {
            text = "ANALYZE WITH AI"
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0, 150, 136))
            setPadding(0, 12, 0, 12)

            setOnClickListener {
                if (XraySessionStore.xrayImageUri.isBlank()) {
                    Toast.makeText(
                        this@XrayUploadActivity,
                        "Please upload an X-ray first",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                showAiConsentDialog()
            }
        }

        layout.addView(analyzeButton, buttonParams())
    }

    private fun showAiConsentDialog() {
        AlertDialog.Builder(this)
            .setTitle("AI Analysis Consent")
            .setMessage(
                """
                This X-ray image will be sent to Google's Gemini AI service for educational scoliosis screening.

                No name, phone number, address, school, or medical history will be sent.

                This is not a medical diagnosis.
                """.trimIndent()
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Analyze with AI") { _, _ ->
                analyzeXrayWithGemini()
            }
            .show()
    }

    private fun analyzeXrayWithGemini() {
        val uriText = XraySessionStore.xrayImageUri

        if (uriText.isBlank()) {
            Toast.makeText(this, "Please upload an X-ray first", Toast.LENGTH_SHORT).show()
            return
        }

        showLoading()

        try {
            val uri = Uri.parse(uriText)
            val mimeType = contentResolver.getType(uri) ?: "image/jpeg"

            val imageBytes = contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            }

            if (imageBytes == null || imageBytes.isEmpty()) {
                hideLoading()
                Toast.makeText(this, "Could not read X-ray image", Toast.LENGTH_SHORT).show()
                return
            }

            GeminiService.analyzeXrayImage(
                imageBytes = imageBytes,
                mimeType = mimeType,
                onSuccess = { result ->
                    runOnUiThread {
                        hideLoading()

                        XraySessionStore.medGemmaXraySummary = result

                        startActivity(
                            Intent(
                                this@XrayUploadActivity,
                                XrayResultsActivity::class.java
                            )
                        )
                    }
                },
                onError = { error ->
                    runOnUiThread {
                        hideLoading()

                        val friendlyMessage =
                            when {
                                error.contains("503", true) ||
                                        error.contains("UNAVAILABLE", true) ||
                                        error.contains("high demand", true) ->
                                    "Gemini is currently busy. Please try again in a few minutes."

                                error.contains("timeout", true) ||
                                        error.contains("timed out", true) ->
                                    "AI analysis is taking longer than expected. Please try again in a few minutes."

                                error.contains("Failed to connect", true) ->
                                    "Could not connect to Gemini. Please check your internet connection and try again."

                                else -> error
                            }

                        AlertDialog.Builder(this@XrayUploadActivity)
                            .setTitle("AI Analysis Failed")
                            .setMessage(friendlyMessage)
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            )

        } catch (e: Exception) {
            hideLoading()

            Toast.makeText(
                this,
                "Could not prepare X-ray image: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showLoading() {
        progressBar.visibility = View.VISIBLE
        statusText.visibility = View.VISIBLE

        uploadButton.isEnabled = false
        uploadButton.alpha = 0.5f

        analyzeButton?.isEnabled = false
        analyzeButton?.alpha = 0.6f
        analyzeButton?.text = "ANALYZING..."
    }

    private fun hideLoading() {
        progressBar.visibility = View.GONE
        statusText.visibility = View.GONE

        uploadButton.isEnabled = true
        uploadButton.alpha = 1f

        analyzeButton?.isEnabled = true
        analyzeButton?.alpha = 1f
        analyzeButton?.text = "ANALYZE WITH AI"
    }

    private fun buttonParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 14, 0, 0)
        }
    }
}