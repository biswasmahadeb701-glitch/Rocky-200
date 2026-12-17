package com.example.ui.components

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.theme.*
import com.example.util.DeviceActions
import kotlinx.coroutines.launch

/**
 * Reusable Camera + Android Photo Picker controller with rationale dialog and
 * internal app-storage persistence so selected photos survive across restarts.
 */
@Composable
fun rememberMediaPickerController(
    prefix: String,
    onImageSelected: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showChoiceDialog by remember { mutableStateOf(false) }
    var pendingCamUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = DeviceActions.copyUriToInternalStorage(context, uri, prefix)
                if (!saved.isNullOrBlank()) onImageSelected(saved)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val captured = pendingCamUri
        if (ok && captured != null) {
            scope.launch {
                val saved = DeviceActions.copyUriToInternalStorage(context, captured, prefix)
                if (!saved.isNullOrBlank()) onImageSelected(saved)
            }
        }
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val out = DeviceActions.createCameraOutputUri(context)
            pendingCamUri = out
            cameraLauncher.launch(out)
        }
    }

    if (showChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showChoiceDialog = false },
            title = { Text("Add Photo") },
            text = { Text("Select an image from your gallery using Android Photo Picker or capture a fresh photo with the camera.") },
            confirmButton = {
                Button(
                    onClick = {
                        showChoiceDialog = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary)
                ) {
                    Text("Gallery")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showChoiceDialog = false
                        camPermLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Camera")
                }
            }
        )
    }

    return { showChoiceDialog = true }
}

/**
 * Interactive Dropship Reseller Margin Calculator & Social Sharing Dialog.
 */
@Composable
fun DropshipShareDialog(
    product: ProductEntity,
    supportPhone: String,
    businessWebsite: String,
    onDismiss: () -> Unit,
    onShareRecorded: (Double) -> Unit
) {
    val context = LocalContext.current
    var marginText by remember(product.id) {
        mutableStateOf(product.defaultMarginInr.toInt().toString())
    }
    val margin = marginText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val finalCustomerPrice = (product.sellingPriceInr + margin).toInt()
    val shareMessage = buildString {
        appendLine("*${product.title}*")
        appendLine("Price: ₹$finalCustomerPrice (${product.discountPercent}% OFF)")
        if (product.isInternationalShipping) {
            appendLine("Delivery: All India & International Export Available")
        } else {
            appendLine("Delivery: Free Pan-India Shipping")
        }
        appendLine("Order via WhatsApp: $supportPhone")
        append("Catalog: https://$businessWebsite")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dropship & Earn Profit Margin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(product.title, style = MaterialTheme.typography.titleSmall)
                Surface(
                    color = MagentaLightContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "Supplier Base Price: ₹${product.sellingPriceInr.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            "Customer Price: ₹$finalCustomerPrice (Your Profit: ₹${margin.toInt()})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MagentaPrimary
                        )
                    }
                }

                OutlinedTextField(
                    value = marginText,
                    onValueChange = { marginText = it.filter { c -> c.isDigit() } },
                    label = { Text("Your Reseller Margin (₹)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dropship_margin_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(200, 500, 1000, 2000).forEach { preset ->
                        FilterChip(
                            selected = margin.toInt() == preset,
                            onClick = { marginText = preset.toString() },
                            label = { Text("+₹$preset", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Share Product Catalog On:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onShareRecorded(margin)
                            DeviceActions.openWhatsAppBusiness(context, supportPhone, shareMessage)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dropship_whatsapp_btn")
                    ) {
                        Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp")
                    }
                    OutlinedButton(
                        onClick = {
                            onShareRecorded(margin)
                            DeviceActions.shareText(context, product.title, shareMessage)
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, MagentaPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dropship_more_share_btn")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = MagentaPrimary)
                        Spacer(Modifier.width(4.dp))
                        Text("Social Apps", color = MagentaPrimary)
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "Facebook" to "https://www.facebook.com/",
                        "Instagram" to "https://www.instagram.com/",
                        "Telegram" to "https://t.me/",
                        "X" to "https://x.com/"
                    ).forEach { (label, url) ->
                        OutlinedButton(
                            onClick = {
                                onShareRecorded(margin)
                                DeviceActions.openUrl(context, url)
                                onDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
