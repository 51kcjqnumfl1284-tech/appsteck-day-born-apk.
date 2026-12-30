package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLayout(viewModel: MainViewModel) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val routineItems by viewModel.routineItems.collectAsStateWithLifecycle()
    val todayFoodLogs by viewModel.todayFoodLogs.collectAsStateWithLifecycle()
    val todayWaterLogs by viewModel.todayWaterLogs.collectAsStateWithLifecycle()
    val todayStepLog by viewModel.todayStepLog.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf("dashboard") }
    var showScanScreen by remember { mutableStateOf(false) }

    val isDark = isSystemInDarkTheme()

    BackHandler(enabled = showScanScreen || currentScreen != "dashboard") {
        if (showScanScreen) {
            showScanScreen = false
        } else {
            currentScreen = "dashboard"
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (!showScanScreen) {
                LuxuryBottomBar(
                    currentScreen = currentScreen,
                    onScreenSelected = { currentScreen = it }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
            AnimatedContent(
                targetState = if (showScanScreen) "scanner" else currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith fadeOut(animationSpec = tween(300))
                },
                label = "ScreenTransition"
            ) { targetState ->
                when (targetState) {
                    "dashboard" -> DashboardScreen(
                        userProfile = userProfile,
                        todayFoodLogs = todayFoodLogs,
                        todayWaterLogs = todayWaterLogs,
                        todayStepLog = todayStepLog,
                        viewModel = viewModel,
                        onNavigateToScanner = { showScanScreen = true }
                    )
                    "routine" -> RoutineScreen(
                        routineItems = routineItems,
                        viewModel = viewModel
                    )
                    "nutrition" -> NutritionScreen(
                        todayFoodLogs = todayFoodLogs,
                        userProfile = userProfile,
                        viewModel = viewModel,
                        onNavigateToScanner = { showScanScreen = true }
                    )
                    "chat" -> ChatCoachScreen(
                        chatMessages = chatMessages,
                        viewModel = viewModel
                    )
                    "profile" -> ProfileScreen(
                        userProfile = userProfile,
                        viewModel = viewModel
                    )
                    "scanner" -> ScannerScreen(
                        viewModel = viewModel,
                        onClose = { showScanScreen = false }
                    )
                }
            }
            }
        }
    }
}

// --- Custom Bottom Navigation Bar ---

@Composable
fun LuxuryBottomBar(
    currentScreen: String,
    onScreenSelected: (String) -> Unit
) {
    val items = listOf(
        NavigationItem("dashboard", "الرئيسية", Icons.Default.Dashboard),
        NavigationItem("routine", "الروتين", Icons.Default.Schedule),
        NavigationItem("nutrition", "التغذية", Icons.Default.Restaurant),
        NavigationItem("chat", "المستشار AI", Icons.AutoMirrored.Filled.Chat),
        NavigationItem("profile", "الملف الشخصي", Icons.Default.Person)
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        tonalElevation = 8.dp,
        modifier = Modifier
            .shadow(16.dp, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .testTag("luxury_bottom_bar")
    ) {
        items.forEach { item ->
            val selected = currentScreen == item.id
            val activeColor = MaterialTheme.colorScheme.primary
            val inactiveColor = if (isSystemInDarkTheme()) WarmGray else Color.Gray

            NavigationBarItem(
                selected = selected,
                onClick = { onScreenSelected(item.id) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) activeColor else inactiveColor
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) activeColor else inactiveColor
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ),
                modifier = Modifier.testTag("nav_item_${item.id}")
            )
        }
    }
}

data class NavigationItem(val id: String, val label: String, val icon: ImageVector)

// --- Dashboard Screen ---

@Composable
fun DashboardScreen(
    userProfile: UserProfile,
    todayFoodLogs: List<FoodLog>,
    todayWaterLogs: List<WaterLog>,
    todayStepLog: StepLog,
    viewModel: MainViewModel,
    onNavigateToScanner: () -> Unit
) {
    val scrollState = rememberScrollState()

    // Collect new premium states
    val userXp by viewModel.userXp.collectAsStateWithLifecycle()
    val userLevel by viewModel.userLevel.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()
    val sleepHours by viewModel.sleepHours.collectAsStateWithLifecycle()
    val sleepQuality by viewModel.sleepQuality.collectAsStateWithLifecycle()
    val fatigueLevel by viewModel.fatigueLevel.collectAsStateWithLifecycle()
    val weeklyChallenges by viewModel.weeklyChallenges.collectAsStateWithLifecycle()
    val routineItems by viewModel.routineItems.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()

    var showSleepDialog by remember { mutableStateOf(false) }
    var inputSleepHours by remember { mutableStateOf(sleepHours.toString()) }
    var inputSleepQuality by remember { mutableStateOf(sleepQuality.toFloat()) }

    // Calculations
    val totalCaloriesConsumed = todayFoodLogs.sumOf { it.calories }
    val totalProteinConsumed = todayFoodLogs.sumOf { it.protein }
    val totalCarbsConsumed = todayFoodLogs.sumOf { it.carbs }
    val totalFatConsumed = todayFoodLogs.sumOf { it.fat }
    val totalWaterConsumed = todayWaterLogs.sumOf { it.amountMl }

    // 1. Commitment Rate Calculation
    val routineCompletedCount = routineItems.count { it.completed }
    val routineTotalCount = routineItems.size
    val routineRatio = if (routineTotalCount > 0) routineCompletedCount.toFloat() / routineTotalCount.toFloat() else 0f
    val waterRatio = if (userProfile.waterTargetMl > 0) (totalWaterConsumed.toFloat() / userProfile.waterTargetMl.toFloat()).coerceIn(0f, 1f) else 0f
    val calorieRatio = if (userProfile.calorieTargetKcal > 0) (totalCaloriesConsumed.toFloat() / userProfile.calorieTargetKcal.toFloat()).coerceIn(0f, 1f) else 0f
    val commitmentRate = ((routineRatio + waterRatio + calorieRatio) / 3f * 100f).toInt()

    // 2. Body Energy Calculation (Adaptive)
    val baseEnergy = 100
    val sleepDeficit = (8.0 - sleepHours).coerceAtLeast(0.0)
    val sleepDeduction = (sleepDeficit * 12.0).toInt()
    val stepFactor = (todayStepLog.steps.toFloat() / 15000f).coerceIn(0f, 1f) * 15f
    val nutrientRecharge = (calorieRatio * 20f).toInt()
    val todayEnergy = (baseEnergy - sleepDeduction - stepFactor.toInt() + nutrientRecharge).coerceIn(15, 100)

    // 3. Dynamic Next Workout
    val nextWorkout = when {
        userProfile.target.contains("عضل") -> "تمرين حديد وقوة مجهد (ظهر وبايسبس) - 50 دقيقة"
        userProfile.target.contains("وزن") -> "تمارين حرق دهون مكثفة (Cardio HIIT) - 35 دقيقة"
        else -> "جلسة مرونة، إطالة وهوائي خفيف - 45 دقيقة"
    }

    // Adjust workout dynamically based on fatigue
    val adjustedWorkout = if (fatigueLevel == "مرتفع") {
        "$nextWorkout (مخفف تلقائياً لـ 60% لتجنب الإجهاد ⚠️)"
    } else {
        nextWorkout
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.End
    ) {
        // App Header / Welcome
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateToScanner,
                modifier = Modifier
                    .shadow(4.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .testTag("dashboard_scan_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "مسح طبق الطعام",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPremium) {
                        Box(
                            modifier = Modifier
                                .background(RoyalGold.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                .border(0.5.dp, RoyalGold, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("PREMIUM", fontSize = 9.sp, color = RoyalGold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "LifeAI Coach",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "مرحباً حسين الصمدي 👋",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- PREMIUM LEVEL & XP TRACKING PANEL ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CharcoalDark),
            border = BorderStroke(1.dp, Brush.linearGradient(listOf(RoyalGold.copy(alpha = 0.3f), Color.Transparent)))
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("XP $userXp / 500", fontSize = 11.sp, color = RoyalGold, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الالتزام: $streakDays أيام متتالية 🔥", fontSize = 12.sp, color = Color(0xFFFF8C00), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مستوى الرياضي: $userLevel", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SoftAlabaster)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = (userXp.toFloat() / 500f).coerceIn(0f, 1f))
                            .background(Brush.horizontalGradient(listOf(SatinGold, RoyalGold)))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- INTUITIVE ADAPTIVE DUAL GAUGES (Commitment & Energy) ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Energy Gauge Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .shadow(4.dp, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("طاقة الجسم الحالية", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = CalorieOrange.copy(alpha = 0.15f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = if (todayEnergy > 50) CarbGreen else CalorieOrange,
                                startAngle = -90f,
                                sweepAngle = (todayEnergy.toFloat() / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$todayEnergy%", fontSize = 16.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (todayEnergy > 60) "نشط ومستعد" else "تعب متوسط",
                                fontSize = 8.sp,
                                color = WarmGray
                            )
                        }
                    }
                }
            }

            // Commitment Gauge Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .shadow(4.dp, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("معدل الالتزام اليومي", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = RoyalGold.copy(alpha = 0.15f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = RoyalGold,
                                startAngle = -90f,
                                sweepAngle = (commitmentRate.toFloat() / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$commitmentRate%", fontSize = 16.sp, fontWeight = FontWeight.Black, color = RoyalGold)
                            Text("روتين + غذاء + ماء", fontSize = 8.sp, color = WarmGray)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- ADAPTIVE AI DAILY ADVICE & NOTIFICATION ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("الذكاء الاصطناعي التكيفي (AI Adaptive Advice)", fontSize = 11.sp, color = RoyalGold, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (fatigueLevel == "مرتفع") {
                            "لوحظ انخفاض ساعات نومك لـ ${sleepHours} ساعة مما يسبب إرهاقاً بدنياً متوسطاً. تم تقليل أحمال تمارين الروتين اليومي تلقائياً لمساعدتك على الاستشفاء."
                        } else {
                            "أداءك متقن! نمط نومك البالغ ${sleepHours} ساعة يعزز حرق الدهون والاستشفاء العضلي الفائق. حافظ على مستواك الحالي."
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        lineHeight = 16.sp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Icon(imageVector = Icons.Default.TipsAndUpdates, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(24.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hero Coaching Card (Glassmorphic look)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(16.dp))
                .testTag("hero_coaching_card"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            ),
            border = BorderStroke(1.dp, Brush.linearGradient(listOf(RoyalGold.copy(alpha = 0.5f), Color.Transparent)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "AI Plan", tint = RoyalGold)
                    }
                    Text(
                        text = "تحليل المستشار الصحي الذكي",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = userProfile.aiAnalysis.substringBefore("TARGETS:").trim(),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        viewModel.analyzeProfileWithAI()
                        viewModel.earnXp(40)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.Start)
                        .testTag("update_ai_plan_btn")
                ) {
                    val isAnalyzing by viewModel.isAnalyzingProfile.collectAsStateWithLifecycle()
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("تحديث التحليل ذكياً", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- SLEEP & RECOVERY LOG CARD ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showSleepDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Text("تعديل النوم", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("تحليل النوم والاستشفاء العضلي", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("مستوى التعب", fontSize = 10.sp, color = WarmGray)
                        Text(
                            text = fatigueLevel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (fatigueLevel == "منخفض") CarbGreen else if (fatigueLevel == "متوسط") FatYellow else Color.Red
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("جودة النوم", fontSize = 10.sp, color = WarmGray)
                        Text("$sleepQuality%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ساعات النوم", fontSize = 10.sp, color = WarmGray)
                        Text("$sleepHours س", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ProteinBlue)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- ADAPTIVE EXERCISE RECOMMENDATION ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("توصية التمرين الذكي القادم", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(imageVector = Icons.Default.FitnessCenter, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = adjustedWorkout,
                    fontSize = 12.sp,
                    color = SoftAlabaster,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Progress Rings Section
        Text(
            text = "إحصائيات اليوم",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Steps Progress
            ProgressRingWidget(
                progress = (todayStepLog.steps.toFloat() / 10000f).coerceIn(0f, 1f),
                title = "الخطوات",
                valueText = "${todayStepLog.steps}",
                targetText = "10k",
                color = CarbGreen,
                icon = Icons.AutoMirrored.Filled.DirectionsRun
            )

            // Calories Progress
            ProgressRingWidget(
                progress = (totalCaloriesConsumed.toFloat() / userProfile.calorieTargetKcal.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f),
                title = "السعرات",
                valueText = "$totalCaloriesConsumed",
                targetText = "${userProfile.calorieTargetKcal} kcal",
                color = CalorieOrange,
                icon = Icons.Default.LocalFireDepartment
            )

            // Water Progress
            ProgressRingWidget(
                progress = (totalWaterConsumed.toFloat() / userProfile.waterTargetMl.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f),
                title = "الماء",
                valueText = "${totalWaterConsumed}ml",
                targetText = "${userProfile.waterTargetMl}ml",
                color = WaterTeal,
                icon = Icons.Default.LocalActivity
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Macros Detail Bar
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "المغذيات الكبرى المتبقية (Macro Tracking)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Protein Progress
                MacroItemBar(
                    label = "البروتين",
                    consumed = totalProteinConsumed,
                    target = userProfile.proteinTargetG,
                    color = ProteinBlue
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Carbs Progress
                MacroItemBar(
                    label = "الكربوهيدرات",
                    consumed = totalCarbsConsumed,
                    target = userProfile.carbTargetG,
                    color = CarbGreen
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Fat Progress
                MacroItemBar(
                    label = "الدهون",
                    consumed = totalFatConsumed,
                    target = userProfile.fatTargetG,
                    color = FatYellow
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- WEEKLY CHALLENGES SYSTEM ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("التحديات الأسبوعية النشطة", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(imageVector = Icons.Default.EmojiEvents, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                weeklyChallenges.forEach { challenge ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (challenge.completed) {
                            Box(
                                modifier = Modifier
                                    .background(CarbGreen.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("مكتمل +50 XP", fontSize = 10.sp, color = CarbGreen, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text(
                                text = "التقدم: ${challenge.current} / ${challenge.target}",
                                fontSize = 11.sp,
                                color = WarmGray
                            )
                        }
                        Text(
                            text = challenge.title,
                            fontSize = 12.sp,
                            color = if (challenge.completed) WarmGray else SoftAlabaster,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Quick Controls
        Text(
            text = "إجراءات سريعة",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick water add
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        viewModel.addWater(250)
                        viewModel.earnXp(10)
                    }
                    .testTag("quick_add_water"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalCafe,
                        contentDescription = "شرب ماء",
                        tint = WaterTeal,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("شرب ماء", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("+250 مل", fontSize = 11.sp, color = WarmGray)
                }
            }

            // Quick step add
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        viewModel.addSteps(1000)
                        viewModel.earnXp(15)
                    }
                    .testTag("quick_add_steps"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                        contentDescription = "إضافة خطوات",
                        tint = CarbGreen,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("سير خطوات", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("+1000 خطوة", fontSize = 11.sp, color = WarmGray)
                }
            }

            // Quick reset steps
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.resetSteps() }
                    .testTag("reset_steps_btn"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = "إعادة ضبط",
                        tint = Color.Red,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("تصفير العداد", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("البدء مجدداً", fontSize = 11.sp, color = WarmGray)
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    // --- DIALOG FOR LOGGING SLEEP ---
    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = {
                Text(
                    text = "تسجيل جودة وساعات النوم",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    OutlinedTextField(
                        value = inputSleepHours,
                        onValueChange = { inputSleepHours = it },
                        label = { Text("عدد ساعات نوم الليلة الماضية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "تقييم جودة النوم: ${inputSleepQuality.toInt()}%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Slider(
                        value = inputSleepQuality,
                        onValueChange = { inputSleepQuality = it },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = RoyalGold,
                            activeTrackColor = RoyalGold
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val hours = inputSleepHours.toDoubleOrNull() ?: 7.5
                        viewModel.updateSleep(hours, inputSleepQuality.toInt())
                        showSleepDialog = false
                    }
                ) {
                    Text("تحديث النوم والاستشفاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun ProgressRingWidget(
    progress: Float,
    title: String,
    valueText: String,
    targetText: String,
    color: Color,
    icon: ImageVector
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000, easing = LinearOutSlowInEasing),
        label = "RingProgress"
    )

    Card(
        modifier = Modifier
            .width(105.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = WarmGray
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(64.dp)
            ) {
                // Background Track ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = color.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Foreground active ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = valueText,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "/$targetText",
                fontSize = 9.sp,
                color = WarmGray
            )
        }
    }
}

@Composable
fun MacroItemBar(
    label: String,
    consumed: Int,
    target: Int,
    color: Color
) {
    val progress = if (target > 0) (consumed.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "MacroBarProgress")

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${consumed}g / ${target}g",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = animatedProgress)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// --- Routine Screen ---

@Composable
fun RoutineScreen(
    routineItems: List<RoutineItem>,
    viewModel: MainViewModel
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var inputTime by remember { mutableStateOf("08:00") }
    var inputTitle by remember { mutableStateOf("") }

    val isGenerating by viewModel.isGeneratingRoutine.collectAsStateWithLifecycle()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_routine_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة مهمة روتينية")
            }
        },
        containerColor = Color.Transparent
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { viewModel.generateRoutineWithAI() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("ai_routine_generate_btn")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("توليد ذكي بالذكاء الاصطناعي", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Text(
                    text = "الروتين اليومي الذكي",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Text(
                text = "نظام منظم يومياً ومجدول بدقة لتحسين روتينك البدني والصحي",
                fontSize = 12.sp,
                color = WarmGray,
                textAlign = TextAlign.Right,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            if (routineItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = WarmGray.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا توجد مهام روتينية بعد. اضغط على التوليد الذكي أو أضف يدوياً.",
                            fontSize = 13.sp,
                            color = WarmGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(routineItems, key = { it.id }) { item ->
                        RoutineItemRow(
                            item = item,
                            onToggle = { viewModel.toggleRoutineItem(item) },
                            onDelete = { viewModel.deleteRoutineItem(item.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    text = "إضافة مهمة روتينية",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    OutlinedTextField(
                        value = inputTime,
                        onValueChange = { inputTime = it },
                        label = { Text("الوقت (مثال 07:30)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_time_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputTitle,
                        onValueChange = { inputTitle = it },
                        label = { Text("النشاط أو المهمة") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_title_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputTitle.isNotBlank()) {
                            viewModel.addCustomRoutineItem(inputTime, inputTitle)
                            inputTitle = ""
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("routine_save_confirm")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun RoutineItemRow(
    item: RoutineItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("routine_item_${item.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (item.completed) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(12.dp),
        border = if (item.isAiGenerated) {
            BorderStroke(1.dp, RoyalGold.copy(alpha = 0.3f))
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Delete
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_routine_${item.id}")) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "حذف الروتين",
                    tint = Color.Red.copy(alpha = 0.6f)
                )
            }

            // Details and Check
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.isAiGenerated) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Routine",
                                tint = RoyalGold,
                                modifier = Modifier
                                    .size(12.dp)
                                    .padding(end = 4.dp)
                            )
                        }
                        Text(
                            text = item.time,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = item.title,
                        fontSize = 13.sp,
                        color = if (item.completed) WarmGray else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        fontWeight = if (item.completed) FontWeight.Normal else FontWeight.Medium
                    )
                }

                Checkbox(
                    checked = item.completed,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = WarmGray
                    ),
                    modifier = Modifier.testTag("check_routine_${item.id}")
                )
            }
        }
    }
}

// --- Nutrition Screen ---

@Composable
fun NutritionScreen(
    todayFoodLogs: List<FoodLog>,
    userProfile: UserProfile,
    viewModel: MainViewModel,
    onNavigateToScanner: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf("") }
    var inputCalories by remember { mutableStateOf("") }
    var inputProtein by remember { mutableStateOf("") }
    var inputCarbs by remember { mutableStateOf("") }
    var inputFat by remember { mutableStateOf("") }
    var inputMealType by remember { mutableStateOf("الإفطار") }

    var selectedTab by remember { mutableStateOf(0) } // 0: سجل الوجبات, 1: طاهي المطبخ الذكي, 2: قائمة التسوق

    val totalCalories = todayFoodLogs.sumOf { it.calories }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.End
    ) {
        // Upper Title Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedTab == 0) {
                Button(
                    onClick = onNavigateToScanner,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("launch_scanner_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("مسح الطعام بالذكاء الاصطناعي (AI Camera)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Text(
                text = "متابعة التغذية والصحة",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Luxury Tab Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalDark, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val tabs = listOf("قائمة التسوق", "طاهي المطبخ AI", "سجل التغذية")
            tabs.forEachIndexed { index, title ->
                val actualIndex = 2 - index // Arabic right-to-left layout order
                val isSelected = selectedTab == actualIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { selectedTab = actualIndex }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else WarmGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab Content Router
        when (selectedTab) {
            0 -> {
                // --- TAB 0: NUTRITION LOGS ---
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ميزانية السعرات اليومية",
                            fontSize = 12.sp,
                            color = WarmGray,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "$totalCalories", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CalorieOrange)
                                Text(text = "المتناول", fontSize = 10.sp, color = WarmGray)
                            }

                            Text(text = "=", fontSize = 20.sp, color = WarmGray)

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val remaining = userProfile.calorieTargetKcal - totalCalories
                                Text(
                                    text = if (remaining >= 0) "$remaining" else "${kotlin.math.abs(remaining)} (فائض)",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (remaining >= 0) RoyalGold else Color.Red
                                )
                                Text(text = "المتبقي", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }

                            Text(text = "-", fontSize = 20.sp, color = WarmGray)

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "${userProfile.calorieTargetKcal}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(text = "الهدف", fontSize = 10.sp, color = WarmGray)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                            .testTag("add_food_manually_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "إضافة يدوية", tint = MaterialTheme.colorScheme.primary)
                    }

                    Text(
                        text = "سجل وجبات اليوم",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (todayFoodLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.NoFood,
                                contentDescription = null,
                                tint = WarmGray.copy(alpha = 0.4f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لم تقم بتسجيل أي طعام اليوم. استخدم كاميرا الذكاء الاصطناعي للمسح السريع!",
                                fontSize = 12.sp,
                                color = WarmGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(todayFoodLogs) { log ->
                            FoodLogRow(
                                log = log,
                                onDelete = { viewModel.deleteFoodLog(log.id) }
                            )
                        }
                    }
                }
            }
            1 -> {
                // --- TAB 1: AI CHEF RECIPE GENERATOR ---
                var ingredientsInput by remember { mutableStateOf("") }
                val isGeneratingRecipe by viewModel.isGeneratingRecipe.collectAsStateWithLifecycle()
                val generatedRecipe by viewModel.generatedRecipe.collectAsStateWithLifecycle()

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text(text = "طاهي المطبخ الذكي الفاخر (AI Health Chef)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(text = "اكتب المكونات المتوفرة لديك حالياً وسيقوم الذكاء الاصطناعي بابتكار وصفة صحية راقية تناسب هدفك الرياضي تماماً.", fontSize = 11.sp, color = WarmGray, textAlign = TextAlign.Right)
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = ingredientsInput,
                        onValueChange = { ingredientsInput = it },
                        placeholder = { Text("مثال: صدور دجاج، أرز بسمتي، أفوكادو، ثوم، ليمون...", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RoyalGold)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { viewModel.generateRecipeWithChef(ingredientsInput) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        enabled = ingredientsInput.isNotBlank() && !isGeneratingRecipe
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ابتكار وصفة ذكية صحية 🧑‍🍳")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = RoyalGold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isGeneratingRecipe) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = RoyalGold)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("يقوم الشيف الذكي بابتكار وصفتك الفاخرة وحساب مغذياتها وسعراتها بدقة علمية...", fontSize = 12.sp, color = WarmGray, textAlign = TextAlign.Center)
                        }
                    } else {
                        generatedRecipe?.let { recipe ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(4.dp, RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${recipe.cookTimeMinutes} دقيقة ⏱️", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                                        Text(recipe.name, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Right)
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Macros Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("دهون", fontSize = 9.sp, color = WarmGray)
                                            Text("${recipe.fat}ج", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = FatYellow)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("كارب", fontSize = 9.sp, color = WarmGray)
                                            Text("${recipe.carbs}ج", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CarbGreen)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("بروتين", fontSize = 9.sp, color = WarmGray)
                                            Text("${recipe.protein}ج", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ProteinBlue)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("السعرات", fontSize = 9.sp, color = WarmGray)
                                            Text("${recipe.calories} kcal", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CalorieOrange)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text("المكونات والمقادير:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SoftAlabaster)
                                    recipe.ingredients.forEach { ing ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(ing, fontSize = 12.sp, color = SoftAlabaster)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(12.dp))
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text("خطوات التحضير الفاخرة:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SoftAlabaster)
                                    recipe.steps.forEachIndexed { stepIdx, step ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(step, fontSize = 11.sp, color = SoftAlabaster, modifier = Modifier.weight(1f), textAlign = TextAlign.Right)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${stepIdx + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                // --- TAB 2: SMART SHOPPING LIST ---
                val shoppingList by viewModel.shoppingList.collectAsStateWithLifecycle()
                var newShopName by remember { mutableStateOf("") }
                var newShopQty by remember { mutableStateOf("") }
                var newShopCategory by remember { mutableStateOf("غذائي") }
                var newShopCost by remember { mutableStateOf("") }

                val totalCost = shoppingList.sumOf { if (!it.checked) it.estimatedCostSar else 0.0 }

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.generateShoppingListFromPlan() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), contentColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("توليد تلقائي حسب خطتي 🛒", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Text("قائمة التسوق والمشتريات الذكية", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    Text("قائمة تسوق للمكونات الصحية مع تقدير التكلفة الإجمالية في السعودية.", fontSize = 11.sp, color = WarmGray, textAlign = TextAlign.Right)

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cost estimation header
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CharcoalDark),
                        border = BorderStroke(0.5.dp, RoyalGold.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$totalCost ريال", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                            Text("التكلفة المتبقية المقدرة (SAR)", fontSize = 12.sp, color = SoftAlabaster)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Fast Add Shopping Item Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (newShopName.isNotBlank()) {
                                    viewModel.addShoppingItem(
                                        name = newShopName,
                                        quantity = newShopQty.ifBlank { "1 حبة" },
                                        category = newShopCategory,
                                        cost = newShopCost.toDoubleOrNull() ?: 15.0
                                    )
                                    newShopName = ""
                                    newShopQty = ""
                                    newShopCost = ""
                                }
                            },
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                .size(42.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }

                        OutlinedTextField(
                            value = newShopCost,
                            onValueChange = { newShopCost = it },
                            placeholder = { Text("السعر ر.س", fontSize = 10.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(75.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RoyalGold)
                        )

                        OutlinedTextField(
                            value = newShopQty,
                            onValueChange = { newShopQty = it },
                            placeholder = { Text("الكمية", fontSize = 10.sp) },
                            modifier = Modifier.width(75.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RoyalGold)
                        )

                        OutlinedTextField(
                            value = newShopName,
                            onValueChange = { newShopName = it },
                            placeholder = { Text("أضف مكون يدوي سريع...", fontSize = 11.sp) },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RoyalGold)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (shoppingList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("قائمة المشتريات فارغة. اضغط على توليد تلقائي للبدء السريع!", fontSize = 12.sp, color = WarmGray)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(shoppingList) { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        IconButton(onClick = { viewModel.deleteShoppingItem(item) }) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.Red.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(item.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (item.checked) WarmGray else SoftAlabaster)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("${item.quantity} • ${item.estimatedCostSar} ريال", fontSize = 10.sp, color = WarmGray)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Checkbox(
                                                checked = item.checked,
                                                onCheckedChange = { viewModel.toggleShoppingItem(item) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    text = "تسجيل وجبة يدوياً",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.End
                ) {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("اسم الوجبة") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_name_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputCalories,
                        onValueChange = { inputCalories = it },
                        label = { Text("السعرات (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_cal_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputProtein,
                        onValueChange = { inputProtein = it },
                        label = { Text("البروتين (جرام)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_prot_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputCarbs,
                        onValueChange = { inputCarbs = it },
                        label = { Text("الكربوهيدرات (جرام)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_carb_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = inputFat,
                        onValueChange = { inputFat = it },
                        label = { Text("الدهون (جرام)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("food_fat_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Text("نوع الوجبة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmGray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        listOf("الإفطار", "الغداء", "العشاء", "سناك").forEach { type ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable { inputMealType = type }
                            ) {
                                Text(type, fontSize = 12.sp)
                                RadioButton(
                                    selected = inputMealType == type,
                                    onClick = { inputMealType = type }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputName.isNotBlank()) {
                            viewModel.addFoodLog(
                                name = inputName,
                                calories = inputCalories.toIntOrNull() ?: 0,
                                protein = inputProtein.toIntOrNull() ?: 0,
                                carbs = inputCarbs.toIntOrNull() ?: 0,
                                fat = inputFat.toIntOrNull() ?: 0,
                                mealType = inputMealType
                            )
                            inputName = ""
                            inputCalories = ""
                            inputProtein = ""
                            inputCarbs = ""
                            inputFat = ""
                            showAddDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_food_confirm_btn")
                ) {
                    Text("حفظ الوجبة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun FoodLogRow(
    log: FoodLog,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "حذف الوجبة", tint = Color.Red.copy(alpha = 0.6f))
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = log.mealType,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = log.foodName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.End) {
                    MacroPill(value = "${log.protein}g بروتين", color = ProteinBlue)
                    Spacer(modifier = Modifier.width(6.dp))
                    MacroPill(value = "${log.carbs}g كارب", color = CarbGreen)
                    Spacer(modifier = Modifier.width(6.dp))
                    MacroPill(value = "${log.fat}g دهون", color = FatYellow)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${log.calories} kcal",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieOrange
                    )
                }
            }
        }
    }
}

@Composable
fun MacroPill(value: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.1f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text = value, fontSize = 9.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

// --- AI Scanner (Camera Simulator) Screen ---

@Composable
fun ScannerScreen(
    viewModel: MainViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val isScanning by viewModel.isScanningFood.collectAsStateWithLifecycle()
    val scanResult by viewModel.scanResult.collectAsStateWithLifecycle()

    var selectedGourmetDish by remember { mutableStateOf("") }
    var selectedMealType by remember { mutableStateOf("الإفطار") }

    val dishes = listOf(
        GourmetDish("صدر دجاج مشوي مع الأرز والبروكلي", "وجبة غداء فاخرة وصحية متكاملة الماكروز"),
        GourmetDish("شوفان بالموز وبذور الشيا والمكسرات", "إفطار كلاسيكي رائع لزيادة الكتلة العضلية والطاقة"),
        GourmetDish("سلطة يونانية بالجبنة وزيت الزيتون البكر", "وجبة خفيفة غنية بالمعادن والدهون الصحية"),
        GourmetDish("بيتزا مارغريتا على الطريقة الإيطالية", "وجبة غنية بالكربوهيدرات وممتعة في أوقات السناك")
    )

    // Animation variables for the scanner line
    val infiniteTransition = rememberInfiniteTransition(label = "ScannerLine")
    val lineOffsetY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 280f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LinePosition"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.End
    ) {
        // Scanner Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("close_scanner_btn")) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "اغلاق")
            }

            Text(
                text = "ماسح الطعام الذكي",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Virtual Camera Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .border(2.dp, RoyalGold, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            // Simulated gourmet plate graphic/background
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.RestaurantMenu,
                    contentDescription = null,
                    tint = RoyalGold.copy(alpha = 0.4f),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (selectedGourmetDish.isEmpty()) "يرجى تحديد الوجبة أدناه لمحاكاتها بالكاميرا" else selectedGourmetDish,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            // Holographic Scan line moving
            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .offset(y = lineOffsetY.dp - 140.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, RoyalGold, Color.Transparent)
                            )
                        )
                        .shadow(elevation = 8.dp, spotColor = RoyalGold)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Food plate selection / controller
        Text(
            text = "اختر الطبق للمسح الذكي",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dishes.forEach { dish ->
                val selected = selectedGourmetDish == dish.name
                Card(
                    modifier = Modifier
                        .width(160.dp)
                        .clickable { selectedGourmetDish = dish.name }
                        .testTag("dish_card_${dish.name.take(5)}"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface
                    ),
                    border = if (selected) BorderStroke(1.dp, RoyalGold) else null,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.End) {
                        Text(
                            text = dish.name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dish.desc,
                            fontSize = 10.sp,
                            color = WarmGray,
                            textAlign = TextAlign.Right,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Meal type destination selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("الإفطار", "الغداء", "العشاء", "سناك").forEach { type ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .clickable { selectedMealType = type }
                ) {
                    Text(type, fontSize = 12.sp)
                    RadioButton(selected = selectedMealType == type, onClick = { selectedMealType = type })
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SCAN Action Button
        Button(
            onClick = {
                if (selectedGourmetDish.isNotBlank()) {
                    // Pass a dummy bitmap and our dish name as a prompt hint to Gemini!
                    val mockBitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
                    viewModel.scanFoodPlate(mockBitmap, selectedGourmetDish)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scan_plate_now_btn"),
            shape = RoundedCornerShape(12.dp),
            enabled = selectedGourmetDish.isNotBlank() && !isScanning
        ) {
            if (isScanning) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("جاري قراءة الطبق بالذكاء الاصطناعي...")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("التقاط وتحليل الطبق بالكاميرا", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Scan Results Display Box
        AnimatedVisibility(
            visible = scanResult != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            scanResult?.let { result ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(16.dp))
                        .testTag("scan_result_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, RoyalGold)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "تم التعرف بنجاح! 🎉",
                            color = CarbGreen,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = result.foodName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Text(
                            text = "الكمية التقريبية: ${result.quantity}",
                            fontSize = 12.sp,
                            color = WarmGray
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Macros details row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            NutrientDataBox("الدهون", "${result.fat}g", FatYellow)
                            NutrientDataBox("الكارب", "${result.carbs}g", CarbGreen)
                            NutrientDataBox("البروتين", "${result.protein}g", ProteinBlue)
                            NutrientDataBox("السعرات", "${result.calories}", CalorieOrange)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { viewModel.clearScanResult() }) {
                                Text("إعادة المحاولة", color = Color.Red)
                            }

                            Button(
                                onClick = {
                                    viewModel.saveScanResultToLog(selectedMealType)
                                    onClose()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("save_scanned_meal_btn")
                            ) {
                                Text("إضافة إلى سجل ${selectedMealType}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NutrientDataBox(label: String, value: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(color.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = label, fontSize = 10.sp, color = WarmGray)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

data class GourmetDish(val name: String, val desc: String)

// --- AI Coach Chat Screen ---

@Composable
fun ChatCoachScreen(
    chatMessages: List<ChatMessage>,
    viewModel: MainViewModel
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val isChatLoading by viewModel.isChatLoading.collectAsStateWithLifecycle()
    
    // Nested navigation state
    var activeCoachTab by remember { mutableStateOf(0) } // 0: المستشار الفاخر, 1: الجلسة الصوتية, 2: ماسح الجسم AI

    // Scroll to bottom on load or history change
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty() && activeCoachTab == 0) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.End
    ) {
        // Upper Title & Navigation Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeCoachTab == 0) {
                TextButton(
                    onClick = { viewModel.clearChat() },
                    modifier = Modifier.testTag("clear_chat_history")
                ) {
                    Text("تصفير المحادثة", color = Color.Red.copy(alpha = 0.8f), fontSize = 12.sp)
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Text(
                text = when (activeCoachTab) {
                    0 -> "المستشار الفاخر AI Coach"
                    1 -> "الجلسة الصوتية الفاخرة (AI Voice)"
                    else -> "تحليل الجسم بالذكاء الاصطناعي (Body Scanner)"
                },
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Segment controller for Coach Sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CharcoalDark, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val tabs = listOf("تحليل الجسم Scanner", "جلسة صوتية AI", "المستشار الذكي")
            tabs.forEachIndexed { index, title ->
                val actualIndex = 2 - index // Arabic RTL order
                val isSelected = activeCoachTab == actualIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { activeCoachTab = actualIndex }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else WarmGray
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Render Active Coach Sub-Tab Content
        when (activeCoachTab) {
            0 -> {
                // --- SUB-TAB 0: CHAT CHANNELS ---
                Text(
                    text = "تحدث مع مدربك الشخصي الذكي واحصل على إجابات شخصية مبنية على مؤشرات جسمك وهدفك البدني",
                    fontSize = 11.sp,
                    color = WarmGray,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Chat Bubble list
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (chatMessages.isEmpty()) {
                        item {
                            CoachIntroWidget { prompt ->
                                viewModel.sendChatMessage(prompt)
                            }
                        }
                    } else {
                        items(chatMessages) { message ->
                            ChatBubble(message = message)
                        }
                    }

                    if (isChatLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            color = RoyalGold,
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("جاري التفكير بنظرة علمية فخمة...", fontSize = 11.sp, color = WarmGray)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank() && !isChatLoading) {
                                viewModel.sendChatMessage(inputText)
                                inputText = ""
                            }
                        },
                        modifier = Modifier
                            .shadow(2.dp, CircleShape)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .testTag("send_chat_msg_btn"),
                        enabled = inputText.isNotBlank() && !isChatLoading
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("اطرح أي سؤال صحي أو رياضي...", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_text_field"),
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() && !isChatLoading) {
                                    viewModel.sendChatMessage(inputText)
                                    inputText = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = WarmGray.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            1 -> {
                // --- SUB-TAB 1: AI VOICE ROOM ---
                var isCallActive by remember { mutableStateOf(false) }
                val pulseTransition = rememberInfiniteTransition(label = "VoicePulse")
                
                val scaleFactor by pulseTransition.animateFloat(
                    initialValue = 0.95f,
                    targetValue = 1.25f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "PulseScale"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "جلسة إرشاد صوتي تفاعلي فائقة الفخامة",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalGold
                    )
                    Text(
                        text = "يسمعك الآن، يتعلم عاداتك، ويوجه روتينك ونظامك الغذائي كمدرب رياضي ذكي وخبير تغذية دائم التوفر.",
                        fontSize = 11.sp,
                        color = WarmGray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Pulsing golden sphere representing Voice UI
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(160.dp)
                    ) {
                        if (isCallActive) {
                            // Pulsing Ring 1
                            Box(
                                modifier = Modifier
                                    .size(140.dp * scaleFactor)
                                    .background(RoyalGold.copy(alpha = 0.12f), CircleShape)
                            )
                            // Pulsing Ring 2
                            Box(
                                modifier = Modifier
                                    .size(110.dp * scaleFactor)
                                    .background(RoyalGold.copy(alpha = 0.22f), CircleShape)
                            )
                        }

                        // Core active glowing sphere
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .shadow(8.dp, CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(RoyalGold, MaterialTheme.colorScheme.primary)
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCallActive) Icons.Default.Mic else Icons.Default.MicNone,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = if (isCallActive) "المدرب يتحدث الآن... استمع بتركيز 🎧" else "المكالمة متوقفة حالياً. اضغط على الزر أدناه لبدء المحادثة",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isCallActive) CarbGreen else WarmGray
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { isCallActive = !isCallActive },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCallActive) Color.Red else MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(220.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isCallActive) "إنهاء المحادثة الصوتية ❌" else "بدء اتصال صوتي مشفر 📲")
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Simulated Live Transcript list
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CharcoalDark),
                        border = BorderStroke(0.5.dp, RoyalGold.copy(alpha = 0.15f))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(12.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text("نص المحادثة المباشر (Transcript):", fontSize = 10.sp, color = RoyalGold, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (isCallActive) {
                                Text(
                                    text = "أهلاً حسين الصمدي. لقد رصدتُ أن جودة نومك بلغت 85% وجاهزيتك البدنية في قمتها اليوم لزيادة الأوزان. هل نبدأ بالتمرين المخصص للمقاومة أم نناقش وجبة قبل التمرين؟",
                                    fontSize = 12.sp,
                                    color = SoftAlabaster,
                                    textAlign = TextAlign.Right
                                )
                            } else {
                                Text(
                                    text = "بانتظار تفعيل الاتصال الهاتفي لبدء الإرشاد الصوتي الآمن لمدربك الشخصي...",
                                    fontSize = 11.sp,
                                    color = WarmGray,
                                    textAlign = TextAlign.Right
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                // --- SUB-TAB 2: AI BODY SCANNER ---
                val bodyScans by viewModel.bodyScans.collectAsStateWithLifecycle()
                var isScanningBody by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()

                // Scanner line position animation
                val bodyScannerTransition = rememberInfiniteTransition(label = "BodyScanTrans")
                val scanLineY by bodyScannerTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 240f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "BodyScanLine"
                )

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text(
                        text = "تحليل مظهر الجسم بالذكاء الاصطناعي (AI Body Fat Scanner)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalGold
                    )
                    Text(
                        text = "ارفع صورتك لمقارنة التغييرات، تقدير نسبة الدهون التقريبية في المملكة، وتحليل الهيكل العضلي باستخدام خوارزميات الرؤية المتطورة من Gemini.",
                        fontSize = 11.sp,
                        color = WarmGray,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Laser scan simulator viewport when scanning
                    if (isScanningBody) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black)
                                .border(1.dp, RoyalGold, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Accessibility, contentDescription = null, tint = RoyalGold.copy(alpha = 0.3f), modifier = Modifier.size(80.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("جاري تحليل الكثافة والكتلة العضلية والمظهر الجسدي بالمليمتر...", fontSize = 12.sp, color = RoyalGold, fontWeight = FontWeight.Bold)
                            }

                            // Horizontal laser beam sweeping
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .offset(y = scanLineY.dp - 120.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color.Transparent, RoyalGold, Color.Transparent)
                                        )
                                    )
                                    .shadow(6.dp, spotColor = RoyalGold)
                            )
                        }
                    } else {
                        // Action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    isScanningBody = true
                                    // Simulate short scanner sweep
                                    coroutineScope.launch {
                                        kotlinx.coroutines.delay(2500)
                                        viewModel.triggerBodyScan("صورة محدثة - الكشف الرياضي الذكي")
                                        isScanningBody = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("مسح الصورة الآن 🔍", fontSize = 12.sp)
                                }
                            }

                            Button(
                                onClick = {
                                    // Upload camera simulator
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CharcoalDark, contentColor = SoftAlabaster),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("رفع صورة جديدة 📤", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Body scan log history
                        Text("سجل تحليلات الجسم السابقة:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SoftAlabaster)
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(bodyScans) { scan ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(scan.date, fontSize = 10.sp, color = WarmGray)
                                            Text("تقدير نسبة الدهون: ${scan.fatPercentage}%", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = "الكتلة العضلية: ${scan.muscleMassKg} كجم • رطوبة الجسم التقريبية: ${(100.0 - scan.fatPercentage - 22.0).toInt()}%",
                                            fontSize = 11.sp,
                                            color = SoftAlabaster,
                                            textAlign = TextAlign.Right
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = CharcoalDark.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = "نصيحة الكاميرا: " + scan.notes,
                                                fontSize = 10.sp,
                                                color = WarmGray,
                                                modifier = Modifier.padding(8.dp),
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ),
            border = if (!isUser) BorderStroke(1.dp, RoyalGold.copy(alpha = 0.3f)) else null,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.content,
                    fontSize = 13.sp,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Right
                )
            }
        }
    }
}

@Composable
fun CoachIntroWidget(onSuggestClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.End
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = RoyalGold,
                modifier = Modifier.align(Alignment.CenterHorizontally).size(36.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "مرحباً بك في جلسة التدريب الملكية",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Text(
                text = "اطرح أسئلتك مباشرة أو اختر أحد الاستفسارات الجاهزة أدناه:",
                fontSize = 12.sp,
                color = WarmGray,
                modifier = Modifier.padding(vertical = 12.dp),
                textAlign = TextAlign.Right
            )

            val suggestions = listOf(
                "ماذا آكل اليوم في العشاء من أطعمتي المفضلة؟",
                "هل أستطيع تناول شريحة بيتزا وكيف أوازن سعراتها؟",
                "كيف يمكنني خسارة 5 كيلو جرام بشكل علمي وسريع؟",
                "عدل لي جدول تماريني ليكون مناسباً لزيادة الكتلة العضلية."
            )

            suggestions.forEach { prompt ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSuggestClick(prompt) }
                        .testTag("suggest_${prompt.take(6)}"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = prompt,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(10.dp),
                        textAlign = TextAlign.Right
                    )
                }
            }
        }
    }
}

// --- Profile Screen ---

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    viewModel: MainViewModel
) {
    var age by remember { mutableStateOf(userProfile.age.toString()) }
    var height by remember { mutableStateOf(userProfile.height.toString()) }
    var weight by remember { mutableStateOf(userProfile.weight.toString()) }
    var selectedGender by remember { mutableStateOf(userProfile.gender) }
    var selectedTarget by remember { mutableStateOf(userProfile.target) }
    var selectedActivity by remember { mutableStateOf(userProfile.activityLevel) }
    var allergies by remember { mutableStateOf(userProfile.allergies) }
    var favoriteFoods by remember { mutableStateOf(userProfile.favoriteFoods) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "الملف الشخصي والهدف البدني",
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "أدخل بياناتك الصحية بدقة ليتسنى للذكاء الاصطناعي رسم الخطة المثالية لنمط حياتك",
            fontSize = 12.sp,
            color = WarmGray,
            textAlign = TextAlign.Right,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Age, Height, Weight fields in a row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("الوزن (كجم)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_weight_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("الطول (سم)") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_height_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = age,
                        onValueChange = { age = it },
                        label = { Text("العمر") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_age_input"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Gender Selection
                Text("الجنس", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WarmGray)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    listOf("أنثى", "ذكر").forEach { g ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .clickable { selectedGender = g }
                        ) {
                            Text(g)
                            RadioButton(
                                selected = selectedGender == g,
                                onClick = { selectedGender = g }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Goal Selection
                Text("الهدف الرئيسي الحالي", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WarmGray)
                val goals = listOf("خسارة وزن", "زيادة عضلات", "المحافظة على الوزن", "تحسين الصحة")
                goals.forEach { goal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTarget = goal }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(goal, fontSize = 13.sp)
                        RadioButton(
                            selected = selectedTarget == goal,
                            onClick = { selectedTarget = goal }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Activity Selection
                Text("مستوى النشاط البدني اليومي", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WarmGray)
                listOf("خامل", "نشاط متوسط", "نشاط عالي").forEach { act ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedActivity = act }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(act, fontSize = 13.sp)
                        RadioButton(
                            selected = selectedActivity == act,
                            onClick = { selectedActivity = act }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Allergies & Food Favorites
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("الحساسية الغذائية (مثال: الفول السوداني، اللاكتوز)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_allergies_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = favoriteFoods,
                    onValueChange = { favoriteFoods = it },
                    label = { Text("الأطعمة المفضلة (دجاج، لحم، أرز، شوفان)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_favorites_input")
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Save Changes
                Button(
                    onClick = {
                        viewModel.updateProfile(
                            age = age.toIntOrNull() ?: 28,
                            gender = selectedGender,
                            height = height.toDoubleOrNull() ?: 175.0,
                            weight = weight.toDoubleOrNull() ?: 75.0,
                            target = selectedTarget,
                            activityLevel = selectedActivity,
                            allergies = allergies,
                            favoriteFoods = favoriteFoods
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_save_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("حفظ وتحديث الملف الشخصي", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}
