package com.example

import com.example.data.local.OrderEntity
import com.example.data.repository.FinancialLedgerCalculator
import com.example.update.AppUpdateVerifier
import com.example.update.RemoteVersionInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateAndLedgerUnitTest {

    @Test
    fun `evaluateUpdate handles upToDate optional and mandatory updates`() {
        val optionalRemote = RemoteVersionInfo(
            versionCode = 2,
            versionName = "1.0.1",
            apkUrl = "https://example.com/v2.apk",
            minSupportedVersionCode = 1,
            forceUpdate = false
        )
        val same = AppUpdateVerifier.evaluateUpdate(optionalRemote, currentVersionCode = 2)
        assertFalse(same.isUpdateAvailable)
        assertFalse(same.isMandatory)

        val optional = AppUpdateVerifier.evaluateUpdate(optionalRemote, currentVersionCode = 1)
        assertTrue(optional.isUpdateAvailable)
        assertFalse(optional.isMandatory)

        val minUnsupported = optionalRemote.copy(versionCode = 4, minSupportedVersionCode = 3)
        val mandatory = AppUpdateVerifier.evaluateUpdate(minUnsupported, currentVersionCode = 2)
        assertTrue(mandatory.isUpdateAvailable)
        assertTrue(mandatory.isMandatory)
    }

    @Test
    fun `computeSha256 produces deterministic 64-char hex digest`() {
        val tmp = File.createTempFile("apk_sha_test", ".bin")
        try {
            tmp.writeText("SubhomBazaar-APK-Test-Payload")
            val digest1 = AppUpdateVerifier.computeSha256(tmp)
            val digest2 = AppUpdateVerifier.computeSha256(tmp)
            assertEquals(64, digest1.length)
            assertEquals(digest1, digest2)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `double-entry ledger balances order tax split refund and csv export`() {
        val order = OrderEntity(
            orderNumber = "MRBS-900101",
            itemsSummary = "1x Royal Jamdani Silk Saree",
            subtotalInr = 2199.0,
            gstAmountInr = 104.71,
            totalAmountInr = 2199.0,
            paymentMethod = "UPI",
            paymentStatus = "VERIFIED_PAID",
            orderStatus = "Confirmed",
            shippingAddress = "Salt Lake, Kolkata 700091",
            gstInvoiceNumber = "GST-90101"
        )
        val entries = FinancialLedgerCalculator.buildOrderJournalEntries(order, resellerMarginTotalInr = 400.0)
        assertTrue(FinancialLedgerCalculator.isBalanced(entries))
        assertEquals(2199.0, entries.filter { it.entryType == "DEBIT" }.sumOf { it.amountInr }, 0.01)
        assertEquals(2199.0, entries.filter { it.entryType == "CREDIT" }.sumOf { it.amountInr }, 0.01)

        val refunds = FinancialLedgerCalculator.buildRefundReversalEntries(order)
        assertTrue(FinancialLedgerCalculator.isBalanced(entries + refunds))

        val csv = FinancialLedgerCalculator.exportCsv(entries + refunds)
        assertTrue(csv.contains("MRBS-900101"))
        assertTrue(csv.contains("TAX_GST"))
        assertTrue(csv.contains("TAX_TCS_TDS"))
        assertTrue(csv.contains("REFUND_PAYABLE"))
    }

    @Test
    fun `health monitor records automatic recoveries and remains healthy`() {
        val before = com.example.util.AppHealthMonitor.snapshot.value.recoveredCount
        com.example.util.AppHealthMonitor.recordRecovered(
            source = "UnitTest",
            issue = "Transient IO error",
            recoveryAction = "Retried safely"
        )
        val after = com.example.util.AppHealthMonitor.snapshot.value
        assertTrue(after.isHealthy)
        assertEquals(before + 1, after.recoveredCount)
        assertTrue(after.lastStatusMessage.contains("Retried safely"))
    }

    @Test
    fun `delete account strings exist in supported locales`() {
        assertEquals("Delete Account & Data", com.example.l10n.AppStrings.get("en", "delete_account"))
        assertTrue(com.example.l10n.AppStrings.get("bn", "delete_account").isNotBlank())
        assertTrue(com.example.l10n.AppStrings.get("hi", "delete_account").isNotBlank())
        assertEquals("Share Product", com.example.l10n.AppStrings.get("en", "dropship_share"))
    }

    @Test
    fun `order ledger with zero margin creates no reseller wallet entry and stays balanced`() {
        val order = OrderEntity(
            orderNumber = "MRBS-900202",
            itemsSummary = "1x Handloom Saree",
            subtotalInr = 1799.0,
            gstAmountInr = 85.67,
            totalAmountInr = 1799.0,
            paymentMethod = "UPI",
            paymentStatus = "VERIFIED_PAID",
            orderStatus = "Confirmed",
            shippingAddress = "Kolkata",
            gstInvoiceNumber = "GST-90202"
        )
        val entries = FinancialLedgerCalculator.buildOrderJournalEntries(order, resellerMarginTotalInr = 0.0)
        assertTrue(FinancialLedgerCalculator.isBalanced(entries))
        assertFalse(entries.any { it.accountType == "RESELLER_WALLET" })
    }

    @Test
    fun `withdrawal ledger creates balanced debit and credit entries and withdraw label exists`() {
        assertEquals("Withdraw", com.example.l10n.AppStrings.get("en", "withdraw"))
        assertEquals("Withdraw", com.example.l10n.AppStrings.get("bn", "withdraw"))

        val entries = FinancialLedgerCalculator.buildWithdrawalEntries(
            amountInr = 500.0,
            destination = "9073858424@upi",
            referenceId = "WD-100001"
        )
        assertEquals(2, entries.size)
        assertTrue(FinancialLedgerCalculator.isBalanced(entries))
        assertEquals(500.0, entries.filter { it.entryType == "DEBIT" }.sumOf { it.amountInr }, 0.01)
        assertEquals(500.0, entries.filter { it.entryType == "CREDIT" }.sumOf { it.amountInr }, 0.01)
    }

    @Test
    fun `social media and video platforms label exists in supported locales`() {
        assertEquals(
            "Social Media & Video Platforms",
            com.example.l10n.AppStrings.get("en", "social_media_platforms")
        )
        assertTrue(com.example.l10n.AppStrings.get("bn", "social_media_platforms").isNotBlank())
        assertTrue(com.example.l10n.AppStrings.get("hi", "social_media_platforms").isNotBlank())
    }
}
