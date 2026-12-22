package com.frafio.myfinance.core.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.User
import com.frafio.myfinance.testing.data.testUser
import com.frafio.myfinance.testing.util.InMemoryDataStore
import com.frafio.myfinance.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class UserPreferencesRepositoryTest {

    // The impl launches stateIn(Eagerly) on Dispatchers.Main in its constructor.
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val testScope = TestScope(UnconfinedTestDispatcher())

    private lateinit var dataStore: InMemoryDataStore<Preferences>
    private lateinit var subject: UserPreferencesRepositoryImpl

    @Before
    fun setup() {
        dataStore = InMemoryDataStore(emptyPreferences())
        subject = UserPreferencesRepositoryImpl(dataStore)
    }

    @Test
    fun emptyStore_yieldsDefaults() = testScope.runTest {
        val data = subject.userPreferencesFlow.first()

        assertThat(data.dynamicColor).isTrue()
        assertThat(data.currencyCode).isEqualTo("EUR")
        assertThat(data.monthlyBudget).isEqualTo(0.0)
        assertThat(data.labels).isEmpty()
        assertThat(data.user).isNull()
        assertThat(data.proPicChoice).isNull()
        assertThat(data.lastExpensesSync).isEqualTo(0L)
        assertThat(data.lastIncomesSync).isEqualTo(0L)
        assertThat(data.lastExpensesAppSync).isEqualTo(0L)
        assertThat(data.lastIncomesAppSync).isEqualTo(0L)
    }

    @Test
    fun initialValue_matchesTheDefaultsSynchronously() {
        // Seven ViewModels read .value at construction as their own stateIn initial value.
        val initial = subject.userPreferencesFlow.value

        assertThat(initial.dynamicColor).isTrue()
        assertThat(initial.currencyCode).isEqualTo("EUR")
        assertThat(initial.monthlyBudget).isEqualTo(0.0)
        assertThat(initial.user).isNull()
    }

    @Test
    fun updateCurrencyCode_roundTrips() = testScope.runTest {
        subject.updateCurrencyCode("USD")
        assertThat(subject.userPreferencesFlow.first().currencyCode).isEqualTo("USD")
    }

    @Test
    fun updateDynamicColor_roundTrips() = testScope.runTest {
        subject.updateDynamicColor(false)
        assertThat(subject.userPreferencesFlow.first().dynamicColor).isFalse()
    }

    @Test
    fun updateProPicChoice_roundTrips() = testScope.runTest {
        subject.updateProPicChoice("avatar_3")
        assertThat(subject.userPreferencesFlow.first().proPicChoice).isEqualTo("avatar_3")
    }

    @Test
    fun updateMonthlyBudget_roundTripsThroughFloatPrecision() = testScope.runTest {
        subject.updateMonthlyBudget(1234.56)
        // Stored via floatPreferencesKey, so the Double comes back with Float precision.
        assertThat(subject.userPreferencesFlow.first().monthlyBudget).isWithin(0.01).of(1234.56)
    }

    @Test
    fun updateLabels_returnsThemSortedCaseSensitively() = testScope.runTest {
        subject.updateLabels(listOf("zeta", "alpha", "Mid"), emptyMap())
        assertThat(subject.userPreferencesFlow.first().labels)
            .containsExactly("Mid", "alpha", "zeta").inOrder()
    }

    @Test
    fun updateLabels_collapsesDuplicates() = testScope.runTest {
        subject.updateLabels(listOf("a", "a", "b"), emptyMap())
        assertThat(subject.userPreferencesFlow.first().labels).containsExactly("a", "b").inOrder()
    }

    @Test
    fun updateLabels_roundTripsTheIcons_andReplacesThem() = testScope.runTest {
        val icons = mapOf("a" to CustomIcon.Symbol("flight", 0xe539), "b" to CustomIcon.Emoji("💍"))

        subject.updateLabels(listOf("a", "b"), icons)
        assertThat(subject.userPreferencesFlow.first().labelIcons).isEqualTo(icons)

        subject.updateLabels(listOf("a", "b"), icons - "a")
        assertThat(subject.userPreferencesFlow.first().labelIcons).isEqualTo(icons - "a")
    }

    @Test
    fun updateUser_roundTripsEveryField() = testScope.runTest {
        val user = testUser(
            email = "ada@example.com",
            fullName = "Ada",
            photoUrl = "https://example.com/p.png",
            provider = User.GOOGLE_PROVIDER,
            providers = listOf("google.com", "password"),
            hasPassword = true,
            isGoogleLinked = true,
        ).copy(localPhotoPath = "/tmp/p.png")

        subject.updateUser(user)

        assertThat(subject.userPreferencesFlow.first().user).isEqualTo(user)
    }

    @Test
    fun updateUser_preservesNullFields() = testScope.runTest {
        val sparse = User(email = "ada@example.com")

        subject.updateUser(sparse)

        // A user with no creation date must not come back as 00/00/0000.
        assertThat(subject.userPreferencesFlow.first().user).isEqualTo(sparse)
    }

    @Test
    fun clearUserData_removesOnlyTheUser() = testScope.runTest {
        subject.updateUser(testUser())
        subject.updateLabels(listOf("keep"), emptyMap())
        subject.updateCurrencyCode("GBP")
        subject.updateMonthlyBudget(500.0)
        subject.updateProPicChoice("avatar_1")
        subject.updateLastExpensesSync(42L)

        subject.clearUserData()

        val data = subject.userPreferencesFlow.first()
        assertThat(data.user).isNull()
        assertThat(data.labels).containsExactly("keep")
        assertThat(data.currencyCode).isEqualTo("GBP")
        assertThat(data.monthlyBudget).isWithin(0.01).of(500.0)
        assertThat(data.proPicChoice).isEqualTo("avatar_1")
        assertThat(data.lastExpensesSync).isEqualTo(42L)
    }

    @Test
    fun clearProPicChoice_removesOnlyTheChoice() = testScope.runTest {
        subject.updateUser(testUser())
        subject.updateProPicChoice("avatar_1")

        subject.clearProPicChoice()

        val data = subject.userPreferencesFlow.first()
        assertThat(data.proPicChoice).isNull()
        assertThat(data.user).isNotNull()
    }

    @Test
    fun syncTimestamps_roundTripIndependently() = testScope.runTest {
        subject.updateLastExpensesSync(1L)
        subject.updateLastIncomesSync(2L)
        subject.updateLastExpensesAppSync(3L)
        subject.updateLastIncomesAppSync(4L)

        val data = subject.userPreferencesFlow.first()
        assertThat(data.lastExpensesSync).isEqualTo(1L)
        assertThat(data.lastIncomesSync).isEqualTo(2L)
        assertThat(data.lastExpensesAppSync).isEqualTo(3L)
        assertThat(data.lastIncomesAppSync).isEqualTo(4L)
    }

    @Test
    fun resetSyncTimestamps_zeroesAllFour() = testScope.runTest {
        subject.updateLastExpensesSync(1L)
        subject.updateLastIncomesSync(2L)
        subject.updateLastExpensesAppSync(3L)
        subject.updateLastIncomesAppSync(4L)

        subject.resetSyncTimestamps()

        val data = subject.userPreferencesFlow.first()
        assertThat(data.lastExpensesSync).isEqualTo(0L)
        assertThat(data.lastIncomesSync).isEqualTo(0L)
        assertThat(data.lastExpensesAppSync).isEqualTo(0L)
        assertThat(data.lastIncomesAppSync).isEqualTo(0L)
    }

    @Test
    fun updates_areVisibleOnTheStateFlowValue() = testScope.runTest {
        subject.updateCurrencyCode("JPY")
        assertThat(subject.userPreferencesFlow.value.currencyCode).isEqualTo("JPY")
    }
}
