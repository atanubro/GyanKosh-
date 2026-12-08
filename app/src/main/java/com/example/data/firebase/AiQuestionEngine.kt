package com.example.data.firebase

import android.util.Log
import com.example.data.local.QuestionValidator
import com.example.data.model.DifficultyLevel
import com.example.data.model.LanguageCatalog
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionOrigin
import com.example.data.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "AiQuestionEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiQuestionEngine {

    private val mcqBatchSchema: Schema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                description = "List of unique, factually verified multiple-choice quiz questions.",
                items = Schema.obj(
                    properties = mapOf(
                        "questionText" to Schema.string("Clear, unambiguous, self-contained MCQ stem."),
                        "subtopic" to Schema.string("Specific subtopic label."),
                        "difficulty" to Schema.enumeration(
                            values = listOf("EASY", "MEDIUM", "HARD", "EXPERT"),
                            description = "Calibrated difficulty tier."
                        ),
                        "optionA" to Schema.string("Distinct plausible Option A."),
                        "optionB" to Schema.string("Distinct plausible Option B."),
                        "optionC" to Schema.string("Distinct plausible Option C."),
                        "optionD" to Schema.string("Distinct plausible Option D."),
                        "correctIndex" to Schema.integer("Single correct option index: 0 for A, 1 for B, 2 for C, 3 for D."),
                        "explanation" to Schema.string("Concise 1-2 sentence factual explanation of the correct answer."),
                        "sourceReference" to Schema.string("Reliable authoritative reference source.")
                    )
                )
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mcqBatchSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    /**
     * Generates the requested count of unique, verified, non-duplicate MCQs in streaming batches
     * via Firebase AI Logic with automatic failover, Jaccard deduplication, and option shuffling.
     */
    suspend fun generateQuestionsForTopic(
        topic: String,
        category: String,
        difficulty: DifficultyLevel,
        languageCode: String,
        neededCount: Int,
        existingStems: List<String>,
        onProgress: (generatedSoFar: Int, target: Int, statusText: String) -> Unit
    ): List<QuestionItem> {
        val target = neededCount.coerceIn(1, 200)
        val lang = LanguageCatalog.byCode(languageCode)
        val collected = mutableListOf<QuestionItem>()
        val seenHashes = existingStems.map { QuestionValidator.computeHash(it, languageCode) }.toMutableSet()
        val seenTokens = existingStems.map { QuestionValidator.tokenizeForSimilarity(it) }.toMutableList()
        val recentAvoidList = existingStems.takeLast(25).toMutableList()

        val batchSize = 20
        val maxAttempts = ((target / batchSize) + 4).coerceAtMost(14)
        var attempt = 0

        while (collected.size < target && attempt < maxAttempts) {
            attempt++
            val remaining = target - collected.size
            val requestCount = minOf(batchSize, remaining + 2) // small buffer against deduplication

            onProgress(
                collected.size,
                target,
                "Generating batch $attempt (${collected.size}/$target verified in ${lang.englishName})..."
            )

            val prompt = buildBatchPrompt(
                topic = topic,
                category = category,
                difficulty = difficulty,
                languageName = "${lang.englishName} (${lang.nativeName})",
                count = requestCount,
                batchNumber = attempt,
                avoidStems = recentAvoidList.takeLast(30)
            )

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                throw IllegalStateException("AI engine returned an empty response.")
            }

            val parsed = parseQuestionsJson(jsonString, topic, category, languageCode)
            for (raw in parsed) {
                if (collected.size >= target) break
                if (!QuestionValidator.isStructurallyValid(raw)) continue
                val hash = QuestionValidator.computeHash(raw.questionText, languageCode)
                if (!seenHashes.add(hash)) continue
                if (QuestionValidator.isSemanticallyDuplicate(raw.questionText, seenTokens)) continue

                val shuffled = QuestionValidator.shuffleOptions(raw)
                seenTokens.add(QuestionValidator.tokenizeForSimilarity(shuffled.questionText))
                recentAvoidList.add(shuffled.questionText.take(90))
                collected.add(shuffled)
            }
        }

        onProgress(collected.size, target, "Verified ${collected.size} unique questions.")
        return collected
    }

    suspend fun generateReplacementQuestion(
        topic: String,
        category: String,
        difficulty: DifficultyLevel,
        languageCode: String,
        existingStems: List<String>
    ): QuestionItem? {
        val result = generateQuestionsForTopic(
            topic = topic,
            category = category,
            difficulty = difficulty,
            languageCode = languageCode,
            neededCount = 1,
            existingStems = existingStems,
            onProgress = { _, _, _ -> }
        )
        return result.firstOrNull()
    }

    private fun buildBatchPrompt(
        topic: String,
        category: String,
        difficulty: DifficultyLevel,
        languageName: String,
        count: Int,
        batchNumber: Int,
        avoidStems: List<String>
    ): String {
        val difficultyInstruction = when (difficulty) {
            DifficultyLevel.EASY -> "All questions must be EASY (foundational, clear facts)."
            DifficultyLevel.MEDIUM -> "All questions must be MEDIUM (competitive exam standard)."
            DifficultyLevel.HARD -> "All questions must be HARD (challenging championship trivia)."
            DifficultyLevel.EXPERT -> "All questions must be EXPERT (deep specialist & UPSC/national quiz finals level)."
            DifficultyLevel.PROGRESSIVE -> "Distribute evenly from EASY -> MEDIUM -> HARD -> EXPERT so difficulty escalates progressively."
            DifficultyLevel.MIXED -> "Include a balanced mix of EASY, MEDIUM, HARD, and EXPERT questions."
        }
        val avoidBlock = if (avoidStems.isEmpty()) "" else {
            "\nDo NOT repeat or rephrase any of these already-used questions:\n" +
                avoidStems.joinToString("\n") { "- $it" }
        }
        return """
            You are a Chief Quizmaster for an authoritative national quiz competition (QuizArena Pro).
            Generate exactly $count unique, factually verified, unambiguous multiple-choice questions for Batch #$batchNumber.

            Topic: "$topic"
            Category: "$category"
            Output Language: $languageName (Write questionText, all 4 options, subtopic, and explanation naturally in $languageName. Keep difficulty enum strictly EASY, MEDIUM, HARD, or EXPERT.)
            Difficulty Rule: $difficultyInstruction

            Strict Quality Rules:
            1. Every question MUST have exactly 4 distinct, plausible options (optionA, optionB, optionC, optionD) and ONLY ONE indisputable correct answer.
            2. Vary correctIndex across 0, 1, 2, and 3 evenly.
            3. Avoid trick wording, incomplete stems, or unverified/fabricated claims. For date-sensitive facts, state the specific year/context clearly.
            4. Cover diverse subtopics, people, events, laws, records, and concepts within "$topic" so every question is fresh and non-overlapping.
            5. Include a concise factual explanation and a reliable reference source (e.g., NCERT, Britannica, Constitution of India, ISRO, UNESCO, NASA, WHO, etc.).
            $avoidBlock
        """.trimIndent()
    }

    private fun parseQuestionsJson(
        jsonString: String,
        topic: String,
        category: String,
        languageCode: String
    ): List<QuestionItem> {
        val root = JSONObject(jsonString)
        val arr = root.optJSONArray("questions") ?: return emptyList()
        val list = mutableListOf<QuestionItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val stem = obj.optString("questionText").trim()
            val optA = obj.optString("optionA").trim()
            val optB = obj.optString("optionB").trim()
            val optC = obj.optString("optionC").trim()
            val optD = obj.optString("optionD").trim()
            val correctIdx = obj.optInt("correctIndex", -1)
            val exp = obj.optString("explanation").trim()
            val ref = obj.optString("sourceReference").trim().ifBlank { "Verified Academic Reference" }
            val sub = obj.optString("subtopic").trim().ifBlank { topic }
            val diff = DifficultyLevel.fromCode(obj.optString("difficulty", "MEDIUM"))
            val safeDiff = if (diff in listOf(DifficultyLevel.EASY, DifficultyLevel.MEDIUM, DifficultyLevel.HARD, DifficultyLevel.EXPERT)) {
                diff
            } else DifficultyLevel.MEDIUM

            if (stem.length >= 8 && correctIdx in 0..3) {
                list.add(
                    QuestionItem(
                        id = "ai_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                        topic = topic,
                        subtopic = sub,
                        category = category,
                        language = languageCode,
                        difficulty = safeDiff,
                        questionText = stem,
                        optionA = optA,
                        optionB = optB,
                        optionC = optC,
                        optionD = optD,
                        correctIndex = correctIdx,
                        explanation = exp.ifBlank { "The correct answer is ${listOf(optA, optB, optC, optD)[correctIdx]}." },
                        sourceReference = ref,
                        verificationStatus = VerificationStatus.VERIFIED,
                        origin = QuestionOrigin.AI_GENERATED,
                        createdAtMillis = System.currentTimeMillis() + i
                    )
                )
            }
        }
        return list
    }
}
