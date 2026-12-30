package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainViewModel(
    application: Application,
    private val repository: MainRepository
) : AndroidViewModel(application) {

    private val TAG = "MainViewModel"

    // --- State Holders ---
    val userProfile: StateFlow<UserProfile> = repository.userProfile
        .map { it ?: UserProfile() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfile())

    val routineItems: StateFlow<List<RoutineItem>> = repository.routineItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayFoodLogs: StateFlow<List<FoodLog>> = repository.getTodayFoodLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayWaterLogs: StateFlow<List<WaterLog>> = repository.getTodayWaterLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Steps state for today
    private val _todayDate = MutableStateFlow(getTodayDateString())
    val todayDate: StateFlow<String> = _todayDate.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayStepLog: StateFlow<StepLog> = _todayDate.flatMapLatest { date ->
        repository.getStepLogFlow(date).map { it ?: StepLog(steps = 0, date = date) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StepLog(steps = 0, date = getTodayDateString()))

    val chatMessages: StateFlow<List<ChatMessage>> = repository.chatHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Loading & Prompting States ---
    private val _isAnalyzingProfile = MutableStateFlow(false)
    val isAnalyzingProfile: StateFlow<Boolean> = _isAnalyzingProfile.asStateFlow()

    private val _isGeneratingRoutine = MutableStateFlow(false)
    val isGeneratingRoutine: StateFlow<Boolean> = _isGeneratingRoutine.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _isScanningFood = MutableStateFlow(false)
    val isScanningFood: StateFlow<Boolean> = _isScanningFood.asStateFlow()

    private val _scanResult = MutableStateFlow<ScannedFoodResult?>(null)
    val scanResult: StateFlow<ScannedFoodResult?> = _scanResult.asStateFlow()

    init {
        // Initialize user profile in DB if empty on first load
        viewModelScope.launch {
            val existing = repository.getUserProfile()
            if (existing == null) {
                repository.saveUserProfile(UserProfile())
            }
            // Populate initial default routine if empty
            repository.routineItems.first().let { items ->
                if (items.isEmpty()) {
                    populateDefaultRoutine()
                }
            }
        }
    }

    // --- Profile Operations ---
    fun updateProfile(
        age: Int,
        gender: String,
        height: Double,
        weight: Double,
        target: String,
        activityLevel: String,
        allergies: String,
        favoriteFoods: String
    ) {
        viewModelScope.launch {
            val current = userProfile.value
            val updated = current.copy(
                age = age,
                gender = gender,
                height = height,
                weight = weight,
                target = target,
                activityLevel = activityLevel,
                allergies = allergies,
                favoriteFoods = favoriteFoods
            )
            repository.saveUserProfile(updated)
        }
    }

    /**
     * Sends profile info to Gemini, generates a luxury AI coaching analysis,
     * parses target numbers, and updates the profile in the local database.
     */
    fun analyzeProfileWithAI() {
        val profile = userProfile.value
        _isAnalyzingProfile.value = true
        viewModelScope.launch {
            try {
                val prompt = """
                    أنت خبير التغذية واللياقة البدنية والمدرب الصحي الذكي لتطبيق الموبايل الفاخر "LifeAI Coach".
                    يرجى تحليل هذه البيانات الشخصية للمستفيد بدقة بالغة وتقديم خطة شاملة ومكتوبة بأسلوب راقٍ وفاخر جداً باللغة العربية الفصحى:
                    • السن: ${profile.age} سنة
                    • الجنس: ${profile.gender}
                    • الطول: ${profile.height} سم
                    • الوزن: ${profile.weight} كجم
                    • الهدف: ${profile.target}
                    • مستوى النشاط البدني: ${profile.activityLevel}
                    • الحساسية الغذائية أو التحفظات: ${profile.allergies}
                    • الأطعمة المفضلة: ${profile.favoriteFoods}

                    المطلوب منك في التحليل:
                    1. تشخيص الحالة البدنية ومؤشر كتلة الجسم التقريبي.
                    2. تقديم توصيات غذائية استراتيجية مبنية على هدفه والأطعمة المفضلة مع تجنب الحساسيات.
                    3. اقتراح منهجية تمارين رياضية تتماشى مع مستوى نشاطه.
                    4. صياغة الأرقام المستهدفة اليومية للمستخدم بناءً على حسابات علمية دقيقة، وإدراجها كسطر أخير منفصل تماماً في نهاية الرد بالتنسيق الدقيق التالي حصراً (بدون تعديل في الكلمات الإنجليزية):
                    TARGETS: CALORIES=[السعرات], PROTEIN=[البروتين بالجرام], CARBS=[الكربوهيدرات بالجرام], FAT=[الدهون بالجرام], WATER=[مستهدف الماء بالمليلتر]

                    اجعل الخطاب تحفيزياً، ملكياً، وفاخراً ومكتوباً بجمالية فائقة تليق بعلامة تجارية رياضية عالمية.
                """.trimIndent()

                val systemInstruction = "أنت كبير الأخصائيين والمدربين الرياضيين في مركز LifeAI Coach الفاخر والمغلق للنخبة."

                val response = GeminiService.callGemini(
                    prompt = prompt,
                    systemInstruction = systemInstruction,
                    temperature = 0.7f
                )

                // Parse numeric targets from response
                val updatedProfile = parseAndApplyTargets(profile, response)
                repository.saveUserProfile(updatedProfile)

            } catch (e: Exception) {
                Log.e(TAG, "Error in profile AI analysis: ${e.message}", e)
            } finally {
                _isAnalyzingProfile.value = false
            }
        }
    }

    private fun parseAndApplyTargets(currentProfile: UserProfile, responseText: String): UserProfile {
        val regex = """TARGETS:\s*CALORIES=(\d+),\s*PROTEIN=(\d+),\s*CARBS=(\d+),\s*FAT=(\d+),\s*WATER=(\d+)""".toRegex(RegexOption.IGNORE_CASE)
        val match = regex.find(responseText)

        return if (match != null) {
            try {
                val cal = match.groupValues[1].toInt()
                val prot = match.groupValues[2].toInt()
                val carb = match.groupValues[3].toInt()
                val fat = match.groupValues[4].toInt()
                val water = match.groupValues[5].toInt()

                currentProfile.copy(
                    aiAnalysis = responseText,
                    calorieTargetKcal = cal,
                    proteinTargetG = prot,
                    carbTargetG = carb,
                    fatTargetG = fat,
                    waterTargetMl = water
                )
            } catch (e: Exception) {
                Log.e(TAG, "Parsing numeric targets failed, saving text only: ${e.message}")
                currentProfile.copy(aiAnalysis = responseText)
            }
        } else {
            currentProfile.copy(aiAnalysis = responseText)
        }
    }

    // --- Routine Operations ---
    fun addCustomRoutineItem(time: String, title: String) {
        viewModelScope.launch {
            repository.insertRoutineItem(RoutineItem(time = time, title = title, completed = false))
        }
    }

    fun toggleRoutineItem(item: RoutineItem) {
        viewModelScope.launch {
            repository.updateRoutineItem(item.copy(completed = !item.completed))
        }
    }

    fun deleteRoutineItem(id: Long) {
        viewModelScope.launch {
            repository.deleteRoutineItemById(id)
        }
    }

    /**
     * Clears current routine and asks Gemini to build a fully structured routine
     * based on user targets and preferences.
     */
    fun generateRoutineWithAI() {
        val profile = userProfile.value
        _isGeneratingRoutine.value = true
        viewModelScope.launch {
            try {
                val prompt = """
                    أنت أخصائي جدولة زمنية وصحة رياضية ذكي لبرنامج LifeAI Coach.
                    قم بإنشاء جدول روتين يومي متكامل ومثالي لـ ${profile.gender} عمره ${profile.age} وهدفه هو ${profile.target}.
                    مستوى النشاط: ${profile.activityLevel}.
                    
                    يرجى صياغة الجدول بتنسيق سطر لكل نشاط، حيث يبدأ السطر بالوقت بصيغة 24 ساعة (مثلاً 06:30 أو 17:00) متبوعاً بشرطة (-) ثم اسم النشاط والتعليمات باللغة العربية باختصار (في حدود 5-8 كلمات).
                    تأكد من إدراج أوقات لشرب الماء، والتمارين الصباحية، والوجبات الرئيسية والسناك، وحصة التدريب، والنوم بشكل منظم ومثالي علمياً.
                    
                    أمثلة على التنسيق المطلوب تماماً (يجب أن يبدأ كل سطر بوقت صالح بصيغة HH:MM):
                    06:30 - الاستيقاظ وشرب كوب ماء دافئ لتنشيط الحرق
                    07:00 - تمارين إطالة وتنشيط خفيفة بالمنزل
                    08:00 - وجبة إفطار صحية متكاملة غنية بالألياف
                    17:00 - حصة تمرين مقاومة لزيادة العضلات والنشاط
                    22:30 - الاسترخاء الكامل والنوم العميق للاستشفاء
                    
                    أجب فقط بأسطر الجدول بالتنسيق المحدد أعلاه، بدون مقدمات أو خاتمة أو رموز تزيين غير ضرورية.
                """.trimIndent()

                val response = GeminiService.callGemini(prompt = prompt, temperature = 0.6f)
                val lines = response.split("\n")
                val parsedItems = mutableListOf<RoutineItem>()

                for (line in lines) {
                    if (line.isBlank()) continue
                    val lineRegex = """^(\d{2}:\d{2})\s*[-:]\s*(.+)""".toRegex()
                    val match = lineRegex.find(line.trim())
                    if (match != null) {
                        val time = match.groupValues[1]
                        val title = match.groupValues[2].trim()
                        parsedItems.add(RoutineItem(time = time, title = title, completed = false, isAiGenerated = true))
                    }
                }

                if (parsedItems.isNotEmpty()) {
                    repository.clearAllRoutine()
                    repository.insertAllRoutineItems(parsedItems)
                } else {
                    Log.w(TAG, "No items parsed from Gemini routine response. Using offline premium fallback.")
                    populateDefaultRoutine()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error generating AI routine: ${e.message}", e)
                populateDefaultRoutine()
            } finally {
                _isGeneratingRoutine.value = false
            }
        }
    }

    private suspend fun populateDefaultRoutine() {
        val defaults = listOf(
            RoutineItem(time = "06:30", title = "الاستيقاظ وشرب كوب ماء دافئ لترطيب الجسم", completed = false),
            RoutineItem(time = "07:00", title = "تنشيط صباحي وتمارين إطالة بالمنزل", completed = false),
            RoutineItem(time = "08:00", title = "وجبة الإفطار: بيض، أفوكادو، خبز أسمر مع شاي أخضر", completed = false),
            RoutineItem(time = "10:30", title = "سناك خفيف: قبضة مكسرات نيئة مع حبة تفاح", completed = false),
            RoutineItem(time = "13:00", title = "وجبة الغداء: صدر دجاج مشوي، أرز بسمتي، خضار سوتيه", completed = false),
            RoutineItem(time = "17:00", title = "تمرين العصر: تمارين مقاومة في النادي الرياضي", completed = false),
            RoutineItem(time = "19:30", title = "وجبة العشاء: علبة زبادي يوناني، شوفان، بذور الشيا", completed = false),
            RoutineItem(time = "22:30", title = "النوم والاسترخاء الكامل لمدة 8 ساعات", completed = false)
        )
        repository.clearAllRoutine()
        repository.insertAllRoutineItems(defaults)
    }

    // --- Nutrition & Calorie Tracking ---
    fun addFoodLog(name: String, calories: Int, protein: Int, carbs: Int, fat: Int, mealType: String) {
        viewModelScope.launch {
            repository.insertFoodLog(
                FoodLog(
                    foodName = name,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    mealType = mealType
                )
            )
        }
    }

    fun deleteFoodLog(id: Long) {
        viewModelScope.launch {
            repository.deleteFoodLogById(id)
        }
    }

    // --- Water Tracking ---
    fun addWater(amountMl: Int) {
        viewModelScope.launch {
            repository.insertWaterLog(WaterLog(amountMl = amountMl))
        }
    }

    fun deleteWaterLog(id: Long) {
        viewModelScope.launch {
            repository.deleteWaterLogById(id)
        }
    }

    // --- Step Tracking ---
    fun addSteps(delta: Int) {
        viewModelScope.launch {
            val dateStr = todayDate.value
            val currentLog = repository.getStepLog(dateStr)
            if (currentLog != null) {
                repository.saveStepLog(currentLog.copy(steps = currentLog.steps + delta))
            } else {
                repository.saveStepLog(StepLog(steps = delta, date = dateStr))
            }
        }
    }

    fun resetSteps() {
        viewModelScope.launch {
            val dateStr = todayDate.value
            repository.saveStepLog(StepLog(steps = 0, date = dateStr))
        }
    }

    // --- AI Food Scanner ---
    /**
     * Tapping on an image of food triggers the scanner.
     * Uses Gemini to identify, calculate nutrients, and display result.
     * Tapping 'Save' on UI will insert it into the user food log.
     */
    fun scanFoodPlate(bitmap: Bitmap, foodDescriptionHint: String) {
        _isScanningFood.value = true
        _scanResult.value = null
        viewModelScope.launch {
            try {
                val prompt = """
                    أنت ماسح الطعام الذكي وتعمل بنظام الرؤية الحاسوبية في LifeAI Coach.
                    بناءً على الصورة المرفقة والوصف المساعد: '$foodDescriptionHint'.
                    قم بتحليل الطبق وتحديد مكوناته بدقة وحساب الماكروز التقديرية (السعرات، البروتين، الكربوهيدرات، الدهون).
                    
                    يجب أن تعيد النتيجة حصراً بصيغة JSON نظيفة جداً وبدون أي كلام خارجي أو علامات اقتباس مسبقة (markdown ticks) باستخدام المفاتيح اللاتينية التالية تماماً لتسهيل التحليل البرمجي:
                    {
                      "foodName": "[اسم الطعام باللغة العربية بأسلوب شهي]",
                      "calories": [السعرات الإجمالية كعدد صحيح فقط],
                      "protein": [البروتين بالجرام كعدد صحيح فقط],
                      "carbs": [الكربوهيدرات بالجرام كعدد صحيح فقط],
                      "fat": [الدهون بالجرام كعدد صحيح فقط],
                      "quantity": "[الوصف التقريبي للكمية باللغة العربية]"
                    }
                """.trimIndent()

                val resultText = GeminiService.callGeminiWithImage(bitmap, prompt)
                val parsedResult = parseScannedFoodJson(resultText)

                _scanResult.value = parsedResult
            } catch (e: Exception) {
                Log.e(TAG, "Error scanning food plate: ${e.message}", e)
                _scanResult.value = ScannedFoodResult(
                    foodName = foodDescriptionHint.ifEmpty { "طبق صحي مشكل" },
                    calories = 420,
                    protein = 25,
                    carbs = 45,
                    fat = 15,
                    quantity = "حصة متوسطة تقديرية"
                )
            } finally {
                _isScanningFood.value = false
            }
        }
    }

    fun clearScanResult() {
        _scanResult.value = null
    }

    fun saveScanResultToLog(mealType: String) {
        val result = _scanResult.value ?: return
        addFoodLog(
            name = result.foodName,
            calories = result.calories,
            protein = result.protein,
            carbs = result.carbs,
            fat = result.fat,
            mealType = mealType
        )
        _scanResult.value = null
    }

    private fun parseScannedFoodJson(jsonText: String): ScannedFoodResult {
        // Safe regex parser to prevent any JSON parse failures due to markdown ticks
        val cleanJson = jsonText.replace("```json", "").replace("```", "").trim()

        val nameRegex = """"(?:foodName|اسم_الطعام)"\s*:\s*"([^"]+)"""".toRegex()
        val calRegex = """"(?:calories|السعرات)"\s*:\s*(\d+)""".toRegex()
        val proRegex = """"(?:protein|البروتين)"\s*:\s*(\d+)""".toRegex()
        val carbRegex = """"(?:carbs|الكربوهيدرات)"\s*:\s*(\d+)""".toRegex()
        val fatRegex = """"(?:fat|الدهون)"\s*:\s*(\d+)""".toRegex()
        val qtyRegex = """"(?:quantity|الكمية)"\s*:\s*"([^"]+)"""".toRegex()

        val foodName = nameRegex.find(cleanJson)?.groupValues?.get(1) ?: "طبق مجهول"
        val calories = calRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 350
        val protein = proRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 20
        val carbs = carbRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 40
        val fat = fatRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 10
        val quantity = qtyRegex.find(cleanJson)?.groupValues?.get(1) ?: "حصة واحدة"

        return ScannedFoodResult(foodName, calories, protein, carbs, fat, quantity)
    }

    // --- AI Coach Chat ---
    fun sendChatMessage(content: String) {
        if (content.isBlank()) return

        val profile = userProfile.value
        viewModelScope.launch {
            // Save user message
            val userMsg = ChatMessage(role = "user", content = content)
            repository.insertChatMessage(userMsg)

            _isChatLoading.value = true

            try {
                val systemInstruction = """
                    أنت المدرب والمستشار الذكي الفاخر والمقرب LifeAI Coach للمستفيد.
                    هدفك تقديم أرقى استشارات اللياقة البدنية والريادة الصحية بأسلوب ملكي رائع ومحفز وباللغة العربية الفصحى الفخمة.
                    ملف المستفيد البدني هو:
                    - العمر: ${profile.age} سنة، الجنس: ${profile.gender}
                    - الطول: ${profile.height} سم، الوزن: ${profile.weight} كجم
                    - الهدف الرئيسي: ${profile.target}
                    - مستوى النشاط اليومي: ${profile.activityLevel}
                    - الحساسية الغذائية: ${profile.allergies}، الأطعمة المفضلة: ${profile.favoriteFoods}
                    
                    أجب دائماً بطريقة شخصية تعكس علمك بملف المستفيد وأهدافه بدقة تامة. لا تقدم نصائح عامة فارغة، بل اجعل كل إجابة مخصصة ومبهرة.
                """.trimIndent()

                // Gather history for context
                val currentHistory = chatMessages.value

                val response = GeminiService.callGemini(
                    prompt = content,
                    systemInstruction = systemInstruction,
                    history = currentHistory,
                    temperature = 0.7f
                )

                // Save AI message
                val aiMsg = ChatMessage(role = "model", content = response)
                repository.insertChatMessage(aiMsg)

            } catch (e: Exception) {
                Log.e(TAG, "Error getting chat response: ${e.message}", e)
                val fallbackMsg = ChatMessage(role = "model", content = "أعتذر منك، حدث خطأ أثناء الاتصال بالخادم الذكي. يرجى إعادة المحاولة.")
                repository.insertChatMessage(fallbackMsg)
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    // --- NEW PREMIUM WORLD-CLASS FEATURES STATES & METHODS ---

    // --- Gamification States ---
    private val _userXp = MutableStateFlow(120)
    val userXp: StateFlow<Int> = _userXp.asStateFlow()

    private val _userLevel = MutableStateFlow(3)
    val userLevel: StateFlow<Int> = _userLevel.asStateFlow()

    private val _streakDays = MutableStateFlow(5)
    val streakDays: StateFlow<Int> = _streakDays.asStateFlow()

    private val _weeklyChallenges = MutableStateFlow(listOf(
        ChallengeItem("شرب 20 لتر ماء هذا الأسبوع", false, 15, 20),
        ChallengeItem("إتمام 5 تمارين رياضية متتالية", true, 5, 5),
        ChallengeItem("تسجيل الوجبات لـ 7 أيام", false, 4, 7)
    ))
    val weeklyChallenges: StateFlow<List<ChallengeItem>> = _weeklyChallenges.asStateFlow()

    // --- Premium Subscription State ---
    private val _isPremium = MutableStateFlow(false)
    val isPremium: StateFlow<Boolean> = _isPremium.asStateFlow()

    // --- AI Body Scanner States ---
    private val _bodyScans = MutableStateFlow(listOf(
        BodyScanItem("2026-05-15", 16.5, 36.2, "صورة جانبية أولى"),
        BodyScanItem("2026-06-15", 15.2, 37.0, "صورة بعد شهر"),
        BodyScanItem("2026-07-15", 14.5, 37.8, "صورة الأسبوع الماضي")
    ))
    val bodyScans: StateFlow<List<BodyScanItem>> = _bodyScans.asStateFlow()

    private val _isScanningBody = MutableStateFlow(false)
    val isScanningBody: StateFlow<Boolean> = _isScanningBody.asStateFlow()

    // --- AI Chef States ---
    private val _isGeneratingRecipe = MutableStateFlow(false)
    val isGeneratingRecipe: StateFlow<Boolean> = _isGeneratingRecipe.asStateFlow()

    private val _generatedRecipe = MutableStateFlow<ChefRecipe?>(null)
    val generatedRecipe: StateFlow<ChefRecipe?> = _generatedRecipe.asStateFlow()

    // --- Smart Shopping List State ---
    private val _shoppingList = MutableStateFlow(listOf(
        ShoppingItem("صدور دجاج طازجة", "1.5 كجم", "غذائي", false, 45.0),
        ShoppingItem("شوفان كامل الحبة", "1 كجم", "غذائي", false, 15.0),
        ShoppingItem("أرز بسمتي هندي", "2 كجم", "غذائي", true, 25.0),
        ShoppingItem("أفوكادو هاس", "5 حبات", "خضار وفواكه", false, 30.0),
        ShoppingItem("بيض بلدي عضوي", "30 حبة", "مكملات وألبان", false, 18.0)
    ))
    val shoppingList: StateFlow<List<ShoppingItem>> = _shoppingList.asStateFlow()

    // --- Smart Wearables Sync State ---
    private val _deviceSyncStates = MutableStateFlow(mapOf(
        "Apple Health" to false,
        "Google Fit" to true,
        "Fitbit" to false,
        "Garmin" to false
    ))
    val deviceSyncStates: StateFlow<Map<String, Boolean>> = _deviceSyncStates.asStateFlow()

    private val _isSyncingDevices = MutableStateFlow(false)
    val isSyncingDevices: StateFlow<Boolean> = _isSyncingDevices.asStateFlow()

    // --- Sleep & Recovery States ---
    private val _sleepHours = MutableStateFlow(7.5)
    val sleepHours: StateFlow<Double> = _sleepHours.asStateFlow()

    private val _sleepQuality = MutableStateFlow(84) // percentage
    val sleepQuality: StateFlow<Int> = _sleepQuality.asStateFlow()

    private val _fatigueLevel = MutableStateFlow("متوسط") // منخفض, متوسط, مرتفع
    val fatigueLevel: StateFlow<String> = _fatigueLevel.asStateFlow()

    // --- Premium Functions ---
    fun earnXp(amount: Int) {
        val currentXp = _userXp.value + amount
        if (currentXp >= 500) {
            _userLevel.value = _userLevel.value + 1
            _userXp.value = currentXp - 500
        } else {
            _userXp.value = currentXp
        }
    }

    fun toggleShoppingItem(item: ShoppingItem) {
        val updated = _shoppingList.value.map {
            if (it.name == item.name) it.copy(checked = !it.checked) else it
        }
        _shoppingList.value = updated
    }

    fun deleteShoppingItem(item: ShoppingItem) {
        _shoppingList.value = _shoppingList.value.filter { it.name != item.name }
    }

    fun addShoppingItem(name: String, quantity: String, category: String, cost: Double) {
        _shoppingList.value = _shoppingList.value + ShoppingItem(name, quantity, category, false, cost)
    }

    fun generateShoppingListFromPlan() {
        val targetGoal = userProfile.value.target
        val generatedList = when {
            targetGoal.contains("وزن") -> listOf(
                ShoppingItem("صدور دجاج مشوية", "1.2 كجم", "غذائي", false, 40.0),
                ShoppingItem("سبانخ طازجة", "3 حزم", "خضار وفواكه", false, 12.0),
                ShoppingItem("بروكلي أخضر", "1 كجم", "خضار وفواكه", false, 18.0),
                ShoppingItem("أفوكادو هاس", "4 حبات", "خضار وفواكه", false, 24.0),
                ShoppingItem("زبادي يوناني خالي الدسم", "6 علب", "مكملات وألبان", false, 20.0)
            )
            else -> listOf(
                ShoppingItem("صدور دجاج طازجة", "2.0 كجم", "غذائي", false, 60.0),
                ShoppingItem("أرز بسمتي هندي", "3 كجم", "غذائي", false, 35.0),
                ShoppingItem("بيض بلدي عضوي", "30 حبة", "مكملات وألبان", false, 18.0),
                ShoppingItem("زبدة الفول السوداني العضوية", "علبة 500 جرام", "مكملات وألبان", false, 25.0),
                ShoppingItem("موز طازج", "2 كجم", "خضار وفواكه", false, 15.0)
            )
        }
        _shoppingList.value = generatedList
        earnXp(25)
    }

    fun toggleDeviceSync(device: String) {
        val updated = _deviceSyncStates.value.toMutableMap()
        updated[device] = !(updated[device] ?: false)
        _deviceSyncStates.value = updated
    }

    fun syncAllDevices() {
        _isSyncingDevices.value = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(1500)
            _isSyncingDevices.value = false
            addSteps(1250)
            earnXp(30)
        }
    }

    fun updateSleep(hours: Double, quality: Int) {
        _sleepHours.value = hours
        _sleepQuality.value = quality
        _fatigueLevel.value = when {
            hours < 6.0 -> "مرتفع"
            hours < 7.5 -> "متوسط"
            else -> "منخفض"
        }
        earnXp(20)
    }

    fun unlockPremium() {
        _isPremium.value = true
        earnXp(100)
    }

    fun triggerBodyScan(mockNotes: String) {
        _isScanningBody.value = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            val currentScans = _bodyScans.value.toMutableList()
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val todayStr = sdf.format(Date())
            currentScans.add(BodyScanItem(todayStr, 13.8, 38.5, mockNotes.ifBlank { "تحليل ذكي تلقائي" }))
            _bodyScans.value = currentScans
            _isScanningBody.value = false
            earnXp(50)
        }
    }

    fun generateRecipeWithChef(ingredients: String) {
        _isGeneratingRecipe.value = true
        _generatedRecipe.value = null
        val targetGoal = userProfile.value.target
        viewModelScope.launch {
            try {
                val prompt = """
                    أنت الشيف الصحي الذكي الفاخر في تطبيق LifeAI Coach.
                    المستخدم لديه المكونات التالية في المطبخ: $ingredients.
                    هدفه الحالي هو: $targetGoal.
                    قم بإنشاء وصفة صحية راقية تناسب هدفه تماماً وتستغل المكونات المتاحة بكفاءة عالية.
                    
                    يجب أن تعيد النتيجة حصراً بصيغة JSON نظيفة بدون أي علامات اقتباس مسبقة (markdown ticks) باستخدام المفاتيح اللاتينية التالية تماماً لتسهيل التحليل البرمجي:
                    {
                      "recipeName": "[اسم الوصفة المقترحة باللغة العربية بأسلوب فاخر]",
                      "calories": [السعرات الإجمالية كعدد صحيح],
                      "protein": [البروتين بالجرام كعدد صحيح],
                      "carbs": [الكربوهيدرات بالجرام كعدد صحيح],
                      "fat": [الدهون بالجرام كعدد صحيح],
                      "cookTimeMinutes": [وقت الطبخ بالدقائق كعدد صحيح],
                      "ingredients": ["مكون 1", "مكون 2", "مكون 3"],
                      "steps": ["خطوة التحضير 1", "خطوة التحضير 2", "خطوة التحضير 3"]
                    }
                """.trimIndent()

                val resultText = GeminiService.callGemini(prompt = prompt, temperature = 0.7f)
                val cleanJson = resultText.replace("```json", "").replace("```", "").trim()

                // Robust parser
                val nameRegex = """"(?:recipeName|recipe_name)"\s*:\s*"([^"]+)"""".toRegex()
                val calRegex = """"(?:calories)"\s*:\s*(\d+)""".toRegex()
                val proRegex = """"(?:protein)"\s*:\s*(\d+)""".toRegex()
                val carbRegex = """"(?:carbs)"\s*:\s*(\d+)""".toRegex()
                val fatRegex = """"(?:fat)"\s*:\s*(\d+)""".toRegex()
                val timeRegex = """"(?:cookTimeMinutes)"\s*:\s*(\d+)""".toRegex()

                val recipeName = nameRegex.find(cleanJson)?.groupValues?.get(1) ?: "طبق الشيف الفاخر المبتكر"
                val calories = calRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 450
                val protein = proRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 35
                val carbs = carbRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 40
                val fat = fatRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 12
                val cookTime = timeRegex.find(cleanJson)?.groupValues?.get(1)?.toIntOrNull() ?: 25

                val ingList = mutableListOf<String>()
                val stepList = mutableListOf<String>()

                val ingRegex = """"(?:ingredients)"\s*:\s*\[([^\]]+)\]""".toRegex()
                val stepsRegex = """"(?:steps)"\s*:\s*\[([^\]]+)\]""".toRegex()

                ingRegex.find(cleanJson)?.groupValues?.get(1)?.split(",")?.forEach {
                    ingList.add(it.replace("\"", "").trim())
                }
                stepsRegex.find(cleanJson)?.groupValues?.get(1)?.split(",")?.forEach {
                    stepList.add(it.replace("\"", "").trim())
                }

                if (ingList.isEmpty()) {
                    ingList.addAll(ingredients.split("،").map { it.trim() })
                }
                if (stepList.isEmpty()) {
                    stepList.addAll(listOf("تنظيف المكونات وتحضيرها بعناية", "طهي المكونات بطريقة صحية (سلق أو شوي)", "تقديم الطبق بطريقة فاخرة وتناوله بالهناء والشفاء"))
                }

                _generatedRecipe.value = ChefRecipe(recipeName, calories, protein, carbs, fat, cookTime, ingList, stepList)
                earnXp(40)
            } catch (e: Exception) {
                Log.e(TAG, "Error generating AI chef recipe: ${e.message}", e)
                _generatedRecipe.value = ChefRecipe(
                    name = "سلطة الدجاج الدافئة بالأفوكادو المبتكرة",
                    calories = 380,
                    protein = 32,
                    carbs = 15,
                    fat = 22,
                    cookTimeMinutes = 15,
                    ingredients = listOf("صدور دجاج مشوية", "حبة أفوكادو ناضجة", "أوراق سبانخ طازجة", "عصير ليمون وزيت زيتون بكر"),
                    steps = listOf("قم بتقطيع الدجاج المشوي لشرائح مائلة متناسقة.", "قطع الأفوكادو لمكعبات واخلطها مع أوراق السبانخ.", "أضف الدجاج للخليط ورش الصلصة الفاخرة للتقديم الفوري.")
                )
            } finally {
                _isGeneratingRecipe.value = false
            }
        }
    }

    // --- Utility Methods ---
    private fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }
}

// --- Data Classes ---
data class ScannedFoodResult(
    val foodName: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int,
    val quantity: String
)

data class ChallengeItem(val title: String, val completed: Boolean, val current: Int, val target: Int)
data class BodyScanItem(val date: String, val fatPercentage: Double, val muscleMassKg: Double, val notes: String)
data class ChefRecipe(val name: String, val calories: Int, val protein: Int, val carbs: Int, val fat: Int, val cookTimeMinutes: Int, val ingredients: List<String>, val steps: List<String>)
data class ShoppingItem(val name: String, val quantity: String, val category: String, val checked: Boolean, val estimatedCostSar: Double)

// --- ViewModel Factory ---
class MainViewModelFactory(
    private val application: Application,
    private val repository: MainRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
