package com.desarrollodroide.adventurelog.feature.ui.components

import com.desarrollodroide.adventurelog.feature.ui.util.AndroidPlatformFiles
import android.Manifest
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType
import com.desarrollodroide.adventurelog.feature.ui.theme.WithMiuixThemeFallback
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CameraCapture(
    onImageCaptured: (ImageFormData) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val photoUri = remember { createImageFileUri(context) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var hasCameraPermission by remember { mutableStateOf(false) }
    
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            onImageCaptured(
                ImageFormData(
                    uri = photoUri.toString(),
                    type = ImageType.LOCAL_FILE,
                    isPrimary = false
                )
            )
        } else {
            onDismiss()
        }
    }
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            hasCameraPermission = true
            cameraLauncher.launch(photoUri)
        } else {
            showPermissionDialog = true
        }
    }
    
    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    
    if (showPermissionDialog) {
        WithMiuixThemeFallback {
            TopLevelDialog(
                show = showPermissionDialog,
                title = "需要相机权限",
                summary = "拍照需要相机权限，请在系统应用设置中开启。",
                onDismissRequest = {
                    showPermissionDialog = false
                    onDismiss()
                },
            ) {
                Button(
                    onClick = {
                        showPermissionDialog = false
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = "确定")
                }
            }
        }
    }
}

private fun createImageFileUri(context: Context): Uri {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val imageFileName = "JPEG_${timeStamp}_"
    // The folder file_paths.xml shares: nothing outside it can be handed out.
    val storageDir = File(context.cacheDir, AndroidPlatformFiles.CAMERA_DIR).apply {
        if (!exists()) mkdirs()
    }
    val imageFile = File.createTempFile(imageFileName, ".jpg", storageDir)
    
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.provider",
        imageFile
    )
}
