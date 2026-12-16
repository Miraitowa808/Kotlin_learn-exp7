package com.example.inspectionlab4

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

// 教师参考标识；学生须修改三个常量，验收码由教师当堂公布。
private const val STUDENT_SUFFIX = "4019"
private const val CHECK_CODE = "2026"

@Composable
fun InspectionHome(onEnter: () -> Unit, onHistory: () -> Unit = {}, onTrack: () -> Unit = {}) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("校园巡检", style = MaterialTheme.typography.headlineMedium)
            Text("实验四 · Compose与网络进阶")
            Text("从网络JSON到任务列表，观察加载、空数据、错误与取消。")
            InspectorNameSettings()
            OutlinedButton(onClick = onHistory, modifier = Modifier.testTag("openHistory")) {
                Text("本机巡检历史")
            }

            Button(onClick = onEnter, modifier = Modifier.testTag("enter")) { Text("进入任务页") }
            OutlinedButton(onClick = onTrack) { Text("定位轨迹") }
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
   //新增
    var selectedTask by remember { mutableStateOf<InspectionTask?>(null) }
    var customDevice by remember { mutableStateOf("示波器") }
    var customLocation by remember { mutableStateOf("A301") }


    Surface(Modifier.fillMaxSize()) {
        val taskForForm = selectedTask
        if (taskForForm != null) {
            InspectionFormScreen(
                task = taskForForm,
                onCancel = { selectedTask = null },
                onSave = { note, photoPaths ->
                    recordTask?.invoke(taskForForm, note, photoPaths)
                    selectedTask = null
                },
            )
            return@Surface
        }
        Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("巡检任务", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onBack, modifier = Modifier.testTag("back")) { Text("返回首页") }
            }
            Text("巡检员：${inspectorName} · 学号尾号：$STUDENT_SUFFIX", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("identity"))
            Text("课堂验收码：$CHECK_CODE", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("checkCode"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("A203", "A204").forEach { room ->
                    FilterChip(selected = controller.room == room, enabled = !loading,
                        onClick = { controller.selectRoom(room) }, label = { Text(room) },
                        modifier = Modifier.testTag("room_$room"))
                }
            }
            Text("教学测试场景", style = MaterialTheme.typography.labelMedium)
            DemoScenario.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { scenario ->
                        FilterChip(selected = controller.scenario == scenario, enabled = !loading,
                            onClick = { controller.selectScenario(scenario) },
                            label = { Text(scenario.label) },
                            modifier = Modifier.testTag("scenario_${scenario.value}"))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !loading, onClick = { controller.load() }, modifier = Modifier.testTag("load")) {
                    Text("加载 ${controller.room}")
                }
                if (loading) OutlinedButton(onClick = { controller.cancel() }, modifier = Modifier.testTag("cancel")) {
                    Text("取消请求")
                }
            }
            //新增
            OutlinedTextField(
                value = customDevice,
                onValueChange = { customDevice = it },
                label = { Text("自定义仪器名称") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = customLocation,
                onValueChange = { customLocation = it },
                label = { Text("自定义教室") },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()
            when (state.phase) {
                LoadPhase.INITIAL -> Text(state.message.ifEmpty { "请选择实验室并加载任务" }, Modifier.testTag("initial"))
                LoadPhase.LOADING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth().testTag("loading"))
                    Text("正在加载 ${controller.room}，请稍候…")
                }
                LoadPhase.EMPTY -> Text("${controller.room} 暂无巡检任务", Modifier.testTag("empty"))
                LoadPhase.ERROR -> {
                    Text("加载失败：${state.message}", color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("error"))
                    OutlinedButton(onClick = { controller.load(retry = true) }, modifier = Modifier.testTag("retry")) { Text("重试") }
                }
                LoadPhase.SUCCESS -> {
                    val done = state.tasks.count { it.status == "已完成" }
                    Text("${controller.room} · 共${state.tasks.size}项 · 待巡检${state.tasks.size - done}项 · 已完成${done}项",
                        modifier = Modifier.testTag("summary"), style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !pendingOnly, onClick = { pendingOnly = false },
                            label = { Text("全部") }, modifier = Modifier.testTag("filter_all"))
                        FilterChip(selected = pendingOnly, onClick = { pendingOnly = true },
                            label = { Text("仅看待巡检") }, modifier = Modifier.testTag("filter_pending"))
                    }
                    val visibleTasks = if (pendingOnly) state.tasks.filter { it.status == "待巡检" } else state.tasks
                    Text("当前显示 ${visibleTasks.size} 项", modifier = Modifier.testTag("visibleCount"))
                    LazyColumn(Modifier.weight(1f).testTag("tasks"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        //修改
                        items(visibleTasks, key = { it.id }) { task ->
                            InspectionTaskCard(
                                task = task,
                                onRecord = {
                                    selectedTask = task
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InspectionTaskCard(task: InspectionTask, onRecord: (() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth().testTag("task_${task.id}")) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(task.deviceName, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(task.status, style = MaterialTheme.typography.labelLarge,
                    color = if (task.status == "已完成") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${task.id} · ${task.location}", style = MaterialTheme.typography.bodySmall)
            if (onRecord != null) {
                OutlinedButton(onClick = onRecord, modifier = Modifier.testTag("record_${task.id}")) {
                    Text("记录已巡检")
                }
            }
        }
    }
}
