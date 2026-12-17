package com.example.core.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.domain.model.ParentChildProfile
import com.example.domain.model.ParentExamResult
import java.io.FileOutputStream
import java.util.Locale

object ReportCardPdfGenerator {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun printReportCard(
        context: Context,
        child: ParentChildProfile,
        result: ParentExamResult,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "ReportCard_${child.admissionNumber}_${result.examinationName.replace(' ', '_')}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                if (cancellationSignal?.isCanceled == true || destination == null) {
                    callback?.onWriteCancelled()
                    return
                }
                val document = buildA4Pdf(child, result)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        document.writeTo(out)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                } finally {
                    document.close()
                }
            }
        }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun buildA4Pdf(
        child: ParentChildProfile,
        result: ParentExamResult,
    ): PdfDocument {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.rgb(15, 39, 74) }
        val borderPaint = Paint().apply {
            color = Color.rgb(197, 208, 224)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subHeaderPaint = Paint().apply {
            color = Color.rgb(200, 155, 60)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(13, 27, 46)
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11f
        }
        val boldBodyPaint = Paint().apply {
            color = Color.rgb(13, 27, 46)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Header banner
        canvas.drawRect(36f, 36f, A4_WIDTH - 36f, 108f, navyPaint)
        canvas.drawText("IDEAL ENGLISH MEDIUM HIGH SCHOOL", 54f, 68f, titlePaint)
        canvas.drawText("OFFICIAL PROGRESS REPORT CARD • ENGLISH MEDIUM (NURSERY TO 10TH)", 54f, 88f, subHeaderPaint)

        // Student metadata
        var y = 136f
        canvas.drawText("Examination: ${result.examinationName}", 40f, y, headingPaint)
        y += 22f
        canvas.drawText("Student Name: ${child.fullName}", 40f, y, bodyPaint)
        canvas.drawText("Admission No: ${child.admissionNumber}", 340f, y, bodyPaint)
        y += 18f
        canvas.drawText("Class & Section: ${child.className} - ${child.sectionName}", 40f, y, bodyPaint)
        canvas.drawText("Academic Year: ${child.academicYearName}", 340f, y, bodyPaint)
        y += 24f

        // Table header
        canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 26f, navyPaint)
        val whiteCell = Paint(boldBodyPaint).apply { color = Color.WHITE }
        canvas.drawText("Subject", 50f, y + 17f, whiteCell)
        canvas.drawText("Max", 250f, y + 17f, whiteCell)
        canvas.drawText("Pass", 310f, y + 17f, whiteCell)
        canvas.drawText("Obtained", 375f, y + 17f, whiteCell)
        canvas.drawText("Grade", 465f, y + 17f, whiteCell)
        y += 26f

        result.subjectMarks.forEach { mark ->
            canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 24f, borderPaint)
            canvas.drawText(mark.subjectName, 50f, y + 16f, bodyPaint)
            canvas.drawText(mark.maxMarks.toInt().toString(), 250f, y + 16f, bodyPaint)
            canvas.drawText(mark.passingMarks.toInt().toString(), 310f, y + 16f, bodyPaint)
            val obtText = when {
                mark.isAbsent -> "AB"
                mark.obtainedMarks != null -> String.format(Locale.US, "%.1f", mark.obtainedMarks)
                else -> "-"
            }
            canvas.drawText(obtText, 375f, y + 16f, boldBodyPaint)
            canvas.drawText(mark.grade ?: "-", 465f, y + 16f, bodyPaint)
            y += 24f
        }

        y += 22f
        canvas.drawText(
            "Total Obtained: ${String.format(Locale.US, "%.1f", result.totalObtained)} / ${result.totalMax.toInt()}",
            40f,
            y,
            boldBodyPaint,
        )
        canvas.drawText(
            "Overall Percentage: ${String.format(Locale.US, "%.1f%%", result.overallPercentage)}",
            320f,
            y,
            boldBodyPaint,
        )

        val principalName = com.example.data.sandbox.Phase5And6SandboxStore.getSchoolSettings().principalName
        y = A4_HEIGHT - 96f
        canvas.drawLine(40f, y, 190f, y, borderPaint)
        canvas.drawLine(370f, y, A4_WIDTH - 40f, y, borderPaint)
        canvas.drawText("Class Teacher", 75f, y + 16f, bodyPaint)
        canvas.drawText(principalName, 375f, y + 16f, boldBodyPaint)
        canvas.drawText("Principal", 375f, y + 30f, bodyPaint)

        document.finishPage(page)
        return document
    }
}
