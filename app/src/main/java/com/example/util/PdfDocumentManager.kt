package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object PdfDocumentManager {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private fun loadSchoolTypeface(context: Context): Typeface {
        return try {
            ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
    }

    private fun loadSchoolLogoBitmap(context: Context, customLogoUri: String?): Bitmap? {
        if (!customLogoUri.isNullOrBlank()) {
            try {
                val parsed = Uri.parse(customLogoUri)
                val customBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, parsed)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }
                } else {
                    context.contentResolver.openInputStream(parsed)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (customBmp != null) return customBmp
            } catch (_: Exception) { }
        }
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_school_icon_fg)
        } catch (_: Exception) {
            null
        }
    }

    private fun drawSchoolHeader(
        context: Context,
        canvas: Canvas,
        typeface: Typeface,
        documentTitle: String,
        subtitle: String,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig()
    ): Float {
        // Deep Navy Header Banner
        val headerPaint = Paint().apply { color = Color.rgb(15, 39, 68) }
        canvas.drawRoundRect(
            RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 82f),
            12f, 12f, headerPaint
        )

        // Accent Orange Bar
        val accentPaint = Paint().apply { color = Color.rgb(234, 88, 12) }
        canvas.drawRect(MARGIN, MARGIN + 78f, PAGE_WIDTH - MARGIN, MARGIN + 82f, accentPaint)

        // School emblem thumbnail (custom logo or default emblem)
        try {
            val logoBmp = loadSchoolLogoBitmap(context, schoolConfig.customLogoUri)
            if (logoBmp != null) {
                val dst = RectF(MARGIN + 14f, MARGIN + 15f, MARGIN + 64f, MARGIN + 65f)
                canvas.drawBitmap(logoBmp, null, dst, null)
            }
        } catch (_: Exception) { }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.drawText(schoolConfig.schoolFullNameBn.take(48), MARGIN + 78f, MARGIN + 34f, titlePaint)

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(219, 234, 254)
            textSize = 10f
            this.typeface = typeface
        }
        val enSub = buildString {
            append(schoolConfig.schoolFullNameEn.take(46))
            if (schoolConfig.locationShortEn.isNotBlank()) {
                append(" • ")
                append(schoolConfig.locationShortEn)
            }
        }
        canvas.drawText(enSub, MARGIN + 78f, MARGIN + 50f, subPaint)
        canvas.drawText(subtitle, MARGIN + 78f, MARGIN + 65f, subPaint)

        // Document Badge Title
        val badgePaint = Paint().apply { color = Color.rgb(239, 246, 255) }
        val badgeTop = MARGIN + 94f
        canvas.drawRoundRect(
            RectF(MARGIN, badgeTop, PAGE_WIDTH - MARGIN, badgeTop + 30f),
            8f, 8f, badgePaint
        )
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 39, 68)
            textSize = 13f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.drawText(documentTitle, MARGIN + 12f, badgeTop + 20f, badgeTextPaint)

        return badgeTop + 44f
    }

    private fun drawFooter(
        canvas: Canvas,
        typeface: Typeface,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ) {
        val linePaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        val footerY = PAGE_HEIGHT - 68f
        canvas.drawLine(MARGIN, footerY, PAGE_WIDTH - MARGIN, footerY, linePaint)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9.5f
            this.typeface = typeface
        }
        canvas.drawText(
            "Generated by ${schoolConfig.schoolShortNameEn} Portal • Official Document",
            MARGIN,
            footerY + 18f,
            textPaint
        )

        val sigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 39, 68)
            textSize = 10f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(principalInfo.nameEn.ifBlank { principalInfo.nameBn }, PAGE_WIDTH - MARGIN, footerY + 16f, sigPaint)
        canvas.drawText(
            principalInfo.designationEn.substringBefore("•").trim().ifBlank { "Principal & Director" },
            PAGE_WIDTH - MARGIN,
            footerY + 30f,
            sigPaint.apply {
                this.typeface = typeface
                textSize = 9f
            }
        )
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        paint: TextPaint
    ): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.1f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height
    }

    private fun buildFallbackPdf14(title: String, lines: List<String>): ByteArray {
        val safeTitle = title.replace("(", "[").replace(")", "]").replace("\\", "/")
        val content = buildString {
            appendLine("BT")
            appendLine("/F1 13 Tf")
            appendLine("42 790 Td")
            appendLine("($safeTitle) Tj")
            appendLine("/F1 10 Tf")
            lines.take(40).forEach { line ->
                val clean = line.replace("(", "[").replace(")", "]").replace("\\", "/")
                appendLine("0 -16 Td")
                appendLine("($clean) Tj")
            }
            appendLine("ET")
        }
        val contentBytes = content.toByteArray(Charsets.UTF_8)
        val header = "%PDF-1.4\n"
        val obj1 = "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n"
        val obj2 = "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n"
        val obj3 = "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >> endobj\n"
        val obj4 = "4 0 obj << /Length ${contentBytes.size} >>\nstream\n$content\nendstream\nendobj\n"
        val obj5 = "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n"

        val body = header + obj1 + obj2 + obj3 + obj4 + obj5
        val trailer = "xref\n0 6\n0000000000 65535 f \ntrailer << /Size 6 /Root 1 0 R >>\nstartxref\n${body.length}\n%%EOF\n"
        return (body + trailer).toByteArray(Charsets.UTF_8)
    }

    private inline fun renderPdfSafe(
        fallbackTitle: String,
        fallbackLines: List<String>,
        drawAction: (PdfDocument) -> Unit
    ): ByteArray {
        return try {
            val doc = PdfDocument()
            drawAction(doc)
            val out = ByteArrayOutputStream()
            doc.writeTo(out)
            doc.close()
            val bytes = out.toByteArray()
            if (bytes.size >= 5) bytes else buildFallbackPdf14(fallbackTitle, fallbackLines)
        } catch (_: Throwable) {
            buildFallbackPdf14(fallbackTitle, fallbackLines)
        }
    }

    fun generateExamRoutinePdf(
        context: Context,
        className: String,
        routines: List<ExamRoutineItem>,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolFullNameEn} - Exam Routine ($className)",
        fallbackLines = routines.map { "${it.dateEn} (${it.dayEn}) | ${it.subjectEn} | ${it.timeEn} | ${it.roomEn}" }
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            "EXAMINATION ROUTINE — $className",
            "Official Examination Schedule",
            schoolConfig
        )

        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            this.typeface = typeface
        }
        val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val headerBg = Paint().apply { color = Color.rgb(30, 58, 95) }
        val altBg = Paint().apply { color = Color.rgb(248, 250, 252) }
        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Table Header
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, headerBg)
        canvas.drawText("Date & Day", MARGIN + 8f, y + 16f, boldPaint)
        canvas.drawText("Subject", MARGIN + 128f, y + 16f, boldPaint)
        canvas.drawText("Time", MARGIN + 295f, y + 16f, boldPaint)
        canvas.drawText("Room", MARGIN + 430f, y + 16f, boldPaint)
        y += 24f

        routines.take(15).forEachIndexed { index, item ->
            val rowH = 32f
            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, altBg)
            }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, borderPaint)
            canvas.drawText("${item.dateEn} (${item.dayEn})", MARGIN + 8f, y + 20f, cellPaint)
            canvas.drawText("${item.subjectBn} / ${item.subjectEn}".take(28), MARGIN + 128f, y + 20f, cellPaint)
            canvas.drawText(item.timeEn, MARGIN + 295f, y + 20f, cellPaint)
            canvas.drawText(item.roomEn, MARGIN + 430f, y + 20f, cellPaint)
            y += rowH
        }

        if (routines.isNotEmpty()) {
            y += 14f
            val noteTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 39, 68)
                textSize = 10.5f
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
            }
            canvas.drawText("Instructions:", MARGIN, y, noteTitle)
            y += 14f
            drawWrappedText(
                canvas,
                routines.first().instructions,
                MARGIN,
                y,
                (PAGE_WIDTH - MARGIN * 2).toInt(),
                cellPaint
            )
        }

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generateSyllabusPdf(
        context: Context,
        className: String,
        subjectFilter: String,
        items: List<SyllabusItem>,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolFullNameEn} - Syllabus ($className - $subjectFilter)",
        fallbackLines = items.map { "${it.subjectEn} (${it.term}): ${it.chaptersEn}" }
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            "ACADEMIC SYLLABUS — $className ($subjectFilter)",
            "Curriculum & Chapter Outline",
            schoolConfig
        )

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 39, 68)
            textSize = 11f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
            this.typeface = typeface
        }
        val cardBg = Paint().apply { color = Color.rgb(248, 250, 252) }
        val cardBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val contentWidth = (PAGE_WIDTH - MARGIN * 2 - 20f).toInt()
        items.take(8).forEach { item ->
            val cardTop = y
            y += 10f
            canvas.drawText("${item.subjectBn} (${item.subjectEn}) — ${item.term}", MARGIN + 10f, y + 10f, titlePaint)
            y += 18f
            y = drawWrappedText(canvas, "${item.chaptersBn}\n${item.chaptersEn}", MARGIN + 10f, y, contentWidth, bodyPaint)
            y += 4f
            y = drawWrappedText(canvas, "Note: ${item.notesBn} | ${item.notesEn}", MARGIN + 10f, y, contentWidth, bodyPaint)
            y += 10f
            canvas.drawRoundRect(RectF(MARGIN, cardTop, PAGE_WIDTH - MARGIN, y), 8f, 8f, cardBorder)
            canvas.drawRoundRect(RectF(MARGIN, cardTop, PAGE_WIDTH - MARGIN, y), 8f, 8f, cardBg.apply { alpha = 35 })
            y += 10f
        }

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generateResultPdf(
        context: Context,
        result: StudentResultItem,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolShortNameEn} - Result Marksheet (${result.studentNameEn}, Roll: ${result.roll})",
        fallbackLines = result.subjectMarks.map { "${it.subjectEn}: ${it.obtainedMarks}/${it.fullMarks} (${it.grade}, GPA ${it.gpa})" } +
            "Total: ${result.totalMarks}/${result.totalFullMarks} | GPA: ${result.gpa} | Grade: ${result.grade}"
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            "ACADEMIC TRANSCRIPT / MARKSHEET — ${result.examName}",
            "Official Student Result Statement",
            schoolConfig
        )

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
            this.typeface = typeface
        }

        // Student Info Box
        val infoBoxPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, infoBoxPaint)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, borderPaint)

        canvas.drawText("Student: ${result.studentNameBn} (${result.studentNameEn})", MARGIN + 12f, y + 20f, labelPaint)
        canvas.drawText("Student ID: ${result.studentId}   •   Roll: ${result.roll}", MARGIN + 12f, y + 38f, valuePaint)
        canvas.drawText("Class: ${result.className} (${result.section})   •   Position: ${result.position}", MARGIN + 12f, y + 54f, valuePaint)
        y += 80f

        // Marks Table Header
        val headerBg = Paint().apply { color = Color.rgb(30, 58, 95) }
        val headerText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, headerBg)
        canvas.drawText("Subject", MARGIN + 10f, y + 16f, headerText)
        canvas.drawText("Full", MARGIN + 230f, y + 16f, headerText)
        canvas.drawText("Pass", MARGIN + 285f, y + 16f, headerText)
        canvas.drawText("Obtained", MARGIN + 340f, y + 16f, headerText)
        canvas.drawText("Grade", MARGIN + 415f, y + 16f, headerText)
        canvas.drawText("GPA", MARGIN + 475f, y + 16f, headerText)
        y += 24f

        result.subjectMarks.forEach { sm ->
            val rowH = 26f
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, borderPaint)
            canvas.drawText("${sm.subjectBn} (${sm.subjectEn})", MARGIN + 10f, y + 17f, valuePaint)
            canvas.drawText(sm.fullMarks.toString(), MARGIN + 230f, y + 17f, valuePaint)
            canvas.drawText(sm.passMarks.toString(), MARGIN + 285f, y + 17f, valuePaint)
            canvas.drawText(sm.obtainedMarks.toString(), MARGIN + 348f, y + 17f, labelPaint)
            canvas.drawText(sm.grade, MARGIN + 420f, y + 17f, labelPaint)
            canvas.drawText(String.format("%.2f", sm.gpa), MARGIN + 475f, y + 17f, valuePaint)
            y += rowH
        }

        y += 16f
        val summaryBg = Paint().apply { color = Color.rgb(236, 253, 245) }
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f), 8f, 8f, summaryBg)
        canvas.drawText(
            "Total Marks: ${result.totalMarks} / ${result.totalFullMarks}   •   Overall GPA: ${result.gpa}   •   Grade: ${result.grade}",
            MARGIN + 12f,
            y + 20f,
            labelPaint
        )
        canvas.drawText("Remarks: ${result.remarksEn} (${result.remarksBn})", MARGIN + 12f, y + 38f, valuePaint)

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generateAdmitCardPdf(
        context: Context,
        admitCard: AdmitCardItem,
        linkedRoutines: List<ExamRoutineItem>,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolShortNameEn} - Admit Card (${admitCard.studentNameEn}, Roll: ${admitCard.roll})",
        fallbackLines = listOf(
            "Student ID: ${admitCard.studentId} | Class: ${admitCard.className} (${admitCard.section})",
            "Exam: ${admitCard.examName} (${admitCard.examSession}) | Center: ${admitCard.examCenterEn}"
        ) + linkedRoutines.map { "${it.dateEn}: ${it.subjectEn} (${it.timeEn}, ${it.roomEn})" }
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            "OFFICIAL ADMIT CARD — ${admitCard.examName} (${admitCard.examSession})",
            "Admit Card & Examination Schedule",
            schoolConfig
        )

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 39, 68)
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
            this.typeface = typeface
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Admit Card Details + Student Photo
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 105f), 10f, 10f, borderPaint)
        try {
            val stuBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_student_avatar)
            if (stuBmp != null) {
                canvas.drawBitmap(stuBmp, null, RectF(PAGE_WIDTH - MARGIN - 86f, y + 12f, PAGE_WIDTH - MARGIN - 12f, y + 90f), null)
            }
        } catch (_: Exception) { }

        canvas.drawText("Student Name: ${admitCard.studentNameBn} (${admitCard.studentNameEn})", MARGIN + 12f, y + 22f, labelPaint)
        canvas.drawText("Student ID: ${admitCard.studentId}   •   Roll No: ${admitCard.roll}", MARGIN + 12f, y + 40f, valuePaint)
        canvas.drawText("Class: ${admitCard.className}   •   Section: ${admitCard.section}", MARGIN + 12f, y + 57f, valuePaint)
        canvas.drawText("Exam Dates: ${admitCard.examDateRange}", MARGIN + 12f, y + 74f, valuePaint)
        canvas.drawText("Center: ${admitCard.examCenterEn}", MARGIN + 12f, y + 91f, valuePaint)
        y += 122f

        // Integrated Routine Section
        canvas.drawText("Integrated Exam Routine (${admitCard.className}):", MARGIN, y, labelPaint)
        y += 10f

        val headerBg = Paint().apply { color = Color.rgb(30, 58, 95) }
        val headerText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, headerBg)
        canvas.drawText("Date", MARGIN + 8f, y + 15f, headerText)
        canvas.drawText("Subject", MARGIN + 120f, y + 15f, headerText)
        canvas.drawText("Time", MARGIN + 300f, y + 15f, headerText)
        canvas.drawText("Room", MARGIN + 435f, y + 15f, headerText)
        y += 22f

        linkedRoutines.take(10).forEach { rt ->
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, borderPaint)
            canvas.drawText("${rt.dateEn} (${rt.dayEn})", MARGIN + 8f, y + 16f, valuePaint)
            canvas.drawText("${rt.subjectBn} / ${rt.subjectEn}".take(26), MARGIN + 120f, y + 16f, valuePaint)
            canvas.drawText(rt.timeEn, MARGIN + 300f, y + 16f, valuePaint)
            canvas.drawText(rt.roomEn, MARGIN + 435f, y + 16f, valuePaint)
            y += 24f
        }

        y += 16f
        canvas.drawText("Exam Instructions:", MARGIN, y, labelPaint)
        y += 14f
        drawWrappedText(
            canvas,
            "${admitCard.instructionsBn}\n${admitCard.instructionsEn}",
            MARGIN,
            y,
            (PAGE_WIDTH - MARGIN * 2).toInt(),
            valuePaint
        )

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generatePortalPreviewPdf(
        context: Context,
        preview: PortalPreviewRecord,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolShortNameEn} - ${preview.titleEn} (${preview.className}, Roll: ${preview.rollNumber})",
        fallbackLines = listOf(
            "Student: ${preview.studentNameEn} (${preview.studentId}) | Class: ${preview.className}" +
                (preview.groupName?.let { " | Group: $it" } ?: "") +
                (preview.subCategory?.let { " | Type: $it" } ?: ""),
            "Status: ${preview.statusBadgeEn}",
            preview.metrics.joinToString(" | ") { "${it.labelEn}: ${it.value}" },
            preview.tableHeadersEn.joinToString(" | ")
        ) + preview.tableRows.map { it.joinToString(" | ") } + preview.footerNoteEn
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val docTitle = buildString {
            append(preview.category.labelEn.uppercase())
            if (!preview.subCategory.isNullOrBlank()) append(" (${preview.subCategory})")
            append(" — ${preview.className}")
            if (!preview.groupName.isNullOrBlank()) append(" [${preview.groupName}]")
        }
        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            docTitle,
            "Student Academic Portal • Official Record",
            schoolConfig
        )

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
            this.typeface = typeface
        }
        val emeraldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 150, 105)
            textSize = 10f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val infoBoxBg = Paint().apply { color = Color.rgb(236, 253, 245) }
        val borderPaint = Paint().apply {
            color = Color.rgb(167, 243, 208)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Student & Category Meta Box
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, infoBoxBg)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f), 8f, 8f, borderPaint)
        canvas.drawText("Student: ${preview.studentNameEn} (${preview.studentId})", MARGIN + 12f, y + 20f, labelPaint)
        val metaLine = buildString {
            append("Class: ${preview.className}")
            if (!preview.groupName.isNullOrBlank()) append("   •   Group: ${preview.groupName}")
            append("   •   Roll No: ${preview.rollNumber}")
            if (!preview.subCategory.isNullOrBlank()) append("   •   Exam: ${preview.subCategory}")
        }
        canvas.drawText(metaLine, MARGIN + 12f, y + 38f, valuePaint)
        canvas.drawText("Status: ${preview.statusBadgeEn}", MARGIN + 12f, y + 55f, emeraldPaint)
        y += 78f

        // Metrics Strip
        if (preview.metrics.isNotEmpty()) {
            val usableW = PAGE_WIDTH - MARGIN * 2
            val colW = usableW / preview.metrics.size
            val boxBg = Paint().apply { color = Color.rgb(248, 250, 252) }
            val boxBorder = Paint().apply {
                color = Color.rgb(226, 232, 240)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            preview.metrics.forEachIndexed { idx, metric ->
                val left = MARGIN + idx * colW + (if (idx > 0) 4f else 0f)
                val right = MARGIN + (idx + 1) * colW - (if (idx < preview.metrics.lastIndex) 4f else 0f)
                canvas.drawRoundRect(RectF(left, y, right, y + 40f), 6f, 6f, boxBg)
                canvas.drawRoundRect(RectF(left, y, right, y + 40f), 6f, 6f, boxBorder)
                canvas.drawText(metric.labelEn, left + 8f, y + 15f, valuePaint)
                canvas.drawText(metric.value.take(18), left + 8f, y + 31f, labelPaint)
            }
            y += 52f
        }

        // Structured Table
        val colCount = preview.tableHeadersEn.size.coerceAtLeast(1)
        val tableWidth = PAGE_WIDTH - MARGIN * 2
        val colWidth = tableWidth / colCount
        val headerBg = Paint().apply { color = Color.rgb(5, 150, 105) }
        val headerText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val rowBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val altBg = Paint().apply { color = Color.rgb(248, 250, 252) }

        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, headerBg)
        preview.tableHeadersEn.forEachIndexed { idx, header ->
            canvas.drawText(header, MARGIN + idx * colWidth + 8f, y + 16f, headerText)
        }
        y += 24f

        preview.tableRows.take(12).forEachIndexed { rowIdx, row ->
            val rowH = 26f
            if (rowIdx % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, altBg)
            }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, rowBorder)
            row.take(colCount).forEachIndexed { colIdx, cell ->
                val maxChars = (colWidth / 5.5f).toInt().coerceAtLeast(10)
                canvas.drawText(cell.take(maxChars), MARGIN + colIdx * colWidth + 8f, y + 17f, valuePaint)
            }
            y += rowH
        }

        y += 14f
        drawWrappedText(
            canvas,
            preview.footerNoteEn,
            MARGIN,
            y,
            (PAGE_WIDTH - MARGIN * 2).toInt(),
            valuePaint
        )

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generateBlankAdmissionFormPdf(
        context: Context,
        selectedClass: String? = null,
        selectedGroup: String? = null,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolFullNameEn} - Blank Admission Form (2026)",
        fallbackLines = listOf(
            "Applying Class: ${selectedClass ?: "________________"}   Group (Class 9): ${selectedGroup ?: "Science / Humanities / Commerce"}",
            "Student Full Name (English): ____________________________________________",
            "Student Full Name (Bangla): _____________________________________________",
            "Date of Birth: ____/____/______   Gender: [ ] Male  [ ] Female   Blood Group: ______",
            "Birth Registration No: __________________________________________________",
            "Father's Name & Mobile: _________________________________________________",
            "Mother's Name & Mobile: _________________________________________________",
            "Present & Permanent Address: ____________________________________________",
            "Previous School & Class Passed: _________________________________________",
            "Guardian Signature: ____________________   Principal Signature: ____________________"
        )
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val classSubtitle = buildString {
            append("Blank Student Admission Application Form • Session 2026")
            if (!selectedClass.isNullOrBlank()) {
                append(" ($selectedClass")
                if (selectedClass == "Class 9" && !selectedGroup.isNullOrBlank()) {
                    append(" - $selectedGroup")
                }
                append(")")
            }
        }
        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            "BLANK ADMISSION FORM — SESSION 2026",
            classSubtitle,
            schoolConfig
        )

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 39, 68)
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
            this.typeface = typeface
        }
        val boxBorder = Paint().apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            strokeWidth = 0.9f
        }
        val sectionBg = Paint().apply { color = Color.rgb(236, 253, 245) }

        // Photo Box (Top Right)
        val photoLeft = PAGE_WIDTH - MARGIN - 90f
        val photoRight = PAGE_WIDTH - MARGIN
        val photoTop = y
        val photoBottom = y + 102f
        canvas.drawRoundRect(RectF(photoLeft, photoTop, photoRight, photoBottom), 6f, 6f, boxBorder)
        canvas.drawText("Paste Recent", photoLeft + 16f, photoTop + 44f, valuePaint)
        canvas.drawText("Passport Photo", photoLeft + 12f, photoTop + 58f, valuePaint)

        // Left of Photo Box: Class, Group, Roll/Form No
        val leftMaxX = photoLeft - 14f
        canvas.drawRoundRect(RectF(MARGIN, y, leftMaxX, y + 26f), 6f, 6f, sectionBg)
        canvas.drawText("1. ADMISSION PREFERENCE", MARGIN + 8f, y + 17f, labelPaint)
        y += 34f

        val classText = selectedClass?.takeIf { it.isNotBlank() } ?: "______________________"
        canvas.drawText("Applying Class: $classText", MARGIN, y + 12f, labelPaint)
        canvas.drawText("Form Serial: _______________", MARGIN + 215f, y + 12f, valuePaint)
        y += 26f

        val groupText = when {
            selectedClass == "Class 9" && !selectedGroup.isNullOrBlank() -> "$selectedGroup  ( [ ] Science  [ ] Humanities  [ ] Commerce )"
            else -> "[ ] Science   [ ] Humanities   [ ] Commerce   (Class 9 Only)"
        }
        canvas.drawText("Academic Group:", MARGIN, y + 12f, labelPaint)
        canvas.drawText(groupText, MARGIN + 86f, y + 12f, valuePaint)
        y += 26f

        canvas.drawText("Session / Year:   2026", MARGIN, y + 12f, labelPaint)
        canvas.drawText("Shift:  [ ] Morning   [ ] Day", MARGIN + 150f, y + 12f, valuePaint)
        y = maxOf(y + 26f, photoBottom + 14f)

        // Section 2: Student Particulars
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f), 6f, 6f, sectionBg)
        canvas.drawText("2. STUDENT PARTICULARS (FILL IN BLOCK LETTERS / বাংলায়)", MARGIN + 8f, y + 16f, labelPaint)
        y += 32f

        fun drawFillableLine(label: String, secondLabel: String? = null) {
            if (secondLabel == null) {
                canvas.drawText(label, MARGIN, y + 12f, labelPaint)
                canvas.drawRoundRect(RectF(MARGIN + 155f, y - 2f, PAGE_WIDTH - MARGIN, y + 18f), 4f, 4f, boxBorder)
            } else {
                val mid = (PAGE_WIDTH - MARGIN * 2) / 2f + MARGIN
                canvas.drawText(label, MARGIN, y + 12f, labelPaint)
                canvas.drawRoundRect(RectF(MARGIN + 100f, y - 2f, mid - 8f, y + 18f), 4f, 4f, boxBorder)
                canvas.drawText(secondLabel, mid + 6f, y + 12f, labelPaint)
                canvas.drawRoundRect(RectF(mid + 102f, y - 2f, PAGE_WIDTH - MARGIN, y + 18f), 4f, 4f, boxBorder)
            }
            y += 27f
        }

        drawFillableLine("Student Name (English):")
        drawFillableLine("Student Name (Bangla):")
        drawFillableLine("Date of Birth (DD/MM/YYYY):", "Blood Group:")
        canvas.drawText("Gender:   [ ] Male     [ ] Female     [ ] Other", MARGIN, y + 12f, labelPaint)
        canvas.drawText("Nationality:  [ ] Bangladeshi   [ ] Other", MARGIN + 250f, y + 12f, valuePaint)
        y += 27f
        drawFillableLine("Birth Registration No:")

        // Section 3: Parents & Guardian
        y += 4f
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f), 6f, 6f, sectionBg)
        canvas.drawText("3. PARENTS & GUARDIAN INFORMATION", MARGIN + 8f, y + 16f, labelPaint)
        y += 32f

        drawFillableLine("Father's Full Name:", "Mobile:")
        drawFillableLine("Mother's Full Name:", "Mobile:")
        drawFillableLine("Present Address:")
        drawFillableLine("Permanent Address:")
        drawFillableLine("Previous School Name:", "Last Class:")

        // Declaration
        y += 6f
        val decl = "Declaration: I hereby declare that all information stated above is true and accurate. We agree to abide by all academic rules and discipline codes of ${schoolConfig.schoolFullNameEn}."
        y = drawWrappedText(canvas, decl, MARGIN, y, (PAGE_WIDTH - MARGIN * 2).toInt(), valuePaint)

        // Signatures Row
        val sigY = PAGE_HEIGHT - 96f
        canvas.drawLine(MARGIN, sigY, MARGIN + 140f, sigY, linePaint)
        canvas.drawText("Student's Signature", MARGIN + 18f, sigY + 13f, valuePaint)

        canvas.drawLine(MARGIN + 185f, sigY, MARGIN + 340f, sigY, linePaint)
        canvas.drawText("Guardian's Signature & Date", MARGIN + 195f, sigY + 13f, valuePaint)

        canvas.drawLine(PAGE_WIDTH - MARGIN - 150f, sigY, PAGE_WIDTH - MARGIN, sigY, linePaint)
        canvas.drawText("Principal / Office Seal", PAGE_WIDTH - MARGIN - 130f, sigY + 13f, valuePaint)

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generateFeeReceiptPdf(
        context: Context,
        receipt: FeePaymentReceipt,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray = renderPdfSafe(
        fallbackTitle = "${schoolConfig.schoolShortNameEn} - Fee Payment Receipt (${receipt.receiptNo})",
        fallbackLines = listOf(
            "Receipt No: ${receipt.receiptNo} | Date: ${receipt.paidAt}",
            "Student/Roll: ${receipt.studentNameOrRoll} | Class: ${receipt.className}" + (receipt.groupName?.let { " ($it)" } ?: ""),
            "Method: ${receipt.paymentMethod.labelEn} | TrxID: ${receipt.transactionId}"
        ) + receipt.selectedFees.map { "${it.titleEn}: BDT ${it.amountBdt}" } + "Total Paid: BDT ${receipt.totalAmountBdt}"
    ) { doc ->
        val typeface = loadSchoolTypeface(context)
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = drawSchoolHeader(
            context,
            canvas,
            typeface,
            "OFFICIAL FEE PAYMENT RECEIPT — ${receipt.receiptNo}",
            "Verified Digital Payment Receipt (${receipt.paymentMethod.labelEn})",
            schoolConfig
        )

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
            this.typeface = typeface
        }
        val paidPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 150, 105)
            textSize = 10.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val boxBg = Paint().apply { color = Color.rgb(236, 253, 245) }
        val borderPaint = Paint().apply {
            color = Color.rgb(167, 243, 208)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Receipt Info Card
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f), 8f, 8f, boxBg)
        canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f), 8f, 8f, borderPaint)
        canvas.drawText("Receipt No: ${receipt.receiptNo}", MARGIN + 12f, y + 20f, labelPaint)
        canvas.drawText("Status: PAID & VERIFIED", PAGE_WIDTH - MARGIN - 145f, y + 20f, paidPaint)
        canvas.drawText("Student / Roll: ${receipt.studentNameOrRoll}", MARGIN + 12f, y + 39f, valuePaint)
        val classGroup = if (!receipt.groupName.isNullOrBlank()) "${receipt.className} (${receipt.groupName})" else receipt.className
        canvas.drawText("Class: $classGroup   •   Paid At: ${receipt.paidAt}", MARGIN + 12f, y + 57f, valuePaint)
        canvas.drawText("Payment Method: ${receipt.paymentMethod.labelEn}   •   TrxID: ${receipt.transactionId}", MARGIN + 12f, y + 74f, labelPaint)
        y += 98f

        // Table Header
        val headerBg = Paint().apply { color = Color.rgb(5, 150, 105) }
        val headerText = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val rowBorder = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, headerBg)
        canvas.drawText("SL", MARGIN + 10f, y + 16f, headerText)
        canvas.drawText("Fee Description", MARGIN + 50f, y + 16f, headerText)
        canvas.drawText("Amount (BDT)", PAGE_WIDTH - MARGIN - 96f, y + 16f, headerText)
        y += 24f

        receipt.selectedFees.forEachIndexed { idx, fee ->
            val rowH = 26f
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, rowBorder)
            canvas.drawText("${idx + 1}", MARGIN + 12f, y + 17f, valuePaint)
            canvas.drawText("${fee.titleEn} (${fee.titleBn})", MARGIN + 50f, y + 17f, valuePaint)
            canvas.drawText("BDT ${fee.amountBdt}", PAGE_WIDTH - MARGIN - 94f, y + 17f, labelPaint)
            y += rowH
        }

        // Total Row
        val totalBg = Paint().apply { color = Color.rgb(241, 245, 249) }
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 30f, totalBg)
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 30f, rowBorder)
        canvas.drawText("TOTAL PAYABLE & PAID AMOUNT", MARGIN + 50f, y + 19f, labelPaint)
        canvas.drawText("BDT ${receipt.totalAmountBdt}", PAGE_WIDTH - MARGIN - 94f, y + 19f, paidPaint)
        y += 46f

        drawWrappedText(
            canvas,
            "Note: This computer-generated receipt confirms your fee submission via ${receipt.paymentMethod.labelEn} (TrxID: ${receipt.transactionId}). Please retain this PDF for school accounts verification.",
            MARGIN,
            y,
            (PAGE_WIDTH - MARGIN * 2).toInt(),
            valuePaint
        )

        drawFooter(canvas, typeface, schoolConfig, principalInfo)
        doc.finishPage(page)
    }

    fun generateStudentQrIdCardPdf(
        context: Context,
        student: StudentDirectoryItem,
        schoolConfig: SchoolProfileConfig = SchoolProfileConfig(),
        principalInfo: PrincipalInfo = PrincipalInfo()
    ): ByteArray {
        val group = student.resolvedGroupName()
        val classDisplay = if (!group.isNullOrBlank()) "${student.className} ($group)" else student.className
        val qrPayload = QrCodeHelper.encodeStudentQrPayload(student, schoolConfig.safeCodePrefix)
        return renderPdfSafe(
            fallbackTitle = "${schoolConfig.schoolFullNameEn} - Smart QR ID Card",
            fallbackLines = listOf(
                "Student Name: ${student.nameEn} (${student.nameBn})",
                "Student ID: ${student.studentId}",
                "Class: $classDisplay | Roll: ${student.roll} | Blood Group: ${student.bloodGroup}",
                "Guardian: ${student.guardianNameEn} | Phone: ${student.emergencyPhone}",
                "QR Payload: $qrPayload"
            )
        ) { doc ->
            val typeface = loadSchoolTypeface(context)
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            var y = drawSchoolHeader(
                context,
                canvas,
                typeface,
                "SMART STUDENT QR ID CARD — ${student.academicYear}",
                "Digital Identity & Auto-Attendance Card",
                schoolConfig
            )

            // Centered Card Container (CR80 Scaled for Print/Cut)
            val cardLeft = MARGIN + 24f
            val cardRight = PAGE_WIDTH - MARGIN - 24f
            val cardTop = y + 12f
            val cardBottom = cardTop + 310f

            val cardBg = Paint().apply { color = Color.rgb(248, 250, 252) }
            val cardBorder = Paint().apply {
                color = Color.rgb(5, 150, 105)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val bannerPaint = Paint().apply { color = Color.rgb(5, 150, 105) }

            canvas.drawRoundRect(RectF(cardLeft, cardTop, cardRight, cardBottom), 16f, 16f, cardBg)
            canvas.drawRoundRect(RectF(cardLeft, cardTop, cardRight, cardBottom), 16f, 16f, cardBorder)
            canvas.drawRoundRect(RectF(cardLeft, cardTop, cardRight, cardTop + 48f), 16f, 16f, bannerPaint)

            val bannerTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 13f
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
            }
            val bannerSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 252, 231)
                textSize = 9.5f
                this.typeface = typeface
            }
            canvas.drawText(schoolConfig.schoolFullNameEn.uppercase().take(44), cardLeft + 16f, cardTop + 21f, bannerTitle)
            canvas.drawText("SMART QR STUDENT IDENTITY CARD • SESSION ${student.academicYear}", cardLeft + 16f, cardTop + 37f, bannerSub)

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
            }
            val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(51, 65, 85)
                textSize = 10f
                this.typeface = typeface
            }
            val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(5, 150, 105)
                textSize = 10.5f
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
            }

            // Left details
            val textX = cardLeft + 18f
            var textY = cardTop + 76f
            canvas.drawText(student.nameBn, textX, textY, labelPaint)
            textY += 16f
            canvas.drawText(student.nameEn, textX, textY, labelPaint)
            textY += 22f
            canvas.drawText("Student ID: ${student.studentId}", textX, textY, badgePaint)
            textY += 20f
            canvas.drawText("Class: $classDisplay", textX, textY, valuePaint)
            textY += 18f
            canvas.drawText("Section: ${student.section}   •   Roll No: ${student.roll}", textX, textY, valuePaint)
            textY += 18f
            canvas.drawText("Blood Group: ${student.bloodGroup}", textX, textY, valuePaint)
            textY += 22f
            canvas.drawText("Guardian: ${student.guardianNameEn}", textX, textY, valuePaint)
            textY += 18f
            canvas.drawText("Guardian Phone: ${student.emergencyPhone}", textX, textY, labelPaint)

            // Right QR Code Bitmap
            val qrSize = 154f
            val qrLeft = cardRight - qrSize - 20f
            val qrTop = cardTop + 68f
            val qrBg = Paint().apply { color = Color.WHITE }
            val qrBorder = Paint().apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRoundRect(RectF(qrLeft - 8f, qrTop - 8f, qrLeft + qrSize + 8f, qrTop + qrSize + 24f), 8f, 8f, qrBg)
            canvas.drawRoundRect(RectF(qrLeft - 8f, qrTop - 8f, qrLeft + qrSize + 8f, qrTop + qrSize + 24f), 8f, 8f, qrBorder)

            val qrBmp = QrCodeHelper.generateQrBitmap(qrPayload, 320, schoolConfig.safeCodePrefix)
            canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)

            val qrCap = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
                this.typeface = typeface
            }
            canvas.drawText("SCAN FOR ATTENDANCE", qrLeft + qrSize / 2f, qrTop + qrSize + 14f, qrCap)

            // Cut & Usage Note below card
            drawWrappedText(
                canvas,
                "Instructions: Print and laminate this Smart QR ID Card along the green border. Present the QR code at the school gate or classroom scanner for instant auto-attendance and guardian SMS alerts.",
                cardLeft,
                cardBottom + 24f,
                (cardRight - cardLeft).toInt(),
                valuePaint
            )

            drawFooter(canvas, typeface, schoolConfig, principalInfo)
            doc.finishPage(page)
        }
    }

    fun savePdfToDownloads(
        context: Context,
        fileName: String,
        pdfBytes: ByteArray,
        folderName: String = "SchoolPortal"
    ): Result<String> {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val safeFolder = folderName.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "SchoolPortal" }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$safeFolder")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return saveToAppDownloadsFallback(context, safeName, pdfBytes)
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(pdfBytes)
                    out.flush()
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Downloads/$safeFolder/$safeName")
            } else {
                saveToAppDownloadsFallback(context, safeName, pdfBytes)
            }
        } catch (_: Exception) {
            saveToAppDownloadsFallback(context, safeName, pdfBytes)
        }
    }

    private fun saveToAppDownloadsFallback(context: Context, safeName: String, pdfBytes: ByteArray): Result<String> {
        return try {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, safeName)
            FileOutputStream(file).use { it.write(pdfBytes) }
            Result.success(file.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun savePdfToUri(context: Context, uri: Uri, pdfBytes: ByteArray): Result<Unit> {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pdfBytes)
                out.flush()
            } ?: return Result.failure(IllegalStateException("Unable to open destination file"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printPdfBytes(context: Context, jobName: String, pdfBytes: ByteArray): Result<Unit> {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return Result.failure(IllegalStateException("Print service unavailable"))

            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder(jobName)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    try {
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            out.write(pdfBytes)
                            out.flush()
                        }
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback.onWriteFailed(e.message)
                    }
                }
            }

            printManager.print(jobName, adapter, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
