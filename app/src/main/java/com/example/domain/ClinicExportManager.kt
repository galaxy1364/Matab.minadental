package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.Appointment
import com.example.data.model.ClinicProfile
import com.example.data.model.PatientCheck
import com.example.data.model.Prescription
import java.io.File
import java.io.FileOutputStream

object ClinicExportManager {

    private const val UTF8_BOM = "\uFEFF"

    fun escapeCsvCell(raw: String): String {
        val clean = raw.replace("\r\n", " ").replace("\n", " ").trim()
        val formulaSafe = if (clean.isNotEmpty() && clean[0] in charArrayOf('=', '+', '-', '@', '\t')) {
            "'$clean"
        } else {
            clean
        }
        val escaped = formulaSafe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    /**
     * Generates a UTF-8 BOM CSV string so Microsoft Excel opens Persian RTL spreadsheets cleanly.
     */
    fun buildFinanceCsv(
        appointments: List<Appointment>,
        checks: List<PatientCheck>,
    ): String = buildString {
        append(UTF8_BOM)
        appendLine("بخش,نام بیمار,تاریخ شمسی,شرح / بانک,شناسه صیادی / شماره چک,سهم بیمار (تومان),سهم بیمه (تومان),مبلغ کل / چک (تومان),وضعیت")

        appointments.forEach { apt ->
            val row = listOf(
                "ویزیت و پذیرش",
                apt.patientName,
                PersianDateUtil.toPersianDigits(apt.dateLabel),
                apt.visitReason,
                apt.timeSlot,
                apt.feeToman.toString(),
                apt.insuranceShareToman.toString(),
                (apt.feeToman + apt.insuranceShareToman).toString(),
                apt.safePaymentStatus.labelFa,
            ).joinToString(",") { escapeCsvCell(it) }
            appendLine(row)
        }

        checks.forEach { chk ->
            val ref = listOfNotNull(
                chk.chequeNumber.takeIf { it.isNotBlank() }?.let { "چک $it" },
                chk.sayadiId.takeIf { it.isNotBlank() }?.let { "صیادی $it" },
            ).joinToString(" | ")
            val row = listOf(
                "چک بیمار",
                chk.patientName,
                PersianDateUtil.toPersianDigits(chk.dueDateLabel),
                "${chk.bankName} (${chk.issuerName})",
                ref,
                chk.amountToman.toString(),
                "0",
                chk.amountToman.toString(),
                chk.safeStatus.labelFa,
            ).joinToString(",") { escapeCsvCell(it) }
            appendLine(row)
        }
    }

    fun shareFinanceCsv(
        context: Context,
        appointments: List<Appointment>,
        checks: List<PatientCheck>,
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "clinic_finance_${PersianDateUtil.todayShortString().replace('/', '-')}.csv"
        val csvFile = File(exportDir, fileName)
        csvFile.writeText(buildFinanceCsv(appointments, checks), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "گزارش مالی و چک‌های مطب")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "ذخیره یا ارسال گزارش اکسل (CSV)"))
    }

    fun printPrescription(
        context: Context,
        profile: ClinicProfile?,
        rx: Prescription,
    ): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("سرویس چاپ روی این دستگاه در دسترس نیست.")

        val font = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        val jobName = "نسخه_${rx.patientName}"

        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?,
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback,
                ) {
                    val pdf = PdfDocument()
                    try {
                        // A5 size in PostScript points (420 x 595) ideal for clinic prescriptions
                        val pageInfo = PdfDocument.PageInfo.Builder(420, 595, 1).create()
                        val page = pdf.startPage(pageInfo)
                        drawPrescriptionPage(page.canvas, font, profile, rx, pageInfo.pageWidth, pageInfo.pageHeight)
                        pdf.finishPage(page)

                        if (cancellationSignal?.isCanceled == true) {
                            callback.onWriteCancelled()
                            return
                        }
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            pdf.writeTo(out)
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.localizedMessage)
                    } finally {
                        pdf.close()
                    }
                }
            },
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A5)
                .build(),
        )
    }

    private fun drawPrescriptionPage(
        canvas: Canvas,
        typeface: Typeface,
        profile: ClinicProfile?,
        rx: Prescription,
        width: Int,
        height: Int,
    ) {
        val margin = 28f
        val contentWidth = (width - 2 * margin).toInt()
        var cursorY = margin

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0D6E68")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(margin, cursorY, width - margin, cursorY + 74f, 10f, 10f, headerBgPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
            textSize = 15f
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#D1FAE5")
            textSize = 10.5f
        }

        val clinicTitle = profile?.clinicName?.ifBlank { "نسخه پزشکی دیجیتال" } ?: "نسخه پزشکی دیجیتال"
        cursorY = drawRtlBlock(canvas, clinicTitle, titlePaint, margin + 12f, cursorY + 12f, contentWidth - 24)
        val doctorLine = buildString {
            append(profile?.doctorName.orEmpty().ifBlank { "پزشک معالج" })
            if (profile?.specialty?.isNotBlank() == true) append(" • ${profile.specialty}")
            if (profile?.medicalLicenseNo?.isNotBlank() == true) {
                append(" • نظام پزشکی: ${PersianDateUtil.toPersianDigits(profile.medicalLicenseNo)}")
            }
        }
        drawRtlBlock(canvas, doctorLine, subHeaderPaint, margin + 12f, cursorY + 4f, contentWidth - 24)

        cursorY = margin + 90f

        val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#111827")
            textSize = 11.5f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#1F2937")
            textSize = 11f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#4B5563")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 1f
        }

        cursorY = drawRtlBlock(
            canvas,
            "نام بیمار: ${rx.patientName}    |    تاریخ ویزیت: ${PersianDateUtil.toPersianDigits(rx.visitDateLabel)}",
            bodyBoldPaint,
            margin,
            cursorY,
            contentWidth,
        )
        cursorY += 6f
        cursorY = drawRtlBlock(canvas, "تشخیص بالینی: ${rx.diagnosis}", bodyPaint, margin, cursorY, contentWidth)

        val vitals = buildList {
            if (rx.bloodPressure.isNotBlank()) add("فشار خون: ${rx.bloodPressure}")
            if (rx.heartRate > 0) add("ضربان قلب: ${PersianDateUtil.toPersianDigits(rx.heartRate.toString())}")
            if (rx.temperatureC.isNotBlank()) add("دما: ${rx.temperatureC}°C")
        }
        if (vitals.isNotEmpty()) {
            cursorY += 4f
            cursorY = drawRtlBlock(canvas, vitals.joinToString("   •   "), mutedPaint, margin, cursorY, contentWidth)
        }

        cursorY += 10f
        canvas.drawLine(margin, cursorY, width - margin, cursorY, linePaint)
        cursorY += 12f

        cursorY = drawRtlBlock(canvas, "اقلام دارویی (Rx):", bodyBoldPaint, margin, cursorY, contentWidth)
        cursorY += 6f

        rx.medications.forEachIndexed { idx, med ->
            cursorY = drawRtlBlock(
                canvas,
                "${PersianDateUtil.toPersianDigits((idx + 1).toString())}. $med",
                bodyPaint,
                margin,
                cursorY,
                contentWidth,
            )
            cursorY += 5f
        }

        if (rx.instructions.isNotBlank()) {
            cursorY += 8f
            canvas.drawLine(margin, cursorY, width - margin, cursorY, linePaint)
            cursorY += 10f
            cursorY = drawRtlBlock(canvas, "توصیه‌های پزشک: ${rx.instructions}", bodyPaint, margin, cursorY, contentWidth)
        }

        val footerY = height - margin - 32f
        canvas.drawLine(margin, footerY, width - margin, footerY, linePaint)
        val footerText = buildString {
            if (profile?.phone?.isNotBlank() == true) append("تلفن مطب: ${profile.phone}")
            if (profile?.address?.isNotBlank() == true) {
                if (isNotEmpty()) append("  |  ")
                append(profile.address)
            }
            if (isEmpty()) append("مهر و امضای پزشک معالج")
        }
        drawRtlBlock(canvas, footerText, mutedPaint, margin, footerY + 8f, contentWidth)
    }

    private fun drawRtlBlock(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
            .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }
}
