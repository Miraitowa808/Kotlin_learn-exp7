package com.example.inspectionlab4

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch
import kotlin.math.max

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
@Composable
fun TrackScreen(onBack: () -> Unit, trackDao: TrackDao? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fused = remember { LocationServices.getFusedLocationProviderClient(context) }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    var tracking by remember { mutableStateOf(false) }
    val points = remember { mutableStateListOf<Pair<Double, Double>>() }
    var callback by remember { mutableStateOf<LocationCallback?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    // 回看：从数据库读已保存轨迹
    val savedPoints by remember(trackDao) {
        trackDao?.observeAll() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    fun start() {
        if (!hasPermission) {
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        points.clear()
        tracking = true
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L).build()
        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc: Location ->
                    points.add(loc.latitude to loc.longitude)
                }
            }
        }
        callback = cb
        @SuppressLint("MissingPermission")
        fused.requestLocationUpdates(req, cb, context.mainLooper)
    }

    fun stop() {
        callback?.let { fused.removeLocationUpdates(it) }
        callback = null
        tracking = false
    }

    fun saveTrack() {
        val list = if (points.isNotEmpty()) points else listOf(
            39.9000 to 116.4000,
            39.9005 to 116.4008,
            39.9010 to 116.4015,
        )
        scope.launch {
            val nextSession = (trackDao?.maxSessionId() ?: 0L) + 1L
            trackDao?.insertAll(
                list.map { (lat, lon) ->
                    TrackPoint(sessionId = nextSession, latitude = lat, longitude = lon)
                }
            )
            message = "轨迹已保存，共 ${list.size} 个点"
        }
    }

    fun clearSaved() {
        scope.launch {
            trackDao?.clearAll()
            message = "已清空保存轨迹"
        }
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("确定") } },
        )
    }

    fun exportGpx() {
        val pointsToExport = savedPoints.ifEmpty {
            points.map {
                TrackPoint(
                    sessionId = 1,
                    latitude = it.first,
                    longitude = it.second
                )
            }
        }
        if (pointsToExport.isEmpty()) {
            message = "暂无可导出的轨迹点"
            return
        }
        scope.launch {
            try {
                val dir = context.getExternalFilesDir(null) ?: context.filesDir
                val file = File(dir, "inspection_track_${System.currentTimeMillis()}.gpx")
                val gpx = buildString {
                    appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
                    appendLine("""<gpx version="1.1" creator="CampusInspection">""")
                    appendLine("  <trk>")
                    appendLine("    <name>Campus Inspection Track</name>")
                    appendLine("    <trkseg>")
                    pointsToExport.forEach { p ->
                        appendLine(
                            """      <trkpt lat="${p.latitude}" lon="${p.longitude}"></trkpt>"""
                        )
                    }
                    appendLine("    </trkseg>")
                    appendLine("  </trk>")
                    appendLine("</gpx>")
                }
                file.writeText(gpx)
                message = "GPX 已导出：${file.absolutePath}"
            } catch (e: Exception) {
                message = "导出失败：${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    val currentDisplay = if (points.size >= 2) points else listOf(
        39.9000 to 116.4000,
        39.9005 to 116.4008,
        39.9010 to 116.4015,
        39.9015 to 116.4022,
    )

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TextButton(onClick = onBack) { Text("返回首页") }
            Text("定位轨迹", style = MaterialTheme.typography.headlineMedium)
            Text(if (hasPermission) "定位权限：已授权" else "定位权限：未授权")
            Text("状态：${if (tracking) "正在记录" else "已停止"} · 当前点数：${points.size}")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !tracking, onClick = { start() }) { Text("开始定位") }
                OutlinedButton(enabled = tracking, onClick = { stop() }) { Text("结束定位") }
                OutlinedButton(
                    enabled = !tracking,
                    onClick = { saveTrack() }
                ) { Text("保存轨迹") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { clearSaved() }) { Text("清空已保存") }
                OutlinedButton(onClick = { exportGpx() }) { Text("导出 GPX") }
                Text("已保存点数：${savedPoints.size}")
            }

            Text("当前/演示轨迹（WGS84）", style = MaterialTheme.typography.labelMedium)

            Canvas(Modifier.fillMaxWidth().weight(1f)) {
                if (currentDisplay.size >= 2) {
                    val minLat = currentDisplay.minOf { it.first }
                    val maxLat = currentDisplay.maxOf { it.first }
                    val minLon = currentDisplay.minOf { it.second }
                    val maxLon = currentDisplay.maxOf { it.second }
                    val latSpan = max(maxLat - minLat, 1e-5)
                    val lonSpan = max(maxLon - minLon, 1e-5)
                    val path = Path()
                    currentDisplay.forEachIndexed { i, (lat, lon) ->
                        val x = ((lon - minLon) / lonSpan).toFloat() * size.width
                        val y = (1f - ((lat - minLat) / latSpan).toFloat()) * size.height
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, Color(0xFF245B84), style = Stroke(width = 6f))
                    currentDisplay.forEach { (lat, lon) ->
                        val x = ((lon - minLon) / lonSpan).toFloat() * size.width
                        val y = (1f - ((lat - minLat) / latSpan).toFloat()) * size.height
                        drawCircle(Color.Red, radius = 8f, center = Offset(x, y))
                    }
                }
            }

            if (savedPoints.isNotEmpty()) {
                Text("已保存轨迹回看（最近会话）", style = MaterialTheme.typography.labelMedium)
                Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                    val lastSession = savedPoints.maxOf { it.sessionId }
                    val sessionPoints = savedPoints.filter { it.sessionId == lastSession }
                        .map { it.latitude to it.longitude }
                    if (sessionPoints.size >= 2) {
                        val minLat = sessionPoints.minOf { it.first }
                        val maxLat = sessionPoints.maxOf { it.first }
                        val minLon = sessionPoints.minOf { it.second }
                        val maxLon = sessionPoints.maxOf { it.second }
                        val latSpan = max(maxLat - minLat, 1e-5)
                        val lonSpan = max(maxLon - minLon, 1e-5)
                        val path = Path()
                        sessionPoints.forEachIndexed { i, (lat, lon) ->
                            val x = ((lon - minLon) / lonSpan).toFloat() * size.width
                            val y = (1f - ((lat - minLat) / latSpan).toFloat()) * size.height
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, Color(0xFFD32F2F), style = Stroke(width = 6f))
                    }
                }
            }
        }
    }
}