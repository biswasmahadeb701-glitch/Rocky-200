package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val category: String,
    val supplierName: String,
    val supplierGstVerified: Boolean = true,
    val basePriceInr: Double,
    val discountPercent: Int,
    val sellingPriceInr: Double,
    val defaultMarginInr: Double = 200.0,
    val gstRatePercent: Int = 12,
    val stockQty: Int,
    val outOfStockSinceMillis: Long? = null, // Auto-removed if > 48h (2 days) at 0 stock
    val isInternationalShipping: Boolean = true,
    val drawableKey: String = "saree", // "saree", "jewelry", "accessories", "banner"
    val customImageUri: String? = null,
    val rating: Double = 4.5,
    val reviewCount: Int = 42,
    val isWishlisted: Boolean = false,
    val isShared: Boolean = false,
    val sharedAtMillis: Long? = null,
    val isViewed: Boolean = false,
    val viewedAtMillis: Long? = null,
    val variantsCsv: String = "Free Size,Magenta/Gold",
    val specifications: String = "",
    val tagsCsv: String = "",
    val isLiveSalePinned: Boolean = false,
    val isPublicPublished: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val productTitle: String,
    val unitPriceInr: Double,
    val resellerMarginInr: Double = 0.0,
    val selectedVariant: String,
    val quantity: Int = 1,
    val drawableKey: String = "saree",
    val customImageUri: String? = null,
    val gstRatePercent: Int = 12
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderNumber: String,
    val itemsSummary: String,
    val subtotalInr: Double,
    val gstAmountInr: Double,
    val totalAmountInr: Double,
    val paymentMethod: String, // "UPI", "COD"
    val paymentStatus: String, // "VERIFIED_PAID", "COD_PENDING", "REFUNDED"
    val orderStatus: String,   // "Confirmed", "Packed", "Shipped", "Out for Delivery", "Delivered", "Return Requested"
    val shippingAddress: String,
    val shippingScope: String = "Domestic (India)", // or "International"
    val deliveryPartnerName: String = "Mahadev Rajlaxmi Biswas",
    val gstInvoiceNumber: String,
    val sellerGstinOrEid: String = "19AABCM1234F1Z5",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val photoUri: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "supplier_profile")
data class SupplierProfileEntity(
    @PrimaryKey val id: Int = 1,
    val hasGst: Boolean = true,
    val gstin: String = "",
    val enrolmentId: String = "",
    val panNumber: String = "",
    val businessName: String = "",
    val supplierName: String = "",
    val mobile: String = "",
    val email: String = "",
    val pickupAddress: String = "",
    val internationalExportEnabled: Boolean = true,
    val bankAccountNumber: String = "",
    val ifscCode: String = "",
    val upiId: String = "",
    val verificationStatus: String = "Incomplete", // "Incomplete", "Verified"
    val completedStep: Int = 0
)

@Entity(tableName = "delivery_partners")
data class DeliveryPartnerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fullName: String,
    val phone: String,
    val vehicleType: String,
    val licenseNumber: String,
    val servicePincodes: String,
    val isAvailable: Boolean = true,
    val codCollectedInr: Double = 0.0
)

@Entity(tableName = "followed_shops")
data class FollowedShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val shopName: String,
    val category: String,
    val city: String,
    val rating: Double,
    val followersCount: Int,
    val isGstVerified: Boolean = true,
    val isFollowed: Boolean = true
)

@Entity(tableName = "inquiries")
data class InquiryMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerName: String,
    val message: String,
    val reply: String? = null,
    val channel: String = "In-App",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "wallet_ledger",
    indices = [androidx.room.Index(value = ["idempotencyKey"], unique = true)]
)
data class WalletLedgerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val idempotencyKey: String,
    val accountType: String, // "PAYMENT_RECEIVABLE", "SELLER_WALLET", "RESELLER_WALLET", "TAX_GST", "TAX_TCS_TDS"
    val entryType: String,   // "DEBIT" or "CREDIT"
    val amountInr: Double,
    val gstComponentInr: Double = 0.0,
    val tcsComponentInr: Double = 0.0,
    val tdsComponentInr: Double = 0.0,
    val referenceOrderNumber: String,
    val description: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "update_history")
data class AppUpdateRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val versionCode: Int,
    val versionName: String,
    val releaseChannel: String,
    val sha256: String,
    val releaseNotes: String,
    val status: String, // "DETECTED", "VERIFIED", "INSTALL_LAUNCHED", "REJECTED", "UP_TO_DATE"
    val checkedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "media_assets")
data class MediaAssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long? = null,
    val mediaType: String, // "PHOTO", "VIDEO", "AUDIO"
    val fileName: String,
    val mimeType: String,
    val localUri: String,
    val fileSizeBytes: Long,
    val durationMs: Long = 0L,
    val status: String = "UPLOADED", // "QUEUED", "UPLOADING", "UPLOADED", "FAILED", "CANCELLED"
    val progressPercent: Int = 100,
    val errorMessage: String? = null,
    val isPublicPublished: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "resell_products",
    indices = [
        androidx.room.Index(value = ["productId"], unique = true),
        androidx.room.Index(value = ["shareCode"], unique = true)
    ]
)
data class ResellProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val productTitle: String,
    val productCategory: String,
    val supplierName: String,
    val originalPriceInr: Double,
    val profitMarginInr: Double,
    val finalResellPriceInr: Double,
    val drawableKey: String = "saree",
    val customImageUri: String? = null,
    val gstRatePercent: Int = 12,
    val shareCode: String,
    val resellLink: String,
    val isPublished: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "resell_orders",
    indices = [androidx.room.Index(value = ["orderNumber"])]
)
data class ResellOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val resellProductId: Long,
    val productId: Long,
    val orderNumber: String,
    val productTitle: String,
    val selectedVariant: String = "Standard",
    val quantity: Int = 1,
    val originalUnitPriceInr: Double,
    val profitMarginInr: Double,
    val finalResellUnitPriceInr: Double,
    val totalProfitInr: Double,
    val paymentMethod: String, // "UPI" or "COD"
    val orderStatus: String,   // "Confirmed", "Packed", "Shipped", "Out for Delivery", "Delivered", "Return Requested"
    val profitStatus: String,  // "PENDING", "CREDITED", "CANCELLED"
    val customerAddress: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val settledAtMillis: Long? = null
)

@Entity(tableName = "system_health_logs")
data class SystemHealthLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val severity: String, // "INFO", "WARNING", "CRITICAL"
    val category: String, // "UI", "DATABASE", "NETWORK", "API", "AUTH", "SECURITY", "PERFORMANCE", "UPDATE", "STORAGE"
    val source: String,
    val issue: String,
    val rootCause: String,
    val repairAction: String,
    val verificationStatus: String = "VERIFIED", // "VERIFIED", "FAILED", "ROLLED_BACK", "PENDING"
    val aiDiagnosis: String? = null,
    val rolledBack: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "config_checkpoints")
data class ConfigCheckpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val versionNumber: Int,
    val summary: String,
    val commandText: String,
    val configJson: String,
    val verifiedPassed: Boolean = true,
    val isActive: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
