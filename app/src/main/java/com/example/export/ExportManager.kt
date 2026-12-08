package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionOrigin
import com.example.data.model.QuizResultSummary
import com.example.data.model.VerificationStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Result of an export operation, indicating both the generated shareable file
 * and whether a copy was saved directly into the user's Downloads/GyanKosh folder.
 */
data class ExportOutcome(
    val file: File,
    val displayName: String,
    val savedToDownloads: Boolean
)

/**
 * Helper utility class to generate, save to Downloads (zero-permission MediaStore on API 29+),
 * and share quiz results, printable certificates, and the local Room question bank in
 * CSV, PDF, Excel (.xls), and JSON formats.
 */
object ExportManager {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Saves a copy directly into Downloads/GyanKosh on Android 10+ (API 29+) without requiring
     * any runtime storage permissions.
     */
    private fun copyToPublicDownloads(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/GyanKosh")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun finalizeExport(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ): ExportOutcome {
        val saved = copyToPublicDownloads(context, file, file.name, mimeType)
        shareFile(context, file, mimeType, chooserTitle)
        return ExportOutcome(file = file, displayName = file.name, savedToDownloads = saved)
    }

    // --- PURE CSV & TEXT WRAPPING BUILDERS (UNIT-TESTABLE) ---

    fun buildResultCsvString(summary: QuizResultSummary): String {
        val sb = StringBuilder()
        sb.appendLine("# GyanKosh Official Quiz Result Summary")
        sb.appendLine(
            listOf(
                "Competition", summary.competitionName,
                "Topic", summary.topic,
                "Mode", summary.mode.title,
                "Difficulty", summary.difficulty.label,
                "Score", summary.score.toString(),
                "Accuracy%", String.format(Locale.US, "%.1f", summary.accuracyPercent),
                "Correct", summary.correctCount.toString(),
                "Incorrect", summary.incorrectCount.toString(),
                "Skipped", summary.skippedCount.toString(),
                "Rank", summary.rankLabel
            ).joinToString(",") { csvEscape(it) }
        )
        sb.appendLine("QuestionNo,Topic,Difficulty,Question,SelectedOption,CorrectOption,Result,PointsDelta,TimeSec,Participant,Explanation,Reference")
        summary.records.forEachIndexed { idx, rec ->
            val selected = rec.selectedOption?.let { ('A' + it).toString() } ?: "SKIPPED"
            val correct = ('A' + rec.question.correctIndex).toString()
            val status = when {
                rec.isSkipped -> "SKIPPED"
                rec.isCorrect -> "CORRECT"
                else -> "INCORRECT"
            }
            sb.appendLine(
                listOf(
                    (idx + 1).toString(),
                    rec.question.topic,
                    rec.question.difficulty.code,
                    rec.question.questionText,
                    selected,
                    correct,
                    status,
                    rec.pointsDelta.toString(),
                    rec.timeSpentSec.toString(),
                    rec.answeredByParticipant,
                    rec.question.explanation,
                    rec.question.sourceReference
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    fun buildQuestionBankCsvString(questions: List<QuestionItem>): String {
        val sb = StringBuilder()
        sb.appendLine("topic,subtopic,category,language,difficulty,questionText,optionA,optionB,optionC,optionD,correctIndex,explanation,sourceReference")
        for (q in questions) {
            sb.appendLine(
                listOf(
                    q.topic, q.subtopic, q.category, q.language, q.difficulty.code,
                    q.questionText, q.optionA, q.optionB, q.optionC, q.optionD,
                    q.correctIndex.toString(), q.explanation, q.sourceReference
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    fun wrapTextForPdf(text: String, maxCharsPerLine: Int): List<String> {
        val clean = text.replace("\n", " ").replace("\r", " ").trim()
        if (clean.isEmpty()) return emptyList()
        if (clean.length <= maxCharsPerLine) return listOf(clean)

        val words = clean.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxCharsPerLine) {
                current.append(' ').append(word)
            } else {
                lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    // --- 1. EXPORT QUIZ RESULT REPORT AS PDF ---

    fun exportResultPdf(context: Context, summary: QuizResultSummary, participantName: String): ExportOutcome {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(summary.timestampMillis))

        val titlePaint = Paint().apply {
            color = Color.rgb(242, 193, 78)
            textSize = 21f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headerBg = Paint().apply { color = Color.rgb(8, 25, 59) }
        val accentBar = Paint().apply { color = Color.rgb(242, 193, 78) }
        val bodyPaint = Paint().apply {
            color = Color.rgb(25, 32, 56)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val greenPaint = Paint(boldPaint).apply { color = Color.rgb(16, 150, 95) }
        val redPaint = Paint(boldPaint).apply { color = Color.rgb(200, 45, 45) }
        val mutedPaint = Paint().apply { color = Color.rgb(100, 116, 139); textSize = 9.5f }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        // Header banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 112f, headerBg)
        canvas.drawRect(0f, 110f, pageWidth.toFloat(), 114f, accentBar)
        canvas.drawText("GYANKOSH — OFFICIAL RESULT REPORT", 36f, 44f, titlePaint)
        val subPaint = Paint().apply { color = Color.WHITE; textSize = 11.5f }
        canvas.drawText("${summary.competitionName}  |  Topic: ${summary.topic}", 36f, 70f, subPaint)
        canvas.drawText("Participant: $participantName  |  Date: $dateStr", 36f, 92f, subPaint)

        var y = 142f
        canvas.drawText("PERFORMANCE SUMMARY", 36f, y, boldPaint)
        y += 20f
        val avgSec = if (summary.totalQuestions > 0) summary.timeTakenSeconds / summary.totalQuestions else 0
        val stats = listOf(
            "Mode: ${summary.mode.title}   |   Difficulty: ${summary.difficulty.label}   |   Rank: ${summary.rankLabel}",
            "Total Questions: ${summary.totalQuestions}   |   Attempted: ${summary.attemptedCount}   |   Skipped: ${summary.skippedCount}",
            "Correct: ${summary.correctCount}   |   Incorrect: ${summary.incorrectCount}   |   Accuracy: ${String.format(Locale.US, "%.1f%%", summary.accuracyPercent)}",
            "Final Score: ${summary.score} pts   |   Total Time: ${summary.timeTakenSeconds / 60}m ${summary.timeTakenSeconds % 60}s   |   Avg/Q: ${avgSec}s"
        )
        for (line in stats) {
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 17f
        }

        if (summary.participantScores.size > 1) {
            y += 10f
            canvas.drawText("TEAM / PARTICIPANT STANDINGS", 36f, y, boldPaint)
            y += 17f
            summary.participantScores.entries
                .sortedByDescending { it.value }
                .forEachIndexed { idx, (name, pts) ->
                    canvas.drawText("#${idx + 1}  $name — $pts pts", 44f, y, bodyPaint)
                    y += 15f
                }
        }

        y += 12f
        canvas.drawText("DETAILED ANSWER REVIEW (${summary.records.size} Attempts)", 36f, y, boldPaint)
        y += 18f

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 54) {
                canvas.drawText("GyanKosh Result Report — Page $pageNum", 36f, pageHeight - 24f, mutedPaint)
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 46f
            }
        }

        for ((idx, rec) in summary.records.withIndex()) {
            val qLines = wrapTextForPdf("Q${(idx + 1).toString().padStart(2, '0')}. ${rec.question.questionText}", 86)
            val expLines = if (rec.question.explanation.isNotBlank()) {
                wrapTextForPdf("Explanation: ${rec.question.explanation}", 84)
            } else emptyList()
            ensureSpace((qLines.size + expLines.size + 3) * 14f + 12f)

            for (ql in qLines) {
                canvas.drawText(ql, 36f, y, boldPaint)
                y += 14f
            }
            val chosen = rec.selectedOption?.let { "${'A' + it}: ${rec.question.options[it]}" } ?: "Skipped / Timed Out"
            val correct = "${'A' + rec.question.correctIndex}: ${rec.question.options[rec.question.correctIndex]}"
            val deltaLabel = if (rec.pointsDelta > 0) "+${rec.pointsDelta}" else "${rec.pointsDelta}"
            canvas.drawText(
                "Your Answer: ${chosen.take(72)}  ($deltaLabel pts • ${rec.timeSpentSec}s)",
                44f,
                y,
                if (rec.isCorrect) greenPaint else redPaint
            )
            y += 14f
            canvas.drawText("Correct Answer: ${correct.take(80)}", 44f, y, bodyPaint)
            y += 14f
            for (el in expLines) {
                canvas.drawText(el, 44f, y, mutedPaint)
                y += 13f
            }
            y += 8f
        }

        canvas.drawText("GyanKosh Result Report — Page $pageNum", 36f, pageHeight - 24f, mutedPaint)
        document.finishPage(page)
        val file = File(exportsDir(context), "GyanKosh_Result_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { document.writeTo(it) }
        document.close()
        return finalizeExport(context, file, "application/pdf", "Download / Share Quiz Result PDF")
    }

    // --- 2. PRINTABLE PARTICIPATION & ACHIEVEMENT CERTIFICATE PDF ---

    fun exportCertificatePdf(context: Context, summary: QuizResultSummary, participantName: String): ExportOutcome {
        val document = PdfDocument()
        val pageWidth = 842
        val pageHeight = 595
        val page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.rgb(8, 25, 59) }
        val goldPaint = Paint().apply {
            color = Color.rgb(242, 193, 78)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val innerGold = Paint().apply {
            color = Color.rgb(184, 134, 11)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val centerGold = Paint().apply {
            color = Color.rgb(242, 193, 78)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 36f
        }
        val centerWhite = Paint().apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 18f
        }
        val namePaint = Paint().apply {
            color = Color.rgb(255, 224, 130)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 38f
        }
        val detailPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 15f
        }

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
        canvas.drawRoundRect(RectF(28f, 28f, pageWidth - 28f, pageHeight - 28f), 18f, 18f, goldPaint)
        canvas.drawRoundRect(RectF(42f, 42f, pageWidth - 42f, pageHeight - 42f), 12f, 12f, innerGold)

        val certType = if (summary.accuracyPercent >= 60.0) "CERTIFICATE OF ACHIEVEMENT" else "CERTIFICATE OF PARTICIPATION"
        canvas.drawText("GYANKOSH — ULTIMATE QUIZ & KNOWLEDGE HUB", pageWidth / 2f, 105f, detailPaint.apply { textSize = 16f })
        canvas.drawText(certType, pageWidth / 2f, 162f, centerGold)
        canvas.drawText("This certificate is proudly presented to", pageWidth / 2f, 220f, centerWhite)
        canvas.drawText(participantName.ifBlank { "GyanKosh Competitor" }, pageWidth / 2f, 282f, namePaint)

        canvas.drawLine(220f, 302f, pageWidth - 220f, 302f, innerGold)

        canvas.drawText(
            "For completing \"${summary.competitionName}\" on topic \"${summary.topic}\"",
            pageWidth / 2f,
            348f,
            centerWhite.apply { textSize = 16f }
        )
        canvas.drawText(
            "Score: ${summary.score} Points  •  Accuracy: ${String.format(Locale.US, "%.1f%%", summary.accuracyPercent)}  •  Correct: ${summary.correctCount}/${summary.totalQuestions}",
            pageWidth / 2f,
            386f,
            detailPaint.apply { textSize = 16f }
        )
        canvas.drawText(
            "Honour Title: ${summary.rankLabel}",
            pageWidth / 2f,
            428f,
            centerGold.apply { textSize = 22f }
        )

        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date(summary.timestampMillis))
        canvas.drawText("Issued on $dateStr  |  Verified by GyanKosh Competition Engine", pageWidth / 2f, 512f, detailPaint.apply { textSize = 13f })

        document.finishPage(page)
        val file = File(exportsDir(context), "GyanKosh_Certificate_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { document.writeTo(it) }
        document.close()
        return finalizeExport(context, file, "application/pdf", "Download / Print Certificate PDF")
    }

    // --- 3. EXPORT RESULTS AS CSV & EXCEL ---

    fun exportResultCsv(context: Context, summary: QuizResultSummary): ExportOutcome {
        val file = File(exportsDir(context), "GyanKosh_Result_${System.currentTimeMillis()}.csv")
        file.writeText(buildResultCsvString(summary))
        return finalizeExport(context, file, "text/csv", "Download / Share Quiz Result CSV")
    }

    fun exportResultExcel(context: Context, summary: QuizResultSummary): ExportOutcome {
        val rows = buildList {
            add(listOf("Competition", summary.competitionName, "Topic", summary.topic, "Score", summary.score.toString()))
            add(listOf("Accuracy %", String.format(Locale.US, "%.1f", summary.accuracyPercent), "Correct", summary.correctCount.toString(), "Incorrect", summary.incorrectCount.toString()))
            add(listOf("No", "Question", "Your Answer", "Correct Answer", "Status", "Points", "Explanation"))
            summary.records.forEachIndexed { idx, rec ->
                add(
                    listOf(
                        (idx + 1).toString(),
                        rec.question.questionText,
                        rec.selectedOption?.let { "${'A' + it}: ${rec.question.options[it]}" } ?: "Skipped",
                        "${'A' + rec.question.correctIndex}: ${rec.question.options[rec.question.correctIndex]}",
                        if (rec.isCorrect) "Correct" else if (rec.isSkipped) "Skipped" else "Incorrect",
                        rec.pointsDelta.toString(),
                        rec.question.explanation
                    )
                )
            }
        }
        val xml = buildExcelSpreadsheetXml("GyanKosh Results", rows)
        val file = File(exportsDir(context), "GyanKosh_Result_${System.currentTimeMillis()}.xls")
        file.writeText(xml)
        return finalizeExport(context, file, "application/vnd.ms-excel", "Download / Share Quiz Result Excel")
    }

    // --- 4. EXPORT LOCAL QUESTION BANK (PDF / CSV / EXCEL / JSON) ---

    fun exportQuestionBankPdf(context: Context, questions: List<QuestionItem>): ExportOutcome {
        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        val headerBg = Paint().apply { color = Color.rgb(8, 25, 59) }
        val accentBar = Paint().apply { color = Color.rgb(242, 193, 78) }
        val titlePaint = Paint().apply {
            color = Color.rgb(242, 193, 78)
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint().apply { color = Color.WHITE; textSize = 11f }
        val qPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val optPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val ansPaint = Paint().apply {
            color = Color.rgb(16, 130, 82)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = Paint().apply { color = Color.rgb(100, 116, 139); textSize = 9.5f }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBg)
        canvas.drawRect(0f, 94f, pageWidth.toFloat(), 98f, accentBar)
        canvas.drawText("GYANKOSH — QUESTION BANK COMPENDIUM", 36f, 42f, titlePaint)
        canvas.drawText("Total Verified MCQs: ${questions.size}   |   Exported: $dateStr", 36f, 70f, subPaint)

        var y = 124f

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 48) {
                canvas.drawText("GyanKosh Question Bank — Page $pageNum", 36f, pageHeight - 22f, metaPaint)
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 44f
            }
        }

        questions.forEachIndexed { idx, q ->
            val qLines = wrapTextForPdf("${idx + 1}. ${q.questionText}", 86)
            val expLines = if (q.explanation.isNotBlank()) wrapTextForPdf("Note: ${q.explanation}", 88) else emptyList()
            ensureSpace((qLines.size + expLines.size + 6) * 13.5f + 12f)

            canvas.drawText(
                "[${q.topic} • ${q.difficulty.label} • ${q.language.uppercase()}]",
                36f,
                y,
                metaPaint
            )
            y += 13f
            for (ql in qLines) {
                canvas.drawText(ql, 36f, y, qPaint)
                y += 14f
            }
            val labels = listOf("A", "B", "C", "D")
            q.options.forEachIndexed { optIdx, optText ->
                canvas.drawText("${labels[optIdx]}) ${optText.take(82)}", 46f, y, optPaint)
                y += 13f
            }
            val correctLetter = labels.getOrElse(q.correctIndex) { "A" }
            canvas.drawText("Answer: $correctLetter — ${q.options.getOrElse(q.correctIndex) { "" }.take(68)}", 46f, y, ansPaint)
            y += 13f
            for (el in expLines) {
                canvas.drawText(el, 46f, y, metaPaint)
                y += 12.5f
            }
            y += 9f
        }

        canvas.drawText("GyanKosh Question Bank — Page $pageNum", 36f, pageHeight - 22f, metaPaint)
        document.finishPage(page)
        val file = File(exportsDir(context), "GyanKosh_QuestionBank_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { document.writeTo(it) }
        document.close()
        return finalizeExport(context, file, "application/pdf", "Download / Share Question Bank PDF")
    }

    fun exportQuestionBankJson(context: Context, questions: List<QuestionItem>): ExportOutcome {
        val arr = JSONArray()
        for (q in questions) {
            arr.put(
                JSONObject().apply {
                    put("topic", q.topic)
                    put("subtopic", q.subtopic)
                    put("category", q.category)
                    put("language", q.language)
                    put("difficulty", q.difficulty.code)
                    put("questionText", q.questionText)
                    put("optionA", q.optionA)
                    put("optionB", q.optionB)
                    put("optionC", q.optionC)
                    put("optionD", q.optionD)
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                    put("sourceReference", q.sourceReference)
                }
            )
        }
        val file = File(exportsDir(context), "GyanKosh_Bank_${System.currentTimeMillis()}.json")
        file.writeText(JSONObject().put("questions", arr).toString(2))
        return finalizeExport(context, file, "application/json", "Export Question Bank JSON")
    }

    fun exportQuestionBankCsv(context: Context, questions: List<QuestionItem>): ExportOutcome {
        val file = File(exportsDir(context), "GyanKosh_Bank_${System.currentTimeMillis()}.csv")
        file.writeText(buildQuestionBankCsvString(questions))
        return finalizeExport(context, file, "text/csv", "Download / Share Question Bank CSV")
    }

    fun exportQuestionBankExcel(context: Context, questions: List<QuestionItem>): ExportOutcome {
        val rows = buildList {
            add(listOf("topic", "subtopic", "category", "language", "difficulty", "questionText", "optionA", "optionB", "optionC", "optionD", "correctIndex", "explanation", "sourceReference"))
            for (q in questions) {
                add(
                    listOf(
                        q.topic, q.subtopic, q.category, q.language, q.difficulty.code,
                        q.questionText, q.optionA, q.optionB, q.optionC, q.optionD,
                        q.correctIndex.toString(), q.explanation, q.sourceReference
                    )
                )
            }
        }
        val file = File(exportsDir(context), "GyanKosh_Bank_${System.currentTimeMillis()}.xls")
        file.writeText(buildExcelSpreadsheetXml("GyanKosh Bank", rows))
        return finalizeExport(context, file, "application/vnd.ms-excel", "Export Question Bank Excel")
    }

    // --- 5. QUESTION BANK IMPORT (JSON / CSV / EXCEL XML via SAF Uri) ---

    fun importQuestionsFromUri(context: Context, uri: Uri): List<QuestionItem> {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?.trim() ?: return emptyList()
        if (raw.isEmpty()) return emptyList()

        return when {
            raw.startsWith("{") || raw.startsWith("[") -> parseImportedJson(raw)
            raw.startsWith("<?xml") || raw.contains("<Workbook") -> parseImportedSpreadsheetXml(raw)
            else -> parseImportedCsv(raw)
        }
    }

    private fun parseImportedJson(raw: String): List<QuestionItem> {
        val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw).optJSONArray("questions") ?: return emptyList()
        val list = mutableListOf<QuestionItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val stem = o.optString("questionText").ifBlank { o.optString("question") }.trim()
            val a = o.optString("optionA").trim()
            val b = o.optString("optionB").trim()
            val c = o.optString("optionC").trim()
            val d = o.optString("optionD").trim()
            val idx = o.optInt("correctIndex", 0).coerceIn(0, 3)
            if (stem.length >= 5 && a.isNotBlank() && b.isNotBlank() && c.isNotBlank() && d.isNotBlank()) {
                list.add(
                    QuestionItem(
                        id = "imp_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        topic = o.optString("topic").ifBlank { "Imported Quiz" },
                        subtopic = o.optString("subtopic").ifBlank { "General" },
                        category = o.optString("category").ifBlank { "Custom Topics" },
                        language = o.optString("language").ifBlank { "en" },
                        difficulty = DifficultyLevel.fromCode(o.optString("difficulty", "MEDIUM")),
                        questionText = stem,
                        optionA = a,
                        optionB = b,
                        optionC = c,
                        optionD = d,
                        correctIndex = idx,
                        explanation = o.optString("explanation"),
                        sourceReference = o.optString("sourceReference").ifBlank { "Imported Question Bank" },
                        verificationStatus = VerificationStatus.PENDING_REVIEW,
                        origin = QuestionOrigin.IMPORTED
                    )
                )
            }
        }
        return list
    }

    fun parseImportedCsv(raw: String): List<QuestionItem> {
        val lines = raw.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()
        val list = mutableListOf<QuestionItem>()
        for (line in lines.drop(1)) {
            val cols = parseCsvLine(line)
            if (cols.size >= 11) {
                val correct = cols[10].trim().let {
                    when (it.uppercase()) {
                        "A", "0" -> 0
                        "B", "1" -> 1
                        "C", "2" -> 2
                        "D", "3" -> 3
                        else -> it.toIntOrNull()?.coerceIn(0, 3) ?: 0
                    }
                }
                list.add(
                    QuestionItem(
                        id = "imp_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        topic = cols[0].ifBlank { "Imported Quiz" },
                        subtopic = cols[1].ifBlank { "General" },
                        category = cols[2].ifBlank { "Custom Topics" },
                        language = cols[3].ifBlank { "en" },
                        difficulty = DifficultyLevel.fromCode(cols[4]),
                        questionText = cols[5],
                        optionA = cols[6],
                        optionB = cols[7],
                        optionC = cols[8],
                        optionD = cols[9],
                        correctIndex = correct,
                        explanation = cols.getOrNull(11).orEmpty(),
                        sourceReference = cols.getOrNull(12).orEmpty().ifBlank { "Imported CSV" },
                        verificationStatus = VerificationStatus.PENDING_REVIEW,
                        origin = QuestionOrigin.IMPORTED
                    )
                )
            }
        }
        return list
    }

    private fun parseImportedSpreadsheetXml(raw: String): List<QuestionItem> {
        val rowRegex = Regex("<Row[^>]*>(.*?)</Row>", setOf(RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("<Data[^>]*>(.*?)</Data>", setOf(RegexOption.DOT_MATCHES_ALL))
        val rows = rowRegex.findAll(raw).map { m ->
            cellRegex.findAll(m.groupValues[1]).map { xmlUnescape(it.groupValues[1].trim()) }.toList()
        }.toList()
        if (rows.size < 2) return emptyList()
        val list = mutableListOf<QuestionItem>()
        for (cols in rows.drop(1)) {
            if (cols.size >= 11) {
                list.add(
                    QuestionItem(
                        id = "imp_${UUID.randomUUID().toString().replace("-", "").take(14)}",
                        topic = cols[0].ifBlank { "Imported Quiz" },
                        subtopic = cols[1].ifBlank { "General" },
                        category = cols[2].ifBlank { "Custom Topics" },
                        language = cols[3].ifBlank { "en" },
                        difficulty = DifficultyLevel.fromCode(cols[4]),
                        questionText = cols[5],
                        optionA = cols[6],
                        optionB = cols[7],
                        optionC = cols[8],
                        optionD = cols[9],
                        correctIndex = cols[10].toIntOrNull()?.coerceIn(0, 3) ?: 0,
                        explanation = cols.getOrNull(11).orEmpty(),
                        sourceReference = cols.getOrNull(12).orEmpty().ifBlank { "Imported Excel" },
                        verificationStatus = VerificationStatus.PENDING_REVIEW,
                        origin = QuestionOrigin.IMPORTED
                    )
                )
            }
        }
        return list
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
        return "\"$escaped\""
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString().trim())
        return result
    }

    private fun xmlEscape(v: String): String = v
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun xmlUnescape(v: String): String = v
        .replace("&quot;", "\"")
        .replace("&gt;", ">")
        .replace("&lt;", "<")
        .replace("&amp;", "&")

    private fun buildExcelSpreadsheetXml(sheetName: String, rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""  <Worksheet ss:Name="${xmlEscape(sheetName)}"><Table>""")
        for (row in rows) {
            sb.append("    <Row>")
            for (cell in row) {
                sb.append("""<Cell><Data ss:Type="String">${xmlEscape(cell)}</Data></Cell>""")
            }
            sb.appendLine("</Row>")
        }
        sb.appendLine("  </Table></Worksheet>")
        sb.appendLine("</Workbook>")
        return sb.toString()
    }
}
