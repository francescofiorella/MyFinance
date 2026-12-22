package com.frafio.myfinance.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private object PreferencesKeys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val MONTHLY_BUDGET = floatPreferencesKey("monthly_budget")
        val CURRENCY_CODE = stringPreferencesKey("currencyCode")
        val LABELS = stringSetPreferencesKey("labels")
        // A JSON object of the encoded icons by label.
        val LABEL_ICONS = stringPreferencesKey("label_icons")
        val USER_FULL_NAME = stringPreferencesKey("user_full_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_PHOTO_URL = stringPreferencesKey("user_photo_url")
        val USER_LOCAL_PHOTO_PATH = stringPreferencesKey("user_local_photo_path")
        val USER_PROVIDER = intPreferencesKey("user_provider")
        val USER_PROVIDERS = stringSetPreferencesKey("user_providers")
        val USER_HAS_PASSWORD = booleanPreferencesKey("user_has_password")
        val USER_IS_GOOGLE_LINKED = booleanPreferencesKey("user_is_google_linked")
        val USER_CREATION_YEAR = intPreferencesKey("user_creation_year")
        val USER_CREATION_MONTH = intPreferencesKey("user_creation_month")
        val USER_CREATION_DAY = intPreferencesKey("user_creation_day")
        val LAST_EXPENSES_SYNC = longPreferencesKey("last_expenses_sync")
        val LAST_INCOMES_SYNC = longPreferencesKey("last_incomes_sync")
        val LAST_EXPENSES_APP_SYNC = longPreferencesKey("last_expenses_app_sync")
        val LAST_INCOMES_APP_SYNC = longPreferencesKey("last_incomes_app_sync")
        val PRO_PIC_CHOICE = stringPreferencesKey("pro_pic_choice")
    }

    override val userPreferencesFlow: StateFlow<UserPreferencesData> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val dynamicColor = preferences[PreferencesKeys.DYNAMIC_COLOR] ?: true
            val monthlyBudget = preferences[PreferencesKeys.MONTHLY_BUDGET]?.toDouble() ?: 0.0
            val currencyCode = preferences[PreferencesKeys.CURRENCY_CODE] ?: "EUR"
            val labels = preferences[PreferencesKeys.LABELS]?.toList()?.sorted() ?: emptyList()
            val labelIcons = preferences[PreferencesKeys.LABEL_ICONS]?.let(::decodeLabelIcons).orEmpty()
            val lastExpensesSync = preferences[PreferencesKeys.LAST_EXPENSES_SYNC] ?: 0L
            val lastIncomesSync = preferences[PreferencesKeys.LAST_INCOMES_SYNC] ?: 0L
            val lastExpensesAppSync = preferences[PreferencesKeys.LAST_EXPENSES_APP_SYNC] ?: 0L
            val lastIncomesAppSync = preferences[PreferencesKeys.LAST_INCOMES_APP_SYNC] ?: 0L
            val proPicChoice = preferences[PreferencesKeys.PRO_PIC_CHOICE]

            val email = preferences[PreferencesKeys.USER_EMAIL]
            val user = if (email != null) {
                User(
                    fullName = preferences[PreferencesKeys.USER_FULL_NAME],
                    email = email,
                    photoUrl = preferences[PreferencesKeys.USER_PHOTO_URL],
                    localPhotoPath = preferences[PreferencesKeys.USER_LOCAL_PHOTO_PATH],
                    provider = preferences[PreferencesKeys.USER_PROVIDER],
                    providers = preferences[PreferencesKeys.USER_PROVIDERS]?.toList() ?: emptyList(),
                    hasPassword = preferences[PreferencesKeys.USER_HAS_PASSWORD] ?: false,
                    isGoogleLinked = preferences[PreferencesKeys.USER_IS_GOOGLE_LINKED] ?: false,
                    creationYear = preferences[PreferencesKeys.USER_CREATION_YEAR],
                    creationMonth = preferences[PreferencesKeys.USER_CREATION_MONTH],
                    creationDay = preferences[PreferencesKeys.USER_CREATION_DAY]
                )
            } else null

            UserPreferencesData(
                dynamicColor,
                monthlyBudget,
                currencyCode,
                labels,
                user,
                lastExpensesSync,
                lastIncomesSync,
                lastExpensesAppSync,
                lastIncomesAppSync,
                proPicChoice,
                labelIcons
            )
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferencesData(
                dynamicColor = true,
                monthlyBudget = 0.0,
                currencyCode = "EUR",
                labels = emptyList(),
                user = null,
                proPicChoice = null
            )
        )

    override suspend fun updateProPicChoice(choice: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.PRO_PIC_CHOICE] = choice
        }
    }

    override suspend fun clearProPicChoice() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.PRO_PIC_CHOICE)
        }
    }

    override suspend fun updateDynamicColor(activate: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DYNAMIC_COLOR] = activate
        }
    }

    override suspend fun updateMonthlyBudget(budget: Double) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MONTHLY_BUDGET] = budget.toFloat()
        }
    }

    override suspend fun updateCurrencyCode(currencyCode: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.CURRENCY_CODE] = currencyCode
        }
    }

    override suspend fun updateLabels(labels: List<String>, icons: Map<String, CustomIcon>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LABELS] = labels.toSet()
            preferences[PreferencesKeys.LABEL_ICONS] = Json.encodeToString(icons.mapValues { it.value.encoded })
        }
    }

    private fun decodeLabelIcons(json: String): Map<String, CustomIcon> = buildMap {
        Json.decodeFromString<Map<String, String>>(json).forEach { [label, encoded] ->
            CustomIcon.decode(encoded)?.let { put(label, it) }
        }
    }

    override suspend fun updateLastExpensesSync(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_EXPENSES_SYNC] = timestamp
        }
    }

    override suspend fun updateLastIncomesSync(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_INCOMES_SYNC] = timestamp
        }
    }

    override suspend fun updateLastExpensesAppSync(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_EXPENSES_APP_SYNC] = timestamp
        }
    }

    override suspend fun updateLastIncomesAppSync(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_INCOMES_APP_SYNC] = timestamp
        }
    }

    override suspend fun resetSyncTimestamps() {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_EXPENSES_SYNC] = 0L
            preferences[PreferencesKeys.LAST_INCOMES_SYNC] = 0L
            preferences[PreferencesKeys.LAST_EXPENSES_APP_SYNC] = 0L
            preferences[PreferencesKeys.LAST_INCOMES_APP_SYNC] = 0L
        }
    }

    override suspend fun updateUser(user: User) {
        dataStore.edit { preferences ->
            preferences.setOrRemove(PreferencesKeys.USER_FULL_NAME, user.fullName)
            preferences[PreferencesKeys.USER_EMAIL] = user.email
            preferences.setOrRemove(PreferencesKeys.USER_PHOTO_URL, user.photoUrl)
            preferences.setOrRemove(PreferencesKeys.USER_LOCAL_PHOTO_PATH, user.localPhotoPath)
            preferences.setOrRemove(PreferencesKeys.USER_PROVIDER, user.provider)
            preferences[PreferencesKeys.USER_PROVIDERS] = user.providers.toSet()
            preferences[PreferencesKeys.USER_HAS_PASSWORD] = user.hasPassword
            preferences[PreferencesKeys.USER_IS_GOOGLE_LINKED] = user.isGoogleLinked
            preferences.setOrRemove(PreferencesKeys.USER_CREATION_YEAR, user.creationYear)
            preferences.setOrRemove(PreferencesKeys.USER_CREATION_MONTH, user.creationMonth)
            preferences.setOrRemove(PreferencesKeys.USER_CREATION_DAY, user.creationDay)
        }
    }

    // Absent keys read back as null, so a null field must clear the key rather than store a placeholder.
    private fun <T> MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    override suspend fun clearUserData() {
        dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.USER_FULL_NAME)
            preferences.remove(PreferencesKeys.USER_EMAIL)
            preferences.remove(PreferencesKeys.USER_PHOTO_URL)
            preferences.remove(PreferencesKeys.USER_LOCAL_PHOTO_PATH)
            preferences.remove(PreferencesKeys.USER_PROVIDER)
            preferences.remove(PreferencesKeys.USER_PROVIDERS)
            preferences.remove(PreferencesKeys.USER_HAS_PASSWORD)
            preferences.remove(PreferencesKeys.USER_IS_GOOGLE_LINKED)
            preferences.remove(PreferencesKeys.USER_CREATION_YEAR)
            preferences.remove(PreferencesKeys.USER_CREATION_MONTH)
            preferences.remove(PreferencesKeys.USER_CREATION_DAY)
        }
    }
}
