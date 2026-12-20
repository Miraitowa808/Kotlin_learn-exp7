package com.example.inspectionlab4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF245B84),
                    background = Color(0xFFF5F7FA),
                    surface = Color.White,
                    surfaceVariant = Color(0xFFE9EEF5),
                    onSurfaceVariant = Color(0xFF4A5568),
                )
            ) {
                val context = LocalContext.current.applicationContext
                val db = remember(context) { InspectionDatabase.get(context) }
                InspectionApp(
                    recordDao = db.recordDao(),
                    trackDao = db.trackDao()
                )
            }
        }
    }
}

enum class MainTab(val label: String) {
    Home("首页"),
    Task("任务"),
    History("历史"),
    Track("轨迹"),
}

@Composable
fun InspectionApp(
    recordDao: InspectionRecordDao,
    trackDao: TrackDao
) {
    var selectedTab by remember { mutableStateOf(MainTab.Home) }
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { InspectionController(scope) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    MainTab.Home -> Icons.Default.Home
                                    MainTab.Task -> Icons.Default.List
                                    MainTab.History -> Icons.Default.DateRange
                                    MainTab.Track -> Icons.Default.LocationOn
                                },
                                contentDescription = tab.label,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Image(
                painter = painterResource(R.drawable.bg_banner),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.85f))
            )

            when (selectedTab) {
                MainTab.Home -> InspectionHome(
                    onEnter = { selectedTab = MainTab.Task },
                    onHistory = { selectedTab = MainTab.History },
                    onTrack = { selectedTab = MainTab.Track },
                )
                MainTab.Task -> InspectionScreen(
                    controller = controller,
                    onBack = { selectedTab = MainTab.Home },
                    recordDao = recordDao,
                )
                MainTab.History -> InspectionHistoryScreen(recordDao, onBack = { selectedTab = MainTab.Home })
                MainTab.Track -> TrackScreen(onBack = { selectedTab = MainTab.Home }, trackDao = trackDao)
            }
        }
    }
}