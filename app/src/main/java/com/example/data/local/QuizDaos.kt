package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DifficultyLevelDao {
    @Query("SELECT * FROM difficulty_levels ORDER BY sortOrder ASC")
    fun observeAllDifficultyLevels(): Flow<List<DifficultyLevelEntity>>

    @Query("SELECT * FROM difficulty_levels WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): DifficultyLevelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(levels: List<DifficultyLevelEntity>)
}

@Dao
interface TopicDao {
    @Query("SELECT * FROM topics ORDER BY sortOrder ASC, nameEn ASC")
    fun observeAllTopics(): Flow<List<TopicEntity>>

    @Transaction
    @Query("SELECT * FROM topics ORDER BY sortOrder ASC, nameEn ASC")
    fun observeAllTopicsWithTranslations(): Flow<List<TopicWithTranslations>>

    @Query("SELECT * FROM topics WHERE categoryId = :categoryId ORDER BY sortOrder ASC")
    fun observeTopicsByCategory(categoryId: String): Flow<List<TopicEntity>>

    @Query(
        """
        SELECT DISTINCT t.* FROM topics t
        LEFT JOIN topic_translations tr ON t.id = tr.topicId
        WHERE LOWER(t.nameEn) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(t.nameBn) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(t.categoryNameEn) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(tr.localizedName) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(tr.keywords) LIKE '%' || LOWER(:query) || '%'
        ORDER BY t.sortOrder ASC
        """
    )
    fun searchTopicsMultilingual(query: String): Flow<List<TopicEntity>>

    @Query("SELECT COUNT(*) FROM topics")
    suspend fun countTopics(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopics(topics: List<TopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopic(topic: TopicEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslations(translations: List<TopicTranslationEntity>)

    @Query("DELETE FROM topics WHERE id = :topicId AND isCustom = 1")
    suspend fun deleteCustomTopic(topicId: String)
}

@Dao
interface OptionDao {
    @Query("SELECT * FROM question_options WHERE questionId = :questionId ORDER BY optionIndex ASC")
    fun observeOptionsForQuestion(questionId: String): Flow<List<OptionEntity>>

    @Query("SELECT * FROM question_options WHERE questionId = :questionId ORDER BY optionIndex ASC")
    suspend fun getOptionsForQuestion(questionId: String): List<OptionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOptions(options: List<OptionEntity>)

    @Query("DELETE FROM question_options WHERE questionId = :questionId")
    suspend fun deleteOptionsForQuestion(questionId: String)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY createdAtMillis DESC")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Transaction
    @Query("SELECT * FROM questions WHERE language = :language ORDER BY createdAtMillis DESC")
    fun observeQuestionsWithOptionsByLanguage(language: String): Flow<List<QuestionWithOptions>>

    @Transaction
    @Query(
        """
        SELECT * FROM questions
        WHERE LOWER(topic) = LOWER(:topic)
          AND language = :language
          AND (:difficulty = 'MIXED' OR :difficulty = 'PROGRESSIVE' OR difficulty = :difficulty)
        ORDER BY createdAtMillis ASC
        """
    )
    suspend fun getQuestionsWithOptions(
        topic: String,
        language: String,
        difficulty: String
    ): List<QuestionWithOptions>

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE language = :language")
    fun observeCountByLanguage(language: String): Flow<Int>

    @Query("SELECT * FROM questions WHERE LOWER(topic) = LOWER(:topic) AND language = :language ORDER BY createdAtMillis ASC")
    suspend fun getByTopicAndLanguage(topic: String, language: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE LOWER(topic) LIKE '%' || LOWER(:keyword) || '%' OR LOWER(category) LIKE '%' || LOWER(:keyword) || '%'")
    suspend fun searchByTopicOrCategory(keyword: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE origin = :origin ORDER BY createdAtMillis DESC")
    suspend fun getByOrigin(origin: String): List<QuestionEntity>

    @Query("SELECT * FROM questions ORDER BY createdAtMillis DESC")
    suspend fun getAllSnapshot(): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<QuestionEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: QuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOptionsInternal(options: List<OptionEntity>)

    @Transaction
    suspend fun upsertWithOptions(question: QuestionEntity) {
        upsert(question)
        upsertOptionsInternal(question.toOptionEntities())
    }

    @Transaction
    suspend fun insertAllWithOptions(items: List<QuestionEntity>) {
        val insertedRowIds = insertAll(items)
        val optionsToInsert = mutableListOf<OptionEntity>()
        items.forEachIndexed { idx, q ->
            if (insertedRowIds.getOrNull(idx) != -1L) {
                optionsToInsert += q.toOptionEntities()
            }
        }
        if (optionsToInsert.isNotEmpty()) {
            upsertOptionsInternal(optionsToInsert)
        }
    }

    @Update
    suspend fun update(item: QuestionEntity)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE questions SET verificationStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)
}

@Dao
interface SavedSessionDao {
    @Query("SELECT * FROM saved_sessions WHERE sessionId = 'active_session' LIMIT 1")
    fun observeActiveSession(): Flow<SavedSessionEntity?>

    @Query("SELECT * FROM saved_sessions WHERE sessionId = 'active_session' LIMIT 1")
    suspend fun getActiveSession(): SavedSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: SavedSessionEntity)

    @Query("DELETE FROM saved_sessions WHERE sessionId = 'active_session'")
    suspend fun clearActiveSession()
}

@Dao
interface LocalHistoryDao {
    @Query("SELECT * FROM local_history ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<LocalHistoryEntity>>

    @Query("SELECT * FROM local_history ORDER BY createdAtMillis DESC")
    suspend fun getAllSnapshot(): List<LocalHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: LocalHistoryEntity)

    @Query("UPDATE local_history SET syncedToCloud = 1 WHERE attemptId = :attemptId")
    suspend fun markSynced(attemptId: String)
}

@Dao
interface DownloadedPackDao {
    @Query("SELECT * FROM downloaded_packs ORDER BY downloadedAtMillis DESC")
    fun observeAll(): Flow<List<DownloadedPackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: DownloadedPackEntity)
}
