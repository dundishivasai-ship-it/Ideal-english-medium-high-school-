package com.example.core.pdf

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.TransferCertificateRecord
import java.io.FileOutputStream

object TransferCertificatePdfGenerator {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun printTransferCertificate(
        context: Context,
        tc: TransferCertificateRecord,
        schoolSettings: SchoolSettingsConfig?,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val safeTcNo = tc.tcNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val jobName = "TransferCertificate_${tc.admissionNumber}_$safeTcNo"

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
                val document = buildA4TransferCertificatePdf(tc, schoolSettings)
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

    fun writeTransferCertificatePdfToUri(
        context: Context,
        uri: Uri,
        tc: TransferCertificateRecord,
        schoolSettings: SchoolSettingsConfig?,
    ): Result<Unit> = runCatching {
        val doc = buildA4TransferCertificatePdf(tc, schoolSettings)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Unable to open destination file for Transfer Certificate PDF.")
        } finally {
            doc.close()
        }
    }

    fun buildA4TransferCertificatePdf(
        tc: TransferCertificateRecord,
        schoolSettings: SchoolSettingsConfig?,
    ): PdfDocument {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val schoolName = (schoolSettings?.schoolName ?: "Ideal English Medium High School").uppercase()
        val schoolAddress = schoolSettings?.address?.ifBlank { "English Medium • Nursery to Class 10" }
            ?: "English Medium • Nursery to Class 10"
        val principalName = schoolSettings?.principalName?.ifBlank { tc.principalNameSnapshot }
            ?: tc.principalNameSnapshot.ifBlank { "Principal" }

        val navyPaint = Paint().apply { color = Color.rgb(15, 39, 74) }
        val lightFill = Paint().apply { color = Color.rgb(245, 248, 252) }
        val outerFramePaint = Paint().apply {
            color = Color.rgb(15, 39, 74)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(197, 208, 224)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val goldPaint = Paint().apply {
            color = Color.rgb(200, 155, 60)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val certHeadingPaint = Paint().apply {
            color = Color.rgb(15, 39, 74)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
        }
        val boldValuePaint = Paint().apply {
            color = Color.rgb(13, 27, 46)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Formal Certificate Outer Frame
        canvas.drawRect(24f, 24f, A4_WIDTH - 24f, A4_HEIGHT - 24f, outerFramePaint)

        // Header Banner
        canvas.drawRect(36f, 36f, A4_WIDTH - 36f, 114f, navyPaint)
        canvas.drawText(schoolName, 52f, 68f, titlePaint)
        canvas.drawText(schoolAddress, 52f, 88f, goldPaint)
        if (!schoolSettings?.phone.isNullOrBlank()) {
            val contactPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                textSize = 9.5f
            }
            canvas.drawText("Office: ${schoolSettings?.phone} • ${schoolSettings?.email.orEmpty()}", 52f, 104f, contactPaint)
        }

        // Title
        var y = 148f
        canvas.drawText("TRANSFER CERTIFICATE", A4_WIDTH / 2f, y, certHeadingPaint)
        canvas.drawLine(190f, y + 6f, A4_WIDTH - 190f, y + 6f, outerFramePaint)

        // TC Number & Issue Date bar
        y += 28f
        canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 30f, lightFill)
        canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 30f, borderPaint)
        canvas.drawText("TC Number: ${tc.tcNumber}", 52f, y + 19f, boldValuePaint)
        canvas.drawText("Issue Date: ${tc.issueDate}", 360f, y + 19f, boldValuePaint)
        y += 46f

        val particulars = listOf(
            "1. Admission Number" to tc.admissionNumber,
            "2. Name of the Student" to tc.studentName,
            "3. Parent / Guardian Name" to tc.parentName.ifBlank { "As per school admission register" },
            "4. Date of Birth" to tc.dateOfBirth,
            "5. Gender" to tc.genderLabel,
            "6. Date of First Admission" to tc.admissionDate,
            "7. Class & Section Last Studied" to "Class ${tc.className} - Section ${tc.sectionName}",
            "8. Academic Year" to tc.academicYearName,
            "9. Date of Leaving School" to tc.leavingDate,
            "10. Reason for Leaving" to tc.reasonForLeaving,
            "11. General Conduct & Character" to tc.conduct.ifBlank { "Good" },
            "12. School Fee Dues Status" to if (tc.feeCleared) "All dues cleared / settled" else "Pending balance recorded in ledger",
            "13. Remarks" to tc.remarks.ifBlank { "Certified as per official school admission register." },
        )

        val rowHeight = 32f
        particulars.forEachIndexed { idx, (label, value) ->
            if (idx % 2 == 0) {
                canvas.drawRect(40f, y, A4_WIDTH - 40f, y + rowHeight, lightFill)
            }
            canvas.drawRect(40f, y, A4_WIDTH - 40f, y + rowHeight, borderPaint)
            canvas.drawLine(245f, y, 245f, y + rowHeight, borderPaint)
            canvas.drawText(label, 50f, y + 20f, labelPaint)
            val truncatedValue = if (value.length > 46) value.take(43) + "..." else value
            canvas.drawText(truncatedValue, 255f, y + 20f, if (idx <= 1) boldValuePaint else valuePaint)
            y += rowHeight
        }

        y += 26f
        canvas.drawText(
            "Certified that the above information is in accordance with the official school admission register.",
            44f,
            y,
            valuePaint,
        )

        // Signature Block
        val sigY = A4_HEIGHT - 108f
        canvas.drawLine(48f, sigY, 200f, sigY, borderPaint)
        canvas.drawLine(355f, sigY, A4_WIDTH - 48f, sigY, borderPaint)
        canvas.drawText("Prepared By / Office Clerk", 58f, sigY + 18f, labelPaint)
        canvas.drawText("Principal", 435f, sigY + 18f, labelPaint)
        canvas.drawText(principalName, 365f, sigY + 35f, boldValuePaint)
        canvas.drawText(schoolSettings?.schoolName ?: "Ideal English Medium High School", 365f, sigY + 50f, valuePaint)

        document.finishPage(page)
        return document
    }
}
