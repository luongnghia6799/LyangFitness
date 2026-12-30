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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.lyang.fitness.ui.theme.AmberWarn
import com.lyang.fitness.ui.theme.CoralDark
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.theme.SolarOrangeSoft
import com.lyang.fitness.ui.viewmodel.FoodAnalysisUiState
import com.lyang.fitness.ui.viewmodel.GeminiModelsUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private val NutritionCardShape = RoundedCornerShape(24.dp)
private val NutritionSubCardShape = RoundedCornerShape(18.dp)
private val ProteinColor = Color(0xFF2563EB)
private val CarbColor = AmberWarn
private val FatColor = EmeraldGood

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
    val isToday = selectedDate == LocalDate.now()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Minimal Icon-Only Top Bar: [←]   [< Hôm nay • 30/12 >]   [⚙]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                DateSwitcherBar(
                    selectedDate = selectedDate,
                    canGoNext = !isToday,
                    onPrev = { onShiftDate(-1) },
                    onNext = { onShiftDate(1) },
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
                modifier = Modifier.size(40.dp),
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Daily Calories & Macros Summary Card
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

            // 3. Scan / Pick / Manual actions
            item(key = "action_buttons") {
                ScanActionStrip(
                    onCaptureClick = ::onScanCameraClick,
                    onGalleryClick = {
                        pickImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onManualClick = { showManualMealDialog = true },
                )
            }

            // 4. AI Analysis Status Card (Analyzing / Error / Editable Ready Result)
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

            // 5. Daily meal logs header
            item(key = "meals_header") {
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
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "$totalCalories kcal",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CoralPrimary,
                    )
                }
            }

            if (dayMeals.isEmpty()) {
                item(key = "empty_meals") {
                    EmptyMealsCard(onCaptureClick = ::onScanCameraClick)
                }
            } else {
                MealType.entries.forEach { mealType ->
                    val grouped = dayMeals.filter { it.mealType == mealType }
                    if (grouped.isNotEmpty()) {
                        item(key = "group_${mealType.dbValue}") {
                            val groupCalories = grouped.sumOf { it.totalCalories }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 4.dp, top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = mealType.labelVi,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$groupCalories kcal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(grouped, key = { "meal_${it.id}" }) { meal ->
                            SavedMealCard(
                                meal = meal,
                                onDeleteClick = { pendingDeleteMeal = meal },
                            )
                        }
                    }
                }
            }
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
private fun DateSwitcherBar(
    selectedDate: LocalDate,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val label = remember(selectedDate) {
        val today = LocalDate.now()
        when (selectedDate) {
            today -> "Hôm nay • ${selectedDate.format(DateTimeFormatter.ofPattern("dd/MM"))}"
            today.minusDays(1) -> "Hôm qua • ${selectedDate.format(DateTimeFormatter.ofPattern("dd/MM"))}"
            else -> selectedDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPrev) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Ngày trước")
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onNext, enabled = canGoNext) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Ngày sau",
                    tint = if (canGoNext) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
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
        animationSpec = tween(420),
        label = "calProgress",
    )
    val remaining = goals.calories - consumedCalories
    val isOver = remaining < 0

    Surface(
        shape = NutritionCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Năng lượng hôm nay",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "$consumedCalories",
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isOver) MaterialTheme.colorScheme.error else CoralPrimary,
                        )
                        Text(
                            text = "/ ${goals.calories} kcal",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isOver) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        CoralPrimary.copy(alpha = 0.16f)
                    },
                    modifier = Modifier.clickable(onClick = onEditGoals),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = if (isOver) "Vượt mục tiêu" else "Còn lại",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOver) MaterialTheme.colorScheme.onErrorContainer else CoralDark,
                        )
                        Text(
                            text = "${kotlin.math.abs(remaining)} kcal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isOver) MaterialTheme.colorScheme.onErrorContainer else CoralPrimary,
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (isOver) MaterialTheme.colorScheme.error else CoralPrimary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                strokeCap = StrokeCap.Round,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MacroProgressColumn(
                    label = "Protein",
                    current = consumedProtein,
                    goal = goals.proteinG,
                    color = ProteinColor,
                    modifier = Modifier.weight(1f),
                )
                MacroProgressColumn(
                    label = "Carb",
                    current = consumedCarb,
                    goal = goals.carbG,
                    color = CarbColor,
                    modifier = Modifier.weight(1f),
                )
                MacroProgressColumn(
                    label = "Fat",
                    current = consumedFat,
                    goal = goals.fatG,
                    color = FatColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MacroProgressColumn(
    label: String,
    current: Double,
    goal: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val safeGoal = goal.coerceAtLeast(1)
    val progress by animateFloatAsState(
        targetValue = (current.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "macro_$label",
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "${current.roundToInt()}/${goal}g",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = color.copy(alpha = 0.16f),
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ScanActionStrip(
    onCaptureClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onManualClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1.35f)
                .height(52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(colors = listOf(Color(0xFFFF8A2B), CoralPrimary, CoralDark))
                )
                .clickable(onClick = onCaptureClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = "Chụp ảnh AI",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clickable(onClick = onGalleryClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Chọn từ thư viện",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(0.75f)
                .height(52.dp)
                .clickable(onClick = onManualClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Nhập tay",
                    tint = CoralPrimary,
                    modifier = Modifier.size(24.dp),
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
                OutlinedTextField(
                    value = state.mealTitle,
                    onValueChange = onTitleChange,
                    placeholder = { Text("Tên bữa ăn") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CoralPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        cursorColor = CoralPrimary,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onCancel,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(34.dp),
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
                                Brush.linearGradient(listOf(Color(0xFFFF8A2B), CoralPrimary, CoralDark))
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
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onScale((item.portionGrams - 25.0).coerceAtLeast(10.0)) },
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
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable { onScale(item.portionGrams + 25.0) },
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
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CoralPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = CoralPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$timeText • P ${meal.totalProteinG.roundToInt()}g • C ${meal.totalCarbG.roundToInt()}g • F ${meal.totalFatG.roundToInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${meal.totalCalories}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CoralPrimary,
                    )
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.labelSmall,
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
private fun EmptyMealsCard(onCaptureClick: () -> Unit) {
    Surface(
        shape = NutritionCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCaptureClick),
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
    var calText by remember { mutableStateOf(currentGoals.calories.toString()) }
    var proteinText by remember { mutableStateOf(currentGoals.proteinG.toString()) }
    var carbText by remember { mutableStateOf(currentGoals.carbG.toString()) }
    var fatText by remember { mutableStateOf(currentGoals.fatG.toString()) }
    var apiKeyText by remember { mutableStateOf(currentApiKey) }
    var modelText by remember { mutableStateOf(currentModel) }
    var showKey by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoralPrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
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
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sheet Header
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFFF9338), CoralPrimary, CoralDark))
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Cài đặt dinh dưỡng & AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = "Mục tiêu, Gemini API Key & Model",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng")
                }
            }

            // Section 1: Daily Goals Card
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "MỤC TIÊU HẰNG NGÀY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CoralPrimary,
                        letterSpacing = 0.6.sp,
                    )
                    OutlinedTextField(
                        value = calText,
                        onValueChange = { calText = it.filter(Char::isDigit) },
                        label = { Text("Calories (kcal)") },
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
                            label = { Text("Protein") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = carbText,
                            onValueChange = { carbText = it.filter(Char::isDigit) },
                            label = { Text("Carb") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter(Char::isDigit) },
                            label = { Text("Fat") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Section 2: Gemini API Key Card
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "GEMINI API KEY",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CoralPrimary,
                            letterSpacing = 0.6.sp,
                        )
                        val keyReady = apiKeyText.isNotBlank() || hasBundledDefaultKey
                        Surface(
                            shape = CircleShape,
                            color = if (keyReady) EmeraldGood.copy(alpha = 0.16f) else AmberWarn.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = if (keyReady) "Đã có key" else "Chưa nhập",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (keyReady) EmeraldGood else AmberWarn,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = if (hasBundledDefaultKey && apiKeyText.isBlank()) {
                            "Đang dùng key mặc định khi build. Dán key mới bên dưới nếu muốn ghi đè."
                        } else {
                            "Lấy key miễn phí tại aistudio.google.com. Key chỉ lưu cục bộ trên máy bạn."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = apiKeyText,
                        onValueChange = { apiKeyText = it },
                        label = { Text("API Key") },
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
                }
            }

            // Section 3: Gemini Model Picker & Live Fetch Card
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "MODEL AI (GOOGLE GEMINI)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CoralPrimary,
                        letterSpacing = 0.6.sp,
                    )

                    OutlinedTextField(
                        value = modelText,
                        onValueChange = { modelText = it },
                        label = { Text("Model đang dùng") },
                        placeholder = { Text(NutritionPreferences.DEFAULT_MODEL) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedButton(
                        onClick = { onFetchModels(apiKeyText) },
                        enabled = modelsState !is GeminiModelsUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CoralPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (modelsState is GeminiModelsUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CoralPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Đang tải từ Google...", color = CoralPrimary, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = CoralPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Tải danh sách model từ Google",
                                color = CoralPrimary,
                                fontWeight = FontWeight.Bold,
                            )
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
                                text = "Tìm thấy ${modelsState.models.size} model hỗ trợ generateContent — chạm để chọn:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                modelsState.models.forEach { info ->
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

            // Primary Save Button (Gradient Coral)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFFF8A2B), CoralPrimary, CoralDark))
                    )
                    .clickable {
                        val newGoals = NutritionGoals(
                            calories = (calText.toIntOrNull() ?: currentGoals.calories).coerceIn(800, 10000),
                            proteinG = (proteinText.toIntOrNull() ?: currentGoals.proteinG).coerceIn(20, 500),
                            carbG = (carbText.toIntOrNull() ?: currentGoals.carbG).coerceIn(20, 1000),
                            fatG = (fatText.toIntOrNull() ?: currentGoals.fatG).coerceIn(10, 300),
                        )
                        val cleanModel = NutritionPreferences.normalizeModelId(modelText)
                            .ifEmpty { NutritionPreferences.DEFAULT_MODEL }
                        onSave(newGoals, apiKeyText, cleanModel)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Lưu cài đặt",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                )
            }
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
        shape = RoundedCornerShape(14.dp),
        color = if (selected) CoralPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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

@Composable
private fun EditFoodItemDialog(
    initial: DetectedFoodItem,
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (DetectedFoodItem) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var portionLabel by remember { mutableStateOf(initial.portionLabel) }
    var grams by remember { mutableStateOf(initial.portionGrams.roundToInt().toString()) }
    var calories by remember { mutableStateOf(initial.calories.toString()) }
    var protein by remember { mutableStateOf(initial.proteinG.roundToInt().toString()) }
    var carb by remember { mutableStateOf(initial.carbG.roundToInt().toString()) }
    var fat by remember { mutableStateOf(initial.fatG.roundToInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên món ăn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = portionLabel,
                        onValueChange = { portionLabel = it },
                        label = { Text("Đơn vị (1 tô...)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it.filter(Char::isDigit) },
                        label = { Text("Gram") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }
                OutlinedTextField(
                    value = calories,
                    onValueChange = { calories = it.filter(Char::isDigit) },
                    label = { Text("Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter(Char::isDigit) },
                        label = { Text("P (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = carb,
                        onValueChange = { carb = it.filter(Char::isDigit) },
                        label = { Text("C (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter(Char::isDigit) },
                        label = { Text("F (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val g = (grams.toDoubleOrNull() ?: 100.0).coerceAtLeast(1.0)
                    val k = (calories.toIntOrNull() ?: 0).coerceAtLeast(0)
                    val p = (protein.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val c = (carb.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                    val f = (fat.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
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
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
            ) {
                Text("Xong", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        },
    )
}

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
    var title by remember { mutableStateOf("") }
    var mealType by remember { mutableStateOf(defaultMealType) }
    var grams by remember { mutableStateOf("200") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("0") }
    var carb by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm bữa ăn thủ công", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên món / bữa ăn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MealType.entries.forEach { type ->
                        FilterChip(
                            selected = mealType == type,
                            onClick = { mealType = type },
                            label = { Text(type.labelVi, fontSize = 12.sp) },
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
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it.filter(Char::isDigit) },
                        label = { Text("Gram") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter(Char::isDigit) },
                        label = { Text("P (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = carb,
                        onValueChange = { carb = it.filter(Char::isDigit) },
                        label = { Text("C (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter(Char::isDigit) },
                        label = { Text("F (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && (calories.toIntOrNull() ?: 0) >= 0,
                onClick = {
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
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoralPrimary),
            ) {
                Text("Lưu", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Huỷ") }
        },
    )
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
