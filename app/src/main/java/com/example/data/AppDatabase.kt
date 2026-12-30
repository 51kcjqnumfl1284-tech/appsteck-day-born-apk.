package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val age: Int = 28,
    val gender: String = "ذكر", // "ذكر" (Male) or "أنثى" (Female)
    val height: Double = 175.0, // cm
    val weight: Double = 75.0,  // kg
    val target: String = "خسارة وزن", // "خسارة وزن", "زيادة عضلات", "المحافظة على الوزن", "تحسين الصحة"
    val activityLevel: String = "نشاط متوسط", // "خامل", "نشاط متوسط", "نشاط عالي"
    val allergies: String = "لا يوجد", // Comma-separated or text
    val favoriteFoods: String = "دجاج، أرز، شوفان، أفوكادو", // Comma-separated or text
    val aiAnalysis: String = "لم يتم إنشاء تحليل ذكي بعد. أكمل ملفك الشخصي واضغط على 'تحليل الذكاء الاصطناعي' للحصول على خطتك المخصصة.",
    val waterTargetMl: Int = 3000,
    val calorieTargetKcal: Int = 2200,
    val proteinTargetG: Int = 140,
    val carbTargetG: Int = 220,
    val fatTargetG: Int = 70
)

@Entity(tableName = "routine_items")
data class RoutineItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: String, // e.g. "06:30"
    val title: String, // e.g. "الاستيقاظ"
    val completed: Boolean = false,
    val isAiGenerated: Boolean = false
)

@Entity(tableName = "food_logs")
data class FoodLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodName: String,
    val calories: Int,
    val protein: Int, // grams
    val carbs: Int,   // grams
    val fat: Int,     // grams
    val mealType: String, // "Breakfast", "Lunch", "Dinner", "Snack"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_logs")
data class WaterLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMl: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "step_logs")
data class StepLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val steps: Int,
    val date: String // e.g., "2026-07-17"
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

// --- Room DAOs ---

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    fun getUserProfileFlow(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 1 LIMIT 1")
    suspend fun getUserProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfile)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_items ORDER BY time ASC")
    fun getAllRoutineItems(): Flow<List<RoutineItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineItem(item: RoutineItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllRoutineItems(items: List<RoutineItem>)

    @Query("DELETE FROM routine_items")
    suspend fun clearAllRoutine()

    @Update
    suspend fun updateRoutineItem(item: RoutineItem)

    @Query("DELETE FROM routine_items WHERE id = :id")
    suspend fun deleteRoutineItemById(id: Long)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_logs ORDER BY timestamp DESC")
    fun getAllFoodLogs(): Flow<List<FoodLog>>

    @Query("SELECT * FROM food_logs WHERE timestamp >= :startOfDay ORDER BY timestamp DESC")
    fun getTodayFoodLogs(startOfDay: Long): Flow<List<FoodLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLog(log: FoodLog)

    @Query("DELETE FROM food_logs WHERE id = :id")
    suspend fun deleteFoodLogById(id: Long)
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_logs WHERE timestamp >= :startOfDay ORDER BY timestamp DESC")
    fun getTodayWaterLogs(startOfDay: Long): Flow<List<WaterLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLog(log: WaterLog)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterLogById(id: Long)
}

@Dao
interface StepDao {
    @Query("SELECT * FROM step_logs WHERE date = :date LIMIT 1")
    suspend fun getStepLogByDate(date: String): StepLog?

    @Query("SELECT * FROM step_logs WHERE date = :date LIMIT 1")
    fun getStepLogByDateFlow(date: String): Flow<StepLog?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStepLog(log: StepLog)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getChatHistory(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatHistory()
}

// --- AppDatabase ---

@Database(
    entities = [
        UserProfile::class,
        RoutineItem::class,
        FoodLog::class,
        WaterLog::class,
        StepLog::class,
        ChatMessage::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun routineDao(): RoutineDao
    abstract fun foodDao(): FoodDao
    abstract fun waterDao(): WaterDao
    abstract fun stepDao(): StepDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lifeai_coach_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
