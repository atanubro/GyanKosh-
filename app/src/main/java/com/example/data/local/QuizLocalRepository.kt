package com.example.data.local

import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionItem
import com.example.data.model.TopicCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository abstracting all local Room DAOs (topics, multilingual translations, difficulty levels,
 * questions, normalized options, saved sessions, local history, and offline packs).
 */
class QuizLocalRepository(private val db: QuizDatabase) {

    private val difficultyDao = db.difficultyLevelDao()
    private val topicDao = db.topicDao()
    private val optionDao = db.optionDao()
    private val questionDao = db.questionDao()
    private val savedSessionDao = db.savedSessionDao()
    private val localHistoryDao = db.localHistoryDao()
    private val downloadedPackDao = db.downloadedPackDao()

    val difficultyLevels: Flow<List<DifficultyLevelEntity>> =
        difficultyDao.observeAllDifficultyLevels()

    val topicsWithTranslations: Flow<List<TopicWithTranslations>> =
        topicDao.observeAllTopicsWithTranslations()

    val allQuestions: Flow<List<QuestionItem>> =
        questionDao.observeAllQuestions().map { list -> list.map { it.toDomain() } }

    val activeSession: Flow<SavedSessionEntity?> = savedSessionDao.observeActiveSession()
    val localHistory: Flow<List<LocalHistoryEntity>> = localHistoryDao.observeAll()
    val downloadedPacks: Flow<List<DownloadedPackEntity>> = downloadedPackDao.observeAll()

    fun searchTopicsMultilingual(query: String): Flow<List<TopicEntity>> =
        topicDao.searchTopicsMultilingual(query)

    fun observeQuestionsWithOptionsByLanguage(languageCode: String): Flow<List<QuestionItem>> =
        questionDao.observeQuestionsWithOptionsByLanguage(languageCode).map { rows ->
            rows.map { it.toDomain() }
        }

    suspend fun getQuestionsWithOptions(
        topic: String,
        language: String,
        difficulty: DifficultyLevel
    ): List<QuestionItem> =
        questionDao.getQuestionsWithOptions(topic, language, difficulty.code).map { it.toDomain() }

    suspend fun upsertQuestion(entity: QuestionEntity) {
        questionDao.upsertWithOptions(entity)
    }

    suspend fun insertQuestions(entities: List<QuestionEntity>) {
        questionDao.insertAllWithOptions(entities)
    }

    suspend fun addCustomTopic(
        name: String,
        languageCode: String,
        categoryName: String = "Custom Topics"
    ): TopicEntity {
        val clean = name.trim()
        val id = "custom_${clean.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(36)}"
        val entity = TopicEntity(
            id = id,
            categoryId = "custom",
            categoryNameEn = categoryName,
            categoryNameBn = "কাস্টম বিষয়",
            nameEn = clean,
            nameBn = clean,
            iconKey = "auto_awesome",
            accentHex = 0xFFF5C542,
            isCustom = true,
            sortOrder = 999
        )
        topicDao.upsertTopic(entity)
        topicDao.upsertTranslations(
            listOf(
                TopicTranslationEntity(
                    id = "${id}_$languageCode",
                    topicId = id,
                    languageCode = languageCode,
                    localizedName = clean,
                    localizedCategoryName = categoryName,
                    keywords = clean.lowercase()
                )
            )
        )
        return entity
    }

    suspend fun seedInitialDataIfNeeded() {
        // 1. Seed 6 difficulty levels with multilingual labels
        difficultyDao.upsertAll(defaultDifficultyEntities())

        // 2. Seed all 13 categories / 120+ bilingual topics + translations
        if (topicDao.countTopics() == 0) {
            val topicEntities = mutableListOf<TopicEntity>()
            val translationEntities = mutableListOf<TopicTranslationEntity>()
            var order = 0
            TopicCatalog.categories.forEach { cat ->
                cat.topics.forEach { item ->
                    topicEntities += TopicEntity(
                        id = item.id,
                        categoryId = cat.id,
                        categoryNameEn = cat.titleEn,
                        categoryNameBn = cat.titleBn,
                        nameEn = item.nameEn,
                        nameBn = item.nameBn,
                        iconKey = cat.iconKey,
                        accentHex = cat.accentHex,
                        isCustom = false,
                        sortOrder = order++
                    )
                    translationEntities += TopicTranslationEntity(
                        id = "${item.id}_en",
                        topicId = item.id,
                        languageCode = "en",
                        localizedName = item.nameEn,
                        localizedCategoryName = cat.titleEn,
                        keywords = item.keywords.joinToString(",")
                    )
                    if (item.nameBn.isNotBlank()) {
                        translationEntities += TopicTranslationEntity(
                            id = "${item.id}_bn",
                            topicId = item.id,
                            languageCode = "bn",
                            localizedName = item.nameBn,
                            localizedCategoryName = cat.titleBn,
                            keywords = item.nameBn
                        )
                    }
                }
            }
            topicDao.upsertTopics(topicEntities)
            topicDao.upsertTranslations(translationEntities)
        }

        // 3. Seed built-in verified questions and their 4 normalized OptionEntity rows
        val seeds = BuiltinQuestionBank.seedQuestions()
        questionDao.insertAllWithOptions(seeds)
    }

    companion object {
        fun defaultDifficultyEntities(): List<DifficultyLevelEntity> = listOf(
            DifficultyLevelEntity("EASY", 0, "Easy", "সহজ", "आसान", 35, 10, 0),
            DifficultyLevelEntity("MEDIUM", 1, "Medium", "মাঝারি", "मध्यम", 30, 15, 2),
            DifficultyLevelEntity("HARD", 2, "Hard", "কঠিন", "कठिन", 25, 20, 5),
            DifficultyLevelEntity("EXPERT", 3, "Expert", "বিশেষজ্ঞ", "विशेषज्ञ", 20, 30, 10),
            DifficultyLevelEntity("MIXED", 4, "Mixed Difficulty", "মিশ্র স্তর", "मिश्रित स्तर", 30, 15, 2),
            DifficultyLevelEntity("PROGRESSIVE", 5, "Progressive Difficulty", "ক্রমান্বয়ে কঠিন", "क्रमिक कठिनाई", 30, 20, 5)
        )
    }
}
