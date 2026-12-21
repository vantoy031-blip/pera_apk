package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "para_ui_prefs")

enum class ThemeMode(val labelBn: String) {
    SYSTEM("সিস্টেম"),
    LIGHT("লাইট"),
    DARK("ডার্ক")
}

enum class CurrencyStyle(val symbol: String, val labelBn: String) {
    TAKA_SYMBOL("৳", "৳ (টাকা)"),
    BDT_CODE("BDT ", "BDT (কোড)")
}

enum class DateFormatStyle(val pattern: String, val labelBn: String) {
    DD_MMM_YYYY("dd MMM yyyy", "21 Dec 2026"),
    DD_MM_YYYY("dd/MM/yyyy", "21/12/2026"),
    YYYY_MM_DD("yyyy-MM-dd", "2026-12-21")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val showIntroAnimation: Boolean = true,
    val soundEnabled: Boolean = true,
    val mascotAnimationEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val currencyStyle: CurrencyStyle = CurrencyStyle.TAKA_SYMBOL,
    val dateFormatStyle: DateFormatStyle = DateFormatStyle.DD_MMM_YYYY
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_INTRO = booleanPreferencesKey("show_intro")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MASCOT_ANIM = booleanPreferencesKey("mascot_anim")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val CURRENCY_STYLE = stringPreferencesKey("currency_style")
        val DATE_FORMAT = stringPreferencesKey("date_format")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "") }.getOrDefault(ThemeMode.LIGHT),
            showIntroAnimation = prefs[Keys.SHOW_INTRO] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            mascotAnimationEnabled = prefs[Keys.MASCOT_ANIM] ?: true,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: true,
            currencyStyle = runCatching { CurrencyStyle.valueOf(prefs[Keys.CURRENCY_STYLE] ?: "") }.getOrDefault(CurrencyStyle.TAKA_SYMBOL),
            dateFormatStyle = runCatching { DateFormatStyle.valueOf(prefs[Keys.DATE_FORMAT] ?: "") }.getOrDefault(DateFormatStyle.DD_MMM_YYYY)
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setShowIntro(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_INTRO] = show }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMascotAnimation(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MASCOT_ANIM] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setCurrencyStyle(style: CurrencyStyle) {
        context.dataStore.edit { it[Keys.CURRENCY_STYLE] = style.name }
    }

    suspend fun setDateFormatStyle(style: DateFormatStyle) {
        context.dataStore.edit { it[Keys.DATE_FORMAT] = style.name }
    }
}
