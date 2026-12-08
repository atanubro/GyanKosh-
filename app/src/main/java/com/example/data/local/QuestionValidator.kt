package com.example.data.local

import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionItem
import java.security.MessageDigest
import kotlin.random.Random

object QuestionValidator {

    private val stopWords = setOf(
        "the", "is", "are", "was", "were", "what", "which", "who", "whom", "whose",
        "in", "on", "at", "of", "to", "for", "by", "with", "from", "and", "or", "a", "an",
        "known", "as", "called", "following", "among", "india", "world"
    )

    fun normalizeStem(text: String): String {
        return text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun computeHash(text: String, language: String): String {
        val normalized = "${language.lowercase()}|${normalizeStem(text)}"
        val bytes = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun tokenizeForSimilarity(text: String): Set<String> {
        return normalizeStem(text)
            .split(" ")
            .filter { it.length >= 3 && it !in stopWords }
            .map { token ->
                when {
                    token.length > 5 && token.endsWith("ing") -> token.dropLast(3)
                    token.length > 4 && token.endsWith("ed") -> token.dropLast(2)
                    token.length > 4 && token.endsWith("es") -> token.dropLast(2)
                    token.length > 4 && token.endsWith("s") -> token.dropLast(1)
                    else -> token
                }
            }
            .toSet()
    }

    fun jaccardSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val intersection = a.intersect(b).size.toDouble()
        val union = a.union(b).size.toDouble()
        return if (union == 0.0) 0.0 else intersection / union
    }

    fun isSemanticallyDuplicate(
        candidateStem: String,
        existingTokenSets: List<Set<String>>,
        threshold: Double = 0.65
    ): Boolean {
        val tokens = tokenizeForSimilarity(candidateStem)
        if (tokens.size < 3) return false
        return existingTokenSets.any { existing -> jaccardSimilarity(tokens, existing) >= threshold }
    }

    fun isStructurallyValid(q: QuestionItem): Boolean {
        if (q.questionText.trim().length < 8) return false
        val opts = q.options.map { it.trim() }
        if (opts.any { it.isBlank() }) return false
        if (opts.map { it.lowercase() }.distinct().size != 4) return false
        if (q.correctIndex !in 0..3) return false
        return true
    }

    /**
     * Randomizes the positions of options A, B, C, D while accurately tracking correctIndex.
     */
    fun shuffleOptions(q: QuestionItem, rng: Random = Random.Default): QuestionItem {
        val indexed = q.options.mapIndexed { idx, text -> idx to text }.shuffled(rng)
        val newCorrect = indexed.indexOfFirst { it.first == q.correctIndex }.coerceIn(0, 3)
        return q.copy(
            optionA = indexed[0].second,
            optionB = indexed[1].second,
            optionC = indexed[2].second,
            optionD = indexed[3].second,
            correctIndex = newCorrect
        )
    }

    /**
     * Validates, deduplicates (exact + semantic), and orders questions according to the selected difficulty mode.
     */
    fun prepareCompetitionSet(
        candidates: List<QuestionItem>,
        difficulty: DifficultyLevel,
        targetCount: Int
    ): List<QuestionItem> {
        val seenHashes = mutableSetOf<String>()
        val seenTokens = mutableListOf<Set<String>>()
        val unique = mutableListOf<QuestionItem>()

        for (q in candidates) {
            if (!isStructurallyValid(q)) continue
            val hash = computeHash(q.questionText, q.language)
            if (!seenHashes.add(hash)) continue
            if (isSemanticallyDuplicate(q.questionText, seenTokens)) continue
            seenTokens.add(tokenizeForSimilarity(q.questionText))
            unique.add(shuffleOptions(q))
        }

        val ordered = when (difficulty) {
            DifficultyLevel.EASY, DifficultyLevel.MEDIUM, DifficultyLevel.HARD, DifficultyLevel.EXPERT -> {
                val exact = unique.filter { it.difficulty == difficulty }.shuffled()
                val others = unique.filter { it.difficulty != difficulty }.shuffled()
                exact + others
            }
            DifficultyLevel.PROGRESSIVE -> {
                val rank = mapOf(
                    DifficultyLevel.EASY to 0,
                    DifficultyLevel.MEDIUM to 1,
                    DifficultyLevel.HARD to 2,
                    DifficultyLevel.EXPERT to 3
                )
                unique.shuffled().sortedBy { rank[it.difficulty] ?: 1 }
            }
            DifficultyLevel.MIXED -> unique.shuffled()
        }

        return ordered.take(targetCount)
    }

    /**
     * Detects duplicate pairs in a question bank for Quizmaster review.
     */
    fun findDuplicateIds(questions: List<QuestionItem>): Set<String> {
        val duplicateIds = mutableSetOf<String>()
        val seenHashes = mutableMapOf<String, String>()
        val seenTokens = mutableListOf<Pair<String, Set<String>>>()

        for (q in questions) {
            val hash = computeHash(q.questionText, q.language)
            if (seenHashes.containsKey(hash)) {
                duplicateIds.add(q.id)
                continue
            }
            val tokens = tokenizeForSimilarity(q.questionText)
            val match = seenTokens.firstOrNull { (_, prev) -> jaccardSimilarity(tokens, prev) >= 0.65 }
            if (match != null) {
                duplicateIds.add(q.id)
            } else {
                seenHashes[hash] = q.id
                seenTokens.add(q.id to tokens)
            }
        }
        return duplicateIds
    }
}
