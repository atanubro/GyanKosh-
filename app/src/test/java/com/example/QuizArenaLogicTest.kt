package com.example

import com.example.data.local.BuiltinQuestionBank
import com.example.data.local.QuestionValidator
import com.example.data.local.QuestionWithOptions
import com.example.data.local.QuizLocalRepository
import com.example.data.model.DifficultyLevel
import com.example.data.model.KbcRewardLadder
import com.example.data.model.LanguageCatalog
import com.example.data.model.QuestionItem
import com.example.data.model.TopicCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizArenaLogicTest {

    @Test
    fun builtinBank_everyQuestionIsStructurallyValidAndUnique() {
        val seeded = BuiltinQuestionBank.seedQuestions().map { it.toDomain() }
        assertTrue("Built-in bank should contain a rich set of verified questions", seeded.size >= 50)

        val hashes = mutableSetOf<String>()
        for (q in seeded) {
            assertTrue("Question ${q.id} failed structural check", QuestionValidator.isStructurallyValid(q))
            assertTrue("Question ${q.id} must have non-blank explanation", q.explanation.isNotBlank())
            assertTrue("Question ${q.id} must have non-blank source", q.sourceReference.isNotBlank())
            val hash = QuestionValidator.computeHash(q.questionText, q.language)
            assertTrue("Duplicate stem detected in built-in bank: ${q.questionText}", hashes.add(hash))
        }
    }

    @Test
    fun topicCatalog_coversAll13CategoriesAndBilingualSearch() {
        assertEquals(13, TopicCatalog.categories.size)
        assertTrue("Catalog should include 100+ topics", TopicCatalog.allTopics.size >= 100)

        val enMatches = TopicCatalog.search("Vexillology")
        assertTrue(enMatches.any { it.nameEn == "Vexillology" })

        val bnMatches = TopicCatalog.search("সংবিধান")
        assertTrue(bnMatches.any { it.nameEn == "Indian Constitution" })
    }

    @Test
    fun languageCatalog_includesEnglishPlus13IndianLanguages() {
        assertEquals(14, LanguageCatalog.allLanguages.size)
        assertEquals("en", LanguageCatalog.byCode("en").code)
        assertEquals("bn", LanguageCatalog.byCode("bn").code)
        assertEquals("hi", LanguageCatalog.byCode("hi").code)
        assertEquals("en", LanguageCatalog.byCode("unknown").code)
    }

    @Test
    fun questionValidator_shufflePreservesCorrectAnswerText() {
        val sample = BuiltinQuestionBank.seedQuestions().first().toDomain()
        val originalCorrectText = sample.options[sample.correctIndex]

        repeat(20) { seed ->
            val shuffled = QuestionValidator.shuffleOptions(sample, Random(seed))
            assertEquals(originalCorrectText, shuffled.options[shuffled.correctIndex])
            assertEquals(sample.options.toSet(), shuffled.options.toSet())
        }
    }

    @Test
    fun questionValidator_detectsExactAndSemanticDuplicates() {
        val base = QuestionItem(
            id = "q1",
            topic = "Geography",
            subtopic = "Rivers",
            category = "India, Geography & States",
            language = "en",
            difficulty = DifficultyLevel.EASY,
            questionText = "Which is the longest river flowing entirely within India?",
            optionA = "Godavari",
            optionB = "Ganga",
            optionC = "Yamuna",
            optionD = "Narmada",
            correctIndex = 1,
            explanation = "Ganga has the longest course in India.",
            sourceReference = "NCERT Geography"
        )
        val nearDuplicate = base.copy(
            id = "q2",
            questionText = "Which longest river flows entirely within India?"
        )
        val distinct = base.copy(
            id = "q3",
            questionText = "Which Indian state has the longest coastline along the Arabian Sea?"
        )

        val duplicates = QuestionValidator.findDuplicateIds(listOf(base, nearDuplicate, distinct))
        assertTrue(duplicates.contains("q2"))
        assertFalse(duplicates.contains("q1"))
        assertFalse(duplicates.contains("q3"))
    }

    @Test
    fun questionValidator_progressiveModeOrdersEasyToExpert() {
        val seeded = BuiltinQuestionBank.seedQuestions().map { it.toDomain() }
        val prepared = QuestionValidator.prepareCompetitionSet(
            candidates = seeded,
            difficulty = DifficultyLevel.PROGRESSIVE,
            targetCount = 20
        )
        assertEquals(20, prepared.size)
        val rank = mapOf(
            DifficultyLevel.EASY to 0,
            DifficultyLevel.MEDIUM to 1,
            DifficultyLevel.HARD to 2,
            DifficultyLevel.EXPERT to 3
        )
        for (i in 1 until prepared.size) {
            val prevRank = rank[prepared[i - 1].difficulty] ?: 1
            val currRank = rank[prepared[i].difficulty] ?: 1
            assertTrue("Progressive order violated at index $i", prevRank <= currRank)
        }
    }

    @Test
    fun kbcRewardLadder_scalesMilestonesAndRanks() {
        assertEquals("₹ 0", KbcRewardLadder.rewardForCorrectCount(0, 60))
        assertEquals("₹ 7 Crore", KbcRewardLadder.rewardForCorrectCount(60, 60))
        assertNotEquals("₹ 0", KbcRewardLadder.rewardForCorrectCount(15, 60))
        assertEquals("Grandmaster Champion", KbcRewardLadder.rankForAccuracy(95.0, 500))
        assertEquals("Arena Competitor", KbcRewardLadder.rankForAccuracy(30.0, 100))
    }

    @Test
    fun roomNormalizedEntities_preserveMultilingualLevelsAndOptions() {
        val levels = QuizLocalRepository.defaultDifficultyEntities()
        assertEquals(6, levels.size)
        val hard = levels.first { it.code == "HARD" }
        assertEquals("Hard", hard.localizedLabel("en"))
        assertEquals("কঠিন", hard.localizedLabel("bn"))
        assertEquals("कठिन", hard.localizedLabel("hi"))

        val entity = BuiltinQuestionBank.seedQuestions().first()
        val options = entity.toOptionEntities()
        assertEquals(4, options.size)
        assertEquals(1, options.count { it.isCorrect })
        assertEquals(entity.correctIndex, options.first { it.isCorrect }.optionIndex)

        val roundTripped = QuestionWithOptions(entity, options).toDomain()
        assertEquals(entity.optionA, roundTripped.optionA)
        assertEquals(entity.optionD, roundTripped.optionD)
        assertEquals(entity.correctIndex, roundTripped.correctIndex)
    }
}
