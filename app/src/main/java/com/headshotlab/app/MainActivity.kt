package com.headshotlab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.headshotlab.app.data.local.AppLanguage
import com.headshotlab.app.data.local.HeadshotLabRepository
import com.headshotlab.app.ui.localization.LocalAppStrings
import com.headshotlab.app.ui.localization.stringsFor
import com.headshotlab.app.ui.sensitivity.SensitivityScreen
import com.headshotlab.app.ui.sensitivity.SensitivityViewModel
import com.headshotlab.app.ui.stats.StatsScreen
import com.headshotlab.app.ui.stats.StatsViewModel
import com.headshotlab.app.ui.theme.GamingColors
import com.headshotlab.app.ui.theme.HeadshotLabTheme
import com.headshotlab.app.ui.touchtest.TouchTestScreen
import com.headshotlab.app.ui.training.TrainingScreen
import com.headshotlab.app.ui.training.TrainingViewModel

private enum class MainTab {
    TRAINING,
    SENSITIVITY,
    TOUCH_TEST,
    STATS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as HeadshotLabApp).repository

        setContent {
            HeadshotLabRoot(repository = repository)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeadshotLabRoot(repository: HeadshotLabRepository) {
    val language by repository.preferences.language.collectAsStateWithLifecycle()
    val hapticsEnabled by repository.preferences.hapticsEnabled.collectAsStateWithLifecycle()
    val strings = stringsFor(language)
    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.TRAINING) }

    val trainingViewModel: TrainingViewModel = viewModel(
        factory = TrainingViewModel.Factory(repository)
    )
    val sensitivityViewModel: SensitivityViewModel = viewModel(
        factory = SensitivityViewModel.Factory(repository)
    )
    val statsViewModel: StatsViewModel = viewModel(
        factory = StatsViewModel.Factory(repository)
    )

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        HeadshotLabTheme {
            Scaffold(
                containerColor = GamingColors.Background,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = GamingColors.Surface,
                            titleContentColor = GamingColors.TextPrimary
                        ),
                        title = {
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = GamingColors.TextPrimary
                                )
                                Text(
                                    text = strings.offlineSafeBadge,
                                    fontSize = 11.sp,
                                    color = GamingColors.PositiveGreen
                                )
                            }
                        },
                        actions = {
                            // زر تبديل الاهتزاز الخفيف عند الهيد شوت
                            IconButton(onClick = {
                                repository.preferences.setHapticsEnabled(!hapticsEnabled)
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Vibration,
                                    contentDescription = if (hapticsEnabled) strings.hapticsOn else strings.hapticsOff,
                                    tint = if (hapticsEnabled) GamingColors.HeadshotOrange else GamingColors.TextMuted
                                )
                            }
                            // زر التبديل الفوري بين العربية (RTL) والإنجليزية (LTR)
                            Box(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GamingColors.SurfaceElevated)
                                    .border(1.dp, GamingColors.Border, RoundedCornerShape(8.dp))
                                    .clickable { repository.preferences.toggleLanguage() }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.languageToggleLabel,
                                    color = GamingColors.AccentCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = GamingColors.Surface,
                        tonalElevation = 0.dp
                    ) {
                        val navItems = listOf(
                            Triple(MainTab.TRAINING, strings.tabTraining, Icons.Default.GpsFixed),
                            Triple(MainTab.SENSITIVITY, strings.tabSensitivity, Icons.Default.Tune),
                            Triple(MainTab.TOUCH_TEST, strings.tabTouchTest, Icons.Default.TouchApp),
                            Triple(MainTab.STATS, strings.tabStats, Icons.Default.BarChart)
                        )
                        navItems.forEach { (tab, label, icon: ImageVector) ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(imageVector = icon, contentDescription = label)
                                },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = GamingColors.HeadshotOrange,
                                    selectedTextColor = GamingColors.HeadshotOrange,
                                    indicatorColor = GamingColors.HeadshotOrange.copy(alpha = 0.16f),
                                    unselectedIconColor = GamingColors.TextSecondary,
                                    unselectedTextColor = GamingColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        MainTab.TRAINING -> TrainingScreen(viewModel = trainingViewModel)
                        MainTab.SENSITIVITY -> SensitivityScreen(viewModel = sensitivityViewModel)
                        MainTab.TOUCH_TEST -> TouchTestScreen(hapticsEnabled = hapticsEnabled)
                        MainTab.STATS -> StatsScreen(viewModel = statsViewModel)
                    }
                }
            }
        }
    }
}
