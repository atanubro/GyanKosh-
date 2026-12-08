package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DifficultyLevelEntity::class,
        TopicEntity::class,
        TopicTranslationEntity::class,
        QuestionEntity::class,
        OptionEntity::class,
        SavedSessionEntity::class,
        LocalHistoryEntity::class,
        DownloadedPackEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QuizDatabase : RoomDatabase() {
    abstract fun difficultyLevelDao(): DifficultyLevelDao
    abstract fun topicDao(): TopicDao
    abstract fun optionDao(): OptionDao
    abstract fun questionDao(): QuestionDao
    abstract fun savedSessionDao(): SavedSessionDao
    abstract fun localHistoryDao(): LocalHistoryDao
    abstract fun downloadedPackDao(): DownloadedPackDao

    companion object {
        @Volatile
        private var INSTANCE: QuizDatabase? = null

        fun getInstance(context: Context): QuizDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuizDatabase::class.java,
                    "gyankosh_quiz_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
