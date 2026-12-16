package com.example.core.export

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
import com.example.domain.model.ErpReportType
import com.example.domain.model.FeeManagementState
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.PaymentStatusOption
import com.example.domain.model.ReportPreviewData
import com.example.domain.model.StudentFeeAccountItem
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ErpReportExporter {

    private const val A4_WIDTH = 595
    private const val A4_HEIGHT = 842

    fun buildReport(
        reportType: ErpReportType,
        feeState: FeeManagementState,
        directory: ManagementDirectoryState,
        attendanceSummaryRows: List<List<String>> = emptyList(),
    ): ReportPreviewData {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val todayPrefix = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val monthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

        return when (reportType) {
            ErpReportType.DAILY_FEE_COLLECTION -> {
                val matching = feeState.payments.filter {
                    it.status == PaymentStatusOption.VERIFIED && it.paidAtLabel.startsWith(todayPrefix)
                }
                val total = matching.sumOf { it.amountInr }
                ReportPreviewData(
                    reportType = reportType,
                    generatedAtLabel = now,
                    headers = listOf("Receipt #", "Student", "Class", "Method", "Amount (INR)", "Date"),
                    rows = matching.map {
                        listOf(
                            it.receiptNumber ?: "-",
                            it.studentName,
                            "${it.className}-${it.sectionName}",
                            it.paymentMethod.label,
                            "₹%,.2f".format(Locale.US, it.amountInr),
                            it.paidAtLabel,
                        )
                    },
                    summaryLine = "Daily Verified Collections ($todayPrefix): ${matching.size} receipt(s) • Total ₹%,.2f".format(Locale.US, total),
                )
            }

            ErpReportType.MONTHLY_FEE_COLLECTION -> {
                val matching = feeState.payments.filter {
                    it.status == PaymentStatusOption.VERIFIED && it.paidAtLabel.startsWith(monthPrefix)
                }
                val total = matching.sumOf { it.amountInr }
                ReportPreviewData(
                    reportType = reportType,
                    generatedAtLabel = now,
                    headers = listOf("Receipt #", "Adm No", "Student", "Method", "Mode", "Amount (INR)"),
                    rows = matching.map {
                        listOf(
                            it.receiptNumber ?: "-",
                            it.admissionNumber,
                            it.studentName,
                            it.paymentMethod.label,
                            it.paymentMode.label,
                            "₹%,.2f".format(Locale.US, it.amountInr),
                        )
                    },
                    summaryLine = "Monthly Verified Collections ($monthPrefix): ${matching.size} payment(s) • Total ₹%,.2f".format(Locale.US, total),
                )
            }

            ErpReportType.PENDING_FEES -> {
                val pendingAccounts: List<StudentFeeAccountItem> = feeState.accounts.filter { it.pendingInr > 0.0 }
                val totalPending = pendingAccounts.sumOf { it.pendingInr }
                ReportPreviewData(
                    reportType = reportType,
                    generatedAtLabel = now,
                    headers = listOf("Adm No", "Student", "Class", "Net Fee (INR)", "Paid (INR)", "Pending (INR)"),
                    rows = pendingAccounts.map {
                        listOf(
                            it.admissionNumber,
                            it.studentName,
                            "${it.className}-${it.sectionName}",
                            "₹%,.0f".format(Locale.US, it.netPayableInr),
                            "₹%,.0f".format(Locale.US, it.paidInr),
                            "₹%,.0f".format(Locale.US, it.pendingInr),
                        )
                    },
                    summaryLine = "Pending Fee Accounts: ${pendingAccounts.size} student(s) • Total Pending ₹%,.2f".format(Locale.US, totalPending),
                )
            }

            ErpReportType.STUDENT_DIRECTORY -> {
                val active = directory.students.filter { !it.isArchived }
                ReportPreviewData(
                    reportType = reportType,
                    generatedAtLabel = now,
                    headers = listOf("Adm No", "Student Name", "Class-Sec", "Gender", "Parent Mobile", "Year"),
                    rows = active.map {
                        listOf(
                            it.admissionNumber,
                            it.fullName,
                            "${it.className}-${it.sectionName}",
                            it.gender.label,
                            it.parentMobile,
                            it.academicYearName,
                        )
                    },
                    summaryLine = "Active Enrolled Students: ${active.size}",
                )
            }

            ErpReportType.TEACHER_DIRECTORY -> {
                ReportPreviewData(
                    reportType = reportType,
                    generatedAtLabel = now,
                    headers = listOf("Teacher ID", "Name", "Qualification", "Email", "Assignments", "Status"),
                    rows = directory.teachers.map { t ->
                        listOf(
                            t.teacherCode,
                            t.fullName,
                            t.qualification,
                            t.email,
                            t.assignments.joinToString("; ") { "${it.className}-${it.sectionName} (${it.subjectName})" },
                            t.accountStatus.label,
                        )
                    },
                    summaryLine = "Total Faculty Accounts: ${directory.teachers.size}",
                )
            }

            ErpReportType.ATTENDANCE_SUMMARY -> {
                val rows = if (attendanceSummaryRows.isNotEmpty()) {
                    attendanceSummaryRows
                } else {
                    directory.students.filter { !it.isArchived }.map {
                        listOf(it.admissionNumber, it.fullName, "${it.className}-${it.sectionName}", it.academicYearName, "See Daily Register")
                    }
                }
                ReportPreviewData(
                    reportType = reportType,
                    generatedAtLabel = now,
                    headers = listOf("Adm No", "Student", "Class-Sec", "Academic Year", "Attendance Status"),
                    rows = rows,
                    summaryLine = "Attendance Register Overview (${rows.size} rows)",
                )
            }
        }
    }

    fun toCsvString(report: ReportPreviewData): String {
        fun escapeCsv(cell: String): String {
            val clean = cell.replace("\"", "\"\"")
            return if (clean.contains(',') || clean.contains('"') || clean.contains('\n')) "\"$clean\"" else clean
        }

        val sb = StringBuilder()
        sb.appendLine(report.headers.joinToString(",") { escapeCsv(it) })
        report.rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        sb.appendLine()
        sb.appendLine(escapeCsv(report.summaryLine))
        return sb.toString()
    }

    fun writeCsvToUri(context: Context, uri: Uri, report: ReportPreviewData): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(toCsvString(report).toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open CSV export destination.")
    }

    fun printReportPdf(context: Context, report: ReportPreviewData) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "IdealSchool_${report.reportType.fileSlug}"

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
                val doc = buildReportPdf(report)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out -> doc.writeTo(out) }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }

        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun buildReportPdf(report: ReportPreviewData): PdfDocument {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.rgb(15, 39, 74) }
        val borderPaint = Paint().apply {
            color = Color.rgb(200, 210, 224)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val goldPaint = Paint().apply {
            color = Color.rgb(200, 155, 60)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 39, 74)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
        }

        canvas.drawRect(32f, 32f, A4_WIDTH - 32f, 92f, navyPaint)
        canvas.drawText("IDEAL ENGLISH MEDIUM HIGH SCHOOL", 46f, 58f, titlePaint)
        canvas.drawText("${report.reportType.title.uppercase()} • Generated ${report.generatedAtLabel}", 46f, 77f, goldPaint)

        var y = 116f
        canvas.drawText(report.summaryLine, 36f, y, boldPaint)
        y += 18f

        val colCount = report.headers.size.coerceAtLeast(1)
        val colWidth = (A4_WIDTH - 72f) / colCount
        canvas.drawRect(36f, y, A4_WIDTH - 36f, y + 22f, navyPaint)
        val whiteBold = Paint(boldPaint).apply { color = Color.WHITE; textSize = 9f }
        report.headers.forEachIndexed { idx, h ->
            canvas.drawText(h.take(16), 40f + idx * colWidth, y + 15f, whiteBold)
        }
        y += 22f

        report.rows.take(26).forEach { row ->
            canvas.drawRect(36f, y, A4_WIDTH - 36f, y + 20f, borderPaint)
            row.forEachIndexed { idx, cell ->
                canvas.drawText(cell.take(18), 40f + idx * colWidth, y + 14f, bodyPaint)
            }
            y += 20f
        }

        doc.finishPage(page)
        return doc
    }
}
