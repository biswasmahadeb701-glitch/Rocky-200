package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        ProductEntity::class,
        CartItemEntity::class,
        OrderEntity::class,
        ReviewEntity::class,
        SupplierProfileEntity::class,
        DeliveryPartnerEntity::class,
        FollowedShopEntity::class,
        InquiryMessageEntity::class,
        WalletLedgerEntryEntity::class,
        AppUpdateRecordEntity::class,
        MediaAssetEntity::class,
        ResellProductEntity::class,
        ResellOrderEntity::class,
        SystemHealthLogEntity::class,
        ConfigCheckpointEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class SubhomDatabase : RoomDatabase() {
    abstract fun subhomDao(): SubhomDao
    abstract fun productDao(): ProductDao

    companion object {
        @Volatile
        private var INSTANCE: SubhomDatabase? = null

        private val seedMutex = Mutex()

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `wallet_ledger` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `accountType` TEXT NOT NULL,
                        `entryType` TEXT NOT NULL,
                        `amountInr` REAL NOT NULL,
                        `gstComponentInr` REAL NOT NULL,
                        `tcsComponentInr` REAL NOT NULL,
                        `tdsComponentInr` REAL NOT NULL,
                        `referenceOrderNumber` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_wallet_ledger_idempotencyKey` ON `wallet_ledger` (`idempotencyKey`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `update_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `versionCode` INTEGER NOT NULL,
                        `versionName` TEXT NOT NULL,
                        `releaseChannel` TEXT NOT NULL,
                        `sha256` TEXT NOT NULL,
                        `releaseNotes` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `checkedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE products SET defaultMarginInr = 0.0")
                db.execSQL("UPDATE products SET category = 'Festive Specials' WHERE category = 'Dropship Specials'")
                db.execSQL("UPDATE cart_items SET resellerMarginInr = 0.0")
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_assets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `productId` INTEGER,
                        `mediaType` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `localUri` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `errorMessage` TEXT,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN isPublicPublished INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE media_assets ADD COLUMN isPublicPublished INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN specifications TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `resell_products` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `productId` INTEGER NOT NULL,
                        `productTitle` TEXT NOT NULL,
                        `productCategory` TEXT NOT NULL,
                        `supplierName` TEXT NOT NULL,
                        `originalPriceInr` REAL NOT NULL,
                        `profitMarginInr` REAL NOT NULL,
                        `finalResellPriceInr` REAL NOT NULL,
                        `drawableKey` TEXT NOT NULL,
                        `customImageUri` TEXT,
                        `gstRatePercent` INTEGER NOT NULL,
                        `shareCode` TEXT NOT NULL,
                        `resellLink` TEXT NOT NULL,
                        `isPublished` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `updatedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_resell_products_productId` ON `resell_products` (`productId`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_resell_products_shareCode` ON `resell_products` (`shareCode`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `resell_orders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `resellProductId` INTEGER NOT NULL,
                        `productId` INTEGER NOT NULL,
                        `orderNumber` TEXT NOT NULL,
                        `productTitle` TEXT NOT NULL,
                        `selectedVariant` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `originalUnitPriceInr` REAL NOT NULL,
                        `profitMarginInr` REAL NOT NULL,
                        `finalResellUnitPriceInr` REAL NOT NULL,
                        `totalProfitInr` REAL NOT NULL,
                        `paymentMethod` TEXT NOT NULL,
                        `orderStatus` TEXT NOT NULL,
                        `profitStatus` TEXT NOT NULL,
                        `customerAddress` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `settledAtMillis` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_resell_orders_orderNumber` ON `resell_orders` (`orderNumber`)"
                )
            }
        }

        val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `system_health_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `issue` TEXT NOT NULL,
                        `rootCause` TEXT NOT NULL,
                        `repairAction` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `aiDiagnosis` TEXT,
                        `rolledBack` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `config_checkpoints` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `summary` TEXT NOT NULL,
                        `commandText` TEXT NOT NULL,
                        `configJson` TEXT NOT NULL,
                        `verifiedPassed` INTEGER NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE delivery_partners SET fullName = 'Mahadev Rajlaxmi Biswas' WHERE fullName = 'Subhom Express Kolkata'"
                )
                db.execSQL(
                    "UPDATE orders SET deliveryPartnerName = 'Mahadev Rajlaxmi Biswas' WHERE deliveryPartnerName = 'Subhom Express Kolkata'"
                )
            }
        }

        fun getInstance(context: Context): SubhomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SubhomDatabase::class.java,
                    "subhom_bazaar_db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .addCallback(SeedCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    INSTANCE?.subhomDao()?.let { dao ->
                        seedInitialCatalog(dao)
                    }
                }
            }
        }

        suspend fun seedInitialCatalog(dao: SubhomDao) = seedMutex.withLock {
            if (dao.getProductCount() > 0) return@withLock
            val now = System.currentTimeMillis()
            val seedProducts = listOf(
                ProductEntity(
                    title = "Royal Jamdani Handloom Silk Saree",
                    description = "Authentic Kolkata Tant & Jamdani festive silk weave with pure gold zari border. Suitable for Durga Puja, weddings, and international gifting.",
                    category = "Sarees & Ethnic",
                    supplierName = "Biswas Heritage Looms, Kolkata",
                    supplierGstVerified = true,
                    basePriceInr = 3999.0,
                    discountPercent = 55,
                    sellingPriceInr = 1799.0,
                    defaultMarginInr = 0.0,
                    gstRatePercent = 5,
                    stockQty = 28,
                    isInternationalShipping = true,
                    drawableKey = "saree",
                    rating = 4.8,
                    reviewCount = 214,
                    isWishlisted = true,
                    isShared = true,
                    sharedAtMillis = now - 86_400_000L,
                    isViewed = true,
                    viewedAtMillis = now - 3_600_000L,
                    variantsCsv = "Free Size,Magenta Gold,Crimson Gold",
                    isLiveSalePinned = true
                ),
                ProductEntity(
                    title = "Bengali Gold Filigree Bridal Necklace Set",
                    description = "Handcrafted micro-gold plated filigree choker with matching jhumka earrings. Anti-tarnish festive finish with gift box.",
                    category = "Jewelry & Accessories",
                    supplierName = "Rajlakshi Jewels Studio",
                    supplierGstVerified = true,
                    basePriceInr = 2499.0,
                    discountPercent = 60,
                    sellingPriceInr = 999.0,
                    defaultMarginInr = 0.0,
                    gstRatePercent = 3,
                    stockQty = 42,
                    isInternationalShipping = true,
                    drawableKey = "jewelry",
                    rating = 4.7,
                    reviewCount = 168,
                    isWishlisted = true,
                    isViewed = true,
                    viewedAtMillis = now - 7_200_000L,
                    variantsCsv = "Standard,Antique Gold,Rose Gold",
                    isLiveSalePinned = true
                ),
                ProductEntity(
                    title = "Festive Ethnic Clutch, Mojari & Watch Combo",
                    description = "Curated 3-piece festive accessory set featuring embroidered mojari shoes, satin clutch, and rose-gold wristwatch.",
                    category = "Festive Specials",
                    supplierName = "Subhom Accessories Hub",
                    supplierGstVerified = true,
                    basePriceInr = 2999.0,
                    discountPercent = 50,
                    sellingPriceInr = 1499.0,
                    defaultMarginInr = 0.0,
                    gstRatePercent = 12,
                    stockQty = 19,
                    isInternationalShipping = true,
                    drawableKey = "accessories",
                    rating = 4.6,
                    reviewCount = 95,
                    isShared = true,
                    sharedAtMillis = now - 86_400_000L,
                    variantsCsv = "UK 6,UK 7,UK 8,Ivory Gold",
                    isLiveSalePinned = true
                ),
                ProductEntity(
                    title = "Poila Boishakh Festive Tangail Cotton Saree",
                    description = "Breathable pure cotton handloom saree in crimson and ivory weave. Direct factory pricing for boutiques and shoppers.",
                    category = "Sarees & Ethnic",
                    supplierName = "Shantipur Weavers Co-op",
                    supplierGstVerified = false,
                    basePriceInr = 1899.0,
                    discountPercent = 58,
                    sellingPriceInr = 799.0,
                    defaultMarginInr = 0.0,
                    gstRatePercent = 5,
                    stockQty = 54,
                    isInternationalShipping = false,
                    drawableKey = "saree",
                    rating = 4.5,
                    reviewCount = 87,
                    isViewed = true,
                    viewedAtMillis = now - 14_400_000L,
                    variantsCsv = "Free Size,Red Ivory"
                ),
                ProductEntity(
                    title = "Kundan Pearl Festive Bangles & Ring Set",
                    description = "Lightweight festive bangle stack with adjustable pearl ring. Ideal for Kali Puja, Diwali, and wedding gifting.",
                    category = "Jewelry & Accessories",
                    supplierName = "Rajlakshi Jewels Studio",
                    supplierGstVerified = true,
                    basePriceInr = 1299.0,
                    discountPercent = 62,
                    sellingPriceInr = 499.0,
                    defaultMarginInr = 0.0,
                    gstRatePercent = 3,
                    stockQty = 0, // Demonstrates Out-of-Stock badge & 48h auto-delete countdown
                    outOfStockSinceMillis = now - 10_800_000L, // 3 hours out of stock (kept for 45h more)
                    isInternationalShipping = true,
                    drawableKey = "jewelry",
                    rating = 4.4,
                    reviewCount = 63,
                    isWishlisted = true,
                    variantsCsv = "2.4,2.6,2.8"
                ),
                ProductEntity(
                    title = "Export-Grade Luxury Watch & Leather Wallet Set",
                    description = "Premium boxed gift set ready for domestic India & international export delivery across UK, US, UAE & Bangladesh.",
                    category = "International Export",
                    supplierName = "Mahadeb Global Exports",
                    supplierGstVerified = true,
                    basePriceInr = 4500.0,
                    discountPercent = 56,
                    sellingPriceInr = 1980.0,
                    defaultMarginInr = 0.0,
                    gstRatePercent = 18,
                    stockQty = 15,
                    isInternationalShipping = true,
                    drawableKey = "accessories",
                    rating = 4.9,
                    reviewCount = 132,
                    isShared = true,
                    sharedAtMillis = now - 172_800_000L,
                    variantsCsv = "Tan Brown,Midnight Black"
                )
            )
            dao.insertProducts(seedProducts)

            dao.insertShops(
                listOf(
                    FollowedShopEntity(
                        shopName = "Mahadeb Official Flagship",
                        category = "Sarees, Ethnic & Export",
                        city = "Kolkata, West Bengal",
                        rating = 4.9,
                        followersCount = 12400,
                        isGstVerified = true,
                        isFollowed = true
                    ),
                    FollowedShopEntity(
                        shopName = "Rajlakshi Jewels Studio",
                        category = "Filigree & Bridal Jewelry",
                        city = "Howrah, West Bengal",
                        rating = 4.8,
                        followersCount = 8750,
                        isGstVerified = true,
                        isFollowed = true
                    ),
                    FollowedShopEntity(
                        shopName = "Subhom Accessories Hub",
                        category = "Watches, Bags & Footwear",
                        city = "Salt Lake, Kolkata",
                        rating = 4.7,
                        followersCount = 6320,
                        isGstVerified = true,
                        isFollowed = false
                    ),
                    FollowedShopEntity(
                        shopName = "Shantipur Weavers Co-op",
                        category = "Non-GST (EID) Handloom",
                        city = "Nadia, West Bengal",
                        rating = 4.6,
                        followersCount = 4190,
                        isGstVerified = false,
                        isFollowed = false
                    )
                )
            )

            dao.insertDeliveryPartner(
                DeliveryPartnerEntity(
                    fullName = "Mahadev Rajlaxmi Biswas",
                    phone = "9073858424",
                    vehicleType = "Two-Wheeler & Mini Van",
                    licenseNumber = "WB-02-DL-2026901",
                    servicePincodes = "700001, 700091, 711101, All India",
                    isAvailable = true,
                    codCollectedInr = 0.0
                )
            )

            dao.upsertSupplierProfile(
                SupplierProfileEntity(
                    id = 1,
                    businessName = "Mahadeb Rajlakshi Biswas Subhom",
                    mobile = "9073858424",
                    email = "Biswasmhadeb701@gmail.com",
                    pickupAddress = "Kolkata, West Bengal, India",
                    verificationStatus = "Incomplete",
                    completedStep = 0
                )
            )

            dao.insertInquiry(
                InquiryMessageEntity(
                    customerName = "Ananya Sen (Kolkata)",
                    message = "Is bulk Jamdani saree delivery available for international orders?",
                    reply = "Yes! Tap Share on any product or contact 9073858424 on WhatsApp.",
                    channel = "WhatsApp"
                )
            )
        }
    }
}
