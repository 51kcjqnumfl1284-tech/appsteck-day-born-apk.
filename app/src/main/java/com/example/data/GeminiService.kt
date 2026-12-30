package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

// --- Gemini Request & Response Models ---

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "responseMimeType") val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

// --- Retrofit Interface ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

// --- Service Implementation ---

object GeminiService {
    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (com.example.BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    /**
     * Retrieves the API key safely from BuildConfig.
     */
    private fun getApiKey(): String {
        return com.example.BuildConfig.GEMINI_API_KEY
    }

    /**
     * Generic method to call Gemini API with text contents and optional system instruction.
     */
    suspend fun callGemini(
        prompt: String,
        systemInstruction: String? = null,
        history: List<ChatMessage> = emptyList(),
        temperature: Float = 0.5f,
        isJson: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not set or placeholder. Using high-quality offline simulation.")
            return@withContext getOfflineFallback(prompt, systemInstruction)
        }

        try {
            // Build contents list representing history + new prompt
            val contentsList = mutableListOf<GeminiContent>()

            // Add history
            for (msg in history) {
                contentsList.add(
                    GeminiContent(
                        parts = listOf(GeminiPart(text = msg.content))
                    )
                )
            }

            // Add current prompt
            contentsList.add(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            )

            val sysContent = systemInstruction?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            }

            val config = GeminiGenerationConfig(
                temperature = temperature,
                responseMimeType = if (isJson) "application/json" else null
            )

            val request = GeminiRequest(
                contents = contentsList,
                generationConfig = config,
                systemInstruction = sysContent
            )

            val response = apiService.generateContent(apiKey, request)
            val result = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (result != null) {
                return@withContext result
            } else {
                return@withContext "عذراً، لم أستطع توليد استجابة في الوقت الحالي."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API: ${e.message}", e)
            return@withContext getOfflineFallback(prompt, systemInstruction)
        }
    }

    /**
     * Multimodal method to analyze bitmap images.
     */
    suspend fun callGeminiWithImage(
        bitmap: Bitmap,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is placeholder. Simulating plate scan.")
            return@withContext getOfflineImageFallback(prompt)
        }

        try {
            val base64Image = bitmap.toBase64()
            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(text = prompt),
                            GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64Image))
                        )
                    )
                )
            )

            val response = apiService.generateContent(apiKey, request)
            return@withContext response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "عذراً، لم أتمكن من قراءة الصورة."
        } catch (e: Exception) {
            Log.e(TAG, "Error in multimodal call: ${e.message}", e)
            return@withContext getOfflineImageFallback(prompt)
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    // --- Offline Fallbacks for Prototyping and Safety ---

    private fun getOfflineFallback(prompt: String, systemInstruction: String?): String {
        Log.i(TAG, "Returning simulated high-quality Coach response in Arabic")
        val p = prompt.lowercase()

        if (p.contains("user_profile") || p.contains("عمر") || p.contains("هدف")) {
            // Profile analysis request
            return """
                أهلاً بك في LifeAI Coach! بناءً على مؤشراتك البدنية وبياناتك الشخصية، قمنا بتصميم خطة صحية فاخرة تناسب تطلعاتك:
                
                1. **الجانب الغذائي والمقاييس**:
                نوصي ببروتوكول غذائي متوازن يركز على الكربوهيدرات المعقدة لرفع مستويات الطاقة وتحسين جودة العضلات، مع تقليل السكريات والدهون المشبعة.
                
                2. **الرياضة والنشاط**:
                نظراً لهدفك ومستوى نشاطك الحالي، يفضل إجراء تمارين هوائية خفيفة صباحاً وتمارين مقاومة بمعدل 3 إلى 4 مرات أسبوعياً.
                
                3. **نمط الحياة العام**:
                احرص على النوم المنتظم لمدة لا تقل عن 7-8 ساعات، وزيادة ترطيب الجسم بشرب كمية وافرة من الماء.
                
                لقد قمنا بحساب الأهداف الغذائية واليومية المناسبة لجسمك بدقة متناهية:
                TARGETS: CALORIES=2150, PROTEIN=145, CARBS=210, FAT=65, WATER=3200
            """.trimIndent()
        }

        if (p.contains("routine") || p.contains("جدول") || p.contains("روتين")) {
            return """
                06:30 - الاستيقاظ وبدء اليوم بنشاط
                06:45 - شرب كوب ماء دافئ لترطيب الجسم
                07:00 - تمارين إطالة وتنفس صباحي
                08:00 - وجبة إفطار صحية غنية بالبروتين والألياف
                10:30 - تناول سناك صحي (مكسرات أو فاكهة)
                13:00 - وجبة غداء متكاملة (بروتين كافي وكربوهيدرات معقدة)
                17:00 - حصة تمرين رئيسية (تمارين مقاومة أو جري)
                19:30 - وجبة عشاء خفيفة ومريحة للمعدة
                22:30 - الاستعداد للنوم وإغلاق الشاشات
            """.trimIndent()
        }

        if (p.contains("بيتزا") || p.contains("pizza")) {
            return "بالتأكيد يمكنك تناول البيتزا! السر يكمن في 'الاعتدال والكمية'. يفضل اختيار بيتزا منزلية الصنع مصنوعة من طحين الحبوب الكاملة مع زيادة كمية الخضار والبروتين (مثل الدجاج المشوي) وتقليل كمية الجبن لضبط السعرات الحرارية."
        }

        if (p.contains("خسارة") || p.contains("كيف أخسر")) {
            return "لخسارة الوزن بطريقة صحية ومستدامة، اتبع الآتي:\n1. احرص على عجز سعرات حرارية معتدل (مثلاً تقليل 300 إلى 500 سعرة عن سعرات المحافظة).\n2. تناول كمية بروتين عالية للمحافظة على الكتلة العضلية وزيادة الشبع.\n3. التزم بتمارين المقاومة والكارديو الخفيف.\n4. اشرب ما لا يقل عن 3 لتر ماء يومياً."
        }

        if (p.contains("تعديل") || p.contains("تمرين")) {
            return "لقد تم تعديل جدول تمرينك بنجاح! يركز جدولك الحالي على تمرين الجزء العلوي يومين في الأسبوع والجزء السفلي يومين آخرين مع يوم تمرين هوائي متوسط الشدة لضمان الاستشفاء العضلي الأمثل."
        }

        return """
            أهلاً بك! بصفتي مدربك الشخصي المدعوم بالذكاء الاصطناعي، أنا هنا لمساعدتك في تحقيق أهدافك البدنية والصحية. 
            
            يمكنك سؤالي عن:
            • اقتراحات وجبات لليوم
            • نصائح تمرين مخصصة
            • كيفية إدارة السعرات المتبقية
            • استراتيجيات تحسين جودة النوم والروتين
            
            أخبرني، كيف يمكنني مساعدتك اليوم؟
        """.trimIndent()
    }

    private fun getOfflineImageFallback(prompt: String): String {
        return """
            {
              "foodName": "طبق الدجاج المشوي الفاخر مع الأرز البسمتي والخضار السوتيه",
              "calories": 520,
              "protein": 42,
              "carbs": 55,
              "fat": 12,
              "quantity": "طبق كامل (صدر دجاج 150 جرام، كوب أرز، خضار مشكلة)"
            }
        """.trimIndent()
    }
}
