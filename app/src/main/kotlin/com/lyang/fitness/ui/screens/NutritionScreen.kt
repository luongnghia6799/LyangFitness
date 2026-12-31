package com.lyang.fitness.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.lyang.fitness.BuildConfig
import com.lyang.fitness.data.model.DetectedFoodItem
import com.lyang.fitness.data.model.MealEntry
import com.lyang.fitness.data.model.MealType
import com.lyang.fitness.data.model.NutritionGoals
import com.lyang.fitness.data.nutrition.GeminiModelInfo
import com.lyang.fitness.data.nutrition.NutritionPreferences
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.theme.AmberWarn
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarAccentTint
import com.lyang.fitness.ui.theme.SolarOrangeLight
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import com.lyang.fitness.ui.viewmodel.FoodAnalysisUiState
import com.lyang.fitness.ui.viewmodel.GeminiModelsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private val NutritionCardShape = RoundedCornerShape(26.dp)
private val NutritionSubCardShape = RoundedCornerShape(20.dp)
private val NutritionPillShape = RoundedCornerShape(50)
private val ProteinColor = Color(0xFF3B82F6)
private val CarbColor = AmberWarn
private val FatColor = EmeraldGood
private val FlatAccentFill: Color get() = CoralPrimary.copy(alpha = 0.92f)
private val LightGlassDockBg = Color(0xCCFFFFFF)
private val DarkGlassDockBg = Color(0xB8181D2A)
private val LightGlassDockBorder = Color(0x240F172A)
private val DarkGlassDockBorder = Color(0x2EFFFFFF)
private val AccentGlassRim = Color(0x38FFFFFF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(
    meals: List<MealEntry>,
    goals: NutritionGoals,
    selectedDate: LocalDate,
    apiKey: String,
    modelName: String,
    modelsState: GeminiModelsUiState,
    analysisState: FoodAnalysisUiState,
    onBack: () -> Unit,
    onShiftDate: (Long) -> Unit,
    onAnalyzePhoto: (Uri) -> Unit,
    onRetryAnalysis: () -> Unit,
    onClearAnalysis: () -> Unit,
    onUpdatePendingTitle: (String) -> Unit,
    onUpdatePendingType: (MealType) -> Unit,
    onUpdateDetectedItem: (DetectedFoodItem) -> Unit,
    onRemoveDetectedItem: (String) -> Unit,
    onAddDetectedItem: (DetectedFoodItem) -> Unit,
    onSavePendingMeal: () -> Unit,
    onSaveManualMeal: (
        title: String,
        mealType: MealType,
        itemName: String,
        portionGrams: Double,
        calories: Int,
        proteinG: Double,
        carbG: Double,
        fatG: Double,
    ) -> Unit,
    onDeleteMeal: (Long) -> Unit,
    onSaveGoals: (NutritionGoals) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveModel: (String) -> Unit,
    onFetchModels: (String?) -> Unit,
    showBackButton: Boolean = true,
) {
    val context = LocalContext.current
    val dateKeyFormatter = remember { DateTimeFormatter.ISO_LOCAL_DATE }
    val selectedDateKey = remember(selectedDate) { selectedDate.format(dateKeyFormatter) }
    val dayMeals = remember(meals, selectedDateKey) {
        meals.filter { it.dateKey == selectedDateKey }
    }

    val totalCalories = remember(dayMeals) { dayMeals.sumOf { it.totalCalories } }
    val totalProtein = remember(dayMeals) { dayMeals.sumOf { it.totalProteinG } }
    val totalCarb = remember(dayMeals) { dayMeals.sumOf { it.totalCarbG } }
    val totalFat = remember(dayMeals) { dayMeals.sumOf { it.totalFatG } }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showManualMealDialog by remember { mutableStateOf(false) }
    var editingDetectedItem by remember { mutableStateOf<DetectedFoodItem?>(null) }
    var addingExtraDetectedItem by remember { mutableStateOf(false) }
    var pendingDeleteMeal by remember { mutableStateOf<MealEntry?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onAnalyzePhoto(uri)
        }
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val uri = createTempFoodImageUri(context)
        if (uri == null) {
            Toast.makeText(context, "Không tạo được file ảnh tạm.", Toast.LENGTH_SHORT).show()
            return
        }
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(
                context,
                "Cần quyền Camera để chụp ảnh món ăn. Bạn vẫn có thể chọn ảnh từ thư viện.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onAnalyzePhoto(uri)
        }
    }

    fun onScanCameraClick() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val hasAnyApiKey = apiKey.isNotBlank() || BuildConfig.DEFAULT_GEMINI_API_KEY.isNotBlank()
    val today = remember { LocalDate.now() }
    val loggedDateKeys = remember(meals) { meals.mapTo(HashSet()) { it.dateKey } }
    var selectedMealFilter by remember { mutableStateOf<MealType?>(null) }

    val visibleMeals = remember(dayMeals, selectedMealFilter) {
        if (selectedMealFilter == null) dayMeals
        else dayMeals.filter { it.mealType == selectedMealFilter }
    }

    val headerSubtitle = remember(selectedDate, today) {
        when (selectedDate) {
            today -> "Hôm nay • ${selectedDate.format(DateTimeFormatter.ofPattern("dd/MM"))}"
            today.minusDays(1) -> "Hôm qua • ${selectedDate.format(DateTimeFormatter.ofPattern("dd/MM"))}"
            else -> selectedDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.NUTRITION)

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Minimal Solar Studio Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showBackButton) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .size(40.dp)
                            .pressScale(0.92f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Quay lại",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Calorie Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Surface(
                    onClick = { showSettingsDialog = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (hasAnyApiKey) EmeraldGood.copy(alpha = 0.45f) else AmberWarn.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .size(40.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Cài đặt",
                            tint = if (hasAnyApiKey) MaterialTheme.colorScheme.onSurface else AmberWarn,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. 7-Day Interactive Week Strip
                item(key = "week_strip") {
                    WeekCalendarStrip(
                        selectedDate = selectedDate,
                        today = today,
                        loggedDateKeys = loggedDateKeys,
                        dateKeyFormatter = dateKeyFormatter,
                        onSelectDate = { targetDate ->
                            val diff = ChronoUnit.DAYS.between(selectedDate, targetDate)
                            if (diff != 0L) onShiftDate(diff)
                        },
                        onShiftWeek = { deltaWeeks -> onShiftDate(deltaWeeks * 7L) },
                    )
                }

                // 2. Dark Solar Studio Hero Calorie Ring HUD
                item(key = "summary_card") {
                    DailyNutritionSummaryCard(
                        consumedCalories = totalCalories,
                        consumedProtein = totalProtein,
                        consumedCarb = totalCarb,
                        consumedFat = totalFat,
                        goals = goals,
                        onEditGoals = { showSettingsDialog = true },
                    )
                }

                // 2b. Inline Flat-Glass Scan Dock when displayed as a main bottom tab (no double floating pills!)
                if (!showBackButton) {
                    item(key = "inline_scan_dock") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            FloatingNutritionDock(
                                onCaptureClick = ::onScanCameraClick,
                                onGalleryClick = {
                                    pickImageLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onManualClick = { showManualMealDialog = true },
                            )
                        }
                    }
                }

                // 3. AI Analysis Status Card (Analyzing / Error / Editable Ready Result)
                item(key = "analysis_panel") {
                    AnimatedVisibility(
                        visible = analysisState !is FoodAnalysisUiState.Idle,
                        enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
                    ) {
                        when (analysisState) {
                            is FoodAnalysisUiState.Analyzing -> {
                                AnalyzingCard(state = analysisState)
                            }

                            is FoodAnalysisUiState.Error -> {
                                AnalysisErrorCard(
                                    state = analysisState,
                                    onRetry = onRetryAnalysis,
                                    onOpenSettings = { showSettingsDialog = true },
                                    onDismiss = onClearAnalysis,
                                )
                            }

                            is FoodAnalysisUiState.Ready -> {
                                AnalyzedMealReviewCard(
                                    state = analysisState,
                                    onTitleChange = onUpdatePendingTitle,
                                    onMealTypeChange = onUpdatePendingType,
                                    onScaleItem = { item, newGrams ->
                                        onUpdateDetectedItem(item.scaledToGrams(newGrams))
                                    },
                                    onEditItem = { editingDetectedItem = it },
                                    onRemoveItem = onRemoveDetectedItem,
                                    onAddExtraItem = { addingExtraDetectedItem = true },
                                    onSaveMeal = {
                                        onSavePendingMeal()
                                        Toast.makeText(
                                            context,
                                            "Đã lưu bữa ăn vào nhật ký!",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                    onCancel = onClearAnalysis,
                                )
                            }

                            FoodAnalysisUiState.Idle -> Unit
                        }
                    }
                }

                // 4. Meal Log Header + Quick MealType Filter Pills
                item(key = "meals_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Nhật ký bữa ăn (${dayMeals.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "$totalCalories kcal",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = CoralPrimary,
                            )
                        }

                        if (dayMeals.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                MealFilterChip(
                                    label = "Tất cả",
                                    selected = selectedMealFilter == null,
                                    onClick = { selectedMealFilter = null },
                                )
                                MealType.entries.forEach { type ->
                                    val count = dayMeals.count { it.mealType == type }
                                    if (count > 0) {
                                        MealFilterChip(
                                            label = "${type.labelVi} ($count)",
                                            selected = selectedMealFilter == type,
                                            onClick = {
                                                selectedMealFilter = if (selectedMealFilter == type) null else type
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (visibleMeals.isEmpty()) {
                    item(key = "empty_meals") {
                        EmptyMealsCard(onCaptureClick = ::onScanCameraClick)
                    }
                } else {
                    items(visibleMeals, key = { "meal_${it.id}" }) { meal ->
                        SavedMealCard(
                            meal = meal,
                            onDeleteClick = { pendingDeleteMeal = meal },
                        )
                    }
                }
            }
        }

        // 5. Floating Bottom Camera Dock only when opened as a standalone pushed route
        if (showBackButton) {
            FloatingNutritionDock(
                onCaptureClick = ::onScanCameraClick,
                onGalleryClick = {
                    pickImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onManualClick = { showManualMealDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }
    }

    if (showSettingsDialog) {
        NutritionSettingsDialog(
            currentGoals = goals,
            currentApiKey = apiKey,
            currentModel = modelName,
            modelsState = modelsState,
            hasBundledDefaultKey = BuildConfig.DEFAULT_GEMINI_API_KEY.isNotBlank(),
            onFetchModels = onFetchModels,
            onDismiss = { showSettingsDialog = false },
            onSave = { newGoals, newKey, newModel ->
                onSaveGoals(newGoals)
                onSaveApiKey(newKey)
                onSaveModel(newModel)
                showSettingsDialog = false
                Toast.makeText(context, "Đã lưu cài đặt dinh dưỡng.", Toast.LENGTH_SHORT).show()
            },
        )
    }

    if (showManualMealDialog) {
        ManualMealDialog(
            defaultMealType = MealType.LUNCH,
            onDismiss = { showManualMealDialog = false },
            onSave = { title, type, itemName, grams, kcal, p, c, f ->
                onSaveManualMeal(title, type, itemName, grams, kcal, p, c, f)
                showManualMealDialog = false
                Toast.makeText(context, "Đã thêm món ăn.", Toast.LENGTH_SHORT).show()
            },
        )
    }

    editingDetectedItem?.let { item ->
        EditFoodItemDialog(
            initial = item,
            title = "Chỉnh sửa món ăn",
            onDismiss = { editingDetectedItem = null },
            onConfirm = { updated ->
                onUpdateDetectedItem(updated)
                editingDetectedItem = null
            },
        )
    }

    if (addingExtraDetectedItem) {
        val blank = remember {
            DetectedFoodItem(
                id = UUID.randomUUID().toString(),
                name = "",
                portionLabel = "1 phần",
                portionGrams = 100.0,
                calories = 0,
                proteinG = 0.0,
                carbG = 0.0,
                fatG = 0.0,
            )
        }
        EditFoodItemDialog(
            initial = blank,
            title = "Thêm món vào bữa ăn",
            onDismiss = { addingExtraDetectedItem = false },
            onConfirm = { created ->
                onAddDetectedItem(created)
                addingExtraDetectedItem = false
            },
        )
    }

    pendingDeleteMeal?.let { meal ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMeal = null },
            title = { Text("Xoá bữa ăn?") },
            text = { Text("Bạn muốn xoá \"${meal.title}\" (${meal.totalCalories} kcal) khỏi nhật ký?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMeal(meal.id)
                        pendingDeleteMeal = null
                    },
                ) {
                    Text("Xoá", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMeal = null }) {
                    Text("Huỷ")
                }
            },
        )
    }
}

@Composable
private fun WeekCalendarStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    loggedDateKeys: Set<String>,
    dateKeyFormatter: DateTimeFormatter,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
) {
    val weekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val days = remember(weekStart) { (0L..6L).map { weekStart.plusDays(it) } }
    val dayLabels = remember { listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN") }
    val canGoNextWeek = weekStart.plusDays(7) <= today

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onShiftWeek(-1) },
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Tuần trước",
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                days.forEachIndexed { idx, day ->
                    val isSelected = day == selectedDate
                    val isFuture = day.isAfter(today)
                    val isToday = day == today
                    val hasMeals = remember(day, loggedDateKeys) {
                        day.format(dateKeyFormatter) in loggedDateKeys
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .pressScale(0.92f)
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (isSelected) Modifier.background(FlatAccentFill)
                                else if (isToday) Modifier.background(CoralPrimary.copy(alpha = 0.12f))
                                else Modifier
                            )
                            .clickable(enabled = !isFuture) { onSelectDate(day) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = dayLabels[idx],
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> Color.White.copy(alpha = 0.88f)
                                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = "${day.dayOfMonth}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    isSelected -> Color.White
                                    isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isToday -> CoralPrimary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasMeals && isSelected -> Color.White
                                            hasMeals -> CoralPrimary
                                            else -> Color.Transparent
                                        }
                                    ),
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = { onShiftWeek(1) },
                enabled = canGoNextWeek,
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Tuần sau",
                    tint = if (canGoNextWeek) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    },
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DailyNutritionSummaryCard(
    consumedCalories: Int,
    consumedProtein: Double,
    consumedCarb: Double,
    consumedFat: Double,
    goals: NutritionGoals,
    onEditGoals: () -> Unit,
) {
    val safeGoal = goals.calories.coerceAtLeast(1)
    val rawProgress = (consumedCalories.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(480),
        label = "calProgress",
    )
    val remaining = goals.calories - consumedCalories
    val isOver = remaining < 0
    val ringColor = if (isOver) Color(0xFFEF4444) else CoralPrimary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NutritionCardShape)
            .drawWithCache {
                val bg = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0E131F),
                        Color(0xFF192338),
                        Color(0xFF23324D),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val glow = Brush.radialGradient(
                    colors = listOf(CoralPrimary.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.18f),
                    radius = size.width * 0.58f,
                )
                onDrawBehind {
                    drawRect(brush = bg)
                    drawRect(brush = glow)
                }
            }
            .padding(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Left: Interactive Animated Calorie Ring (tap to edit goals)
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .pressScale(0.95f)
                    .clip(CircleShape)
                    .clickable(onClick = onEditGoals),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 10.dp.toPx()
                    val pad = strokePx / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    val topLeft = Offset(pad, pad)

                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    if (animatedProgress > 0.005f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = if (isOver) {
                                    listOf(Color(0xFFF97316), Color(0xFFEF4444), Color(0xFFF97316))
                                } else {
                                    listOf(SolarOrangeLight, CoralPrimary, SolarOrangeLight)
                                },
                            ),
                            startAngle = 135f,
                            sweepAngle = 270f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${kotlin.math.abs(remaining)}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                    )
                    Text(
                        text = if (isOver) "Vượt kcal" else "Còn lại",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOver) Color(0xFFFCA5A5) else SolarAccentTint,
                    )
                }
            }

            // Right: Consumed Headline + 3 Glowing Macro Bars
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "ĐÃ NẠP HÔM NAY",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold,
                            color = SolarAccentTint,
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "$consumedCalories",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                            )
                            Text(
                                text = "/ ${goals.calories} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.padding(bottom = 3.dp),
                            )
                        }
                    }

                    Surface(
                        onClick = onEditGoals,
                        shape = NutritionPillShape,
                        color = ringColor.copy(alpha = 0.22f),
                        modifier = Modifier.pressScale(0.92f),
                    ) {
                        Text(
                            text = "${(rawProgress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    DarkMacroRow(
                        label = "Protein",
                        current = consumedProtein,
                        goal = goals.proteinG,
                        color = ProteinColor,
                    )
                    DarkMacroRow(
                        label = "Carb",
                        current = consumedCarb,
                        goal = goals.carbG,
                        color = CarbColor,
                    )
                    DarkMacroRow(
                        label = "Fat",
                        current = consumedFat,
                        goal = goals.fatG,
                        color = FatColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkMacroRow(
    label: String,
    current: Double,
    goal: Int,
    color: Color,
) {
    val safeGoal = goal.coerceAtLeast(1)
    val progress by animateFloatAsState(
        targetValue = (current.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "macro_$label",
    )
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.72f),
            )
            Text(
                text = "${current.roundToInt()} / ${goal}g",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(NutritionPillShape)
                .background(Color.White.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(5.dp)
                    .clip(NutritionPillShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun MealFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = NutritionPillShape,
        color = if (selected) CoralPrimary else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) null else BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        ),
        modifier = Modifier.pressScale(0.94f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun FloatingNutritionDock(
    onCaptureClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onManualClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val dockBg = if (isDark) DarkGlassDockBg else LightGlassDockBg
    val dockBorder = if (isDark) DarkGlassDockBorder else LightGlassDockBorder
    val sideButtonFill = if (isDark) Color(0x22FFFFFF) else Color(0x100F172A)

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(dockBg)
            .border(BorderStroke(0.85.dp, dockBorder), CircleShape)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // Left: Gallery Picker
        Surface(
            onClick = onGalleryClick,
            shape = CircleShape,
            color = sideButtonFill,
            modifier = Modifier
                .size(42.dp)
                .pressScale(0.92f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Chọn từ thư viện",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Center: Flat Glass Coral AI Camera Pill
        Box(
            modifier = Modifier
                .height(42.dp)
                .pressScale(0.95f)
                .clip(CircleShape)
                .background(FlatAccentFill)
                .border(BorderStroke(0.75.dp, AccentGlassRim), CircleShape)
                .clickable(onClick = onCaptureClick)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = "Quét ảnh AI",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = "Quét ảnh AI",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }
        }

        // Right: Quick Manual Entry
        Surface(
            onClick = onManualClick,
            shape = CircleShape,
            color = sideButtonFill,
            modifier = Modifier
                .size(42.dp)
                .pressScale(0.92f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Nhập tay",
                    tint = CoralPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun AnalyzingCard(state: FoodAnalysisUiState.Analyzing) {
    Surface(
        shape = NutritionCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Image(
                bitmap = state.previewBitmap.asImageBitmap(),
                contentDescription = "Ảnh món ăn đang phân tích",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "AI đang phân tích món ăn...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Nhận diện thành phần, khẩu phần & tính kcal, Protein/Carb/Fat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = CoralPrimary,
            )
        }
    }
}

@Composable
private fun AnalysisErrorCard(
    state: FoodAnalysisUiState.Error,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = NutritionCardShape,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Không phân tích được ảnh",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Đóng",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = state.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.previewBitmap != null) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Thử lại")
                    }
                }
                if (state.isApiKeyIssue || state.isModelIssue) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isModelIssue) "Đổi model AI" else "Cài API Key",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyzedMealReviewCard(
    state: FoodAnalysisUiState.Ready,
    onTitleChange: (String) -> Unit,
    onMealTypeChange: (MealType) -> Unit,
    onScaleItem: (DetectedFoodItem, Double) -> Unit,
    onEditItem: (DetectedFoodItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddExtraItem: () -> Unit,
    onSaveMeal: () -> Unit,
    onCancel: () -> Unit,
) {
    val totalKcal = state.items.sumOf { it.calories }
    val totalP = state.items.sumOf { it.proteinG }.roundToInt()
    val totalC = state.items.sumOf { it.carbG }.roundToInt()
    val totalF = state.items.sumOf { it.fatG }.roundToInt()

    Surface(
        shape = NutritionCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.25.dp, CoralPrimary.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Compact Header: [Photo]  [Inline Title]  [×]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.previewBitmap != null) {
                    Image(
                        bitmap = state.previewBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.mealTitle.isEmpty()) {
                        Text(
                            text = "Tên bữa ăn...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = state.mealTitle,
                        onValueChange = onTitleChange,
                        maxLines = 2,
                        cursorBrush = SolidColor(CoralPrimary),
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Surface(
                    onClick = onCancel,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(34.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Huỷ",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Single non-wrapping Hero Kcal + Macro Pills Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CoralPrimary.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "$totalKcal kcal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CoralPrimary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactMacroBadge(label = "P", value = "${totalP}g", color = ProteinColor)
                    CompactMacroBadge(label = "C", value = "${totalC}g", color = CarbColor)
                    CompactMacroBadge(label = "F", value = "${totalF}g", color = FatColor)
                }
            }

            // Full-width 4-way Segmented Meal Type Pill (Sáng | Trưa | Tối | Phụ — zero clipping!)
            val shortLabels = remember {
                mapOf(
                    MealType.BREAKFAST to "Sáng",
                    MealType.LUNCH to "Trưa",
                    MealType.DINNER to "Tối",
                    MealType.SNACK to "Phụ",
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    MealType.entries.forEach { type ->
                        val selected = state.mealType == type
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) CoralPrimary else Color.Transparent
                                )
                                .clickable { onMealTypeChange(type) }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = shortLabels[type] ?: type.labelVi,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Compact muted AI note (max 2 lines)
            if (state.summaryNote.isNotBlank()) {
                Text(
                    text = state.summaryNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }

            // Detected items
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.items.forEach { item ->
                    DetectedItemRow(
                        item = item,
                        onScale = { newGrams -> onScaleItem(item, newGrams) },
                        onEdit = { onEditItem(item) },
                        onRemove = { onRemoveItem(item.id) },
                    )
                }
            }

            // Clean Action Row: [+]  [Lưu • 642 kcal]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onAddExtraItem,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Thêm món khác",
                            tint = CoralPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (state.items.isNotEmpty()) {
                                Brush.linearGradient(listOf(SolarOrangeLight, CoralPrimary, CoralDark))
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceVariant,
                                        MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                )
                            }
                        )
                        .clickable(enabled = state.items.isNotEmpty(), onClick = onSaveMeal),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Lưu • $totalKcal kcal",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (state.items.isNotEmpty()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMacroBadge(
    label: String,
    value: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun DetectedItemRow(
    item: DetectedFoodItem,
    onScale: (Double) -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = NutritionSubCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${item.portionLabel.ifBlank { "Phần" }} • ${item.portionGrams.roundToInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "${item.calories} kcal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = CoralPrimary,
                )
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Sửa món",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Xoá món",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "P ${item.proteinG.roundToInt()}g • C ${item.carbG.roundToInt()}g • F ${item.fatG.roundToInt()}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        onClick = { onScale((item.portionGrams - 25.0).coerceAtLeast(10.0)) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(28.dp)
                            .pressScale(0.9f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Giảm 25g", modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = "${item.portionGrams.roundToInt()}g",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Surface(
                        onClick = { onScale(item.portionGrams + 25.0) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(28.dp)
                            .pressScale(0.9f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Tăng 25g", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMealCard(
    meal: MealEntry,
    onDeleteClick: () -> Unit,
) {
    val timeText = remember(meal.loggedAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(meal.loggedAt))
    }
    val thumbnail by produceState<android.graphics.Bitmap?>(initialValue = null, meal.photoPath) {
        value = meal.photoPath?.let { path ->
            withContext(Dispatchers.IO) {
                val file = File(path)
                if (file.exists()) {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    runCatching { BitmapFactory.decodeFile(path, opts) }.getOrNull()
                } else {
                    null
                }
            }
        }
    }

    Surface(
        shape = NutritionSubCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = meal.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CoralPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = meal.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "${meal.mealType.labelVi} • $timeText",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Colored mini macro pills
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        MiniMacroPill("P ${meal.totalProteinG.roundToInt()}g", ProteinColor)
                        MiniMacroPill("C ${meal.totalCarbG.roundToInt()}g", CarbColor)
                        MiniMacroPill("F ${meal.totalFatG.roundToInt()}g", FatColor)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${meal.totalCalories}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = CoralPrimary,
                    )
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Xoá bữa ăn",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (meal.items.size > 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    meal.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "• ${item.name} (${item.portionGrams.roundToInt()}g)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.calories} kcal",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMacroPill(
    text: String,
    color: Color,
) {
    Surface(
        shape = NutritionPillShape,
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun EmptyMealsCard(onCaptureClick: () -> Unit) {
    Surface(
        onClick = onCaptureClick,
        shape = NutritionCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.98f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(CoralPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = CoralPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = "Chưa có bữa ăn nào",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Chụp ảnh đĩa cơm, tô phở hoặc chọn ảnh có sẵn để AI tự động tính calories & macros.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutritionSettingsDialog(
    currentGoals: NutritionGoals,
    currentApiKey: String,
    currentModel: String,
    modelsState: GeminiModelsUiState,
    hasBundledDefaultKey: Boolean,
    onFetchModels: (String?) -> Unit,
    onDismiss: () -> Unit,
    onSave: (NutritionGoals, String, String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Mục tiêu, 1 = Gemini AI
    var calText by remember { mutableStateOf(currentGoals.calories.toString()) }
    var proteinText by remember { mutableStateOf(currentGoals.proteinG.toString()) }
    var carbText by remember { mutableStateOf(currentGoals.carbG.toString()) }
    var fatText by remember { mutableStateOf(currentGoals.fatG.toString()) }
    var apiKeyText by remember { mutableStateOf(currentApiKey) }
    var modelText by remember { mutableStateOf(currentModel) }
    var showKey by remember { mutableStateOf(false) }

    fun smoothDismiss() {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoralPrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        focusedLabelColor = CoralPrimary,
        cursorColor = CoralPrimary,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Compact Header (non-scrollable so downward drag ALWAYS dismisses cleanly!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CoralPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Text(
                        text = "Cài đặt dinh dưỡng & AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Surface(
                    onClick = ::smoothDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(34.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Đóng",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // 2. Clean 2-Tab Flat Segmented Switcher (keeps sheet super compact & zero scroll conflict)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val keyReady = apiKeyText.isNotBlank() || hasBundledDefaultKey
                SettingsSegmentPill(
                    label = "Mục tiêu",
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    modifier = Modifier.weight(1f),
                )
                SettingsSegmentPill(
                    label = if (keyReady) "Gemini AI • Sẵn sàng" else "Gemini AI",
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    modifier = Modifier.weight(1f),
                )
            }

            // 3. Compact Tab Body
            if (activeTab == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Quick Macro Goal Presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GoalPresetChip("Giảm mỡ", 1800, 150, 160, 55, Modifier.weight(1f)) { c, p, cb, f ->
                            calText = c.toString(); proteinText = p.toString(); carbText = cb.toString(); fatText = f.toString()
                        }
                        GoalPresetChip("Giữ dáng", 2200, 160, 230, 70, Modifier.weight(1f)) { c, p, cb, f ->
                            calText = c.toString(); proteinText = p.toString(); carbText = cb.toString(); fatText = f.toString()
                        }
                        GoalPresetChip("Tăng cơ", 2700, 180, 320, 75, Modifier.weight(1f)) { c, p, cb, f ->
                            calText = c.toString(); proteinText = p.toString(); carbText = cb.toString(); fatText = f.toString()
                        }
                    }

                    OutlinedTextField(
                        value = calText,
                        onValueChange = { calText = it.filter(Char::isDigit) },
                        label = { Text("Calories mục tiêu (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter(Char::isDigit) },
                            label = { Text("Protein (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = carbText,
                            onValueChange = { carbText = it.filter(Char::isDigit) },
                            label = { Text("Carb (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter(Char::isDigit) },
                            label = { Text("Fat (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it },
                        label = { Text("Gemini API Key") },
                        placeholder = {
                            Text(
                                if (hasBundledDefaultKey) "Đang dùng key mặc định (dán để ghi đè)"
                                else "Lấy miễn phí tại aistudio.google.com",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        visualTransformation = if (showKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKey) "Ẩn key" else "Hiện key",
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = modelText,
                            onValueChange = { modelText = it },
                            label = { Text("Model Gemini") },
                            placeholder = { Text(NutritionPreferences.DEFAULT_MODEL) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )

                        Surface(
                            onClick = { onFetchModels(apiKeyText) },
                            enabled = modelsState !is GeminiModelsUiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            color = CoralPrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .height(54.dp)
                                .pressScale(0.94f),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (modelsState is GeminiModelsUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = CoralPrimary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = "Tải danh sách model",
                                        tint = CoralPrimary,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                        }
                    }

                    when (modelsState) {
                        is GeminiModelsUiState.Error -> {
                            Text(
                                text = modelsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        is GeminiModelsUiState.Loaded -> {
                            Text(
                                text = "${modelsState.models.size} model khả dụng — chạm để chọn:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(modelsState.models, key = { it.id }) { info ->
                                    val selected = NutritionPreferences.normalizeModelId(modelText) == info.id
                                    GeminiModelOptionRow(
                                        info = info,
                                        selected = selected,
                                        onClick = { modelText = info.id },
                                    )
                                }
                            }
                        }

                        else -> Unit
                    }
                }
            }

            // 4. Flat Clean Save Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .pressScale(0.96f)
                    .clip(CircleShape)
                    .background(FlatAccentFill)
                    .clickable {
                        val newGoals = NutritionGoals(
                            calories = (calText.toIntOrNull() ?: currentGoals.calories).coerceIn(800, 10000),
                            proteinG = (proteinText.toIntOrNull() ?: currentGoals.proteinG).coerceIn(20, 500),
                            carbG = (carbText.toIntOrNull() ?: currentGoals.carbG).coerceIn(20, 1000),
                            fatG = (fatText.toIntOrNull() ?: currentGoals.fatG).coerceIn(10, 300),
                        )
                        val cleanModel = NutritionPreferences.normalizeModelId(modelText)
                            .ifEmpty { NutritionPreferences.DEFAULT_MODEL }
                        scope.launch {
                            runCatching { sheetState.hide() }
                            onSave(newGoals, apiKeyText, cleanModel)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Lưu cài đặt",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun SettingsSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) FlatAccentFill else Color.Transparent,
        modifier = modifier
            .height(36.dp)
            .pressScale(0.96f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GoalPresetChip(
    label: String,
    cal: Int,
    p: Int,
    c: Int,
    f: Int,
    modifier: Modifier = Modifier,
    onApply: (Int, Int, Int, Int) -> Unit,
) {
    Surface(
        onClick = { onApply(cal, p, c, f) },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.pressScale(0.95f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = "$cal kcal",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = CoralPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun GeminiModelOptionRow(
    info: GeminiModelInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CoralPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(0.97f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.id,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (info.displayName.isNotBlank() && info.displayName != info.id) {
                    Text(
                        text = info.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Đã chọn",
                    tint = CoralPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditFoodItemDialog(
    initial: DetectedFoodItem,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (DetectedFoodItem) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var portionLabel by remember { mutableStateOf(initial.portionLabel) }
    var grams by remember { mutableStateOf(initial.portionGrams.roundToInt().toString()) }
    var calories by remember { mutableStateOf(initial.calories.toString()) }
    var protein by remember { mutableStateOf(initial.proteinG.roundToInt().toString()) }
    var carb by remember { mutableStateOf(initial.carbG.roundToInt().toString()) }
    var fat by remember { mutableStateOf(initial.fatG.roundToInt().toString()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoralPrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        focusedLabelColor = CoralPrimary,
        cursorColor = CoralPrimary,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    )

    fun smoothDismiss() {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CoralPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Surface(
                    onClick = ::smoothDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(34.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", modifier = Modifier.size(18.dp))
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên món ăn") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = portionLabel,
                    onValueChange = { portionLabel = it },
                    label = { Text("Đơn vị (1 tô...)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = grams,
                    onValueChange = { grams = it.filter(Char::isDigit) },
                    label = { Text("Gram") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(0.65f),
                )
            }

            OutlinedTextField(
                value = calories,
                onValueChange = { calories = it.filter(Char::isDigit) },
                label = { Text("Calories (kcal)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = protein,
                    onValueChange = { protein = it.filter(Char::isDigit) },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = carb,
                    onValueChange = { carb = it.filter(Char::isDigit) },
                    label = { Text("Carb (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = fat,
                    onValueChange = { fat = it.filter(Char::isDigit) },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = ::smoothDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .pressScale(0.95f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Huỷ", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }

                val canSave = name.isNotBlank()
                Box(
                    modifier = Modifier
                        .weight(1.5f)
                        .height(46.dp)
                        .pressScale(0.95f)
                        .clip(CircleShape)
                        .background(if (canSave) FlatAccentFill else MaterialTheme.colorScheme.outline)
                        .clickable(enabled = canSave) {
                            val g = (grams.toDoubleOrNull() ?: 100.0).coerceAtLeast(1.0)
                            val k = (calories.toIntOrNull() ?: 0).coerceAtLeast(0)
                            val p = (protein.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val c = (carb.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            val f = (fat.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                            scope.launch {
                                runCatching { sheetState.hide() }
                                onConfirm(
                                    initial.copy(
                                        name = name.trim(),
                                        portionLabel = portionLabel.trim().ifEmpty { "1 phần" },
                                        portionGrams = g,
                                        calories = k,
                                        proteinG = p,
                                        carbG = c,
                                        fatG = f,
                                        baseGrams = g,
                                        baseCalories = k,
                                        baseProteinG = p,
                                        baseCarbG = c,
                                        baseFatG = f,
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Xong",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualMealDialog(
    defaultMealType: MealType,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        mealType: MealType,
        itemName: String,
        portionGrams: Double,
        calories: Int,
        proteinG: Double,
        carbG: Double,
        fatG: Double,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var mealType by remember { mutableStateOf(defaultMealType) }
    var grams by remember { mutableStateOf("200") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("0") }
    var carb by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoralPrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        focusedLabelColor = CoralPrimary,
        cursorColor = CoralPrimary,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    )

    fun smoothDismiss() {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CoralPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "Thêm bữa ăn thủ công",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Surface(
                    onClick = ::smoothDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(34.dp)
                        .pressScale(0.92f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", modifier = Modifier.size(18.dp))
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Tên món / bữa ăn") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MealType.entries.forEach { type ->
                    MealFilterChip(
                        label = type.labelVi,
                        selected = mealType == type,
                        onClick = { mealType = type },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit) },
                    label = { Text("Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = grams,
                    onValueChange = { grams = it.filter(Char::isDigit) },
                    label = { Text("Gram") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(0.65f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = protein,
                    onValueChange = { protein = it.filter(Char::isDigit) },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = carb,
                    onValueChange = { carb = it.filter(Char::isDigit) },
                    label = { Text("Carb (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = fat,
                    onValueChange = { fat = it.filter(Char::isDigit) },
                    label = { Text("Fat (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = ::smoothDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .pressScale(0.95f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Huỷ", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }

                val canSave = title.isNotBlank() && (calories.toIntOrNull() ?: 0) >= 0
                Box(
                    modifier = Modifier
                        .weight(1.5f)
                        .height(46.dp)
                        .pressScale(0.95f)
                        .clip(CircleShape)
                        .background(if (canSave) FlatAccentFill else MaterialTheme.colorScheme.outline)
                        .clickable(enabled = canSave) {
                            scope.launch {
                                runCatching { sheetState.hide() }
                                onSave(
                                    title.trim(),
                                    mealType,
                                    title.trim(),
                                    (grams.toDoubleOrNull() ?: 200.0).coerceAtLeast(1.0),
                                    (calories.toIntOrNull() ?: 0).coerceAtLeast(0),
                                    (protein.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                    (carb.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                    (fat.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Lưu bữa ăn",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

private fun createTempFoodImageUri(context: Context): Uri? {
    return runCatching {
        val dir = File(context.cacheDir, "food_captures").apply { mkdirs() }
        val file = File(dir, "food_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }.getOrNull()
}
