package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ProductEntity
import com.example.data.local.SupplierProfileEntity
import com.example.media.MediaKind
import com.example.ui.components.MediaAccessPermissionsCard
import com.example.ui.components.MediaUploadStudioCard
import com.example.ui.components.rememberMediaPickerController
import com.example.ui.theme.*
import com.example.ui.viewmodel.MainViewModel
import com.example.util.DeviceActions
import com.example.util.PartnerDisplayFormatter
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val supplierProfile by viewModel.supplierProfile.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val mediaAssets by viewModel.mediaAssets.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var tabIdx by remember { mutableIntStateOf(0) }

    // 4-step supplier onboarding state
    var step by remember(supplierProfile) {
        mutableIntStateOf((supplierProfile?.completedStep ?: 0).coerceIn(1, 4))
    }
    var hasGst by remember(supplierProfile) { mutableStateOf(supplierProfile?.hasGst ?: true) }
    var gstin by remember(supplierProfile) { mutableStateOf(supplierProfile?.gstin ?: "") }
    var eid by remember(supplierProfile) { mutableStateOf(supplierProfile?.enrolmentId ?: "") }
    var pickupAddress by remember(supplierProfile) { mutableStateOf(supplierProfile?.pickupAddress ?: "Kolkata, West Bengal 700001") }
    var bankAccount by remember(supplierProfile) { mutableStateOf(supplierProfile?.bankAccountNumber ?: "") }
    var ifsc by remember(supplierProfile) { mutableStateOf(supplierProfile?.ifscCode ?: "") }
    var upiId by remember(supplierProfile) { mutableStateOf(supplierProfile?.upiId ?: settings.savedUpiId) }
    var supplierName by remember(supplierProfile) { mutableStateOf(supplierProfile?.supplierName ?: "Subhom Biswas") }
    var mobile by remember(supplierProfile) { mutableStateOf(supplierProfile?.mobile ?: settings.businessPhone) }
    var email by remember(supplierProfile) { mutableStateOf(supplierProfile?.email ?: settings.businessEmail) }
    var businessName by remember(supplierProfile) { mutableStateOf(supplierProfile?.businessName ?: settings.businessName) }
    var panNumber by remember(supplierProfile) { mutableStateOf(supplierProfile?.panNumber ?: "") }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Product upload state
    var prodTitle by remember { mutableStateOf("") }
    var prodDesc by remember { mutableStateOf("") }
    var prodCategory by remember { mutableStateOf("Sarees & Ethnic") }
    var prodOrigPrice by remember { mutableStateOf("1499") }
    var prodDiscount by remember { mutableStateOf("40") }
    var prodStock by remember { mutableStateOf("15") }
    var prodIntl by remember { mutableStateOf(true) }
    var prodLiveSale by remember { mutableStateOf(true) }
    var prodPhotoUri by remember { mutableStateOf<String?>(null) }
    var showPublishConfirmDialog by remember { mutableStateOf(false) }
    var showMediaAccessPanel by remember { mutableStateOf(false) }

    val categories = listOf("Sarees & Ethnic", "Jewelry & Accessories", "Festive Specials", "International Export")

    val launchProdPhotoPicker = rememberMediaPickerController("product") { uri ->
        prodPhotoUri = uri
    }

    Scaffold(
        containerColor = BackgroundSoft,
        topBar = {
            TopAppBar(
                title = { Text("Supplier & Seller Studio", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("supplier_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = tabIdx, containerColor = SurfaceWhite, contentColor = MagentaPrimary) {
                Tab(selected = tabIdx == 0, onClick = { tabIdx = 0 }, text = { Text("Upload & Manage") })
                Tab(selected = tabIdx == 1, onClick = { tabIdx = 1 }, text = { Text("4-Step GST Onboarding") })
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                feedback?.let { msg ->
                    Card(colors = CardDefaults.cardColors(containerColor = SuccessContainer)) {
                        Text(msg, color = SuccessGreen, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
                    }
                }

                if (tabIdx == 0) {
                    // Product Upload Studio with Camera + Photo Picker
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceWhite), border = BorderStroke(1.dp, CardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Add New Product & Live Sale", fontWeight = FontWeight.Bold, color = MagentaPrimary)

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (!prodPhotoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = Uri.parse(prodPhotoUri),
                                        contentDescription = "Selected product photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                OutlinedButton(
                                    onClick = launchProdPhotoPicker,
                                    border = BorderStroke(1.dp, MagentaPrimary),
                                    modifier = Modifier.testTag("upload_product_photo_btn")
                                ) {
                                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = MagentaPrimary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Camera / Gallery Photo", color = MagentaPrimary)
                                }
                            }

                            val stagedForProduct = remember(mediaAssets) {
                                mediaAssets.filter { it.productId == null }
                            }
                            OutlinedButton(
                                onClick = { showMediaAccessPanel = !showMediaAccessPanel },
                                border = BorderStroke(1.dp, MagentaPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("supplier_toggle_media_access_btn")
                            ) {
                                Text(
                                    if (showMediaAccessPanel) "Hide Device Media Permissions (Camera, Video, Audio, Gallery, Files)"
                                    else "Check Media Access & Permissions (Camera, Video, Audio, Gallery, Files)",
                                    color = MagentaPrimary,
                                    fontSize = 12.sp
                                )
                            }
                            if (showMediaAccessPanel) {
                                MediaAccessPermissionsCard(
                                    permCameraRequested = settings.permCameraRequested,
                                    permMicRequested = settings.permMicRequested,
                                    stagedCount = stagedForProduct.size,
                                    onMarkPermissionRequested = { cam, mic ->
                                        viewModel.markMediaPermissionRequested(camera = cam, mic = mic)
                                    },
                                    onStageUris = { uris, forced -> viewModel.stageMediaUris(uris, forced) },
                                    onStageRecordedAudio = { viewModel.stageRecordedAudio(it) },
                                    onShowMessage = { viewModel.emitToast(it) },
                                    onOpenProductUpload = null
                                )
                            }
                            MediaUploadStudioCard(
                                assets = stagedForProduct,
                                onStageUris = { uris, forced -> viewModel.stageMediaUris(uris, forced) },
                                onStageRecordedAudio = { viewModel.stageRecordedAudio(it) },
                                onUploadAll = { viewModel.uploadAllQueuedMedia() },
                                onCancelUpload = { viewModel.cancelMediaUpload(it) },
                                onRetryUpload = { viewModel.retryMediaUpload(it) },
                                onReplaceAsset = { id, newUri -> viewModel.replaceMediaAsset(id, newUri) },
                                onDeleteAsset = { viewModel.deleteMediaAsset(it) },
                                onShowMessage = { viewModel.emitToast(it) },
                                cameraEnabled = settings.mediaCameraEnabled,
                                galleryEnabled = settings.mediaGalleryEnabled,
                                fileManagerEnabled = settings.mediaFileManagerEnabled,
                                videoRecordEnabled = settings.mediaVideoRecordEnabled,
                                audioRecordEnabled = settings.mediaAudioRecordEnabled,
                                onMarkPermissionRequested = { cam, mic ->
                                    viewModel.markMediaPermissionRequested(camera = cam, mic = mic)
                                }
                            )

                            OutlinedTextField(value = prodTitle, onValueChange = { prodTitle = it }, label = { Text("Product Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = prodDesc, onValueChange = { prodDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = prodCategory == cat,
                                        onClick = { prodCategory = cat },
                                        label = { Text(cat, fontSize = 11.sp) }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = prodOrigPrice,
                                    onValueChange = { prodOrigPrice = it.filter { c -> c.isDigit() } },
                                    label = { Text("MRP (₹)") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = prodDiscount,
                                    onValueChange = { prodDiscount = it.filter { c -> c.isDigit() } },
                                    label = { Text("Discount %") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = prodStock,
                                    onValueChange = { prodStock = it.filter { c -> c.isDigit() } },
                                    label = { Text("Stock") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = prodIntl, onCheckedChange = { prodIntl = it })
                                Text("International Shipping", fontSize = 12.sp)
                                Spacer(Modifier.width(12.dp))
                                Checkbox(checked = prodLiveSale, onCheckedChange = { prodLiveSale = it })
                                Text("Publish Live Sale!", fontSize = 12.sp)
                            }

                            if (showPublishConfirmDialog) {
                                val mrp = prodOrigPrice.toDoubleOrNull() ?: 999.0
                                val disc = (prodDiscount.toIntOrNull() ?: 0).coerceIn(0, 90)
                                val sell = (mrp * (100 - disc) / 100.0).coerceAtLeast(1.0)
                                val stock = prodStock.toIntOrNull() ?: 10
                                val unattachedMedia = mediaAssets.filter { it.productId == null }
                                AlertDialog(
                                    onDismissRequest = { showPublishConfirmDialog = false },
                                    icon = { Icon(Icons.Filled.Verified, contentDescription = null, tint = MagentaPrimary) },
                                    title = { Text("Confirm Public Product Upload") },
                                    text = {
                                        Text(
                                            "Publish \"${prodTitle.trim()}\" (₹${sell.roundToInt()}, ${unattachedMedia.size} attached media file(s)) so it becomes publicly visible across the app to all users?",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                showPublishConfirmDialog = false
                                                val resolvedCustomImage = prodPhotoUri ?: unattachedMedia
                                                    .firstOrNull { it.mediaType == MediaKind.PHOTO.name }
                                                    ?.localUri
                                                viewModel.addOrUpdateProduct(
                                                    product = ProductEntity(
                                                        title = prodTitle.trim(),
                                                        description = prodDesc.ifBlank { "Quality product by $businessName." },
                                                        category = prodCategory,
                                                        supplierName = businessName,
                                                        supplierGstVerified = hasGst && gstin.isNotBlank(),
                                                        basePriceInr = mrp,
                                                        discountPercent = disc,
                                                        sellingPriceInr = sell,
                                                        stockQty = stock,
                                                        outOfStockSinceMillis = if (stock == 0) System.currentTimeMillis() else null,
                                                        isInternationalShipping = prodIntl,
                                                        customImageUri = resolvedCustomImage,
                                                        isLiveSalePinned = prodLiveSale,
                                                        isPublicPublished = true
                                                    ),
                                                    attachMediaIds = unattachedMedia.map { it.id }
                                                )
                                                if (prodLiveSale && settings.upiSoundEnabled) {
                                                    scope.launch {
                                                        DeviceActions.playVerifiedPaymentChime(isUpi = true, tonePreset = settings.soundTone)
                                                    }
                                                }
                                                prodTitle = ""
                                                prodDesc = ""
                                                prodPhotoUri = null
                                                feedback = "Product confirmed & published publicly to live catalog!"
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                                            modifier = Modifier.testTag("confirm_publish_product_btn")
                                        ) {
                                            Text("Confirm & Publish Publicly", color = Color.White)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showPublishConfirmDialog = false }) { Text("Cancel") }
                                    }
                                )
                            }

                            Button(
                                onClick = {
                                    if (prodTitle.isBlank()) {
                                        viewModel.emitToast("Please enter a product title before publishing.")
                                    } else {
                                        showPublishConfirmDialog = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("publish_product_btn")
                            ) {
                                Text("Publish Product Publicly", color = Color.White)
                            }
                        }
                    }

                    // Existing Inventory List (Edit Stock / Delete)
                    Text("Manage Catalog Inventory (${products.size})", fontWeight = FontWeight.Bold)
                    products.forEach { p ->
                        Card(colors = CardDefaults.cardColors(containerColor = SurfaceWhite), border = BorderStroke(1.dp, CardBorder)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        "₹${p.sellingPriceInr.roundToInt()} (${p.discountPercent}% off) • Stock: ${p.stockQty}",
                                        fontSize = 12.sp,
                                        color = if (p.stockQty > 0) SuccessGreen else ErrorRed
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val nextStock = if (p.stockQty > 0) 0 else 10
                                        viewModel.addOrUpdateProduct(
                                            p.copy(
                                                stockQty = nextStock,
                                                outOfStockSinceMillis = if (nextStock == 0) System.currentTimeMillis() else null
                                            )
                                        )
                                    }
                                ) {
                                    Text(if (p.stockQty > 0) "Mark 0" else "Restock", fontSize = 11.sp)
                                }
                                IconButton(onClick = { viewModel.deleteProduct(p.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Product", tint = ErrorRed)
                                }
                            }
                        }
                    }
                } else {
                    // 4-Step Supplier Onboarding: Business Details, Pickup Address, Bank Details, Supplier Details
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceWhite), border = BorderStroke(1.dp, CardBorder)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("1. Business", "2. Pickup", "3. Bank", "4. Supplier").forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = step == idx + 1,
                                        onClick = { step = idx + 1 },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MagentaLightContainer)
                                    )
                                }
                            }

                            when (step) {
                                1 -> {
                                    Text("Do you have a GST number?", fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(selected = hasGst, onClick = { hasGst = true }, label = { Text("Yes") })
                                        FilterChip(selected = !hasGst, onClick = { hasGst = false }, label = { Text("No") })
                                    }
                                    if (hasGst) {
                                        Text("Enter your GSTIN and sell anywhere easily", fontSize = 12.sp, color = TextSecondary)
                                        OutlinedTextField(value = gstin, onValueChange = { gstin = it.uppercase() }, label = { Text("Enter GSTIN") }, modifier = Modifier.fillMaxWidth())
                                    } else {
                                        Text("Worry not, you can sell without GST using an Enrolment ID (EID) in minutes.", fontSize = 12.sp, color = SuccessGreen)
                                        OutlinedTextField(value = eid, onValueChange = { eid = it.uppercase() }, label = { Text("Add Existing Enrolment ID (EID)") }, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                                2 -> {
                                    Text("Pickup Address", fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = pickupAddress, onValueChange = { pickupAddress = it }, label = { Text("Warehouse / Pickup Address & Pincode") }, modifier = Modifier.fillMaxWidth())
                                }
                                3 -> {
                                    Text("Bank & Settlement Details", fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = bankAccount, onValueChange = { bankAccount = it }, label = { Text("Bank Account Number") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID") }, modifier = Modifier.fillMaxWidth())
                                }
                                else -> {
                                    Text("Supplier Details", fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = supplierName, onValueChange = { supplierName = it }, label = { Text("Supplier Name") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Supplier Mobile Number") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Supplier Email Address") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("Supplier Business Name") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = panNumber, onValueChange = { panNumber = it.uppercase() }, label = { Text("Supplier PAN Number (Optional)") }, modifier = Modifier.fillMaxWidth())
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (step > 1) {
                                    OutlinedButton(onClick = { step-- }, modifier = Modifier.weight(1f)) { Text("Back") }
                                }
                                Button(
                                    onClick = {
                                        if (step < 4) {
                                            step++
                                        } else {
                                            viewModel.saveSupplierProfile(
                                                SupplierProfileEntity(
                                                    hasGst = hasGst,
                                                    gstin = gstin.trim(),
                                                    enrolmentId = eid.trim(),
                                                    panNumber = panNumber.trim(),
                                                    businessName = businessName.trim(),
                                                    supplierName = supplierName.trim(),
                                                    mobile = mobile.trim(),
                                                    email = email.trim(),
                                                    pickupAddress = pickupAddress.trim(),
                                                    bankAccountNumber = bankAccount.trim(),
                                                    ifscCode = ifsc.trim(),
                                                    upiId = upiId.trim(),
                                                    verificationStatus = "Verified",
                                                    completedStep = 4
                                                )
                                            )
                                            feedback = "Supplier verification saved! You are ready to sell on Subhom Bazaar."
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MagentaPrimary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (step < 4) "Save & Continue" else "Verify & Complete", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryPartnerScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val partners by viewModel.deliveryPartners.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var vehicle by remember { mutableStateOf("") }

    val activeCount = remember(orders) {
        orders.count { it.orderStatus != "Delivered" && it.orderStatus != "Return Requested" }
    }
    val deliveredCount = remember(orders) {
        orders.count { it.orderStatus == "Delivered" }
    }

    Scaffold(
        containerColor = BackgroundSoft,
        topBar = {
            TopAppBar(
                title = { Text("Delivery Partner", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("delivery_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Delivery Partner Dashboard Summary
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DeliveryStatCard(
                    label = "Total Orders",
                    value = orders.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                DeliveryStatCard(
                    label = "Active",
                    value = activeCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                DeliveryStatCard(
                    label = "Delivered",
                    value = deliveredCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, CardBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delivery_partner_details_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = "Delivery truck",
                            tint = MagentaPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Delivery Partner Details",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    NumberedPartnerDetailRow(
                        number = "1.",
                        label = "Full Name",
                        value = name,
                        placeholder = "Enter full name",
                        onValueChange = { name = it },
                        testTag = "partner_detail_name_input"
                    )
                    NumberedPartnerDetailRow(
                        number = "2.",
                        label = "Mobile Number",
                        value = phone,
                        placeholder = "Enter mobile number",
                        onValueChange = { phone = it },
                        testTag = "partner_detail_phone_input"
                    )
                    NumberedPartnerDetailRow(
                        number = "3.",
                        label = "Two-Wheeler (Number)",
                        value = vehicle,
                        placeholder = "Enter two-wheeler number",
                        onValueChange = { vehicle = it },
                        testTag = "partner_detail_vehicle_input"
                    )
                }
            }

            if (orders.isNotEmpty() && partners.isNotEmpty()) {
                HorizontalDivider(color = CardBorder)
                Text("Assign Orders to Delivery Partner", fontWeight = FontWeight.Bold)
                orders.forEach { ord ->
                    val assignedDisplay = PartnerDisplayFormatter.normalizePartnerName(ord.deliveryPartnerName)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ord.orderNumber} (${ord.orderStatus})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Assigned: $assignedDisplay", fontSize = 12.sp, color = TextSecondary)
                            }
                            val firstAvail = partners.firstOrNull { it.isAvailable } ?: partners.first()
                            val firstAvailName = PartnerDisplayFormatter.normalizePartnerName(firstAvail.fullName)
                            OutlinedButton(onClick = { viewModel.assignDeliveryPartner(ord, firstAvailName) }) {
                                Text("Assign ${firstAvailName.substringBefore(" ")}", fontSize = 11.sp, color = MagentaPrimary)
                            }
                        }
                    }
                }
            } else if (orders.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MagentaPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Orders Assigned Yet",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Orders ready for dispatch will appear here automatically.",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeliveryStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MagentaPrimary
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NumberedPartnerDetailRow(
    number: String,
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = number,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.width(24.dp)
            )
            Text(
                text = label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceWhite,
                unfocusedContainerColor = SurfaceWhite,
                focusedBorderColor = MagentaPrimary,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp)
                .heightIn(min = 48.dp)
                .testTag(testTag)
        )
    }
}
