package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.update.AppUpdateVerifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "subhom_bazaar_prefs")

data class UserSettingsState(
    val languageCode: String = "bn",
    val userName: String = "Mahadeb Biswas",
    val userPhone: String = "9073858424",
    val userEmail: String = "Biswasmhadeb701@gmail.com",
    val userAvatarUri: String? = null,
    val savedDeliveryAddress: String = "Salt Lake Sector V, Kolkata, West Bengal 700091",
    val isLoggedIn: Boolean = true,
    val walletBalanceInr: Double = 0.0,
    val creditsBalanceInr: Double = 150.0,
    val businessName: String = "Mahadeb Rajlakshi Biswas Subhom",
    val businessPhone: String = "9073858424",
    val businessEmail: String = "Biswasmhadeb701@gmail.com",
    val businessWebsite: String = "mahadebrajlakshibiswassubhom.com",
    val businessLogoUri: String? = null,
    val logoShape: String = "CIRCLE", // CIRCLE, ROUNDED, BADGE
    val launcherPreset: String = "DEFAULT", // DEFAULT, CLASSIC, FESTIVE, ROYAL
    val codEnabled: Boolean = true,
    val onlinePaymentEnabled: Boolean = true,
    val defaultDropshipMargin: Double = 0.0,
    val upiSoundEnabled: Boolean = true,
    val codSoundEnabled: Boolean = true,
    val orderConfirmNotif: Boolean = true,
    val dispatchNotif: Boolean = true,
    val discountNotif: Boolean = true,
    val liveSaleNotif: Boolean = true,
    val liveVideoNotif: Boolean = true,
    val youtubeNotif: Boolean = true,
    val facebookNotif: Boolean = true,
    val instagramNotif: Boolean = true,
    val telegramXNotif: Boolean = false,
    val soundTone: String = "CHIME", // CHIME, BELL, CLASSIC
    val bankHolderName: String = "Mahadeb Rajlakshi Biswas Subhom",
    val bankAccountLast4: String = "",
    val bankIfsc: String = "SBIN0001234",
    val savedUpiId: String = "9073858424@upi",
    val updateFeedUrl: String = AppUpdateVerifier.DEFAULT_VERSION_JSON_URL,
    val autoCheckUpdates: Boolean = true,
    val facebookUrl: String = "",
    val instagramUrl: String = "",
    val whatsappUrl: String = "",
    val xTwitterUrl: String = "",
    val youtubeUrl: String = "",
    val telegramUrl: String = "",
    val accountDeleted: Boolean = false,
    val mediaCameraEnabled: Boolean = true,
    val mediaGalleryEnabled: Boolean = true,
    val mediaFileManagerEnabled: Boolean = true,
    val mediaVideoRecordEnabled: Boolean = true,
    val mediaAudioRecordEnabled: Boolean = true,
    val permCameraRequested: Boolean = false,
    val permMicRequested: Boolean = false,
    val runtimeConfigJson: String = "",
    val adminPinHash: String = "",
    val autoHealEnabled: Boolean = true
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val LANG = stringPreferencesKey("language_code")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_PHONE = stringPreferencesKey("user_phone")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_AVATAR = stringPreferencesKey("user_avatar_uri")
        val SAVED_ADDRESS = stringPreferencesKey("saved_delivery_address")
        val LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val WALLET = doublePreferencesKey("wallet_balance")
        val CREDITS = doublePreferencesKey("credits_balance")
        val BIZ_NAME = stringPreferencesKey("biz_name")
        val BIZ_PHONE = stringPreferencesKey("biz_phone")
        val BIZ_EMAIL = stringPreferencesKey("biz_email")
        val BIZ_LOGO = stringPreferencesKey("biz_logo_uri")
        val LOGO_SHAPE = stringPreferencesKey("logo_shape")
        val LAUNCHER_PRESET = stringPreferencesKey("launcher_preset")
        val COD_ENABLED = booleanPreferencesKey("cod_enabled")
        val ONLINE_ENABLED = booleanPreferencesKey("online_payment_enabled")
        val DEFAULT_MARGIN = doublePreferencesKey("default_dropship_margin")
        val UPI_SOUND = booleanPreferencesKey("upi_sound_enabled")
        val COD_SOUND = booleanPreferencesKey("cod_sound_enabled")
        val ORDER_NOTIF = booleanPreferencesKey("order_confirm_notif")
        val DISPATCH_NOTIF = booleanPreferencesKey("dispatch_notif")
        val DISCOUNT_NOTIF = booleanPreferencesKey("discount_notif")
        val LIVE_SALE_NOTIF = booleanPreferencesKey("live_sale_notif")
        val LIVE_VIDEO_NOTIF = booleanPreferencesKey("live_video_notif")
        val YT_NOTIF = booleanPreferencesKey("youtube_notif")
        val FB_NOTIF = booleanPreferencesKey("facebook_notif")
        val IG_NOTIF = booleanPreferencesKey("instagram_notif")
        val TG_X_NOTIF = booleanPreferencesKey("telegram_x_notif")
        val SOUND_TONE = stringPreferencesKey("sound_tone")
        val BANK_HOLDER = stringPreferencesKey("bank_holder")
        val BANK_ACC = stringPreferencesKey("bank_acc_last4")
        val BANK_IFSC = stringPreferencesKey("bank_ifsc")
        val UPI_ID = stringPreferencesKey("saved_upi_id")
        val UPDATE_FEED_URL = stringPreferencesKey("update_feed_url")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val FACEBOOK_URL = stringPreferencesKey("social_facebook_url")
        val INSTAGRAM_URL = stringPreferencesKey("social_instagram_url")
        val WHATSAPP_URL = stringPreferencesKey("social_whatsapp_url")
        val X_TWITTER_URL = stringPreferencesKey("social_x_twitter_url")
        val YOUTUBE_URL = stringPreferencesKey("social_youtube_url")
        val TELEGRAM_URL = stringPreferencesKey("social_telegram_url")
        val ACCOUNT_DELETED = booleanPreferencesKey("account_deleted")
        val MEDIA_CAMERA = booleanPreferencesKey("media_camera_enabled")
        val MEDIA_GALLERY = booleanPreferencesKey("media_gallery_enabled")
        val MEDIA_FILE_MANAGER = booleanPreferencesKey("media_file_manager_enabled")
        val MEDIA_VIDEO_RECORD = booleanPreferencesKey("media_video_record_enabled")
        val MEDIA_AUDIO_RECORD = booleanPreferencesKey("media_audio_record_enabled")
        val PERM_CAM_REQUESTED = booleanPreferencesKey("perm_camera_requested")
        val PERM_MIC_REQUESTED = booleanPreferencesKey("perm_mic_requested")
        val RUNTIME_CONFIG_JSON = stringPreferencesKey("runtime_config_json")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val AUTO_HEAL_ENABLED = booleanPreferencesKey("auto_heal_enabled")
    }

    val settingsFlow: Flow<UserSettingsState> = context.dataStore.data.map { prefs ->
        UserSettingsState(
            languageCode = prefs[Keys.LANG] ?: "bn",
            userName = prefs[Keys.USER_NAME] ?: "Mahadeb Biswas",
            userPhone = prefs[Keys.USER_PHONE] ?: "9073858424",
            userEmail = prefs[Keys.USER_EMAIL] ?: "Biswasmhadeb701@gmail.com",
            userAvatarUri = prefs[Keys.USER_AVATAR],
            savedDeliveryAddress = prefs[Keys.SAVED_ADDRESS] ?: "Salt Lake Sector V, Kolkata, West Bengal 700091",
            isLoggedIn = prefs[Keys.LOGGED_IN] ?: true,
            walletBalanceInr = prefs[Keys.WALLET] ?: 0.0,
            creditsBalanceInr = prefs[Keys.CREDITS] ?: 150.0,
            businessName = prefs[Keys.BIZ_NAME] ?: "Mahadeb Rajlakshi Biswas Subhom",
            businessPhone = prefs[Keys.BIZ_PHONE] ?: "9073858424",
            businessEmail = prefs[Keys.BIZ_EMAIL] ?: "Biswasmhadeb701@gmail.com",
            businessLogoUri = prefs[Keys.BIZ_LOGO],
            logoShape = prefs[Keys.LOGO_SHAPE] ?: "CIRCLE",
            launcherPreset = prefs[Keys.LAUNCHER_PRESET] ?: "DEFAULT",
            codEnabled = prefs[Keys.COD_ENABLED] ?: true,
            onlinePaymentEnabled = prefs[Keys.ONLINE_ENABLED] ?: true,
            defaultDropshipMargin = prefs[Keys.DEFAULT_MARGIN] ?: 0.0,
            upiSoundEnabled = prefs[Keys.UPI_SOUND] ?: true,
            codSoundEnabled = prefs[Keys.COD_SOUND] ?: true,
            orderConfirmNotif = prefs[Keys.ORDER_NOTIF] ?: true,
            dispatchNotif = prefs[Keys.DISPATCH_NOTIF] ?: true,
            discountNotif = prefs[Keys.DISCOUNT_NOTIF] ?: true,
            liveSaleNotif = prefs[Keys.LIVE_SALE_NOTIF] ?: true,
            liveVideoNotif = prefs[Keys.LIVE_VIDEO_NOTIF] ?: true,
            youtubeNotif = prefs[Keys.YT_NOTIF] ?: true,
            facebookNotif = prefs[Keys.FB_NOTIF] ?: true,
            instagramNotif = prefs[Keys.IG_NOTIF] ?: true,
            telegramXNotif = prefs[Keys.TG_X_NOTIF] ?: false,
            soundTone = prefs[Keys.SOUND_TONE] ?: "CHIME",
            bankHolderName = prefs[Keys.BANK_HOLDER] ?: "Mahadeb Rajlakshi Biswas Subhom",
            bankAccountLast4 = prefs[Keys.BANK_ACC] ?: "",
            bankIfsc = prefs[Keys.BANK_IFSC] ?: "SBIN0001234",
            savedUpiId = prefs[Keys.UPI_ID] ?: "9073858424@upi",
            updateFeedUrl = prefs[Keys.UPDATE_FEED_URL] ?: AppUpdateVerifier.DEFAULT_VERSION_JSON_URL,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            facebookUrl = prefs[Keys.FACEBOOK_URL] ?: "",
            instagramUrl = prefs[Keys.INSTAGRAM_URL] ?: "",
            whatsappUrl = prefs[Keys.WHATSAPP_URL] ?: "",
            xTwitterUrl = prefs[Keys.X_TWITTER_URL] ?: "",
            youtubeUrl = prefs[Keys.YOUTUBE_URL] ?: "",
            telegramUrl = prefs[Keys.TELEGRAM_URL] ?: "",
            accountDeleted = prefs[Keys.ACCOUNT_DELETED] ?: false,
            mediaCameraEnabled = prefs[Keys.MEDIA_CAMERA] ?: true,
            mediaGalleryEnabled = prefs[Keys.MEDIA_GALLERY] ?: true,
            mediaFileManagerEnabled = prefs[Keys.MEDIA_FILE_MANAGER] ?: true,
            mediaVideoRecordEnabled = prefs[Keys.MEDIA_VIDEO_RECORD] ?: true,
            mediaAudioRecordEnabled = prefs[Keys.MEDIA_AUDIO_RECORD] ?: true,
            permCameraRequested = prefs[Keys.PERM_CAM_REQUESTED] ?: false,
            permMicRequested = prefs[Keys.PERM_MIC_REQUESTED] ?: false,
            runtimeConfigJson = prefs[Keys.RUNTIME_CONFIG_JSON] ?: "",
            adminPinHash = prefs[Keys.ADMIN_PIN_HASH] ?: "",
            autoHealEnabled = prefs[Keys.AUTO_HEAL_ENABLED] ?: true
        )
    }

    suspend fun setLanguage(code: String) = context.dataStore.edit { it[Keys.LANG] = code }
    suspend fun setLoggedIn(loggedIn: Boolean) = context.dataStore.edit {
        it[Keys.LOGGED_IN] = loggedIn
        if (loggedIn) {
            it[Keys.ACCOUNT_DELETED] = false
        }
    }
    suspend fun setUserAvatar(uri: String?) = context.dataStore.edit {
        if (uri == null) it.remove(Keys.USER_AVATAR) else it[Keys.USER_AVATAR] = uri
    }
    suspend fun updateProfile(name: String, phone: String, email: String) = context.dataStore.edit {
        it[Keys.USER_NAME] = name
        it[Keys.USER_PHONE] = phone
        it[Keys.USER_EMAIL] = email
    }
    suspend fun saveDeliveryAddress(address: String) = context.dataStore.edit {
        it[Keys.SAVED_ADDRESS] = address
    }
    suspend fun registerAccount(name: String, phone: String, email: String, address: String) = context.dataStore.edit {
        it[Keys.USER_NAME] = name
        it[Keys.USER_PHONE] = phone
        it[Keys.USER_EMAIL] = email
        if (address.isNotBlank()) it[Keys.SAVED_ADDRESS] = address
        it[Keys.LOGGED_IN] = true
        it[Keys.ACCOUNT_DELETED] = false
    }
    suspend fun updateBusinessContact(name: String, phone: String, email: String) = context.dataStore.edit {
        it[Keys.BIZ_NAME] = name
        it[Keys.BIZ_PHONE] = phone
        it[Keys.BIZ_EMAIL] = email
    }
    suspend fun setBusinessLogo(uri: String?, shape: String) = context.dataStore.edit {
        if (uri == null) it.remove(Keys.BIZ_LOGO) else it[Keys.BIZ_LOGO] = uri
        it[Keys.LOGO_SHAPE] = shape
    }
    suspend fun setLauncherPreset(preset: String) = context.dataStore.edit { it[Keys.LAUNCHER_PRESET] = preset }
    suspend fun setPaymentToggles(cod: Boolean, online: Boolean) = context.dataStore.edit {
        it[Keys.COD_ENABLED] = cod
        it[Keys.ONLINE_ENABLED] = online
    }
    suspend fun updateBankUpi(holder: String, accLast4: String, ifsc: String, upiId: String) = context.dataStore.edit {
        it[Keys.BANK_HOLDER] = holder
        it[Keys.BANK_ACC] = accLast4
        it[Keys.BANK_IFSC] = ifsc
        it[Keys.UPI_ID] = upiId
    }
    suspend fun updateNotificationSetting(keyName: String, value: Boolean) = context.dataStore.edit { prefs ->
        when (keyName) {
            "upi_sound" -> prefs[Keys.UPI_SOUND] = value
            "cod_sound" -> prefs[Keys.COD_SOUND] = value
            "order_confirm" -> prefs[Keys.ORDER_NOTIF] = value
            "dispatch" -> prefs[Keys.DISPATCH_NOTIF] = value
            "discount" -> prefs[Keys.DISCOUNT_NOTIF] = value
            "live_sale" -> prefs[Keys.LIVE_SALE_NOTIF] = value
            "live_video" -> prefs[Keys.LIVE_VIDEO_NOTIF] = value
            "youtube" -> prefs[Keys.YT_NOTIF] = value
            "facebook" -> prefs[Keys.FB_NOTIF] = value
            "instagram" -> prefs[Keys.IG_NOTIF] = value
            "telegram_x" -> prefs[Keys.TG_X_NOTIF] = value
        }
    }
    suspend fun setSoundTone(tone: String) = context.dataStore.edit { it[Keys.SOUND_TONE] = tone }
    suspend fun addWalletCredit(amount: Double) = context.dataStore.edit {
        it[Keys.WALLET] = (it[Keys.WALLET] ?: 0.0) + amount
    }
    suspend fun withdrawWalletBalance(amount: Double): Boolean {
        if (amount <= 0.0) return false
        var succeeded = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.WALLET] ?: 0.0
            if (current + 0.001 >= amount) {
                prefs[Keys.WALLET] = (current - amount).coerceAtLeast(0.0)
                succeeded = true
            }
        }
        return succeeded
    }
    suspend fun setUpdateFeedUrl(url: String) = context.dataStore.edit {
        it[Keys.UPDATE_FEED_URL] = url.trim().ifEmpty { AppUpdateVerifier.DEFAULT_VERSION_JSON_URL }
    }
    suspend fun setAutoCheckUpdates(enabled: Boolean) = context.dataStore.edit {
        it[Keys.AUTO_CHECK_UPDATES] = enabled
    }
    suspend fun updateSocialPlatformLinks(
        facebook: String,
        instagram: String,
        whatsapp: String,
        xTwitter: String,
        youtube: String,
        telegram: String
    ) = context.dataStore.edit {
        it[Keys.FACEBOOK_URL] = facebook.trim()
        it[Keys.INSTAGRAM_URL] = instagram.trim()
        it[Keys.WHATSAPP_URL] = whatsapp.trim()
        it[Keys.X_TWITTER_URL] = xTwitter.trim()
        it[Keys.YOUTUBE_URL] = youtube.trim()
        it[Keys.TELEGRAM_URL] = telegram.trim()
    }

    suspend fun updateMediaOptionToggle(keyName: String, enabled: Boolean) = context.dataStore.edit { prefs ->
        when (keyName) {
            "camera" -> prefs[Keys.MEDIA_CAMERA] = enabled
            "gallery" -> prefs[Keys.MEDIA_GALLERY] = enabled
            "file_manager" -> prefs[Keys.MEDIA_FILE_MANAGER] = enabled
            "video_record" -> prefs[Keys.MEDIA_VIDEO_RECORD] = enabled
            "audio_record" -> prefs[Keys.MEDIA_AUDIO_RECORD] = enabled
        }
    }

    suspend fun markPermissionRequested(camera: Boolean = false, mic: Boolean = false) = context.dataStore.edit { prefs ->
        if (camera) prefs[Keys.PERM_CAM_REQUESTED] = true
        if (mic) prefs[Keys.PERM_MIC_REQUESTED] = true
    }

    suspend fun setRuntimeConfigJson(json: String) = context.dataStore.edit { prefs ->
        prefs[Keys.RUNTIME_CONFIG_JSON] = json
    }

    suspend fun setAdminPinHash(hash: String) = context.dataStore.edit { prefs ->
        prefs[Keys.ADMIN_PIN_HASH] = hash
    }

    suspend fun setAutoHealEnabled(enabled: Boolean) = context.dataStore.edit { prefs ->
        prefs[Keys.AUTO_HEAL_ENABLED] = enabled
    }

    suspend fun clearAllPersonalAccountData() = context.dataStore.edit {
        it[Keys.USER_NAME] = ""
        it[Keys.USER_PHONE] = ""
        it[Keys.USER_EMAIL] = ""
        it.remove(Keys.USER_AVATAR)
        it[Keys.SAVED_ADDRESS] = ""
        it[Keys.LOGGED_IN] = false
        it[Keys.ACCOUNT_DELETED] = true
        it[Keys.WALLET] = 0.0
        it[Keys.CREDITS] = 0.0
        it[Keys.BANK_HOLDER] = ""
        it[Keys.BANK_ACC] = ""
        it[Keys.BANK_IFSC] = ""
        it[Keys.UPI_ID] = ""
        it[Keys.FACEBOOK_URL] = ""
        it[Keys.INSTAGRAM_URL] = ""
        it[Keys.WHATSAPP_URL] = ""
        it[Keys.X_TWITTER_URL] = ""
        it[Keys.YOUTUBE_URL] = ""
        it[Keys.TELEGRAM_URL] = ""
        it.remove(Keys.RUNTIME_CONFIG_JSON)
        it.remove(Keys.ADMIN_PIN_HASH)
    }
}
