package io.github.retusr43oss.widgets.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val title: String,
    val room: String,
    val startMinute: Int,
    val endMinute: Int,
    val breakAfterMinutes: Int = 10,
)

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons WHERE dayOfWeek = :day ORDER BY startMinute ASC")
    fun observeDay(day: Int): Flow<List<LessonEntity>>

    @Insert
    suspend fun insert(lesson: LessonEntity)

    @Update
    suspend fun update(lesson: LessonEntity)

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :day ORDER BY startMinute ASC")
    suspend fun getDay(day: Int): List<LessonEntity>

    @Query("DELETE FROM lessons WHERE dayOfWeek = :day")
    suspend fun deleteDay(day: Int)

    @Delete
    suspend fun delete(lesson: LessonEntity)

    @Query("DELETE FROM lessons")
    suspend fun deleteAll()
}

@Database(entities = [LessonEntity::class], version = 1, exportSchema = false)
abstract class ScheduleDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao

    companion object {
        @Volatile private var INSTANCE: ScheduleDatabase? = null
        fun get(context: Context): ScheduleDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                ScheduleDatabase::class.java,
                "widgets_schedule.db",
            ).build().also { INSTANCE = it }
        }
    }
}
