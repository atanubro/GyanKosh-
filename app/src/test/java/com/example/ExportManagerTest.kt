package com.example

import com.example.data.model.AnswerRecord
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionItem
import com.example.data.model.QuizMode
import com.example.data.model.QuizResultSummary
import com.example.export.ExportManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportManagerTest {

    private val sampleQuestions = listOf(
        QuestionItem(
            id = "q1",
            topic = "Indian Constitution",
            subtopic = "Fundamental Rights",
            category = "Defence, Polity & Govt. Bodies",
            language = "en",
            difficulty = DifficultyLevel.MEDIUM,
            questionText = "Which article guarantees \"Equality before Law\" in India?",
            optionA = "Article 12",
            optionB = "Article 14",
            optionC = "Article 19",
            optionD = "Article 21",
            correctIndex = 1,
            explanation = "Article 14 guarantees equality before law and equal protection of laws.",
            sourceReference = "Constitution of India, Part III"
        ),
        QuestionItem(
            id = "q2",
            topic = "Science and Space",
            subtopic = "ISRO",
            category = "Science, Space & Environment",
            language = "en",
            difficulty = DifficultyLevel.EASY,
            questionText = "Where is ISRO's Satish Dhawan Space Centre located?",
            optionA = "Sriharikota",
            optionB = "Thumba",
            optionC = "Bengaluru",
            optionD = "Mahendragiri",
            correctIndex = 0,
            explanation = "Satish Dhawan Space Centre is situated on Sriharikota island in Andhra Pradesh.",
            sourceReference = "ISRO Official Handbook"
        )
    )

    @Test
    fun buildResultCsvString_containsHeaderStatsAndEscapedRows() {
        val summary = QuizResultSummary(
            attemptId = "att_01",
            competitionName = "GyanKosh National Cup",
            topic = "Indian Constitution",
            mode = QuizMode.KBC_CHALLENGE,
            difficulty = DifficultyLevel.PROGRESSIVE,
            language = "en",
            totalQuestions = 2,
            attemptedCount = 2,
            correctCount = 1,
            incorrectCount = 1,
            skippedCount = 0,
            score = 8,
            accuracyPercent = 50.0,
            timeTakenSeconds = 45,
            rankLabel = "Silver Challenger",
            participantScores = mapOf("Atanu" to 8),
            records = listOf(
                AnswerRecord(0, sampleQuestions[0], 1, isCorrect = true, isSkipped = false, pointsDelta = 10, timeSpentSec = 20, answeredByParticipant = "Atanu"),
                AnswerRecord(1, sampleQuestions[1], 2, isCorrect = false, isSkipped = false, pointsDelta = -2, timeSpentSec = 25, answeredByParticipant = "Atanu")
            )
        )

        val csv = ExportManager.buildResultCsvString(summary)
        assertTrue(csv.contains("GyanKosh National Cup"))
        assertTrue(csv.contains("\"\"Equality before Law\"\""))
        assertTrue(csv.contains("CORRECT"))
        assertTrue(csv.contains("INCORRECT"))
        assertTrue(csv.contains("-2"))
    }

    @Test
    fun buildQuestionBankCsvString_roundTripsThroughCsvImporter() {
        val csv = ExportManager.buildQuestionBankCsvString(sampleQuestions)
        val parsed = ExportManager.parseImportedCsv(csv)

        assertEquals(2, parsed.size)
        assertEquals(sampleQuestions[0].questionText, parsed[0].questionText)
        assertEquals(sampleQuestions[0].correctIndex, parsed[0].correctIndex)
        assertEquals(sampleQuestions[1].optionA, parsed[1].optionA)
        assertEquals(sampleQuestions[1].sourceReference, parsed[1].sourceReference)
    }

    @Test
    fun wrapTextForPdf_breaksLongTextIntoBoundedLines() {
        val longText = "Article 14 of the Constitution of India guarantees equality before the law and equal protection of the laws within the territory of India."
        val lines = ExportManager.wrapTextForPdf(longText, maxCharsPerLine = 42)
        assertTrue(lines.size >= 3)
        assertTrue(lines.all { it.length <= 42 })
    }
}
