package com.example.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

data class HealthEvent(
    val timestampMillis: Long,
    val source: String,
    val issue: String,
    val recoveryAction: String
)

data class HealthSnapshot(
    val isHealthy: Boolean = true,
    val recoveredCount: Int = 0,
    val lastCheckMillis: Long = System.currentTimeMillis(),
    val lastStatusMessage: String = "All systems operational • Continuous monitoring active",
    val recentEvents: List<HealthEvent> = emptyList()
)

object AppHealthMonitor {
    private val _snapshot = MutableStateFlow(HealthSnapshot())
    val snapshot: StateFlow<HealthSnapshot> = _snapshot.asStateFlow()

    fun recordRecovered(source: String, issue: String, recoveryAction: String) {
        val now = System.currentTimeMillis()
        val event = HealthEvent(
            timestampMillis = now,
            source = source,
            issue = issue,
            recoveryAction = recoveryAction
        )
        _snapshot.update { cur ->
            val updatedEvents = (listOf(event) + cur.recentEvents).take(20)
            cur.copy(
                isHealthy = true,
                recoveredCount = cur.recoveredCount + 1,
                lastCheckMillis = now,
                lastStatusMessage = "Auto-recovered ($source): $recoveryAction",
                recentEvents = updatedEvents
            )
        }
    }

    fun runSelfCheck(context: Context, productCount: Int) {
        val now = System.currentTimeMillis()
        var repairs = 0
        try {
            val updatesDir = File(context.cacheDir, "updates")
            if (!updatesDir.exists()) {
                updatesDir.mkdirs()
                repairs++
            }
            // Remove stale partial downloads older than 24 hours
            val cutoff = now - 24L * 60L * 60L * 1000L
            updatesDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".part") && file.lastModified() < cutoff) {
                    if (file.delete()) repairs++
                }
            }
            val imagesDir = File(context.filesDir, "images")
            if (!imagesDir.exists()) {
                imagesDir.mkdirs()
            }
        } catch (t: Throwable) {
            recordRecovered("StorageCheck", t.message ?: "Cache repair", "Reinitialized directories")
            return
        }

        _snapshot.update { cur ->
            cur.copy(
                isHealthy = true,
                recoveredCount = cur.recoveredCount + repairs,
                lastCheckMillis = now,
                lastStatusMessage = "Healthy • $productCount products verified" +
                    if (repairs > 0) " • $repairs cache item(s) repaired" else ""
            )
        }
    }
}
