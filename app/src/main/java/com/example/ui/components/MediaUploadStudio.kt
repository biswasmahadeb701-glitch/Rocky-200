package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.provider.Settings
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.MediaAssetEntity
import com.example.media.CopiedMediaInfo
import com.example.media.MediaKind
import com.example.media.MediaStorageHelper
import com.example.media.UploadStatus
import com.example.media.VoiceAudioRecorder
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaUploadStudioCard(
    assets: List<MediaAssetEntity>,
    onStageUris: (List<Uri>, MediaKind?) -> Unit,
    onStageRecordedAudio: (CopiedMediaInfo) -> Unit,
    onUploadAll: () -> Unit,
    onCancelUpload: (Long) -> Unit,
    onRetryUpload: (Long) -> Unit,
    onReplaceAsset: (Long, Uri) -> Unit,
    onDeleteAsset: (MediaAssetEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    cameraEnabled: Boolean = true,
    galleryEnabled: Boolean = true,
    fileManagerEnabled: Boolean = true,
    videoRecordEnabled: Boolean = true,
    audioRecordEnabled: Boolean = true,
    onConfirmPublishPublicly: ((List<Long>) -> Unit)? = null,
    onMarkPermissionRequested: (camera: Boolean, mic: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var replaceTargetId by remember { mutableStateOf<Long?>(null) }
    var previewAsset by remember { mutableStateOf<MediaAssetEntity?>(null) }
    var permissionGuideText by remember { mutableStateOf<String?>(null) }
    var showConfirmPublicDialog by remember { mutableStateOf(false) }

    // Voice Audio Recording State
    val voiceRecorder = remember { VoiceAudioRecorder(context) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.cancelRecording()
        }
    }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            recordingSeconds = 0
            while (isRecordingAudio) {
                delay(1000L)
                recordingSeconds++
            }
        }
    }

    // Launchers
    val galleryMultiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onStageUris(uris, null)
        }
    }

    val fileManagerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onStageUris(uris, null)
        }
    }

    val replaceFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val id = replaceTargetId
        replaceTargetId = null
        if (uri != null && id != null) {
            onReplaceAsset(id, uri)
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCaptureUri
        pendingCaptureUri = null
        if (ok && uri != null) {
            onStageUris(listOf(uri), MediaKind.PHOTO)
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { ok ->
        val uri = pendingCaptureUri
        pendingCaptureUri = null
        if (ok && uri != null) {
            onStageUris(listOf(uri), MediaKind.VIDEO)
        }
    }

    val photoPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val out = MediaStorageHelper.createCameraCaptureUri(context, MediaKind.PHOTO)
            pendingCaptureUri = out
            takePhotoLauncher.launch(out)
        } else {
            permissionGuideText = "Camera permission is required to capture product photos. Enable Camera in Android Settings or select photos from Gallery / File Manager."
        }
    }

    val videoPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val camOk = results[Manifest.permission.CAMERA] == true
        val micOk = results[Manifest.permission.RECORD_AUDIO] == true
        if (camOk && micOk) {
            val out = MediaStorageHelper.createCameraCaptureUri(context, MediaKind.VIDEO)
            pendingCaptureUri = out
            recordVideoLauncher.launch(out)
        } else {
            permissionGuideText = "Camera and Microphone permissions are required to record videos with audio. Please allow both in Settings or pick existing videos from Gallery."
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecording()
                .onSuccess { isRecordingAudio = true }
                .onFailure { onShowMessage(it.message ?: "Unable to start microphone recording") }
        } else {
            permissionGuideText = "Microphone permission is required to record product audio. Allow Microphone in Settings or upload an audio file from File Manager."
        }
    }

    fun startPhotoCapture() {
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (camGranted) {
            val out = MediaStorageHelper.createCameraCaptureUri(context, MediaKind.PHOTO)
            pendingCaptureUri = out
            takePhotoLauncher.launch(out)
        } else {
            onMarkPermissionRequested(true, false)
            photoPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startVideoCapture() {
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (camGranted && micGranted) {
            val out = MediaStorageHelper.createCameraCaptureUri(context, MediaKind.VIDEO)
            pendingCaptureUri = out
            recordVideoLauncher.launch(out)
        } else {
            onMarkPermissionRequested(true, true)
            videoPermLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    fun startAudioRecording() {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            voiceRecorder.startRecording()
                .onSuccess { isRecordingAudio = true }
                .onFailure { onShowMessage(it.message ?: "Unable to start microphone recording") }
        } else {
            onMarkPermissionRequested(false, true)
            audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    permissionGuideText?.let { guide ->
        AlertDialog(
            onDismissRequest = { permissionGuideText = null },
            icon = { Icon(Icons.Outlined.Security, contentDescription = null, tint = MagentaPrimary) },
            title = { Text("Permission Needed") },
            text = { Text(guide, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(
                    onClick = {
                        permissionGuideText = null
                        try {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary)
                ) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = { permissionGuideText = null }) { Text("Close") }
            }
        )
    }

    previewAsset?.let { currentPreview ->
        MediaPreviewDialog(
            asset = currentPreview,
            onDismiss = { previewAsset = null }
        )
    }

    if (showConfirmPublicDialog && onConfirmPublishPublicly != null) {
        val draftIds = assets.filter { it.status == UploadStatus.UPLOADED.name && !it.isPublicPublished }.map { it.id }
        AlertDialog(
            onDismissRequest = { showConfirmPublicDialog = false },
            icon = { Icon(Icons.Outlined.Public, contentDescription = null, tint = MagentaPrimary) },
            title = { Text("Confirm Public Media Publishing") },
            text = {
                Text(
                    "Publish ${draftIds.size} uploaded media item(s) to the public Community & Video Showcase so everyone using the app can view and play them?",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmPublicDialog = false
                        onConfirmPublishPublicly(draftIds)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                    modifier = Modifier.testTag("confirm_publish_media_btn")
                ) {
                    Text("Confirm & Publish", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPublicDialog = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("media_upload_studio_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Media Upload Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MagentaPrimary
                    )
                    Text(
                        "Capture, record, preview & upload original-quality photos, videos & audio",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (assets.isNotEmpty()) {
                    Surface(color = MagentaLightContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "${assets.count { it.status == UploadStatus.UPLOADED.name }}/${assets.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MagentaPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Capture / Pick / Record Actions (48.dp touch targets, adaptive FlowRow)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        if (cameraEnabled) startPhotoCapture()
                        else onShowMessage("Camera is turned off in Settings > Media Upload Options.")
                    },
                    enabled = cameraEnabled,
                    border = BorderStroke(1.dp, if (cameraEnabled) MagentaPrimary else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("media_take_photo_btn")
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = if (cameraEnabled) MagentaPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera Photo", color = if (cameraEnabled) MagentaPrimary else TextSecondary)
                }

                OutlinedButton(
                    onClick = {
                        if (videoRecordEnabled) startVideoCapture()
                        else onShowMessage("Video Recording is turned off in Settings > Media Upload Options.")
                    },
                    enabled = videoRecordEnabled,
                    border = BorderStroke(1.dp, if (videoRecordEnabled) MagentaPrimary else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("media_record_video_btn")
                ) {
                    Icon(Icons.Outlined.Videocam, contentDescription = null, tint = if (videoRecordEnabled) MagentaPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Video Recording", color = if (videoRecordEnabled) MagentaPrimary else TextSecondary)
                }

                OutlinedButton(
                    onClick = {
                        if (galleryEnabled) {
                            galleryMultiLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        } else {
                            onShowMessage("Gallery is turned off in Settings > Media Upload Options.")
                        }
                    },
                    enabled = galleryEnabled,
                    border = BorderStroke(1.dp, if (galleryEnabled) MagentaPrimary else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("media_gallery_multi_btn")
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = if (galleryEnabled) MagentaPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery", color = if (galleryEnabled) MagentaPrimary else TextSecondary)
                }

                OutlinedButton(
                    onClick = {
                        if (fileManagerEnabled) {
                            fileManagerLauncher.launch(arrayOf("image/*", "video/*", "audio/*", "application/pdf", "text/*"))
                        } else {
                            onShowMessage("File Manager is turned off in Settings > Media Access.")
                        }
                    },
                    enabled = fileManagerEnabled,
                    border = BorderStroke(1.dp, if (fileManagerEnabled) MagentaPrimary else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("media_file_manager_btn")
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = if (fileManagerEnabled) MagentaPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("File Manager", color = if (fileManagerEnabled) MagentaPrimary else TextSecondary)
                }

                OutlinedButton(
                    onClick = {
                        if (!audioRecordEnabled) {
                            onShowMessage("Audio Recording is turned off in Settings > Media Upload Options.")
                        } else if (!isRecordingAudio) {
                            startAudioRecording()
                        }
                    },
                    enabled = audioRecordEnabled && !isRecordingAudio,
                    border = BorderStroke(1.dp, if (audioRecordEnabled) MagentaPrimary else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("media_record_audio_btn")
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = null, tint = if (audioRecordEnabled) MagentaPrimary else TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Audio Recording", color = if (audioRecordEnabled) MagentaPrimary else TextSecondary)
                }
            }

            // Live Audio Recording Panel
            if (isRecordingAudio) {
                Surface(
                    color = ErrorRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_recording_panel")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ErrorRed)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recording Audio...", fontWeight = FontWeight.Bold, color = ErrorRed, fontSize = 13.sp)
                            Text(
                                "Elapsed: ${MediaStorageHelper.formatDuration(recordingSeconds * 1000L)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        TextButton(
                            onClick = {
                                isRecordingAudio = false
                                voiceRecorder.cancelRecording()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                isRecordingAudio = false
                                voiceRecorder.stopAndSave()
                                    .onSuccess { onStageRecordedAudio(it) }
                                    .onFailure { onShowMessage(it.message ?: "Failed to save recording") }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("save_audio_recording_btn")
                        ) {
                            Text("Save", color = Color.White)
                        }
                    }
                }
            }

            if (assets.isEmpty()) {
                Surface(
                    color = BackgroundSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = MagentaPrimary)
                        Text(
                            "No media selected yet. Capture a photo/video, record audio, or pick files from Gallery & File Manager.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    assets.forEach { asset ->
                        MediaQueueRow(
                            asset = asset,
                            onPreview = { previewAsset = asset },
                            onReplace = {
                                replaceTargetId = asset.id
                                replaceFileLauncher.launch(arrayOf("image/*", "video/*", "audio/*", "application/pdf", "text/*"))
                            },
                            onCancel = { onCancelUpload(asset.id) },
                            onRetry = { onRetryUpload(asset.id) },
                            onDelete = { onDeleteAsset(asset) }
                        )
                    }
                }

                val hasPending = assets.any {
                    it.status == UploadStatus.QUEUED.name ||
                        it.status == UploadStatus.FAILED.name ||
                        it.status == UploadStatus.CANCELLED.name
                }
                if (hasPending) {
                    Button(
                        onClick = onUploadAll,
                        colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("upload_all_media_btn")
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Upload Pending Media", color = Color.White)
                    }
                }

                val readyUnpublished = assets.filter {
                    it.status == UploadStatus.UPLOADED.name && !it.isPublicPublished
                }
                if (readyUnpublished.isNotEmpty() && onConfirmPublishPublicly != null) {
                    Button(
                        onClick = { showConfirmPublicDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("request_publish_media_btn")
                    ) {
                        Icon(Icons.Outlined.Public, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Confirm & Publish ${readyUnpublished.size} Media Publicly", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaQueueRow(
    asset: MediaAssetEntity,
    onPreview: () -> Unit,
    onReplace: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = BackgroundSoft,
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("media_asset_row_${asset.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MagentaLightContainer)
                        .clickable(onClick = onPreview)
                ) {
                    when (asset.mediaType) {
                        MediaKind.PHOTO.name -> {
                            AsyncImage(
                                model = Uri.parse(asset.localUri),
                                contentDescription = "Preview ${asset.fileName}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        MediaKind.VIDEO.name -> {
                            Icon(Icons.Outlined.PlayCircle, contentDescription = "Play video ${asset.fileName}", tint = MagentaPrimary, modifier = Modifier.size(30.dp))
                        }
                        MediaKind.DOCUMENT.name -> {
                            Icon(Icons.Outlined.Description, contentDescription = "View document ${asset.fileName}", tint = MagentaPrimary, modifier = Modifier.size(30.dp))
                        }
                        else -> {
                            Icon(Icons.Outlined.GraphicEq, contentDescription = "Play audio ${asset.fileName}", tint = MagentaPrimary, modifier = Modifier.size(30.dp))
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        asset.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val dur = MediaStorageHelper.formatDuration(asset.durationMs)
                    val metaText = buildString {
                        append(asset.mediaType)
                        append(" • ")
                        append(MediaStorageHelper.formatFileSize(asset.fileSizeBytes))
                        if (dur.isNotEmpty()) {
                            append(" • ")
                            append(dur)
                        }
                    }
                    Text(metaText, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    val statusColor = when (asset.status) {
                        UploadStatus.UPLOADED.name -> SuccessGreen
                        UploadStatus.FAILED.name -> ErrorRed
                        UploadStatus.CANCELLED.name -> WarningAmber
                        else -> MagentaPrimary
                    }
                    Text(
                        text = if (asset.status == UploadStatus.UPLOADING.name) {
                            "Uploading ${asset.progressPercent}%"
                        } else {
                            asset.status
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreview) {
                        Icon(
                            imageVector = if (asset.mediaType == MediaKind.PHOTO.name) Icons.Outlined.Visibility else Icons.Outlined.PlayArrow,
                            contentDescription = "Preview ${asset.fileName}",
                            tint = MagentaPrimary
                        )
                    }
                    IconButton(onClick = onReplace) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = "Replace ${asset.fileName}", tint = TextSecondary)
                    }
                    if (asset.status == UploadStatus.UPLOADING.name) {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Outlined.Cancel, contentDescription = "Cancel upload", tint = WarningAmber)
                        }
                    } else if (asset.status == UploadStatus.FAILED.name || asset.status == UploadStatus.CANCELLED.name) {
                        IconButton(onClick = onRetry) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Retry upload", tint = MagentaPrimary)
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${asset.fileName}", tint = ErrorRed)
                    }
                }
            }

            if (asset.status == UploadStatus.UPLOADING.name || asset.status == UploadStatus.QUEUED.name) {
                LinearProgressIndicator(
                    progress = { (asset.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = MagentaPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!asset.errorMessage.isNullOrBlank()) {
                Text(
                    asset.errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = ErrorRed
                )
            }
        }
    }
}

@Composable
fun MediaAssetPreviewStrip(
    assets: List<MediaAssetEntity>,
    title: String = "Product Media Gallery (Photos, Videos & Audio)"
) {
    if (assets.isEmpty()) return
    var activeAsset by remember { mutableStateOf<MediaAssetEntity?>(null) }

    activeAsset?.let {
        MediaPreviewDialog(asset = it, onDismiss = { activeAsset = null })
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            assets.take(6).forEach { asset ->
                Surface(
                    onClick = { activeAsset = asset },
                    color = BackgroundSoft,
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(width = 96.dp, height = 88.dp)
                        .testTag("product_media_tile_${asset.id}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        when (asset.mediaType) {
                            MediaKind.PHOTO.name -> {
                                AsyncImage(
                                    model = Uri.parse(asset.localUri),
                                    contentDescription = asset.fileName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                            MediaKind.VIDEO.name -> {
                                Icon(Icons.Outlined.PlayCircle, contentDescription = "Play Video", tint = MagentaPrimary, modifier = Modifier.size(32.dp))
                            }
                            MediaKind.DOCUMENT.name -> {
                                Icon(Icons.Outlined.Description, contentDescription = "Open Document", tint = MagentaPrimary, modifier = Modifier.size(32.dp))
                            }
                            else -> {
                                Icon(Icons.Outlined.Audiotrack, contentDescription = "Play Audio", tint = MagentaPrimary, modifier = Modifier.size(32.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            asset.mediaType,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaPreviewDialog(
    asset: MediaAssetEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp)
                .testTag("media_preview_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(asset.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${asset.mediaType} • ${MediaStorageHelper.formatFileSize(asset.fileSizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close preview")
                    }
                }

                when (asset.mediaType) {
                    MediaKind.PHOTO.name -> {
                        AsyncImage(
                            model = Uri.parse(asset.localUri),
                            contentDescription = asset.fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 200.dp, max = 380.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BackgroundSoft)
                        )
                    }

                    MediaKind.VIDEO.name -> {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.parse(asset.localUri))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    MediaKind.DOCUMENT.name -> {
                        Surface(
                            color = BackgroundSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(20.dp)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, tint = MagentaPrimary, modifier = Modifier.size(44.dp))
                                Text(asset.fileName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${asset.mimeType} • ${MediaStorageHelper.formatFileSize(asset.fileSizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                OutlinedButton(
                                    onClick = {
                                        try {
                                            val file = Uri.parse(asset.localUri).path?.let { java.io.File(it) }
                                            if (file != null && file.exists()) {
                                                val contentUri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    file
                                                )
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(contentUri, asset.mimeType)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            }
                                        } catch (_: Exception) {
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Open Document", color = MagentaPrimary)
                                }
                            }
                        }
                    }

                    else -> {
                        AudioPlayerPreviewBox(localUri = asset.localUri, durationMs = asset.durationMs)
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Close Preview", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AudioPlayerPreviewBox(localUri: String, durationMs: Long) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var totalMs by remember { mutableIntStateOf(durationMs.toInt().coerceAtLeast(1000)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val player = remember(localUri) {
        try {
            MediaPlayer().apply {
                setDataSource(context, Uri.parse(localUri))
                prepare()
                totalMs = duration.coerceAtLeast(1000)
                setOnCompletionListener {
                    isPlaying = false
                    positionMs = 0
                }
            }
        } catch (t: Throwable) {
            errorMsg = t.message ?: "Unable to load audio player"
            null
        }
    }

    DisposableEffect(player) {
        onDispose {
            try {
                player?.stop()
                player?.release()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(isPlaying, player) {
        while (isPlaying && player != null) {
            positionMs = try {
                player.currentPosition
            } catch (_: Throwable) {
                positionMs
            }
            delay(250L)
        }
    }

    Surface(
        color = MagentaLightContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (errorMsg != null) {
                Text(errorMsg!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledIconButton(
                        onClick = {
                            if (player == null) return@FilledIconButton
                            if (isPlaying) {
                                player.pause()
                                isPlaying = false
                            } else {
                                player.start()
                                isPlaying = true
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MagentaPrimary),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isPlaying) "Pause Audio" else "Play Audio",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        LinearProgressIndicator(
                            progress = { (positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) },
                            color = MagentaPrimary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${MediaStorageHelper.formatDuration(positionMs.toLong()).ifEmpty { "00:00" }} / ${MediaStorageHelper.formatDuration(totalMs.toLong()).ifEmpty { "00:00" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
