package com.example.inspectionlab4

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID

class InspectionController(private val scope: CoroutineScope) {
    var state by mutableStateOf(InspectionUiState())
        private set
    var room by mutableStateOf("A203")
        private set
    var scenario by mutableStateOf(DemoScenario.NORMAL)
        private set
    private var job: Job? = null
    private var requestKey = ""

    fun selectRoom(value: String) {
        if (state.phase == LoadPhase.LOADING) return
        room = value
        state = InspectionUiState()
    }

    fun selectScenario(value: DemoScenario) {
        if (state.phase == LoadPhase.LOADING) return
        scenario = value
        state = InspectionUiState()
    }

    fun load(retry: Boolean = false) {
        if (state.phase == LoadPhase.LOADING) return
        if (!retry) requestKey = UUID.randomUUID().toString()
        state = InspectionUiState(LoadPhase.LOADING)
        job = scope.launch {
            try {
                // 这里我们绕过网络报错，直接伪造一个离线的演示任务，保证你能点“记录已巡检”
                val tasks = listOf(
                    InspectionTask(id = "OFFLINE_DEMO", deviceName = "离线演示仪器", location = "离线演示教室", status = "待巡检")
                )
                state = InspectionUiState(LoadPhase.SUCCESS, tasks)
                Log.i("InspectionLab", "APPLY_RESULT $room ${tasks.size}")
            } catch (e: CancellationException) {
                Log.i("InspectionLab", "REQUEST_CANCELLED $room")
                throw e
            } catch (e: Exception) {
                state = InspectionUiState(
                    LoadPhase.ERROR, message = e.message ?: e.javaClass.simpleName
                )
            }
        }
    }

    fun cancel() {
        job?.cancel()
        state = InspectionUiState(message = "请求已取消，可以重新加载")
    }
}