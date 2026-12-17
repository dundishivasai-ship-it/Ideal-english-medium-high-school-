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
import com.example.domain.model.FeePaymentRecord
import com.example.domain.model.StudentFeeAccountItem
import java.io.FileOutputStream
import java.util.Locale

object FeeReceiptPdfGenerator {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun printFeeReceipt(
        context: Context,
        payment: FeePaymentRecord,
        account: StudentFeeAccountItem?,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val receiptNo = payment.receiptNumber ?: payment.id.take(10)
        val jobName = "FeeReceipt_${payment.admissionNumber}_$receiptNo"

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
                val document = buildA4ReceiptPdf(payment, account)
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

    fun writeReceiptPdfToUri(
        context: Context,
        uri: Uri,
        payment: FeePaymentRecord,
        account: StudentFeeAccountItem?,
    ): Result<Unit> = runCatching {
        val doc = buildA4ReceiptPdf(payment, account)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Unable to open output stream for PDF receipt.")
        } finally {
            doc.close()
        }
    }

    fun buildA4ReceiptPdf(
        payment: FeePaymentRecord,
        account: StudentFeeAccountItem?,
    ): PdfDocument {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.rgb(15, 39, 74) }
        val lightFill = Paint().apply { color = Color.rgb(245, 248, 252) }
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
        val goldPaint = Paint().apply {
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
        val boldPaint = Paint().apply {
            color = Color.rgb(13, 27, 46)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // School Banner
        canvas.drawRect(36f, 36f, A4_WIDTH - 36f, 108f, navyPaint)
        canvas.drawText("IDEAL ENGLISH MEDIUM HIGH SCHOOL", 54f, 68f, titlePaint)
        canvas.drawText("OFFICIAL FEE RECEIPT (INR ₹) • ENGLISH MEDIUM", 54f, 88f, goldPaint)

        // Receipt header box
        var y = 136f
        canvas.drawText("Receipt No: ${payment.receiptNumber ?: "PENDING"}", 40f, y, headingPaint)
        canvas.drawText("Status: ${payment.status.label.uppercase()}", 360f, y, boldPaint)
        y += 22f
        canvas.drawText("Payment Date: ${payment.paidAtLabel}", 40f, y, bodyPaint)
        canvas.drawText("Academic Year: ${account?.academicYearName ?: "Active Year"}", 360f, y, bodyPaint)
        y += 22f

        canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 72f, lightFill)
        canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 72f, borderPaint)
        canvas.drawText("Student Name: ${payment.studentName}", 54f, y + 22f, boldPaint)
        canvas.drawText("Admission No: ${payment.admissionNumber}", 340f, y + 22f, bodyPaint)
        canvas.drawText("Class & Section: ${payment.className} - ${payment.sectionName}", 54f, y + 44f, bodyPaint)
        canvas.drawText("Method: ${payment.paymentMethod.label} (${payment.paymentMode.label})", 340f, y + 44f, bodyPaint)
        if (!payment.gatewayPaymentId.isNullOrBlank()) {
            canvas.drawText("Gateway Ref: ${payment.gatewayPaymentId}", 54f, y + 63f, bodyPaint)
        }
        y += 96f

        // Financial breakdown table
        canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 26f, navyPaint)
        val whiteCell = Paint(boldPaint).apply { color = Color.WHITE }
        canvas.drawText("Fee Particulars", 54f, y + 17f, whiteCell)
        canvas.drawText("Amount (INR)", 420f, y + 17f, whiteCell)
        y += 26f

        val rows = buildList {
            add("Installment / Fee Payment Received" to "₹%,.2f".format(Locale.US, payment.amountInr))
            if (account != null) {
                add("Annual Total Fee (After Concession ₹%,.0f)".format(Locale.US, account.discountInr) to "₹%,.2f".format(Locale.US, account.netPayableInr))
                add("Total Cumulative Paid" to "₹%,.2f".format(Locale.US, account.paidInr))
                add("Remaining Pending Fee Balance" to "₹%,.2f".format(Locale.US, account.pendingInr))
            }
        }

        rows.forEach { (label, amountStr) ->
            canvas.drawRect(40f, y, A4_WIDTH - 40f, y + 26f, borderPaint)
            canvas.drawText(label, 54f, y + 17f, bodyPaint)
            canvas.drawText(amountStr, 420f, y + 17f, boldPaint)
            y += 26f
        }

        if (payment.notes.isNotBlank()) {
            y += 22f
            canvas.drawText("Remarks: ${payment.notes}", 40f, y, bodyPaint)
        }

        val principalName = com.example.data.sandbox.Phase5And6SandboxStore.getSchoolSettings().principalName
        y = A4_HEIGHT - 108f
        canvas.drawLine(40f, y, 200f, y, borderPaint)
        canvas.drawLine(365f, y, A4_WIDTH - 40f, y, borderPaint)
        canvas.drawText("Accounts Officer / Cashier", 52f, y + 16f, bodyPaint)
        canvas.drawText(principalName, 370f, y + 16f, boldPaint)
        canvas.drawText("Principal / Authorized Signatory", 370f, y + 30f, bodyPaint)

        document.finishPage(page)
        return document
    }
}
