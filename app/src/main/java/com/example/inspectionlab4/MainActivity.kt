package com.example.inspectionlab4

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF245B84))) {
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


@Composable
fun InspectionApp(
    recordDao: InspectionRecordDao,
    trackDao: TrackDao
) {
    var inTaskPage by remember { mutableStateOf(false) }
    var inHistoryPage by remember { mutableStateOf(false) }
    var inTrackPage by remember { mutableStateOf(false) }

    if (inTrackPage) {
        BackHandler { inTrackPage = false }
        TrackScreen(
            onBack = { inTrackPage = false },
            trackDao = trackDao
        )
    } else if (inHistoryPage) {
        BackHandler { inHistoryPage = false }
        InspectionHistoryScreen(recordDao, onBack = { inHistoryPage = false })
    } else if (inTaskPage) {
        val scope = rememberCoroutineScope()
        val controller = remember(scope) { InspectionController(scope) }
        BackHandler { inTaskPage = false }
        InspectionScreen(controller, onBack = { inTaskPage = false }, recordDao = recordDao)
    } else {
        InspectionHome(
            onEnter = { inTaskPage = true },
            onHistory = { inHistoryPage = true },
            onTrack = { inTrackPage = true }
        )
    }
}