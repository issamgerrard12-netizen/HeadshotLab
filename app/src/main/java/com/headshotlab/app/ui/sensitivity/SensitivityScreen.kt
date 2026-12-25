package com.headshotlab.app.ui.sensitivity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.headshotlab.app.data.local.SensitivityProfileEntity
import com.headshotlab.app.domain.Playstyle
import com.headshotlab.app.ui.components.GamingCard
import com.headshotlab.app.ui.components.SectionHeader
import com.headshotlab.app.ui.components.SelectablePill
import com.headshotlab.app.ui.localization.AppStrings
import com.headshotlab.app.ui.localization.LocalAppStrings
import com.headshotlab.app.ui.theme.GamingColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SensitivityScreen(
    viewModel: SensitivityViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profiles by viewModel.savedProfiles.collectAsStateWithLifecycle()

    var showSaveDialog by remember { mutableStateOf(false) }
    var profileName by remember { mutableStateOf("") }
    var profileNotes by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. مدخلات مواصفات الهاتف وأسلوب اللعب
        GamingCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = strings.sensitivityTitle,
                    subtitle = strings.sensitivityDisclaimer
                )

                // حجم الشاشة (بوصة)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.screenInchesLabel, color = GamingColors.TextSecondary, fontSize = 12.sp)
                    Text(
                        text = String.format(Locale.US, "%.1f\"", state.input.screenInches),
                        color = GamingColors.AccentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Slider(
                    value = state.input.screenInches,
                    onValueChange = { v ->
                        val stepped = (v * 10f).roundToInt() / 10f
                        viewModel.updateInput { it.copy(screenInches = stepped) }
                    },
                    valueRange = 5.5f..7.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = GamingColors.AccentCyan,
                        activeTrackColor = GamingColors.AccentCyan
                    )
                )

                // كثافة الشاشة DPI
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.dpiLabel, color = GamingColors.TextSecondary, fontSize = 12.sp)
                    Text(
                        text = "${state.input.dpi} DPI",
                        color = GamingColors.HeadshotOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Slider(
                    value = state.input.dpi.toFloat(),
                    onValueChange = { v ->
                        viewModel.updateInput { it.copy(dpi = (v / 10f).roundToInt() * 10) }
                    },
                    valueRange = 320f..640f,
                    colors = SliderDefaults.colors(
                        thumbColor = GamingColors.HeadshotOrange,
                        activeTrackColor = GamingColors.HeadshotOrange
                    )
                )

                // معدل التحديث (60 / 90 / 120 Hz)
                Text(strings.refreshRateLabel, color = GamingColors.TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(60, 90, 120).forEach { hz ->
                        SelectablePill(
                            text = "$hz ${strings.hzShort}",
                            selected = state.input.refreshRateHz == hz,
                            onClick = { viewModel.updateInput { it.copy(refreshRateHz = hz) } },
                            modifier = Modifier.weight(1f),
                            activeColor = GamingColors.AccentCyan
                        )
                    }
                }

                // الرام RAM
                Text(strings.ramLabel, color = GamingColors.TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(2, 3, 4, 6, 8, 12).forEach { ram ->
                        SelectablePill(
                            text = "${ram}G",
                            selected = state.input.ramGb == ram,
                            onClick = { viewModel.updateInput { it.copy(ramGb = ram) } },
                            modifier = Modifier.weight(1f),
                            activeColor = GamingColors.PositiveGreen
                        )
                    }
                }

                // أسلوب اللعب (راش / متوازن / سنايبر)
                Text(strings.playstyleLabel, color = GamingColors.TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectablePill(
                        text = strings.playstyleRush,
                        selected = state.input.playstyle == Playstyle.RUSH,
                        onClick = { viewModel.updateInput { it.copy(playstyle = Playstyle.RUSH) } },
                        modifier = Modifier.weight(1f),
                        activeColor = GamingColors.HeadshotRed
                    )
                    SelectablePill(
                        text = strings.playstyleBalanced,
                        selected = state.input.playstyle == Playstyle.BALANCED,
                        onClick = { viewModel.updateInput { it.copy(playstyle = Playstyle.BALANCED) } },
                        modifier = Modifier.weight(1f),
                        activeColor = GamingColors.HeadshotOrange
                    )
                    SelectablePill(
                        text = strings.playstyleSniper,
                        selected = state.input.playstyle == Playstyle.SNIPER,
                        onClick = { viewModel.updateInput { it.copy(playstyle = Playstyle.SNIPER) } },
                        modifier = Modifier.weight(1f),
                        activeColor = GamingColors.AccentCyan
                    )
                }

                // عدد الأصابع (2 / 3 / 4)
                Text(strings.fingersLabel, color = GamingColors.TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(2, 3, 4).forEach { fingers ->
                        SelectablePill(
                            text = "$fingers",
                            selected = state.input.fingerCount == fingers,
                            onClick = { viewModel.updateInput { it.copy(fingerCount = fingers) } },
                            modifier = Modifier.weight(1f),
                            activeColor = GamingColors.WarningAmber
                        )
                    }
                }
            }
        }

        // 2. بطاقة القيم المقترحة
        val rec = state.recommendation
        GamingCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = GamingColors.HeadshotOrange.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                SectionHeader(title = strings.recommendedTitle)

                SensitivityBarRow(strings.sensGeneral, rec.general, 200, GamingColors.HeadshotRed)
                SensitivityBarRow(strings.sensRedDot, rec.redDot, 200, GamingColors.HeadshotOrange)
                SensitivityBarRow(strings.sens2x, rec.scope2x, 200, GamingColors.WarningAmber)
                SensitivityBarRow(strings.sens4x, rec.scope4x, 200, GamingColors.AccentCyan)
                SensitivityBarRow(strings.sensSniper, rec.sniperScope, 200, GamingColors.PositiveGreen)
                SensitivityBarRow(strings.sensFreeLook, rec.freeLook, 200, GamingColors.TextSecondary)

                HorizontalDivider(color = GamingColors.Border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.sensFireBtn,
                        color = GamingColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${rec.fireButtonSize}%",
                        color = GamingColors.HeadshotOrange,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                }

                Button(
                    onClick = {
                        profileName = ""
                        profileNotes = ""
                        showSaveDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GamingColors.HeadshotOrange)
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.saveProfileBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. بطاقة مقارنة ملفين (إذا اختار المستخدم ملفين)
        if (state.compareMode && state.selectedCompareIds.size == 2) {
            val p1 = profiles.firstOrNull { it.id == state.selectedCompareIds[0] }
            val p2 = profiles.firstOrNull { it.id == state.selectedCompareIds[1] }
            if (p1 != null && p2 != null) {
                ProfileComparisonCard(p1 = p1, p2 = p2, strings = strings)
            }
        }

        // 4. قائمة ملفات الإعدادات المحفوظة
        GamingCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(
                    title = "${strings.savedProfilesTitle} (${profiles.size})",
                    subtitle = if (state.compareMode) strings.selectTwoToCompare else null,
                    trailing = {
                        if (profiles.size >= 2) {
                            TextButton(onClick = { viewModel.toggleCompareMode() }) {
                                Icon(
                                    Icons.Default.CompareArrows,
                                    contentDescription = null,
                                    tint = GamingColors.AccentCyan
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (state.compareMode) strings.exitCompare else strings.compareProfiles,
                                    color = GamingColors.AccentCyan,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                )

                if (profiles.isEmpty()) {
                    Text(
                        text = strings.noProfilesYet,
                        color = GamingColors.TextMuted,
                        fontSize = 12.sp
                    )
                } else {
                    profiles.forEach { profile ->
                        val isSelectedForCompare = profile.id in state.selectedCompareIds
                        SavedProfileItem(
                            profile = profile,
                            compareMode = state.compareMode,
                            isSelectedForCompare = isSelectedForCompare,
                            strings = strings,
                            onSelectCompare = { viewModel.toggleCompareSelection(profile.id) },
                            onLoad = { viewModel.loadProfile(profile) },
                            onDelete = { viewModel.deleteProfile(profile) }
                        )
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = GamingColors.Surface,
            title = {
                Text(strings.saveProfileBtn, color = GamingColors.TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text(strings.profileNameHint, fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GamingColors.HeadshotOrange,
                            unfocusedBorderColor = GamingColors.Border,
                            focusedTextColor = GamingColors.TextPrimary,
                            unfocusedTextColor = GamingColors.TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = profileNotes,
                        onValueChange = { profileNotes = it },
                        label = { Text(strings.profileNotesHint, fontSize = 12.sp) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GamingColors.AccentCyan,
                            unfocusedBorderColor = GamingColors.Border,
                            focusedTextColor = GamingColors.TextPrimary,
                            unfocusedTextColor = GamingColors.TextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentProfile(profileName, profileNotes)
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GamingColors.HeadshotOrange)
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(strings.cancel, color = GamingColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SensitivityBarRow(
    label: String,
    value: Int,
    max: Int,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = GamingColors.TextSecondary, fontSize = 12.sp)
            Text(
                text = "$value",
                color = GamingColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        LinearProgressIndicator(
            progress = { (value.toFloat() / max.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = barColor,
            trackColor = GamingColors.SurfaceHighlight
        )
    }
}

@Composable
private fun SavedProfileItem(
    profile: SensitivityProfileEntity,
    compareMode: Boolean,
    isSelectedForCompare: Boolean,
    strings: AppStrings,
    onSelectCompare: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    val border = if (isSelectedForCompare) GamingColors.AccentCyan else GamingColors.Border
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GamingColors.SurfaceElevated)
            .border(if (isSelectedForCompare) 2.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable {
                if (compareMode) onSelectCompare() else onLoad()
            }
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        color = GamingColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "${profile.dpi} DPI • ${profile.refreshRateHz}Hz • ${profile.ramGb}G • ${profile.fingerCount}F",
                        color = GamingColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                if (!compareMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onLoad) {
                            Text(strings.applyToCalculator, color = GamingColors.AccentCyan, fontSize = 12.sp)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = strings.delete,
                                tint = GamingColors.HeadshotRed
                            )
                        }
                    }
                }
            }

            Text(
                text = "Gen ${profile.general} | Red ${profile.redDot} | 2x ${profile.scope2x} | 4x ${profile.scope4x} | Snip ${profile.sniperScope} | Btn ${profile.fireButtonSize}%",
                color = GamingColors.HeadshotOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )

            if (profile.notes.isNotBlank()) {
                Text(
                    text = profile.notes,
                    color = GamingColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun ProfileComparisonCard(
    p1: SensitivityProfileEntity,
    p2: SensitivityProfileEntity,
    strings: AppStrings
) {
    GamingCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = GamingColors.AccentCyan
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("", modifier = Modifier.weight(1.2f))
                Text(p1.name, color = GamingColors.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(p2.name, color = GamingColors.HeadshotOrange, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = GamingColors.Border)
            CompareRow(strings.sensGeneral, p1.general, p2.general)
            CompareRow(strings.sensRedDot, p1.redDot, p2.redDot)
            CompareRow(strings.sens2x, p1.scope2x, p2.scope2x)
            CompareRow(strings.sens4x, p1.scope4x, p2.scope4x)
            CompareRow(strings.sensSniper, p1.sniperScope, p2.sniperScope)
            CompareRow(strings.sensFreeLook, p1.freeLook, p2.freeLook)
            CompareRow(strings.sensFireBtn, p1.fireButtonSize, p2.fireButtonSize, suffix = "%")
        }
    }
}

@Composable
private fun CompareRow(label: String, v1: Int, v2: Int, suffix: String = "") {
    val diff = v2 - v1
    val diffText = when {
        diff > 0 -> " (+$diff)"
        diff < 0 -> " ($diff)"
        else -> ""
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = GamingColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1.2f))
        Text("$v1$suffix", color = GamingColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(
            text = "$v2$suffix$diffText",
            color = when {
                diff > 0 -> GamingColors.PositiveGreen
                diff < 0 -> GamingColors.HeadshotRed
                else -> GamingColors.TextPrimary
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
    }
}
