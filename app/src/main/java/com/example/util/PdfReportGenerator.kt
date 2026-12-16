package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Athlete
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.MedicalCertificate
import com.example.data.model.MonthlyPayment
import com.example.data.model.TrainingSession
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_START_Y = 108f
    private const val ROW_HEIGHT = 20f
    private const val HEADER_ROW_HEIGHT = 22f
    private const val MAX_Y = PAGE_HEIGHT - 55f

    private fun formatCurrency(amount: Double): String {
        return try {
            NumberFormat.getCurrencyInstance(Locale.getDefault()).format(amount)
        } catch (e: Exception) {
            "€ %.2f".format(Locale.getDefault(), amount)
        }
    }

    private fun rowsPerPage(): Int {
        val available = MAX_Y - (CONTENT_START_Y + HEADER_ROW_HEIGHT + 4f)
        return (available / ROW_HEIGHT).toInt().coerceAtLeast(1)
    }

    /**
     * Multi-page A4 report of athletes and medical certificate statuses (supports 50+ athletes).
     */
    fun generateAthletesAndCertificatesReport(
        context: Context,
        athletes: List<Athlete>,
        certificatesMap: Map<Long, MedicalCertificate?>
    ): File {
        val sortedAthletes = athletes.sortedWith(compareBy({ it.lastName.lowercase() }, { it.firstName.lowercase() }))
        val pdfDocument = PdfDocument()
        val tablePaints = createTablePaints()

        val colX = floatArrayOf(MARGIN, 170f, 275f, 380f, 475f)
        val colTitles = arrayOf(
            context.getString(R.string.pdf_col_athlete),
            context.getString(R.string.pdf_col_cat_spec),
            context.getString(R.string.pdf_col_contact),
            context.getString(R.string.pdf_col_expiry),
            context.getString(R.string.pdf_col_status)
        )

        val now = System.currentTimeMillis()
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000
        val perPage = rowsPerPage()
        val chunks = if (sortedAthletes.isEmpty()) listOf(emptyList()) else sortedAthletes.chunked(perPage)
        val totalPages = chunks.size

        chunks.forEachIndexed { pageIndex, pageItems ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawHeader(
                context = context,
                canvas = canvas,
                title = context.getString(R.string.pdf_athletes_title),
                subtitle = context.getString(R.string.pdf_athletes_subtitle, sortedAthletes.size),
                pageNum = pageIndex + 1,
                totalPages = totalPages
            )

            var y = CONTENT_START_Y
            drawTableRow(canvas, y, colX, colTitles, isHeader = true, paints = tablePaints)
            y += HEADER_ROW_HEIGHT + 2f

            pageItems.forEachIndexed { index, athlete ->
                val cert = certificatesMap[athlete.id]
                val certExpiryStr = cert?.expiryDate ?: "-"
                val statusStr: String
                val statusColor: Int

                when {
                    cert == null -> {
                        statusStr = context.getString(R.string.pdf_status_missing)
                        statusColor = Color.rgb(184, 74, 82)
                    }
                    cert.expiryTimestamp < now -> {
                        statusStr = context.getString(R.string.pdf_status_expired)
                        statusColor = Color.rgb(184, 74, 82)
                    }
                    cert.expiryTimestamp <= now + thirtyDaysMillis -> {
                        statusStr = context.getString(R.string.pdf_status_expiring)
                        statusColor = Color.rgb(181, 118, 54)
                    }
                    else -> {
                        statusStr = context.getString(R.string.pdf_status_valid)
                        statusColor = Color.rgb(61, 122, 90)
                    }
                }

                val phoneDisplay = athlete.parentPhone.ifBlank { athlete.phone }.ifBlank { "-" }
                val catRole = "${athlete.category} ${if (athlete.role.isNotBlank()) "(${athlete.role})" else ""}".trim()
                val fullNameOrdered = "${athlete.lastName} ${athlete.firstName}".trim()

                val rowData = arrayOf(
                    fullNameOrdered,
                    catRole,
                    phoneDisplay,
                    certExpiryStr,
                    statusStr
                )

                val bgCol = if (index % 2 == 1) Color.rgb(249, 250, 251) else Color.WHITE
                drawTableRow(
                    canvas = canvas,
                    y = y,
                    colX = colX,
                    data = rowData,
                    isHeader = false,
                    paints = tablePaints,
                    bgColor = bgCol,
                    customLastColColor = statusColor
                )
                y += ROW_HEIGHT
            }

            drawFooter(context, canvas)
            pdfDocument.finishPage(page)
        }

        val file = File(context.cacheDir, "SportTeam_Athletes_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdfDocument.writeTo(out) }
        pdfDocument.close()
        return file
    }

    /**
     * Multi-page A4 monthly fee payment status report.
     */
    fun generateMonthlyPaymentsReport(
        context: Context,
        monthLabel: String,
        payments: List<MonthlyPayment>,
        athletesMap: Map<Long, Athlete>
    ): File {
        val sortedPayments = payments.sortedBy {
            val a = athletesMap[it.athleteId]
            "${a?.lastName?.lowercase() ?: ""} ${a?.firstName?.lowercase() ?: ""}"
        }
        val pdfDocument = PdfDocument()
        val tablePaints = createTablePaints()

        val totalDue = sortedPayments.sumOf { it.amountDue }
        val totalPaid = sortedPayments.sumOf { it.amountPaid }
        val unpaidCount = sortedPayments.count { !it.isPaid }

        val colX = floatArrayOf(MARGIN, 185f, 260f, 335f, 430f)
        val colTitles = arrayOf(
            context.getString(R.string.pdf_col_athlete),
            context.getString(R.string.pdf_col_due),
            context.getString(R.string.pdf_col_paid),
            context.getString(R.string.pdf_col_pay_status),
            context.getString(R.string.pdf_col_pay_info)
        )

        val perPage = rowsPerPage()
        val chunks = if (sortedPayments.isEmpty()) listOf(emptyList()) else sortedPayments.chunked(perPage)
        val totalPages = chunks.size

        chunks.forEachIndexed { pageIndex, pageItems ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawHeader(
                context = context,
                canvas = canvas,
                title = context.getString(R.string.pdf_payments_title),
                subtitle = context.getString(
                    R.string.pdf_payments_subtitle,
                    monthLabel,
                    formatCurrency(totalPaid),
                    formatCurrency(totalDue),
                    unpaidCount
                ),
                pageNum = pageIndex + 1,
                totalPages = totalPages
            )

            var y = CONTENT_START_Y
            drawTableRow(canvas, y, colX, colTitles, isHeader = true, paints = tablePaints)
            y += HEADER_ROW_HEIGHT + 2f

            pageItems.forEachIndexed { index, payment ->
                val athlete = athletesMap[payment.athleteId]
                val athleteName = if (athlete != null) "${athlete.lastName} ${athlete.firstName}".trim() else "#${payment.athleteId}"
                val statusStr = if (payment.isPaid) context.getString(R.string.status_paid) else context.getString(R.string.status_unpaid)
                val statusColor = if (payment.isPaid) Color.rgb(61, 122, 90) else Color.rgb(184, 74, 82)
                val paymentInfo = if (payment.isPaid) {
                    "${payment.paymentDate ?: ""} (${payment.paymentMethod})".trim()
                } else {
                    payment.notes.ifBlank { "-" }
                }

                val rowData = arrayOf(
                    athleteName,
                    formatCurrency(payment.amountDue),
                    formatCurrency(payment.amountPaid),
                    statusStr,
                    paymentInfo
                )

                val bgCol = if (index % 2 == 1) Color.rgb(249, 250, 251) else Color.WHITE
                drawTableRow(
                    canvas = canvas,
                    y = y,
                    colX = colX,
                    data = rowData,
                    isHeader = false,
                    paints = tablePaints,
                    bgColor = bgCol,
                    customColColors = mapOf(3 to statusColor)
                )
                y += ROW_HEIGHT
            }

            drawFooter(context, canvas)
            pdfDocument.finishPage(page)
        }

        val file = File(context.cacheDir, "SportTeam_Fees_${monthLabel.replace(" ", "_")}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdfDocument.writeTo(out) }
        pdfDocument.close()
        return file
    }

    /**
     * Multi-page A4 training session attendance sheet.
     */
    fun generateAttendanceReport(
        context: Context,
        session: TrainingSession,
        attendances: List<Attendance>,
        athletesMap: Map<Long, Athlete>
    ): File {
        val sortedAttendances = attendances.sortedBy {
            val a = athletesMap[it.athleteId]
            "${a?.lastName?.lowercase() ?: ""} ${a?.firstName?.lowercase() ?: ""}"
        }
        val pdfDocument = PdfDocument()
        val tablePaints = createTablePaints()

        val presentCount = sortedAttendances.count { it.status == AttendanceStatus.PRESENT }
        val totalAthletes = sortedAttendances.size
        val pct = if (totalAthletes > 0) (presentCount * 100) / totalAthletes else 0

        val colX = floatArrayOf(MARGIN, 185f, 275f, 365f, 465f)
        val colTitles = arrayOf(
            context.getString(R.string.pdf_col_athlete),
            context.getString(R.string.pdf_col_category),
            context.getString(R.string.pdf_col_att_status),
            context.getString(R.string.pdf_col_notes),
            context.getString(R.string.pdf_col_contact)
        )

        val perPage = rowsPerPage()
        val chunks = if (sortedAttendances.isEmpty()) listOf(emptyList()) else sortedAttendances.chunked(perPage)
        val totalPages = chunks.size

        chunks.forEachIndexed { pageIndex, pageItems ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawHeader(
                context = context,
                canvas = canvas,
                title = context.getString(R.string.pdf_attendance_title),
                subtitle = context.getString(
                    R.string.pdf_attendance_subtitle,
                    session.date,
                    session.time,
                    session.location,
                    presentCount,
                    totalAthletes,
                    pct
                ),
                pageNum = pageIndex + 1,
                totalPages = totalPages
            )

            var y = CONTENT_START_Y
            drawTableRow(canvas, y, colX, colTitles, isHeader = true, paints = tablePaints)
            y += HEADER_ROW_HEIGHT + 2f

            pageItems.forEachIndexed { index, att ->
                val athlete = athletesMap[att.athleteId]
                val athleteName = if (athlete != null) "${athlete.lastName} ${athlete.firstName}".trim() else "#${att.athleteId}"
                val category = athlete?.category ?: "-"

                val (statusStr, statusColor) = when (att.status) {
                    AttendanceStatus.PRESENT -> Pair(context.getString(R.string.status_present).uppercase(), Color.rgb(61, 122, 90))
                    AttendanceStatus.ABSENT -> Pair(context.getString(R.string.status_absent).uppercase(), Color.rgb(184, 74, 82))
                    AttendanceStatus.EXCUSED -> Pair(context.getString(R.string.status_excused).uppercase(), Color.rgb(181, 118, 54))
                    AttendanceStatus.INJURED -> Pair(context.getString(R.string.status_injured).uppercase(), Color.rgb(94, 108, 132))
                }

                val noteDisplay = att.note.ifBlank { "" }
                val phone = athlete?.parentPhone?.ifBlank { athlete.phone } ?: ""

                val rowData = arrayOf(
                    athleteName,
                    category,
                    statusStr,
                    noteDisplay,
                    phone
                )

                val bgCol = if (index % 2 == 1) Color.rgb(249, 250, 251) else Color.WHITE
                drawTableRow(
                    canvas = canvas,
                    y = y,
                    colX = colX,
                    data = rowData,
                    isHeader = false,
                    paints = tablePaints,
                    bgColor = bgCol,
                    customColColors = mapOf(2 to statusColor)
                )
                y += ROW_HEIGHT
            }

            drawFooter(context, canvas)
            pdfDocument.finishPage(page)
        }

        val file = File(context.cacheDir, "SportTeam_Attendance_${session.date.replace("/", "-")}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdfDocument.writeTo(out) }
        pdfDocument.close()
        return file
    }

    private fun drawHeader(
        context: Context,
        canvas: Canvas,
        title: String,
        subtitle: String,
        pageNum: Int,
        totalPages: Int
    ) {
        val bannerPaint = Paint().apply {
            color = Color.rgb(46, 52, 64) // Nordic Polar Night #2E3440
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 78f, bannerPaint)

        val titlePaint = Paint().apply {
            color = Color.rgb(236, 239, 244)
            textSize = 14.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        canvas.drawText(title, MARGIN, 30f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.rgb(216, 222, 233)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isAntiAlias = true
        }
        canvas.drawText(subtitle, MARGIN, 50f, subtitlePaint)

        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val genPaint = Paint().apply {
            color = Color.rgb(136, 192, 208) // Nordic Frost Blue #88C0D0
            textSize = 8.5f
            isAntiAlias = true
        }
        canvas.drawText(context.getString(R.string.pdf_generated_on, dateStr, pageNum, totalPages), MARGIN, 67f, genPaint)
    }

    private fun drawFooter(context: Context, canvas: Canvas) {
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 35f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 35f, linePaint)

        val footerPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
            isAntiAlias = true
        }
        canvas.drawText(context.getString(R.string.pdf_footer), MARGIN, PAGE_HEIGHT - 20f, footerPaint)
    }

    private class TablePaints(
        val headerBgPaint: Paint,
        val headerTextPaint: Paint,
        val rowBgPaint: Paint,
        val textPaint: Paint,
        val linePaint: Paint
    )

    private fun createTablePaints(): TablePaints {
        return TablePaints(
            headerBgPaint = Paint().apply {
                color = Color.rgb(76, 107, 138) // Nordic Frost Steel #4C6B8A
                style = Paint.Style.FILL
            },
            headerTextPaint = Paint().apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            },
            rowBgPaint = Paint().apply {
                style = Paint.Style.FILL
            },
            textPaint = Paint().apply {
                color = Color.rgb(17, 24, 39)
                textSize = 9f
                isAntiAlias = true
            },
            linePaint = Paint().apply {
                color = Color.rgb(229, 231, 235)
                strokeWidth = 0.5f
            }
        )
    }

    private fun drawTableRow(
        canvas: Canvas,
        y: Float,
        colX: FloatArray,
        data: Array<String>,
        isHeader: Boolean,
        paints: TablePaints,
        bgColor: Int = Color.WHITE,
        customLastColColor: Int? = null,
        customColColors: Map<Int, Int> = emptyMap()
    ) {
        val rowHeight = if (isHeader) HEADER_ROW_HEIGHT else ROW_HEIGHT

        if (isHeader) {
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, paints.headerBgPaint)
        } else {
            paints.rowBgPaint.color = bgColor
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, paints.rowBgPaint)
            canvas.drawLine(MARGIN, y + rowHeight, PAGE_WIDTH - MARGIN, y + rowHeight, paints.linePaint)
        }

        val textY = y + (rowHeight / 2) + 3.5f

        for (i in data.indices) {
            if (i >= colX.size) break
            val x = colX[i] + 4f
            val maxChars = if (i == 0) 24 else 18
            val text = truncateText(data[i], maxChars = maxChars)

            val paint = if (isHeader) {
                paints.headerTextPaint
            } else {
                val color = customColColors[i]
                    ?: if (i == data.size - 1 && customLastColColor != null) customLastColColor else paints.textPaint.color
                Paint(paints.textPaint).apply {
                    this.color = color
                    if (color != paints.textPaint.color) {
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                }
            }
            canvas.drawText(text, x, textY, paint)
        }
    }

    private fun truncateText(text: String, maxChars: Int): String {
        return if (text.length > maxChars) text.substring(0, maxChars - 2) + ".." else text
    }

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.pdf_share_text, title))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, context.getString(R.string.pdf_share_chooser))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
