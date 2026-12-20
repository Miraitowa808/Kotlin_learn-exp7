package com.example.inspectionlab4

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun rememberRecordInspection(dao: InspectionRecordDao?): ((InspectionTask, String, String) -> Unit)? {
    if (dao == null) return null
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("确定") } },
        )
    }
    return { task, note, photoPaths ->
        scope.launch {
            try {
                val name = InspectorNameStore.observe(context).first()
                dao.insert(
                    InspectionRecord(
                        taskId = task.id,
                        deviceName = task.deviceName,
                        location = task.location,
                        inspectorName = name,
                        note = note,
                        photoPaths = photoPaths,
                    )
                )
                message = "已保存巡检记录"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                e.printStackTrace()
                message = "保存失败：${e.message ?: e.javaClass.simpleName}"
            }
        }
    }
}

@Composable
fun InspectionHistoryScreen(dao: InspectionRecordDao, onBack: () -> Unit) {
    val records by remember(dao) { dao.observeAll() }.collectAsState(initial = null)
    val recordTask = rememberRecordInspection(dao)
    val demoTask = InspectionTask("A203-DEMO", "投影仪", "A203 实验室", "待巡检")
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detailRecord by remember { mutableStateOf<InspectionRecord?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    exportMessage?.let { text ->
        AlertDialog(
            onDismissRequest = { exportMessage = null },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { exportMessage = null }) { Text("确定") } },
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        val detail = detailRecord
        if (detail != null) {
            Column(
                Modifier.safeDrawingPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { detailRecord = null }) { Text("返回历史") }
                    Text("巡检详情", style = MaterialTheme.typography.titleLarge)
                }

                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("#${detail.id}  ${detail.deviceName}", style = MaterialTheme.typography.titleLarge)
                        Text("任务：${detail.taskId}")
                        Text("地址：${detail.location}")
                    }
                }

                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("巡检员：${detail.inspectorName}")
                        Text("时间：${DateFormat.getDateTimeInstance().format(Date(detail.recordedAt))}")
                        Text("备注：${detail.note.ifEmpty { "（无）" }}")
                    }
                }

                val photos = detail.photoPaths.split("|").filter { it.isNotBlank() }
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("照片数量：${photos.size}", style = MaterialTheme.typography.titleMedium)
                        if (photos.isEmpty()) {
                            Text("暂无照片")
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                photos.forEach { path ->
                                    LocalPhoto(path = path, size = 96)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                Modifier.safeDrawingPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("本机巡检历史", style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onBack) { Text("返回首页") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { recordTask?.invoke(demoTask, "", "") },
                        modifier = Modifier.testTag("recordDemo"),
                    ) { Text("记录离线演示任务") }

                    OutlinedButton(
                        onClick = {
                            val list = records.orEmpty()
                            if (list.isEmpty()) {
                                exportMessage = "暂无记录可导出"
                            } else {
                                val dir = context.getExternalFilesDir(null) ?: context.filesDir
                                val file = File(dir, "inspection_records_${System.currentTimeMillis()}.csv")
                                val csv = buildString {
                                    appendLine("id,taskId,deviceName,location,inspectorName,note,recordedAt")
                                    list.forEach { r ->
                                        appendLine("${r.id},${r.taskId},${r.deviceName},${r.location},${r.inspectorName},${r.note},${r.recordedAt}")
                                    }
                                }
                                file.writeText(csv)
                                exportMessage = "CSV 已导出：${file.absolutePath}"
                            }
                        },
                    ) { Text("导出记录 CSV") }
                }

                val current = records
                when {
                    current == null -> Text("正在读取历史…")
                    current.isEmpty() -> Text("暂无巡检记录", Modifier.testTag("emptyHistory"))
                    else -> {
                        val photoCount = current.sumOf {
                            it.photoPaths.split("|").count { p -> p.isNotBlank() }
                        }
                        Text(
                            "共 ${current.size} 条记录 · 照片 $photoCount 张",
                            modifier = Modifier.testTag("historyCount"),
                        )
                        LazyColumn(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(current, key = { it.id }) { record ->
                                Card(
                                    Modifier.fillMaxWidth().clickable {
                                        scope.launch {
                                            detailRecord = dao.getById(record.id)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("#${record.id}  ${record.deviceName}", style = MaterialTheme.typography.titleMedium)
                                        Text("${record.taskId} · ${record.location} · ${record.inspectorName}", style = MaterialTheme.typography.bodySmall)
                                        Text(DateFormat.getDateTimeInstance().format(Date(record.recordedAt)), style = MaterialTheme.typography.bodySmall)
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