package com.example.inspectionlab4

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InspectionFormScreen(
    task: InspectionTask,
    onCancel: () -> Unit,
    onSave: (note: String, photoPaths: String) -> Unit,
) {
    val context = LocalContext.current
    var note by remember { mutableStateOf("") }
    val photoPaths = remember { mutableStateListOf<String>() }
    var pendingPhotoPath by remember { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingPhotoPath
        if (success && path != null && photoPaths.size < 3) {
            photoPaths.add(path)
        }
        pendingPhotoPath = null
    }

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && photoPaths.size < 3) {
            val saved = copyUriToPrivateStorage(context, uri)
            if (saved != null) photoPaths.add(saved)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent
    ) {
        Column(
            Modifier.safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("巡检表单", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onCancel) { Text("取消") }
            }

            Card(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("设备：${task.deviceName}", style = MaterialTheme.typography.titleMedium)
                    Text("位置：${task.location} · ${task.id}", style = MaterialTheme.typography.bodySmall)
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("巡检备注") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = photoPaths.size < 3,
                    onClick = {
                        val file = createPhotoFile(context)
                        pendingPhotoPath = file.absolutePath
                        val uri = FileProvider.getUriForFile(
                            context, "${context.packageName}.fileprovider", file
                        )
                        takePicture.launch(uri)
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("拍照") }

                OutlinedButton(
                    enabled = photoPaths.size < 3,
                    onClick = {
                        pickMedia.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) { Text("从相册选图") }
            }

            Text("已选照片：${photoPaths.size}/3", style = MaterialTheme.typography.bodyMedium)

            if (photoPaths.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(photoPaths) { path ->
                        LocalPhoto(path = path, size = 72)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                ) { Text("取消") }
                Button(
                    onClick = { onSave(note, photoPaths.joinToString("|")) },
                    modifier = Modifier.weight(1f),
                ) { Text("保存巡检") }
            }
        }
    }
}

@Composable
fun LocalPhoto(path: String, size: Int = 96) {
    val bitmap = remember(path) {
        runCatching {
            BitmapFactory.decodeFile(File(path).absolutePath)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "巡检照片",
            modifier = Modifier.size(size.dp),
            contentScale = ContentScale.Crop,
        )
    } else {
        Text("图片加载失败", style = MaterialTheme.typography.bodySmall)
    }
}

private fun createPhotoFile(context: android.content.Context): File {
    val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
        ?: File(context.filesDir, "Pictures")
    if (!dir.exists()) dir.mkdirs()
    val name = "inspection_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.jpg"
    return File(dir, name)
}

private fun copyUriToPrivateStorage(context: android.content.Context, uri: Uri): String? {
    return try {
        val file = createPhotoFile(context)
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}