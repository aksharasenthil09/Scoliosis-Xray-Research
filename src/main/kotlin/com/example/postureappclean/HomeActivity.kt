package com.example.postureappclean

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity

class HomeActivity : ComponentActivity() {

    private val SHOW_GEMINI_TEST_BUTTON = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 64, 48, 64)
            setBackgroundColor(Color.rgb(245, 249, 252))
        }

        val title = TextView(this).apply {
            text = "Scoliosis X-ray Research"
            textSize = 34f
            setTextColor(Color.rgb(22, 45, 70))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "AI-assisted scoliosis X-ray review"
            textSize = 17f
            setTextColor(Color.rgb(90, 105, 120))
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 42)
        }

        val xrayButton = Button(this).apply {
            text = "UPLOAD X-RAY"
            textSize = 15f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0, 150, 136))
            setPadding(0, 12, 0, 12)

            setOnClickListener {
                startActivity(Intent(this@HomeActivity, ConsentActivity::class.java))
            }
        }

        val note = TextView(this).apply {
            text = "Educational screening tool. Not a medical diagnosis."
            textSize = 13f
            setTextColor(Color.rgb(120, 130, 140))
            gravity = Gravity.CENTER
            setPadding(0, 36, 0, 0)
        }

        val testGeminiButton = Button(this).apply {
            text = "TEST GEMINI CONNECTION"

            setOnClickListener {
                Toast.makeText(
                    this@HomeActivity,
                    "Testing Gemini...",
                    Toast.LENGTH_SHORT
                ).show()

                GeminiService.testGeminiConnection(
                    onSuccess = { result ->
                        runOnUiThread {
                            Toast.makeText(
                                this@HomeActivity,
                                result,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onError = { error ->
                        runOnUiThread {
                            Toast.makeText(
                                this@HomeActivity,
                                "Error: $error",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
            }
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(xrayButton, buttonParams())
        layout.addView(note)

        if (SHOW_GEMINI_TEST_BUTTON) {
            layout.addView(testGeminiButton, buttonParams())
        }

        setContentView(layout)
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