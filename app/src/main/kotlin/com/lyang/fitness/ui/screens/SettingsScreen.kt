package com.lyang.fitness.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.talktofit.exerciseplayer.ExerciseSex
import com.lyang.fitness.BuildConfig
import com.lyang.fitness.data.model.NutritionGoals
import com.lyang.fitness.data.nutrition.NutritionPreferences
import com.lyang.fitness.data.update.UpdateCheckState
import com.lyang.fitness.data.workout.RestTimerNotifier
import com.lyang.fitness.ui.components.BackdropStyle
import com.lyang.fitness.ui.components.TransparentScreenBackdrop
import com.lyang.fitness.ui.components.pressScale
import com.lyang.fitness.ui.theme.AmberWarn
import com.lyang.fitness.ui.theme.AppPalette
import com.lyang.fitness.ui.theme.AppThemeMode
import com.lyang.fitness.ui.theme.AppThemeState
import com.lyang.fitness.ui.theme.CoralPrimary
import com.lyang.fitness.ui.theme.EmeraldGood
import com.lyang.fitness.ui.viewmodel.GeminiModelsUiState

private val SettingsCardShape = RoundedCornerShape(24.dp)
private val SettingsPillShape = RoundedCornerShape(50)

@Composable
fun SettingsScreen(
    preferredSex: ExerciseSex,
    nutritionGoals: NutritionGoals,
    geminiApiKey: String,
    geminiModel: String,
    modelsState: GeminiModelsUiState,
    updateState: UpdateCheckState,
    onChangeSex: (ExerciseSex) -> Unit,
    onSaveNutritionGoals: (NutritionGoals) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveModel: (String) -> Unit,
    onFetchModels: (String?) -> Unit,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val activePalette = AppThemeState.palette
    val activeThemeMode = AppThemeState.themeMode

    var calText by remember(nutritionGoals) { mutableStateOf(nutritionGoals.calories.toString()) }
    var proteinText by remember(nutritionGoals) { mutableStateOf(nutritionGoals.proteinG.toString()) }
    var carbText by remember(nutritionGoals) { mutableStateOf(nutritionGoals.carbG.toString()) }
    var fatText by remember(nutritionGoals) { mutableStateOf(nutritionGoals.fatG.toString()) }

    var apiKeyText by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var modelText by remember(geminiModel) { mutableStateOf(geminiModel) }
    var showKey by remember { mutableStateOf(false) }

    val hasBundledKey = BuildConfig.DEFAULT_GEMINI_API_KEY.isNotBlank()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoralPrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        focusedLabelColor = CoralPrimary,
        cursorColor = CoralPrimary,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TransparentScreenBackdrop(style = BackdropStyle.SETTINGS)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cài đặt",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "Giao diện, bảng màu, mô hình 3D, dinh dưỡng & AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. App Color Palette & Theme Mode
                item(key = "section_appearance") {
                    SettingsSectionCard(title = "GIAO DIỆN & BẢNG MÀU") {
                        Text(
                            text = "Màu chủ đạo",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppPalette.entries.forEach { itemPalette ->
                                val selected = activePalette == itemPalette
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressScale(0.92f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            AppThemeState.setPalette(context, itemPalette)
                                        }
                                        .padding(vertical = 4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(itemPalette.primary)
                                            .then(
                                                if (selected) {
                                                    Modifier.border(
                                                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.onBackground),
                                                        CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = itemPalette.labelVi.substringAfter(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) itemPalette.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Chế độ sáng / tối",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SettingsPillShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = activeThemeMode == mode
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        AppThemeState.setThemeMode(context, mode)
                                    },
                                    shape = SettingsPillShape,
                                    color = if (selected) CoralPrimary.copy(alpha = 0.92f) else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .pressScale(0.95f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.labelVi,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. 3D Avatar Model Gender
                item(key = "section_3d_model") {
                    SettingsSectionCard(title = "MÔ HÌNH 3D & GIẢI PHẪU") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SettingsPillShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(ExerciseSex.MALE to "Nam", ExerciseSex.FEMALE to "Nữ").forEach { (sex, label) ->
                                val selected = preferredSex == sex
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onChangeSex(sex)
                                    },
                                    shape = SettingsPillShape,
                                    color = if (selected) CoralPrimary.copy(alpha = 0.92f) else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .pressScale(0.95f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Mô hình $label",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2b. Lockscreen Live Pill (Android 16 / ColorOS Live Alerts)
                item(key = "section_live_pill") {
                    val liveEnabled = remember { RestTimerNotifier.canPostPromotedLiveUpdates(context) }
                    SettingsSectionCard(
                        title = "LIVE PILL MÀN HÌNH KHOÁ (LIVE ALERTS)",
                        trailingBadge = if (liveEnabled) "Đã bật" else "Chưa cấp quyền",
                        trailingBadgeColor = if (liveEnabled) EmeraldGood else AmberWarn,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Cho phép hiện Live Pill đồng hồ tập & đếm ngược nghỉ trên thanh trạng thái và màn hình khoá.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                            )
                            Surface(
                                onClick = { RestTimerNotifier.openLiveUpdatesSettings(context) },
                                shape = SettingsPillShape,
                                color = CoralPrimary.copy(alpha = 0.14f),
                                modifier = Modifier.pressScale(0.94f),
                            ) {
                                Text(
                                    text = if (liveEnabled) "Cài đặt" else "Bật ngay",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                // 3. Nutrition Goals
                item(key = "section_nutrition") {
                    SettingsSectionCard(title = "MỤC TIÊU DINH DƯỠNG") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                Triple("Giảm mỡ", 1800, Triple(150, 160, 55)),
                                Triple("Giữ dáng", 2200, Triple(160, 230, 70)),
                                Triple("Tăng cơ", 2700, Triple(180, 320, 75)),
                            ).forEach { (label, cal, macros) ->
                                Surface(
                                    onClick = {
                                        calText = cal.toString()
                                        proteinText = macros.first.toString()
                                        carbText = macros.second.toString()
                                        fatText = macros.third.toString()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressScale(0.95f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "$cal kcal",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = CoralPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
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

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .pressScale(0.96f)
                                .clip(SettingsPillShape)
                                .background(CoralPrimary.copy(alpha = 0.92f))
                                .clickable {
                                    onSaveNutritionGoals(
                                        NutritionGoals(
                                            calories = (calText.toIntOrNull() ?: nutritionGoals.calories).coerceIn(800, 10000),
                                            proteinG = (proteinText.toIntOrNull() ?: nutritionGoals.proteinG).coerceIn(20, 500),
                                            carbG = (carbText.toIntOrNull() ?: nutritionGoals.carbG).coerceIn(20, 1000),
                                            fatG = (fatText.toIntOrNull() ?: nutritionGoals.fatG).coerceIn(10, 300),
                                        ),
                                    )
                                    Toast.makeText(context, "Đã lưu mục tiêu dinh dưỡng!", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Lưu mục tiêu", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 4. Google Gemini AI (Calorie Scanner + AI Coach)
                item(key = "section_ai") {
                    val keyReady = apiKeyText.isNotBlank() || hasBundledKey
                    SettingsSectionCard(
                        title = "GOOGLE GEMINI AI (CALORIES & COACH)",
                        trailingBadge = if (keyReady) "Sẵn sàng" else "Chưa nhập key",
                        trailingBadgeColor = if (keyReady) EmeraldGood else AmberWarn,
                    ) {
                        OutlinedTextField(
                            value = apiKeyText,
                            onValueChange = { apiKeyText = it },
                            label = { Text("Gemini API Key") },
                            placeholder = {
                                Text(
                                    if (hasBundledKey) "Đang dùng key mặc định (dán để ghi đè)"
                                    else "Lấy miễn phí tại aistudio.google.com",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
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
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CoralPrimary)
                                    } else {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = "Tải model", tint = CoralPrimary, modifier = Modifier.size(21.dp))
                                    }
                                }
                            }
                        }

                        when (modelsState) {
                            is GeminiModelsUiState.Error -> {
                                Text(modelsState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            is GeminiModelsUiState.Loaded -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 170.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    items(modelsState.models, key = { it.id }) { info ->
                                        val selected = NutritionPreferences.normalizeModelId(modelText) == info.id
                                        Surface(
                                            onClick = { modelText = info.id },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) CoralPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) CoralPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = info.id,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) CoralPrimary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (selected) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = CoralPrimary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            else -> Unit
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .pressScale(0.96f)
                                .clip(SettingsPillShape)
                                .background(CoralPrimary.copy(alpha = 0.92f))
                                .clickable {
                                    onSaveApiKey(apiKeyText)
                                    val cleanModel = NutritionPreferences.normalizeModelId(modelText)
                                        .ifEmpty { NutritionPreferences.DEFAULT_MODEL }
                                    onSaveModel(cleanModel)
                                    Toast.makeText(context, "Đã lưu cấu hình Gemini AI!", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("Lưu cấu hình AI", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 5. App Info & Updates
                item(key = "section_about") {
                    SettingsSectionCard(title = "ỨNG DỤNG & CẬP NHẬT") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = "LyangFitness v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Build ${BuildConfig.GIT_SHA.take(7)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Surface(
                                onClick = {
                                    if (updateState !is UpdateCheckState.Checking) onCheckForUpdates()
                                },
                                shape = SettingsPillShape,
                                color = CoralPrimary.copy(alpha = 0.14f),
                                modifier = Modifier.pressScale(0.94f),
                            ) {
                                Text(
                                    text = if (updateState is UpdateCheckState.Checking) "Đang kiểm tra..." else "Kiểm tra cập nhật",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoralPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    trailingBadge: String? = null,
    trailingBadgeColor: Color = CoralPrimary,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = SettingsCardShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CoralPrimary,
                )
                if (trailingBadge != null) {
                    Surface(
                        shape = SettingsPillShape,
                        color = trailingBadgeColor.copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = trailingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = trailingBadgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            content()
        }
    }
}
