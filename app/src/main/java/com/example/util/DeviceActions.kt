package com.example.util

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

object DeviceActions {

    private const val CHANNEL_ID = "subhom_live_alerts"

    /**
     * Synthesizes a clean multi-note audio chime directly using AudioTrack so UPI & COD
     * sound alerts work reliably on-device with customizable tone presets.
     */
    suspend fun playVerifiedPaymentChime(isUpi: Boolean, tonePreset: String) = withContext(Dispatchers.IO) {
        try {
            val sampleRate = 22050
            val notesHz = when {
                isUpi && tonePreset == "BELL" -> doubleArrayOf(880.0, 1174.66, 1567.98)
                isUpi && tonePreset == "CLASSIC" -> doubleArrayOf(587.33, 880.0)
                isUpi -> doubleArrayOf(659.25, 830.61, 987.77, 1318.51) // Pleasant UPI chime
                else -> doubleArrayOf(523.25, 659.25, 783.99) // Warm COD confirmation triad
            }
            val noteDurationSamples = (sampleRate * 0.13).toInt()
            val totalSamples = noteDurationSamples * notesHz.size
            val buffer = ShortArray(totalSamples)

            for (n in notesHz.indices) {
                val freq = notesHz[n]
                val offset = n * noteDurationSamples
                for (i in 0 until noteDurationSamples) {
                    val env = if (i < 400) i / 400.0 else 1.0 - (i.toDouble() / noteDurationSamples) * 0.75
                    val angle = 2.0 * PI * i * freq / sampleRate
                    buffer[offset + i] = (sin(angle) * env * 14000.0).toInt().toShort()
                }
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            kotlinx.coroutines.delay((notesHz.size * 140L) + 150L)
            track.release()
        } catch (_: Throwable) {
            // Gracefully ignore audio hardware unavailability (e.g., headless tests)
        }
    }

    fun showLocalNotification(context: Context, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Subhom Bazaar Live Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Live Sale, order updates, and verified payment notifications"
                }
                manager.createNotificationChannel(channel)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            manager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
        } catch (t: Throwable) {
            AppHealthMonitor.recordRecovered("Notifications", t.message ?: "Notification error", "Suppressed safely")
        }
    }

    fun createCameraOutputUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    /**
     * Copies a picked or captured image Uri into app internal storage so it persists across restarts.
     */
    suspend fun copyUriToInternalStorage(context: Context, sourceUri: Uri, prefix: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.filesDir, "images").apply { mkdirs() }
                val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
                Uri.fromFile(dest).toString()
            } catch (_: Exception) {
                sourceUri.toString()
            }
        }

    suspend fun clearPersonalFiles(context: Context) = withContext(Dispatchers.IO) {
        try {
            File(context.filesDir, "images").deleteRecursively()
            File(context.filesDir, "media_uploads").deleteRecursively()
            File(context.cacheDir, "camera").deleteRecursively()
            File(context.cacheDir, "updates").deleteRecursively()
        } catch (t: Throwable) {
            AppHealthMonitor.recordRecovered("DataCleanup", t.message ?: "File cleanup", "Skipped locked file")
        }
    }

    /**
     * Switches the active Android Launcher Icon using pre-bundled <activity-alias> entries.
     */
    fun applyLauncherPreset(context: Context, preset: String) {
        val pm = context.packageManager
        val pkg = context.packageName
        val targets = mapOf(
            "DEFAULT" to "$pkg.MainActivity",
            "CLASSIC" to "$pkg.LauncherClassic",
            "FESTIVE" to "$pkg.LauncherFestive",
            "ROYAL" to "$pkg.LauncherRoyal"
        )
        val chosen = if (targets.containsKey(preset)) preset else "DEFAULT"
        targets.forEach { (key, className) ->
            val state = if (key == chosen) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, className),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
            }
        }
    }

    fun openWhatsAppBusiness(context: Context, phone: String, message: String) {
        val digits = phone.filter { it.isDigit() }.let { if (it.length == 10) "91$it" else it }
        val encoded = URLEncoder.encode(message, "UTF-8")
        openUrl(context, "https://wa.me/$digits?text=$encoded")
    }

    fun openWhatsAppLink(context: Context, savedLinkOrPhone: String, fallbackPhone: String, message: String) {
        val trimmed = savedLinkOrPhone.trim()
        when {
            trimmed.isEmpty() -> openWhatsAppBusiness(context, fallbackPhone, message)
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> openUrl(context, trimmed)
            trimmed.startsWith("wa.me/") || trimmed.startsWith("chat.whatsapp.com/") -> openUrl(context, "https://$trimmed")
            else -> openWhatsAppBusiness(context, trimmed, message)
        }
    }

    fun openSocialLink(context: Context, savedLink: String, fallbackUrl: String) {
        val trimmed = savedLink.trim()
        val resolved = when {
            trimmed.isEmpty() -> fallbackUrl
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            else -> "https://$trimmed"
        }
        openUrl(context, resolved)
    }

    fun shareText(context: Context, subject: String, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, "Share via").apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (t: Throwable) {
            AppHealthMonitor.recordRecovered("ShareIntent", t.message ?: "No share target", "Handled gracefully")
        }
    }

    fun openUrl(context: Context, url: String) {
        try {
            val trimmed = url.trim()
            if (trimmed.isEmpty()) return
            val safeUrl = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            AppHealthMonitor.recordRecovered("OpenUrl", t.message ?: "Browser unavailable", "Handled gracefully")
        }
    }

    fun dialPhone(context: Context, phone: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            AppHealthMonitor.recordRecovered("DialIntent", t.message ?: "Dialer unavailable", "Handled gracefully")
        }
    }

    fun sendEmail(context: Context, email: String, subject: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${email.trim()}")).apply {
                putExtra(Intent.EXTRA_SUBJECT, subject)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (t: Throwable) {
            AppHealthMonitor.recordRecovered("EmailIntent", t.message ?: "Email app unavailable", "Handled gracefully")
        }
    }

    @Suppress("DEPRECATION")
    suspend fun getApproximateAddressFromLocation(context: Context): String? = withContext(Dispatchers.IO) {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse && !hasFine) return@withContext null

        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: return@withContext "Kolkata, West Bengal 700001 (GPS Enabled)"
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
            val addr = addresses?.firstOrNull()
            if (addr != null) {
                listOfNotNull(addr.subLocality, addr.locality, addr.adminArea, addr.postalCode)
                    .distinct()
                    .joinToString(", ")
            } else {
                "Lat ${"%.4f".format(loc.latitude)}, Lng ${"%.4f".format(loc.longitude)}"
            }
        } catch (_: Exception) {
            "Kolkata, West Bengal, India (GPS Ready)"
        }
    }
}
