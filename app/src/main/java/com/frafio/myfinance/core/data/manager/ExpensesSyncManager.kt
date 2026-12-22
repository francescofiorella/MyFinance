package com.frafio.myfinance.core.data.manager

import com.frafio.myfinance.core.data.dao.ExpenseDao
import androidx.room.withTransaction
import com.frafio.myfinance.core.data.enums.db.FinanceCode
import com.frafio.myfinance.core.data.enums.db.FirestoreEnums
import com.frafio.myfinance.core.data.model.CustomIcon
import com.frafio.myfinance.core.data.model.DeleteLabelResult
import com.frafio.myfinance.core.data.model.Expense
import com.frafio.myfinance.core.data.model.FinanceResult
import com.frafio.myfinance.core.data.remote.RemoteDataSource
import com.frafio.myfinance.core.data.remote.RemoteListener
import com.frafio.myfinance.core.data.repository.ExpensesLocalRepository
import com.frafio.myfinance.core.data.repository.UserPreferencesData
import com.frafio.myfinance.core.data.repository.UserPreferencesRepository
import com.frafio.myfinance.core.data.storage.MyFinanceDatabase
import com.frafio.myfinance.core.di.Dispatcher
import com.frafio.myfinance.core.di.MyFinanceDispatchers
import com.frafio.myfinance.core.utils.currentTimestampUTC
import com.frafio.myfinance.core.utils.dateToUTCTimestamp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpensesSyncManager @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val expensesLocalRepository: ExpensesLocalRepository,
    database: MyFinanceDatabase,
    expenseDao: ExpenseDao,
    remote: RemoteDataSource,
    @Dispatcher(MyFinanceDispatchers.IO) ioDispatcher: CoroutineDispatcher
) : BaseSyncManager<Expense>(userPreferencesRepository, database, Expense::class.java, remote, ioDispatcher) {

    override val collectionName: String = FirestoreEnums.FIELDS.PAYMENTS.value
    override val baseDao = expenseDao
    override val listUpdateSuccessCode = FinanceCode.EXPENSE_LIST_UPDATE_SUCCESS
    override val listUpdateFailureCode = FinanceCode.EXPENSE_LIST_UPDATE_FAILURE
    override val addSuccessCode = FinanceCode.EXPENSE_ADD_SUCCESS
    override val addFailureCode = FinanceCode.EXPENSE_ADD_FAILURE
    override val editSuccessCode = FinanceCode.EXPENSE_EDIT_SUCCESS
    override val editFailureCode = FinanceCode.EXPENSE_EDIT_FAILURE
    override val deleteSuccessCode = FinanceCode.EXPENSE_DELETE_SUCCESS
    override val deleteFailureCode = FinanceCode.EXPENSE_DELETE_FAILURE

    override suspend fun getLastSync(userPrefs: UserPreferencesData): Long = userPrefs.lastExpensesSync
    override suspend fun updateLastSync(timestamp: Long) = userPreferencesRepository.updateLastExpensesSync(timestamp)
    override suspend fun getLastAppSync(userPrefs: UserPreferencesData): Long = userPrefs.lastExpensesAppSync
    override suspend fun updateLastAppSync(timestamp: Long) = userPreferencesRepository.updateLastExpensesAppSync(timestamp)

    override fun onPreUpsert(item: Expense, labels: List<String>): Expense {
        if (labels.isEmpty() && item.labels.isNotEmpty()) return item
        val newLabels = item.labels.toMutableList()
        var changed = false
        for (label in item.labels) {
            if (!labels.contains(label)) {
                newLabels.remove(label)
                changed = true
            }
        }
        return if (changed) {
            item.copy(labels = newLabels, updatedAt = currentTimestampUTC())
        } else item
    }

    suspend fun setMonthlyBudget(budget: Double): FinanceResult = withContext(ioDispatcher) {
        val email = getUserEmail() ?: return@withContext FinanceResult(FinanceCode.BUDGET_UPDATE_FAILURE)
        return@withContext try {
            remote.mergeUserFields(email, hashMapOf(FirestoreEnums.FIELDS.MONTHLY_BUDGET.value to budget))
            userPreferencesRepository.updateMonthlyBudget(budget)
            FinanceResult(FinanceCode.BUDGET_UPDATE_SUCCESS)
        } catch (_: Exception) {
            FinanceResult(FinanceCode.BUDGET_UPDATE_FAILURE)
        }
    }

    suspend fun setCurrencyCode(currencyCode: String): FinanceResult = withContext(ioDispatcher) {
        val email = getUserEmail() ?: return@withContext FinanceResult(FinanceCode.BUDGET_UPDATE_FAILURE)
        return@withContext try {
            remote.mergeUserFields(email, hashMapOf(FirestoreEnums.FIELDS.CURRENCY_CODE.value to currencyCode))
            userPreferencesRepository.updateCurrencyCode(currencyCode)
            FinanceResult(FinanceCode.BUDGET_UPDATE_SUCCESS)
        } catch (_: Exception) {
            FinanceResult(FinanceCode.BUDGET_UPDATE_FAILURE)
        }
    }

    suspend fun setProPicChoice(choice: String): FinanceResult = withContext(ioDispatcher) {
        val email = getUserEmail() ?: return@withContext FinanceResult(FinanceCode.BUDGET_UPDATE_FAILURE)
        return@withContext try {
            remote.mergeUserFields(email, hashMapOf(FirestoreEnums.FIELDS.PRO_PIC_CHOICE.value to choice))
            userPreferencesRepository.updateProPicChoice(choice)
            FinanceResult(FinanceCode.BUDGET_UPDATE_SUCCESS)
        } catch (_: Exception) {
            FinanceResult(FinanceCode.BUDGET_UPDATE_FAILURE)
        }
    }

    /** Writes the [labels] and their [icons] together; the icons of other labels are dropped. */
    suspend fun setLabels(
        labels: List<String>,
        icons: Map<String, CustomIcon>,
        successCode: FinanceCode = FinanceCode.LABELS_UPDATE_SUCCESS
    ): FinanceResult = withContext(ioDispatcher) {
        val email = getUserEmail() ?: return@withContext FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        val sortedLabels = labels.sorted()
        val labelIcons = icons.filterKeys { it in labels }
        return@withContext try {
            remote.mergeUserFields(
                email,
                hashMapOf(
                    FirestoreEnums.FIELDS.LABELS.value to sortedLabels,
                    FirestoreEnums.FIELDS.LABEL_ICONS.value to labelIcons.toFirestoreList()
                )
            )
            userPreferencesRepository.updateLabels(sortedLabels, labelIcons)
            FinanceResult(successCode)
        } catch (_: Exception) {
            FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        }
    }

    suspend fun addLabel(label: String, icon: CustomIcon?): FinanceResult = withContext(ioDispatcher) {
        val trimmedLabel = label.trim()
        if (trimmedLabel.isEmpty()) return@withContext FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        val preferences = userPreferencesRepository.userPreferencesFlow.first()
        if (preferences.labels.contains(trimmedLabel)) return@withContext FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        setLabels(
            preferences.labels + trimmedLabel,
            preferences.labelIcons.with(trimmedLabel, icon),
            FinanceCode.LABEL_ADD_SUCCESS
        )
    }

    /** A null [icon] goes back to the default one. */
    suspend fun setLabelIcon(label: String, icon: CustomIcon?): FinanceResult = withContext(ioDispatcher) {
        val preferences = userPreferencesRepository.userPreferencesFlow.first()
        if (!preferences.labels.contains(label)) return@withContext FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        setLabels(preferences.labels, preferences.labelIcons.with(label, icon), FinanceCode.LABEL_UPDATE_SUCCESS)
    }

    suspend fun updateExpenseLabels(
        expenseId: String,
        label: String,
        isAddition: Boolean
    ): FinanceResult = withContext(ioDispatcher) {
        val updatedAt = updateArrayField(
            expenseId,
            FirestoreEnums.FIELDS.LABELS.value,
            label,
            isAddition
        ) ?: return@withContext FinanceResult(editFailureCode)

        return@withContext try {
            database.withTransaction {
                val expense = baseDao.getById(expenseId)
                if (expense != null) {
                    val updatedLabels = expense.labels.toMutableList()
                    if (isAddition) {
                        if (!updatedLabels.contains(label)) updatedLabels.add(label)
                    } else {
                        updatedLabels.remove(label)
                    }
                    baseDao.upsert(expense.copy(labels = updatedLabels, updatedAt = updatedAt))
                }
            }
            FinanceResult(editSuccessCode)
        } catch (e: Exception) {
            android.util.Log.e("ExpensesSyncManager", "Error updating local labels: ${e.localizedMessage}")
            FinanceResult(editFailureCode)
        }
    }

    suspend fun deleteLabel(label: String): DeleteLabelResult = withContext(ioDispatcher) {
        val preferences = userPreferencesRepository.userPreferencesFlow.first()
        val currentLabels = preferences.labels.toMutableList()
        if (!currentLabels.remove(label)) return@withContext DeleteLabelResult(FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE))

        val result = setLabels(currentLabels, preferences.labelIcons, FinanceCode.LABEL_DELETE_SUCCESS)
        if (result.code == FinanceCode.LABELS_UPDATE_FAILURE.code) {
            return@withContext DeleteLabelResult(result)
        }

        val allExpenses = expensesLocalRepository.getAllSync()
        val affectedExpenses = allExpenses.filter { it.labels.contains(label) }

        affectedExpenses.forEach { expense ->
            val updatedLabels = expense.labels.toMutableList()
            updatedLabels.remove(label)
            val updatedExpense = expense.copy(
                timestamp = dateToUTCTimestamp(
                    expense.year,
                    expense.month,
                    expense.day
                ),
                labels = updatedLabels
            )
            edit(updatedExpense)
        }

        DeleteLabelResult(result, affectedExpenses, preferences.labelIcons[label])
    }

    suspend fun undoDeleteLabel(
        label: String,
        icon: CustomIcon?,
        affectedExpenses: List<Expense>
    ): FinanceResult = withContext(ioDispatcher) {
        val preferences = userPreferencesRepository.userPreferencesFlow.first()
        if (!preferences.labels.contains(label)) {
            val result = setLabels(preferences.labels + label, preferences.labelIcons.with(label, icon), FinanceCode.LABEL_ADD_SUCCESS)
            if (result.code == FinanceCode.LABELS_UPDATE_FAILURE.code) return@withContext result
        }

        affectedExpenses.forEach { expense ->
            edit(expense)
        }
        FinanceResult(FinanceCode.LABELS_UPDATE_SUCCESS)
    }

    suspend fun editLabel(oldName: String, newName: String): FinanceResult = withContext(ioDispatcher) {
        val trimmedNewName = newName.trim()
        if (trimmedNewName.isEmpty()) return@withContext FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)
        val preferences = userPreferencesRepository.userPreferencesFlow.first()
        val currentLabels = preferences.labels.toMutableList()
        val index = currentLabels.indexOf(oldName)
        if (index == -1) return@withContext FinanceResult(FinanceCode.LABELS_UPDATE_FAILURE)

        currentLabels[index] = trimmedNewName
        val icons = preferences.labelIcons.with(trimmedNewName, preferences.labelIcons[oldName])
        val result = setLabels(currentLabels, icons, FinanceCode.LABEL_UPDATE_SUCCESS)
        if (result.code == FinanceCode.LABELS_UPDATE_FAILURE.code) return@withContext result

        val allExpenses = expensesLocalRepository.getAllSync()
        allExpenses.filter { it.labels.contains(oldName) }.forEach { expense ->
            val updatedLabels = expense.labels.map { if (it == oldName) trimmedNewName else it }
            val updatedExpense = expense.copy(
                timestamp = dateToUTCTimestamp(
                    expense.year,
                    expense.month,
                    expense.day
                ),
                labels = updatedLabels
            )
            edit(updatedExpense)
        }
        result
    }

    suspend fun setDynamicColorActive(active: Boolean) {
        userPreferencesRepository.updateDynamicColor(active)
    }

    private var rootListener: RemoteListener? = null

    fun startRootSnapshotListener(
        scope: CoroutineScope,
        onInitialSync: CompletableDeferred<Unit>? = null
    ) {
        if (rootListener != null) {
            onInitialSync?.complete(Unit)
            return
        }

        scope.launch(ioDispatcher) {
            val email = getUserEmail() ?: run {
                onInitialSync?.complete(Unit)
                return@launch
            }
            var isFirstSnapshot = true
            rootListener = remote.listenUser(email) { exists, data, error ->
                if (error != null) {
                    onInitialSync?.complete(Unit)
                    return@listenUser
                }
                if (exists) {
                    scope.launch(ioDispatcher) {
                        val budget = data?.get(FirestoreEnums.FIELDS.MONTHLY_BUDGET.value)
                            .toString().toDoubleOrNull() ?: 0.0
                        userPreferencesRepository.updateMonthlyBudget(budget)

                        val currencyCode = data?.get(FirestoreEnums.FIELDS.CURRENCY_CODE.value) as? String ?: "EUR"
                        userPreferencesRepository.updateCurrencyCode(currencyCode)

                        val labelsValue = data?.get(FirestoreEnums.FIELDS.LABELS.value) as? List<*>
                        val labels = (labelsValue?.filterIsInstance<String>() ?: emptyList()).sorted()
                        val labelIcons = labelIconsFrom(data?.get(FirestoreEnums.FIELDS.LABEL_ICONS.value))
                        userPreferencesRepository.updateLabels(labels, labelIcons)

                        val proPicChoice = data?.get(FirestoreEnums.FIELDS.PRO_PIC_CHOICE.value) as? String
                        if (proPicChoice != null) {
                            userPreferencesRepository.updateProPicChoice(proPicChoice)
                        }

                        if (isFirstSnapshot) {
                            isFirstSnapshot = false
                            onInitialSync?.complete(Unit)
                        }
                    }
                } else if (isFirstSnapshot) {
                    isFirstSnapshot = false
                    onInitialSync?.complete(Unit)
                }
            }
        }
    }

    override fun stopSnapshotListener() {
        super.stopSnapshotListener()
        rootListener?.remove()
        rootListener = null
    }

    private fun Map<String, CustomIcon>.with(label: String, icon: CustomIcon?): Map<String, CustomIcon> =
        if (icon == null) this - label else this + (label to icon)

    // A list and not a map: merging the user document would keep the removed keys of a map.
    private fun Map<String, CustomIcon>.toFirestoreList(): List<Map<String, String>> = toSortedMap().map { [label, icon] ->
        mapOf(FirestoreEnums.FIELDS.LABEL.value to label, FirestoreEnums.FIELDS.ICON.value to icon.encoded)
    }

    private fun labelIconsFrom(value: Any?): Map<String, CustomIcon> = buildMap {
        (value as? List<*>)?.filterIsInstance<Map<*, *>>()?.forEach { entry ->
            val label = entry[FirestoreEnums.FIELDS.LABEL.value] as? String ?: return@forEach
            val icon = (entry[FirestoreEnums.FIELDS.ICON.value] as? String)?.let(CustomIcon::decode) ?: return@forEach
            put(label, icon)
        }
    }
}
