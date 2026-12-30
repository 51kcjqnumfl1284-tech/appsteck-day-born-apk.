package com.example.data

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainRepository(private val db: AppDatabase) {

    // --- User Profile ---
    val userProfile: Flow<UserProfile?> = db.userDao().getUserProfileFlow()

    suspend fun getUserProfile(): UserProfile? = db.userDao().getUserProfile()

    suspend fun saveUserProfile(profile: UserProfile) {
        db.userDao().insertOrUpdateProfile(profile)
    }

    // --- Routine ---
    val routineItems: Flow<List<RoutineItem>> = db.routineDao().getAllRoutineItems()

    suspend fun insertRoutineItem(item: RoutineItem) {
        db.routineDao().insertRoutineItem(item)
    }

    suspend fun insertAllRoutineItems(items: List<RoutineItem>) {
        db.routineDao().insertAllRoutineItems(items)
    }

    suspend fun updateRoutineItem(item: RoutineItem) {
        db.routineDao().updateRoutineItem(item)
    }

    suspend fun deleteRoutineItemById(id: Long) {
        db.routineDao().deleteRoutineItemById(id)
    }

    suspend fun clearAllRoutine() {
        db.routineDao().clearAllRoutine()
    }

    // --- Food Logs ---
    val allFoodLogs: Flow<List<FoodLog>> = db.foodDao().getAllFoodLogs()

    fun getTodayFoodLogs(): Flow<List<FoodLog>> {
        return db.foodDao().getTodayFoodLogs(getStartOfToday())
    }

    suspend fun insertFoodLog(log: FoodLog) {
        db.foodDao().insertFoodLog(log)
    }

    suspend fun deleteFoodLogById(id: Long) {
        db.foodDao().deleteFoodLogById(id)
    }

    // --- Water Logs ---
    fun getTodayWaterLogs(): Flow<List<WaterLog>> {
        return db.waterDao().getTodayWaterLogs(getStartOfToday())
    }

    suspend fun insertWaterLog(log: WaterLog) {
        db.waterDao().insertWaterLog(log)
    }

    suspend fun deleteWaterLogById(id: Long) {
        db.waterDao().deleteWaterLogById(id)
    }

    // --- Steps ---
    fun getStepLogFlow(date: String): Flow<StepLog?> {
        return db.stepDao().getStepLogByDateFlow(date)
    }

    suspend fun getStepLog(date: String): StepLog? {
        return db.stepDao().getStepLogByDate(date)
    }

    suspend fun saveStepLog(log: StepLog) {
        db.stepDao().insertOrUpdateStepLog(log)
    }

    // --- Chat ---
    val chatHistory: Flow<List<ChatMessage>> = db.chatDao().getChatHistory()

    suspend fun insertChatMessage(message: ChatMessage) {
        db.chatDao().insertChatMessage(message)
    }

    suspend fun clearChatHistory() {
        db.chatDao().clearChatHistory()
    }

    // --- Helper Utility ---
    private fun getStartOfToday(): Long {
        val cal = java.util.Calendar.getInstance()
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
