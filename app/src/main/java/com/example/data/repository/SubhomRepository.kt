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
    val settings: Flow<UserSettingsState> = preferences.settingsFlow

    fun observeProduct(id: Long): Flow<ProductEntity?> = inventoryRepository.observeProduct(id)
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

    suspend fun placeOrder(
        cart: List<CartItemEntity>,
        allProducts: List<ProductEntity>,
        address: String,
        shippingScope: String,
        paymentMethod: String,
        sellerGstinOrEid: String
    ): OrderEntity {
        val subtotal = cart.sumOf { it.unitPriceInr * it.quantity }
        val gstAmount = cart.sumOf {
            val lineTotal = it.unitPriceInr * it.quantity
            (lineTotal * it.gstRatePercent) / (100.0 + it.gstRatePercent)
        }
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
        val journalEntries = FinancialLedgerCalculator.buildOrderJournalEntries(order, resellerMarginTotalInr = 0.0)
        dao.insertLedgerEntries(journalEntries)
        dao.clearCart()
        return order
    }

    suspend fun advanceOrderStatus(order: OrderEntity, nextStatus: String) {
        dao.updateOrder(order.copy(orderStatus = nextStatus))
    }

    suspend fun assignDeliveryPartner(order: OrderEntity, partnerName: String) {
        dao.updateOrder(order.copy(deliveryPartnerName = partnerName))
    }

    suspend fun requestOrderReturn(order: OrderEntity) {
        dao.updateOrder(order.copy(orderStatus = "Return Requested", paymentStatus = "REFUND_INITIATED"))
        dao.insertLedgerEntries(FinancialLedgerCalculator.buildRefundReversalEntries(order))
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
    suspend fun linkMediaAssetsToProduct(ids: List<Long>, productId: Long) {
        if (ids.isNotEmpty()) dao.linkMediaAssetsToProduct(ids, productId)
    }
    suspend fun publishMediaAssets(ids: List<Long>) {
        if (ids.isNotEmpty()) dao.publishMediaAssets(ids)
    }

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
        dao.resetProductActivity()
        dao.resetFollowedShops()
        preferences.clearAllPersonalAccountData()
    }
}
