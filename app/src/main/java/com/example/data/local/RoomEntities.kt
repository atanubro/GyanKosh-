package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.example.data.model.DifficultyLevel
import com.example.data.model.QuestionItem
import com.example.data.model.QuestionOrigin
import com.example.data.model.TopicItem
import com.example.data.model.VerificationStatus

@Entity(tableName = "difficulty_levels")
data class DifficultyLevelEntity(
    @PrimaryKey val code: String,
    val sortOrder: Int,
    val labelEn: String,
    val labelBn: String,
    val labelHi: String,
    val defaultTimeSec: Int,
    val defaultPoints: Int,
    val negativePoints: Int
) {
    fun localizedLabel(languageCode: String): String = when (languageCode.lowercase()) {
        "bn" -> labelBn
        "hi" -> labelHi
        else -> labelEn
    }
}

@Entity(
    tableName = "topics",
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["nameEn"])
    ]
)
data class TopicEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val categoryNameEn: String,
    val categoryNameBn: String,
    val nameEn: String,
    val nameBn: String,
    val iconKey: String,
    val accentHex: Long,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toTopicItem(): TopicItem = TopicItem(
        id = id,
        nameEn = nameEn,
        nameBn = nameBn,
        categoryId = categoryId,
        categoryNameEn = categoryNameEn,
        keywords = listOf(nameEn.lowercase(), nameBn.lowercase(), categoryNameEn.lowercase())
    )
}

@Entity(
    tableName = "topic_translations",
    foreignKeys = [
        ForeignKey(
            entity = TopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["topicId", "languageCode"], unique = true),
        Index(value = ["languageCode"]),
        Index(value = ["localizedName"])
    ]
)
data class TopicTranslationEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val languageCode: String,
    val localizedName: String,
    val localizedCategoryName: String,
    val keywords: String
)

@Entity(
    tableName = "questions",
    indices = [
        Index(value = ["topic"]),
        Index(value = ["topicId"]),
        Index(value = ["category"]),
        Index(value = ["language"]),
        Index(value = ["difficulty"]),
        Index(value = ["normalizedHash"], unique = true)
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val topic: String,
    val subtopic: String,
    val category: String,
    val language: String,
    val difficulty: String,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String,
    val sourceReference: String,
    val verificationStatus: String,
    val origin: String,
    val normalizedHash: String,
    val createdAtMillis: Long,
    val topicId: String = "",
    val groupKey: String = ""
) {
    fun toDomain(): QuestionItem = QuestionItem(
        id = id,
        topic = topic,
        subtopic = subtopic,
        category = category,
        language = language,
        difficulty = DifficultyLevel.fromCode(difficulty),
        questionText = questionText,
        optionA = optionA,
        optionB = optionB,
        optionC = optionC,
        optionD = optionD,
        correctIndex = correctIndex.coerceIn(0, 3),
        explanation = explanation,
        sourceReference = sourceReference,
        verificationStatus = VerificationStatus.fromName(verificationStatus),
        origin = QuestionOrigin.fromName(origin),
        createdAtMillis = createdAtMillis
    )

    fun toOptionEntities(): List<OptionEntity> {
        val texts = listOf(optionA, optionB, optionC, optionD)
        val labels = listOf("A", "B", "C", "D")
        return texts.mapIndexed { idx, text ->
            OptionEntity(
                id = "${id}_opt_$idx",
                questionId = id,
                optionIndex = idx,
                optionLabel = labels[idx],
                optionText = text,
                languageCode = language,
                isCorrect = idx == correctIndex
            )
        }
    }
}

@Entity(
    tableName = "question_options",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["questionId", "optionIndex"], unique = true),
        Index(value = ["languageCode"])
    ]
)
data class OptionEntity(
    @PrimaryKey val id: String,
    val questionId: String,
    val optionIndex: Int,
    val optionLabel: String,
    val optionText: String,
    val languageCode: String,
    val isCorrect: Boolean
)

data class TopicWithTranslations(
    @Embedded val topic: TopicEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "topicId"
    )
    val translations: List<TopicTranslationEntity>
) {
    fun localizedTitle(languageCode: String): String {
        return translations.firstOrNull { it.languageCode.equals(languageCode, ignoreCase = true) }
            ?.localizedName
            ?.takeIf { it.isNotBlank() }
            ?: if (languageCode.equals("bn", ignoreCase = true) && topic.nameBn.isNotBlank()) {
                topic.nameBn
            } else {
                topic.nameEn
            }
    }
}

data class QuestionWithOptions(
    @Embedded val question: QuestionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "questionId"
    )
    val options: List<OptionEntity>
) {
    fun toDomain(): QuestionItem {
        val ordered = options.sortedBy { it.optionIndex }
        if (ordered.size == 4) {
            val correctIdx = ordered.indexOfFirst { it.isCorrect }.takeIf { it in 0..3 } ?: question.correctIndex
            return question.toDomain().copy(
                optionA = ordered[0].optionText,
                optionB = ordered[1].optionText,
                optionC = ordered[2].optionText,
                optionD = ordered[3].optionText,
                correctIndex = correctIdx
            )
        }
        return question.toDomain()
    }
}

@Entity(tableName = "saved_sessions")
data class SavedSessionEntity(
    @PrimaryKey val sessionId: String = "active_session",
    val competitionName: String,
    val topic: String,
    val mode: String,
    val currentIndex: Int,
    val totalQuestions: Int,
    val score: Int,
    val payloadJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_history")
data class LocalHistoryEntity(
    @PrimaryKey val attemptId: String,
    val competitionName: String,
    val topic: String,
    val mode: String,
    val difficulty: String,
    val language: String,
    val totalQuestions: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val skippedCount: Int,
    val score: Int,
    val accuracyPercent: Double,
    val timeTakenSeconds: Int,
    val rankLabel: String,
    val detailsJson: String,
    val syncedToCloud: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "downloaded_packs")
data class DownloadedPackEntity(
    @PrimaryKey val packKey: String,
    val topic: String,
    val category: String,
    val language: String,
    val questionCount: Int,
    val downloadedAtMillis: Long
)
