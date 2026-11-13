package com.example.postureappclean

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfGenerator {

    fun generateXrayPdf(context: Context) {
        val document = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1

        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = 50f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            color = Color.rgb(22, 45, 70)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 16f
            color = Color.rgb(25, 118, 210)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f
            color = Color.BLACK
        }

        fun newPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page.canvas
            y = 50f
        }

        fun ensureSpace(required: Float) {
            if (y + required > 800f) {
                newPage()
            }
        }

        fun line(text: String, paint: Paint = bodyPaint) {
            ensureSpace(19f)
            canvas.drawText(text.take(90), 40f, y, paint)
            y += 19f
        }

        fun wrappedText(text: String) {
            text.lines().forEach { rawLine ->
                val cleanLine = rawLine.trim()

                if (cleanLine.isBlank()) {
                    y += 10f
                } else {
                    cleanLine.chunked(80).forEach {
                        line(it, bodyPaint)
                    }
                }
            }
        }

        line("X-ray Scoliosis Screening Report", titlePaint)
        y += 20f

        val uriText = XraySessionStore.xrayImageUri

        if (uriText.isNotBlank()) {
            try {
                val bitmap = context.contentResolver.openInputStream(Uri.parse(uriText))?.use {
                    BitmapFactory.decodeStream(it)
                }

                if (bitmap != null) {
                    line("Uploaded X-ray", sectionPaint)
                    y += 10f

                    ensureSpace(360f)

                    val imageWidth = 300f
                    val imageHeight = 360f
                    val left = (pageWidth - imageWidth) / 2f

                    val imageRect = RectF(
                        left,
                        y,
                        left + imageWidth,
                        y + imageHeight
                    )

                    canvas.drawBitmap(bitmap, null, imageRect, null)
                    y += imageHeight + 30f
                } else {
                    line("Uploaded X-ray image could not be loaded.")
                    y += 15f
                }

            } catch (_: Exception) {
                line("Uploaded X-ray image could not be added to PDF.")
                y += 15f
            }
        } else {
            line("No uploaded X-ray image available.")
            y += 15f
        }

        line("AI Screening Report", sectionPaint)
        y += 10f

        val reportText = XraySessionStore.medGemmaXraySummary.ifBlank {
            "No AI screening report available."
        }

        wrappedText(reportText)

        document.finishPage(page)

        savePdfAndShowOptions(
            context = context,
            document = document,
            filename = "xray_scoliosis_report_${System.currentTimeMillis()}.pdf"
        )
    }

    private fun savePdfAndShowOptions(
        context: Context,
        document: PdfDocument,
        filename: String
    ) {
        try {
            val pdfUri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    savePdfUsingMediaStore(context, document, filename)
                } else {
                    savePdfLegacy(context, document, filename)
                }

            document.close()

            Toast.makeText(
                context,
                "PDF generated successfully",
                Toast.LENGTH_SHORT
            ).show()

            showPdfOptions(context, pdfUri, filename)

        } catch (e: Exception) {
            try {
                document.close()
            } catch (_: Exception) {
            }

            Toast.makeText(
                context,
                "PDF failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun savePdfUsingMediaStore(
        context: Context,
        document: PdfDocument,
        filename: String
    ): Uri {
        val resolver = context.contentResolver

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOCUMENTS + "/PostureAnalyzer"
            )
        }

        val uri = resolver.insert(
            MediaStore.Files.getContentUri("external"),
            values
        ) ?: throw Exception("Could not create PDF file")

        val outputStream: OutputStream =
            resolver.openOutputStream(uri)
                ?: throw Exception("Could not open PDF output stream")

        outputStream.use { out ->
            document.writeTo(out)
        }

        return uri
    }

    private fun savePdfLegacy(
        context: Context,
        document: PdfDocument,
        filename: String
    ): Uri {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            "PostureAnalyzer"
        )

        if (!dir.exists()) {
            val created = dir.mkdirs()
            if (!created) {
                throw Exception("Could not create PDF folder")
            }
        }

        val file = File(dir, filename)

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }

        return Uri.fromFile(file)
    }

    private fun showPdfOptions(
        context: Context,
        pdfUri: Uri,
        filename: String
    ) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, filename)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(
                shareIntent,
                "Open, share, or save PDF report"
            )
        )
    }
}