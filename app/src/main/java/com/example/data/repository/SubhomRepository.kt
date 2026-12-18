package com.example.data.repository

import com.example.data.local.*
import kotlinx.coroutines.flow.Flow

class SubhomRepository(
    private val dao: SubhomDao,
    val preferences: AppPreferences,
    val inventoryRepository: InventoryRepository
) {
    val products: Flow<List<ProductEntity>> = inventoryRepository.inventoryItems
    val lowStockProducts: Flow<List<ProductEntity>> = inventoryRepository.observeLowStockItems()
    val cartItems: Flow<List<CartItemEntity>> = dao.observeCartItems()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val supplierProfile: Flow<SupplierProfileEntity?> = dao.observeSupplierProfile()
    val deliveryPartners: Flow<List<DeliveryPartnerEntity>> = dao.observeDeliveryPartners()
    val followedShops: Flow<List<FollowedShopEntity>> = dao.observeFollowedShops()
    val inquiries: Flow<List<InquiryMessageEntity>> = dao.observeInquiries()
    val ledgerEntries: Flow<List<WalletLedgerEntryEntity>> = dao.observeLedgerEntries()
    val updateHistory: Flow<List<AppUpdateRecordEntity>> = dao.observeUpdateHistory()
    val mediaAssets: Flow<List<MediaAssetEntity>> = dao.observeAllMediaAssets()
    val publicMediaAssets: Flow<List<MediaAssetEntity>> = dao.observePublicMediaAssets()
    val resellProducts: Flow<List<ResellProductEntity>> = dao.observeResellProducts()
    val resellOrders: Flow<List<ResellOrderEntity>> = dao.observeResellOrders()
    val systemHealthLogs: Flow<List<SystemHealthLogEntity>> = dao.observeSystemHealthLogs()
    val configCheckpoints: Flow<List<ConfigCheckpointEntity>> = dao.observeConfigCheckpoints()
    val settings: Flow<UserSettingsState> = preferences.settingsFlow

    fun observeProduct(id: Long): Flow<ProductEntity?> = inventoryRepository.observeProduct(id)
    fun observeResellProduct(productId: Long): Flow<ResellProductEntity?> =
        dao.observeResellProductByProductId(productId)
    fun observeReviews(productId: Long): Flow<List<ReviewEntity>> = dao.observeReviewsForProduct(productId)
    fun observeProductMedia(productId: Long): Flow<List<MediaAssetEntity>> = dao.observeMediaForProduct(productId)

    /**
     * Enforces the 2-day (48-hour) out-of-stock auto-removal rule.
     */
    suspend fun purgeExpiredOutOfStock(): Int = inventoryRepository.purgeExpiredOutOfStock()

    suspend fun addOrUpdateProduct(product: ProductEntity): Long =
        inventoryRepository.upsertProduct(product)

    suspend fun updateProductStock(productId: Long, newStockQty: Int) =
        inventoryRepository.updateStockQuantity(productId, newStockQty)

    suspend fun deleteProduct(productId: Long) = inventoryRepository.deleteProduct(productId)

    suspend fun toggleWishlist(product: ProductEntity) {
        dao.updateProduct(product.copy(isWishlisted = !product.isWishlisted))
    }

    suspend fun markProductShared(product: ProductEntity) {
        dao.updateProduct(
            product.copy(
                isShared = true,
                sharedAtMillis = System.currentTimeMillis(),
                defaultMarginInr = 0.0
            )
        )
    }

    suspend fun markProductViewed(product: ProductEntity) {
        dao.updateProduct(
            product.copy(
                isViewed = true,
                viewedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun addToCart(product: ProductEntity, variant: String) {
        val existing = dao.findCartItem(product.id, variant)
        if (existing != null) {
            dao.updateCartItem(
                existing.copy(
                    quantity = existing.quantity + 1,
                    resellerMarginInr = 0.0
                )
            )
        } else {
            dao.insertCartItem(
                CartItemEntity(
                    productId = product.id,
                    productTitle = product.title,
                    unitPriceInr = product.sellingPriceInr,
                    resellerMarginInr = 0.0,
                    selectedVariant = variant,
                    quantity = 1,
                    drawableKey = product.drawableKey,
                    customImageUri = product.customImageUri,
                    gstRatePercent = product.gstRatePercent
                )
            )
        }
    }

    suspend fun updateCartQty(item: CartItemEntity, delta: Int) {
        val next = item.quantity + delta
        if (next <= 0) dao.deleteCartItem(item.id)
        else dao.updateCartItem(item.copy(quantity = next))
    }

    suspend fun removeCartItem(id: Long) = dao.deleteCartItem(id)

    suspend fun saveOrUpdateResellProduct(
        product: ProductEntity,
        profitMarginInr: Double,
        businessWebsite: String
    ): ResellProductEntity {
        val now = System.currentTimeMillis()
        val breakdown = ResellCalculator.calculateBreakdown(product.sellingPriceInr, profitMarginInr)
        val existing = dao.getResellProductByProductId(product.id)
        return if (existing != null) {
            val updated = existing.copy(
                productTitle = product.title,
                productCategory = product.category,
                supplierName = product.supplierName,
                originalPriceInr = breakdown.originalPriceInr,
                profitMarginInr = breakdown.profitMarginInr,
                finalResellPriceInr = breakdown.finalResellPriceInr,
                drawableKey = product.drawableKey,
                customImageUri = product.customImageUri,
                gstRatePercent = product.gstRatePercent,
                isPublished = true,
                updatedAtMillis = now
            )
            dao.updateResellProduct(updated)
            updated
        } else {
            val code = ResellCalculator.generateUniqueShareCode(product.id, now)
            val link = ResellCalculator.buildResellLink(businessWebsite, code)
            val created = ResellProductEntity(
                productId = product.id,
                productTitle = product.title,
                productCategory = product.category,
                supplierName = product.supplierName,
                originalPriceInr = breakdown.originalPriceInr,
                profitMarginInr = breakdown.profitMarginInr,
                finalResellPriceInr = breakdown.finalResellPriceInr,
                drawableKey = product.drawableKey,
                customImageUri = product.customImageUri,
                gstRatePercent = product.gstRatePercent,
                shareCode = code,
                resellLink = link,
                isPublished = true,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            val insertedId = dao.insertResellProduct(created)
            created.copy(id = insertedId)
        }
    }

    suspend fun updateResellMargin(
        resellProduct: ResellProductEntity,
        newMarginInr: Double
    ): ResellProductEntity {
        val breakdown = ResellCalculator.calculateBreakdown(resellProduct.originalPriceInr, newMarginInr)
        val updated = resellProduct.copy(
            profitMarginInr = breakdown.profitMarginInr,
            finalResellPriceInr = breakdown.finalResellPriceInr,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.updateResellProduct(updated)
        return updated
    }

    suspend fun toggleResellPublished(resellProduct: ResellProductEntity) {
        dao.updateResellProduct(
            resellProduct.copy(
                isPublished = !resellProduct.isPublished,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteResellProduct(id: Long) {
        dao.deleteResellProductById(id)
    }

    suspend fun addResellProductToCart(
        product: ProductEntity,
        resellProduct: ResellProductEntity,
        variant: String
    ) {
        val existing = dao.findCartItem(product.id, variant)
        if (existing != null) {
            dao.updateCartItem(
                existing.copy(
                    quantity = existing.quantity + 1,
                    unitPriceInr = product.sellingPriceInr,
                    resellerMarginInr = resellProduct.profitMarginInr
                )
            )
        } else {
            dao.insertCartItem(
                CartItemEntity(
                    productId = product.id,
                    productTitle = product.title,
                    unitPriceInr = product.sellingPriceInr,
                    resellerMarginInr = resellProduct.profitMarginInr,
                    selectedVariant = variant,
                    quantity = 1,
                    drawableKey = product.drawableKey,
                    customImageUri = product.customImageUri,
                    gstRatePercent = product.gstRatePercent
                )
            )
        }
    }

    suspend fun placeOrder(
        cart: List<CartItemEntity>,
        allProducts: List<ProductEntity>,
        address: String,
        shippingScope: String,
        paymentMethod: String,
        sellerGstinOrEid: String,
        clearCartAfterOrder: Boolean = true
    ): OrderEntity {
        val subtotal = cart.sumOf { (it.unitPriceInr + it.resellerMarginInr) * it.quantity }
        val gstAmount = cart.sumOf {
            val lineTotal = it.unitPriceInr * it.quantity
            (lineTotal * it.gstRatePercent) / (100.0 + it.gstRatePercent)
        }
        val resellerMarginTotal = ResellCalculator.round2(
            cart.sumOf { it.resellerMarginInr * it.quantity }
        )
        val shippingFee = if (shippingScope.startsWith("International")) 450.0 else 0.0
        val total = subtotal + shippingFee
        val now = System.currentTimeMillis()
        val orderNum = "MRBS-${(now % 1_000_000).toString().padStart(6, '0')}"
        val invoiceNum = "GST-${(now % 100_000).toString().padStart(5, '0')}"
        val summary = cart.joinToString(", ") { "${it.quantity}x ${it.productTitle} (${it.selectedVariant})" }
        val paymentStatus = when (paymentMethod) {
            "COD" -> "COD_PENDING"
            else -> "VERIFIED_PAID"
        }

        val order = OrderEntity(
            orderNumber = orderNum,
            itemsSummary = summary,
            subtotalInr = subtotal,
            gstAmountInr = gstAmount,
            totalAmountInr = total,
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            orderStatus = "Confirmed",
            shippingAddress = address,
            shippingScope = shippingScope,
            gstInvoiceNumber = invoiceNum,
            sellerGstinOrEid = sellerGstinOrEid.ifBlank { "19AABCM1234F1Z5" },
            createdAtMillis = now
        )
        dao.insertOrder(order)

        // Decrement product stock & stamp out-of-stock timestamp if stock hits 0
        inventoryRepository.decrementStockForOrder(cart, allProducts, now)
        // Record balanced double-entry accounting ledger entries (idempotent via unique key)
        val journalEntries = FinancialLedgerCalculator.buildOrderJournalEntries(
            order = order,
            resellerMarginTotalInr = resellerMarginTotal
        )
        dao.insertLedgerEntries(journalEntries)

        // Track resell orders and credit instant UPI profit (COD settles upon Delivery)
        val isInstantPaid = paymentMethod == "UPI"
        var instantProfitToCredit = 0.0
        cart.filter { it.resellerMarginInr > 0.0 }.forEach { item ->
            val linkedResell = dao.getResellProductByProductId(item.productId)
            val totalProfit = ResellCalculator.round2(item.resellerMarginInr * item.quantity)
            val unitFinal = ResellCalculator.round2(item.unitPriceInr + item.resellerMarginInr)
            dao.insertResellOrder(
                ResellOrderEntity(
                    resellProductId = linkedResell?.id ?: 0L,
                    productId = item.productId,
                    orderNumber = orderNum,
                    productTitle = item.productTitle,
                    selectedVariant = item.selectedVariant,
                    quantity = item.quantity,
                    originalUnitPriceInr = item.unitPriceInr,
                    profitMarginInr = item.resellerMarginInr,
                    finalResellUnitPriceInr = unitFinal,
                    totalProfitInr = totalProfit,
                    paymentMethod = paymentMethod,
                    orderStatus = "Confirmed",
                    profitStatus = if (isInstantPaid) "CREDITED" else "PENDING",
                    customerAddress = address,
                    createdAtMillis = now,
                    settledAtMillis = if (isInstantPaid) now else null
                )
            )
            if (isInstantPaid) {
                instantProfitToCredit += totalProfit
            }
        }
        if (instantProfitToCredit > 0.0) {
            preferences.addWalletCredit(ResellCalculator.round2(instantProfitToCredit))
        }

        if (clearCartAfterOrder) {
            dao.clearCart()
        }
        return order
    }

    suspend fun placeCustomerResellOrder(
        resellProduct: ResellProductEntity,
        product: ProductEntity,
        allProducts: List<ProductEntity>,
        variant: String,
        quantity: Int,
        address: String,
        shippingScope: String,
        paymentMethod: String,
        sellerGstinOrEid: String
    ): OrderEntity {
        val safeQty = quantity.coerceAtLeast(1)
        val syntheticItem = CartItemEntity(
            productId = product.id,
            productTitle = product.title,
            unitPriceInr = product.sellingPriceInr,
            resellerMarginInr = resellProduct.profitMarginInr,
            selectedVariant = variant,
            quantity = safeQty,
            drawableKey = product.drawableKey,
            customImageUri = product.customImageUri,
            gstRatePercent = product.gstRatePercent
        )
        return placeOrder(
            cart = listOf(syntheticItem),
            allProducts = allProducts,
            address = address,
            shippingScope = shippingScope,
            paymentMethod = paymentMethod,
            sellerGstinOrEid = sellerGstinOrEid,
            clearCartAfterOrder = false
        )
    }

    suspend fun advanceOrderStatus(order: OrderEntity, nextStatus: String) {
        dao.updateOrder(order.copy(orderStatus = nextStatus))
        val linkedResellOrders = dao.getResellOrdersByOrderNumber(order.orderNumber)
        if (linkedResellOrders.isNotEmpty()) {
            val now = System.currentTimeMillis()
            var newlyCredited = 0.0
            linkedResellOrders.forEach { ro ->
                val shouldCredit = nextStatus == "Delivered" && ro.profitStatus == "PENDING"
                if (shouldCredit) {
                    newlyCredited += ro.totalProfitInr
                }
                dao.updateResellOrder(
                    ro.copy(
                        orderStatus = nextStatus,
                        profitStatus = if (shouldCredit) "CREDITED" else ro.profitStatus,
                        settledAtMillis = if (shouldCredit) now else ro.settledAtMillis
                    )
                )
            }
            if (newlyCredited > 0.0) {
                preferences.addWalletCredit(ResellCalculator.round2(newlyCredited))
            }
        }
    }

    suspend fun advanceResellOrderStatus(resellOrder: ResellOrderEntity, nextStatus: String) {
        val now = System.currentTimeMillis()
        val shouldCredit = nextStatus == "Delivered" && resellOrder.profitStatus == "PENDING"
        dao.updateOrderStatusByNumber(resellOrder.orderNumber, nextStatus)
        dao.updateResellOrder(
            resellOrder.copy(
                orderStatus = nextStatus,
                profitStatus = if (shouldCredit) "CREDITED" else resellOrder.profitStatus,
                settledAtMillis = if (shouldCredit) now else resellOrder.settledAtMillis
            )
        )
        if (shouldCredit) {
            preferences.addWalletCredit(ResellCalculator.round2(resellOrder.totalProfitInr))
        }
    }

    suspend fun assignDeliveryPartner(order: OrderEntity, partnerName: String) {
        dao.updateOrder(order.copy(deliveryPartnerName = partnerName))
    }

    suspend fun requestOrderReturn(order: OrderEntity) {
        dao.updateOrder(order.copy(orderStatus = "Return Requested", paymentStatus = "REFUND_INITIATED"))
        dao.insertLedgerEntries(FinancialLedgerCalculator.buildRefundReversalEntries(order))
        dao.getResellOrdersByOrderNumber(order.orderNumber).forEach { ro ->
            dao.updateResellOrder(ro.copy(orderStatus = "Return Requested", profitStatus = "CANCELLED"))
        }
    }

    suspend fun recordUpdateAudit(record: AppUpdateRecordEntity) {
        dao.insertUpdateRecord(record)
    }

    suspend fun addReview(product: ProductEntity, reviewer: String, rating: Int, comment: String, photoUri: String?) {
        dao.insertReview(
            ReviewEntity(
                productId = product.id,
                reviewerName = reviewer,
                rating = rating,
                comment = comment,
                photoUri = photoUri
            )
        )
        val newCount = product.reviewCount + 1
        val newAvg = ((product.rating * product.reviewCount) + rating) / newCount
        dao.updateProduct(product.copy(rating = newAvg, reviewCount = newCount))
    }

    suspend fun saveSupplierProfile(profile: SupplierProfileEntity) = dao.upsertSupplierProfile(profile)

    suspend fun addDeliveryPartner(partner: DeliveryPartnerEntity) = dao.insertDeliveryPartner(partner)
    suspend fun togglePartnerAvailability(partner: DeliveryPartnerEntity) =
        dao.updateDeliveryPartner(partner.copy(isAvailable = !partner.isAvailable))

    suspend fun toggleShopFollow(shop: FollowedShopEntity) {
        val nextFollowed = !shop.isFollowed
        val nextCount = if (nextFollowed) shop.followersCount + 1 else (shop.followersCount - 1).coerceAtLeast(0)
        dao.updateShop(shop.copy(isFollowed = nextFollowed, followersCount = nextCount))
    }

    suspend fun sendInquiry(name: String, message: String, channel: String) {
        dao.insertInquiry(
            InquiryMessageEntity(
                customerName = name,
                message = message,
                channel = channel
            )
        )
    }

    suspend fun replyToInquiry(inquiry: InquiryMessageEntity, reply: String) {
        dao.updateInquiry(inquiry.copy(reply = reply))
    }

    suspend fun withdrawFromWallet(amount: Double, destination: String): Result<String> {
        if (amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid withdrawal amount."))
        }
        val deducted = preferences.withdrawWalletBalance(amount)
        if (!deducted) {
            return Result.failure(IllegalStateException("Insufficient wallet balance for withdrawal."))
        }
        val now = System.currentTimeMillis()
        val refId = "WD-${(now % 1_000_000).toString().padStart(6, '0')}"
        val entries = FinancialLedgerCalculator.buildWithdrawalEntries(
            amountInr = amount,
            destination = destination,
            referenceId = refId,
            nowMillis = now
        )
        dao.insertLedgerEntries(entries)
        return Result.success(refId)
    }

    suspend fun insertMediaAsset(asset: MediaAssetEntity): Long = dao.insertMediaAsset(asset)
    suspend fun updateMediaAsset(asset: MediaAssetEntity) = dao.updateMediaAsset(asset)
    suspend fun deleteMediaAsset(id: Long) = dao.deleteMediaAssetById(id)
    suspend fun linkMediaAssetsToProduct(ids: List<Long>, productId: Long, isPublicPublished: Boolean = true) {
        if (ids.isNotEmpty()) {
            if (isPublicPublished) {
                dao.linkMediaAssetsToProduct(ids, productId)
            } else {
                dao.linkDraftMediaToProduct(ids, productId)
            }
        }
    }
    suspend fun publishMediaAssets(ids: List<Long>) {
        if (ids.isNotEmpty()) dao.publishMediaAssets(ids)
    }

    suspend fun insertSystemHealthLog(log: SystemHealthLogEntity): Long {
        val id = dao.insertSystemHealthLog(log)
        dao.trimOldHealthLogs()
        return id
    }

    suspend fun updateSystemHealthLog(log: SystemHealthLogEntity) = dao.updateSystemHealthLog(log)

    suspend fun saveConfigCheckpoint(
        summary: String,
        commandText: String,
        configJson: String,
        verifiedPassed: Boolean
    ): ConfigCheckpointEntity {
        val nextVersion = dao.getMaxCheckpointVersion() + 1
        dao.clearActiveCheckpoints()
        val entity = ConfigCheckpointEntity(
            versionNumber = nextVersion,
            summary = summary,
            commandText = commandText,
            configJson = configJson,
            verifiedPassed = verifiedPassed,
            isActive = true
        )
        val id = dao.insertConfigCheckpoint(entity)
        preferences.setRuntimeConfigJson(configJson)
        return entity.copy(id = id)
    }

    suspend fun restoreCheckpoint(checkpoint: ConfigCheckpointEntity) {
        dao.clearActiveCheckpoints()
        dao.markCheckpointActive(checkpoint.id)
        preferences.setRuntimeConfigJson(checkpoint.configJson)
    }

    suspend fun getActiveCheckpoint(): ConfigCheckpointEntity? = dao.getActiveConfigCheckpoint()

    suspend fun deleteAllPersonalData() {
        dao.clearCart()
        dao.clearOrders()
        dao.clearReviews()
        dao.clearSupplierProfile()
        dao.clearDeliveryPartners()
        dao.clearInquiries()
        dao.clearWalletLedger()
        dao.clearUpdateHistory()
        dao.clearMediaAssets()
        dao.clearResellProducts()
        dao.clearResellOrders()
        dao.resetProductActivity()
        dao.resetFollowedShops()
        preferences.clearAllPersonalAccountData()
    }
}
