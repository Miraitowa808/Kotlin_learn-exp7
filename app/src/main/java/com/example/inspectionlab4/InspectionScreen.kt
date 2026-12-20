package com.example.inspectionlab4

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private const val STUDENT_SUFFIX = "4019"
private const val CHECK_CODE = "2026"

@Composable
fun InspectionHome(onEnter: () -> Unit, onHistory: () -> Unit = {}, onTrack: () -> Unit = {}) {
    val context = LocalContext.current.applicationContext
    val role by remember(context) { InspectorNameStore.observeRole(context) }
        .collectAsState(initial = "巡检员")

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF245B84), Color(0xFF3A7CA5))
                    )
                ),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "校园设备巡检",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "设备查询 · 现场巡检 · 轨迹记录",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "巡检员信息",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                InspectorNameSettings()
                RoleSelector()
            }
        }

        EntryCard(
            title = "进入任务页",
            desc = if (role == "查看员") "查看员不可进入任务页" else "选择教室，加载设备并开始巡检",
            icon = Icons.Default.List,
            primary = true,
            enabled = role != "查看员",
            onClick = onEnter,
        )

        EntryCard(
            title = "本机巡检历史",
            desc = "查看已保存的设备、备注和照片",
            icon = Icons.Default.DateRange,
            onClick = onHistory,
        )

        EntryCard(
            title = "定位轨迹",
            desc = if (role == "查看员") "查看员不可记录轨迹" else "记录校园巡检路线并回看轨迹",
            icon = Icons.Default.LocationOn,
            enabled = role != "查看员",
            onClick = onTrack,
        )
    }
}

@Composable
private fun RoleSelector() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val role by remember(context) { InspectorNameStore.observeRole(context) }
        .collectAsState(initial = "巡检员")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("当前角色：$role", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("巡检员", "管理员", "查看员").forEach { r ->
                FilterChip(
                    selected = role == r,
                    onClick = { scope.launch { InspectorNameStore.saveRole(context, r) } },
                    label = { Text(r) },
                )
            }
        }
    }
}

@Composable
private fun EntryCard(
    title: String,
    desc: String,
    icon: ImageVector,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bgColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val titleColor = if (primary && enabled) Color.White else MaterialTheme.colorScheme.onSurface
    val descColor = if (primary && enabled) Color.White.copy(alpha = 0.85f)
    else MaterialTheme.colorScheme.onSurfaceVariant
    val iconBg = if (primary && enabled) Color.White.copy(alpha = 0.2f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)

    Card(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (primary && enabled) 4.dp else 2.dp),
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(iconBg, shape = RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (primary && enabled) Color.White else MaterialTheme.colorScheme.primary,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = titleColor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(desc, color = descColor, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun InspectionScreen(
    controller: InspectionController,
    onBack: () -> Unit,
    recordDao: InspectionRecordDao? = null,
) {
    val recordTask = rememberRecordInspection(recordDao)
    val context = LocalContext.current.applicationContext
    val inspectorName by remember(context) {
        InspectorNameStore.observe(context)
    }.collectAsState(initial = "读取中…")
    val state = controller.state
    val loading = state.phase == LoadPhase.LOADING
    var pendingOnly by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<InspectionTask?>(null) }

    Box(Modifier.fillMaxSize()) {
        val taskForForm = selectedTask
        if (taskForForm != null) {
            InspectionFormScreen(
                task = taskForForm,
                onCancel = { selectedTask = null },
                onSave = { note, photoPaths ->
                    recordTask?.invoke(taskForForm, note, photoPaths)
                    controller.markCompleted(taskForForm.id)
                    selectedTask = null
                },
            )
            return@Box
        }

        LazyColumn(
            Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("巡检任务", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onBack, modifier = Modifier.testTag("back")) {
                        Text("返回首页")
                    }
                }
            }

            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "巡检员：$inspectorName · 学号尾号：$STUDENT_SUFFIX",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("identity"),
                        )
                        Text(
                            "课堂验收码：$CHECK_CODE",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.testTag("checkCode"),
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A203", "A204").forEach { room ->
                        FilterChip(
                            selected = controller.room == room,
                            enabled = !loading,
                            onClick = { controller.selectRoom(room) },
                            label = { Text(room) },
                            modifier = Modifier.testTag("room_$room"),
                        )
                    }
                }
            }

            item {
                Text("教学测试场景", style = MaterialTheme.typography.labelMedium)
                DemoScenario.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { scenario ->
                            FilterChip(
                                selected = controller.scenario == scenario,
                                enabled = !loading,
                                onClick = { controller.selectScenario(scenario) },
                                label = { Text(scenario.label) },
                                modifier = Modifier.testTag("scenario_${scenario.value}"),
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !loading,
                        onClick = { controller.load() },
                        modifier = Modifier.testTag("load"),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("加载 ${controller.room}") }
                    if (loading) {
                        OutlinedButton(
                            onClick = { controller.cancel() },
                            modifier = Modifier.testTag("cancel"),
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("取消请求") }
                    }
                }
            }

            item { HorizontalDivider() }

            when (state.phase) {
                LoadPhase.INITIAL -> item {
                    Text(
                        state.message.ifEmpty { "请选择实验室并加载任务" },
                        modifier = Modifier.testTag("initial"),
                    )
                }
                LoadPhase.LOADING -> item {
                    LinearProgressIndicator(Modifier.fillMaxWidth().testTag("loading"))
                    Text("正在加载 ${controller.room}，请稍候…")
                }
                LoadPhase.EMPTY -> item {
                    Text("${controller.room} 暂无巡检任务", modifier = Modifier.testTag("empty"))
                }
                LoadPhase.ERROR -> item {
                    Text(
                        "加载失败：${state.message}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("error"),
                    )
                    OutlinedButton(
                        onClick = { controller.load(retry = true) },
                        modifier = Modifier.testTag("retry"),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("重试") }
                }
                LoadPhase.SUCCESS -> {
                    val total = state.tasks.size
                    val done = state.tasks.count { it.status == "已完成" }
                    val progress = if (total == 0) 0f else done.toFloat() / total

                    item {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatCard("总数", total.toString(), Modifier.weight(1f))
                            StatCard("待巡检", (total - done).toString(), Modifier.weight(1f))
                            StatCard("已完成", done.toString(), Modifier.weight(1f))
                        }
                    }

                    item {
                        Card(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        ) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("今日任务进度", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("$done/$total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "已完成 $done 项，待巡检 ${total - done} 项，完成率 ${(progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !pendingOnly,
                                onClick = { pendingOnly = false },
                                label = { Text("全部") },
                                modifier = Modifier.testTag("filter_all"),
                            )
                            FilterChip(
                                selected = pendingOnly,
                                onClick = { pendingOnly = true },
                                label = { Text("仅看待巡检") },
                                modifier = Modifier.testTag("filter_pending"),
                            )
                        }
                    }

                    val visibleTasks = if (pendingOnly) {
                        state.tasks.filter { it.status == "待巡检" }
                    } else state.tasks

                    item {
                        Text(
                            "${controller.room} · 当前显示 ${visibleTasks.size} 项",
                            modifier = Modifier.testTag("summary"),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }

                    items(visibleTasks, key = { it.id }) { task ->
                        InspectionTaskCard(
                            task = task,
                            onRecord = { selectedTask = task },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
    ) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun InspectionTaskCard(task: InspectionTask, onRecord: (() -> Unit)? = null) {
    val statusColor = if (task.status == "已完成") {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    Card(
        Modifier.fillMaxWidth().testTag("task_${task.id}"),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(statusColor)
            )
            Column(
                Modifier.padding(14.dp).weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        task.deviceName,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.12f),
                    ) {
                        Text(
                            task.status,
                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            color = statusColor,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Text("${task.id} · ${task.location}", style = MaterialTheme.typography.bodySmall)
                if (onRecord != null) {
                    OutlinedButton(
                        onClick = onRecord,
                        modifier = Modifier.testTag("record_${task.id}"),
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("记录已巡检") }
                }
            }
        }
    }
}