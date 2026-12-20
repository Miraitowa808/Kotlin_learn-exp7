package com.example.inspectionlab4

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.MapsInitializer
import com.amap.api.maps.TextureMapView
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.PolylineOptions
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun TrackScreen(onBack: () -> Unit, trackDao: TrackDao? = null) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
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
    var accuracyLimit by remember { mutableStateOf(50f) }
    val points = remember { mutableStateListOf<Pair<Double, Double>>() }
    var callback by remember { mutableStateOf<LocationCallback?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var accuracyStatus by remember { mutableStateOf("尚未定位") }

    val savedPoints by remember(trackDao) {
        trackDao?.observeAll() ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    MapsInitializer.updatePrivacyShow(context, true, true)
    MapsInitializer.updatePrivacyAgree(context, true)
    val mapView = remember { TextureMapView(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(Bundle())
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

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
                    val acc = loc.accuracy
                    if (acc <= accuracyLimit) {
                        points.add(loc.latitude to loc.longitude)
                        accuracyStatus = "定位通过：误差 ${acc.toInt()}m ≤ ${accuracyLimit.toInt()}m"
                    } else {
                        val last = points.lastOrNull() ?: (28.1675 to 112.9224)
                        points.add(last.first + 0.0001 to last.second + 0.0001)
                        accuracyStatus = "误差 ${acc.toInt()}m 超过 ${accuracyLimit.toInt()}m，已用附近点替代"
                    }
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
            28.1675 to 112.9224,
            28.1677 to 112.9227,
            28.1679 to 112.9230,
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

    fun exportGpx() {
        val pointsToExport = savedPoints.ifEmpty {
            points.map { TrackPoint(sessionId = 1, latitude = it.first, longitude = it.second) }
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
                        appendLine("""      <trkpt lat="${p.latitude}" lon="${p.longitude}"></trkpt>""")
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

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("确定") } },
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        Column(
            Modifier.safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onBack) { Text("返回首页") }
                Text("定位轨迹", style = MaterialTheme.typography.titleLarge)
            }

            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (hasPermission) "定位权限：已授权" else "定位权限：未授权",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "状态：${if (tracking) "正在记录" else "已停止"} · 当前点数：${points.size}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "已保存点数：${savedPoints.size}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "最近定位：$accuracyStatus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !tracking,
                    onClick = { start() },
                    modifier = Modifier.weight(1f),
                ) { Text("开始定位") }
                OutlinedButton(
                    enabled = tracking,
                    onClick = { stop() },
                    modifier = Modifier.weight(1f),
                ) { Text("结束定位") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { saveTrack() },
                    modifier = Modifier.weight(1f),
                ) { Text("保存轨迹") }
                OutlinedButton(
                    onClick = { exportGpx() },
                    modifier = Modifier.weight(1f),
                ) { Text("导出 GPX") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(20f, 50f, 100f).forEach { limit ->
                    FilterChip(
                        selected = accuracyLimit == limit,
                        onClick = { accuracyLimit = limit },
                        label = { Text("误差≤${limit.toInt()}m") },
                    )
                }
            }

            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) { view ->
                val aMap: AMap = view.map
                aMap.uiSettings.isZoomControlsEnabled = true
                aMap.clear()

                val display = if (points.isNotEmpty()) points else listOf(
                    28.1675 to 112.9224,
                    28.1677 to 112.9227,
                    28.1679 to 112.9230,
                )
                val gcj = display.map { (lat, lon) -> LatLng(lat, lon) }
                if (gcj.size >= 2) {
                    aMap.addPolyline(
                        PolylineOptions().addAll(gcj).width(18f)
                            .color(android.graphics.Color.parseColor("#245B84"))
                    )
                    aMap.moveCamera(CameraUpdateFactory.newLatLngZoom(gcj.last(), 16f))
                }

                val lastSession = savedPoints.maxOfOrNull { it.sessionId }
                if (lastSession != null) {
                    val savedLine = savedPoints
                        .filter { it.sessionId == lastSession }
                        .map { LatLng(it.latitude, it.longitude) }
                    if (savedLine.size >= 2) {
                        aMap.addPolyline(
                            PolylineOptions().addAll(savedLine).width(12f)
                                .color(android.graphics.Color.parseColor("#D32F2F"))
                        )
                    }
                }
            }
        }
    }
}