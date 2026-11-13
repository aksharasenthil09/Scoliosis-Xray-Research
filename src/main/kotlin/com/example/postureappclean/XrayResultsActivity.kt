package com.example.postureappclean

import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity

class XrayResultsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 56, 44, 56)
            setBackgroundColor(Color.rgb(245, 249, 252))
        }

        val title = TextView(this).apply {
            text = "X-ray Scoliosis\nScreening Report"
            textSize = 28f
            setTextColor(Color.rgb(22, 45, 70))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }

        val subtitle = TextView(this).apply {
            text = "AI-assisted educational screening review"
            textSize = 15f
            setTextColor(Color.rgb(90, 105, 120))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 28)
        }

        val imageHeading = TextView(this).apply {
            text = "Uploaded X-ray"
            textSize = 22f
            setTextColor(Color.rgb(35, 55, 75))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 14)
        }

        val xrayImage = ImageView(this).apply {
            adjustViewBounds = true
            maxHeight = 900
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.WHITE)
            setPadding(0, 0, 0, 0)

            val uriText = XraySessionStore.xrayImageUri

            if (uriText.isNotBlank()) {
                try {
                    setImageURI(Uri.parse(uriText))
                    visibility = View.VISIBLE
                } catch (e: Exception) {
                    visibility = View.GONE
                }
            } else {
                visibility = View.GONE
            }
        }

        val reportHeading = TextView(this).apply {
            text = "AI Screening Report"
            textSize = 22f
            setTextColor(Color.rgb(35, 55, 75))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 34, 0, 14)
        }

        val reportText = TextView(this).apply {
            text = XraySessionStore.medGemmaXraySummary.ifBlank {
                "No AI screening report available."
            }
            textSize = 16f
            setTextColor(Color.rgb(45, 55, 65))
            setLineSpacing(8f, 1.0f)
            setPadding(0, 0, 0, 28)
        }

        val pdfButton = Button(this).apply {
            text = "GENERATE PDF REPORT"
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 118, 210))
            setPadding(0, 12, 0, 12)

            setOnClickListener {
                PdfGenerator.generateXrayPdf(this@XrayResultsActivity)
            }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(imageHeading)
        layout.addView(xrayImage)
        layout.addView(reportHeading)
        layout.addView(reportText)
        layout.addView(pdfButton, buttonParams())

        setContentView(
            ScrollView(this).apply {
                isFillViewport = true
                addView(layout)
            }
        )
    }

    private fun buttonParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(0, 12, 0, 0)
        }
    }
}