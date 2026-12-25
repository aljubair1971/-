package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BatchPartyEntry
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.PurchaseItem
import com.example.data.PurchaseList
import com.example.data.ShopRepository
import com.example.data.ShopTask
import com.example.data.StockItem
import com.example.data.TransactionKind
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShopDashboardViewModel(
  private val repository: ShopRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  fun refreshData(onLocalRefresh: () -> Unit = {}) {
    if (_isRefreshing.value) return
    _isRefreshing.value = true
    onLocalRefresh()
    viewModelScope.launch {
      val startedAt = System.currentTimeMillis()
      repository.refreshAll(currentUserId)
      val elapsed = System.currentTimeMillis() - startedAt
      val remaining = 550L - elapsed
      if (remaining > 0L) delay(remaining)
      _isRefreshing.value = false
    }
  }

  private fun <T> Flow<List<T>>.toSafeStateFlow(tag: String): StateFlow<List<T>> =
    this.catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing $tag", rootError)
      _errorMessage.value = rootError.message
      emit(emptyList())
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptyList(),
    )

  val parties: StateFlow<List<LedgerParty>> = repository.observeParties(currentUserId).toSafeStateFlow("parties")
  val transactions: StateFlow<List<LedgerTransaction>> = repository.observeTransactions(currentUserId).toSafeStateFlow("transactions")
  val stockItems: StateFlow<List<StockItem>> = repository.observeStockItems(currentUserId).toSafeStateFlow("stock_items")
  val tasks: StateFlow<List<ShopTask>> = repository.observeTasks(currentUserId).toSafeStateFlow("tasks")
  val purchaseLists: StateFlow<List<PurchaseList>> = repository.observePurchaseLists(currentUserId).toSafeStateFlow("purchase_lists")
  val purchaseItems: StateFlow<List<PurchaseItem>> = repository.observePurchaseItems(currentUserId).toSafeStateFlow("purchase_items")

  fun clearError() {
    _errorMessage.value = null
  }

  private fun launchAction(block: suspend () -> Result<Unit>) {
    viewModelScope.launch {
      block().onFailure { e ->
        _errorMessage.value = e.localizedMessage ?: "Operation failed"
      }
    }
  }

  fun addParty(
    partyType: PartyType,
    name: String,
    mobile: String,
    address: String,
    openingDue: Double,
    onCreated: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.addParty(currentUserId, partyType, name, mobile, address, openingDue)
        .onSuccess(onCreated)
        .onFailure { e ->
          _errorMessage.value = e.localizedMessage ?: "Operation failed"
        }
    }
  }

  fun addPartiesBatch(
    partyType: PartyType,
    entries: List<Triple<String, String, Double>>,
  ) = launchAction {
    repository.addPartiesBatch(currentUserId, partyType, entries)
  }

  fun addPartiesBatchDetailed(
    partyType: PartyType,
    entries: List<BatchPartyEntry>,
    dueNote: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.addPartiesBatchDetailed(currentUserId, partyType, entries, dueNote)
        .onSuccess { onSuccess() }
        .onFailure { e ->
          _errorMessage.value = e.localizedMessage ?: "Operation failed"
        }
    }
  }

  fun recordPartyTransaction(
    party: LedgerParty,
    kind: TransactionKind,
    amount: Double,
    note: String,
  ) = launchAction {
    repository.recordPartyTransaction(currentUserId, party, kind, amount, note)
  }

  fun deleteParty(partyId: String) = launchAction {
    repository.deleteParty(currentUserId, partyId)
  }

  fun addShopTransaction(kind: TransactionKind, amount: Double, note: String) = launchAction {
    repository.addShopTransaction(currentUserId, kind, amount, note)
  }

  fun updateTransaction(
    transaction: LedgerTransaction,
    newAmount: Double,
    newNote: String,
    newDateMillis: Long,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.updateTransaction(currentUserId, transaction, newAmount, newNote, newDateMillis)
        .onSuccess { onSuccess() }
        .onFailure { e ->
          _errorMessage.value = e.localizedMessage ?: "Operation failed"
        }
    }
  }

  fun deleteTransaction(
    transaction: LedgerTransaction,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.deleteTransaction(currentUserId, transaction)
        .onSuccess { onSuccess() }
        .onFailure { e ->
          _errorMessage.value = e.localizedMessage ?: "Operation failed"
        }
    }
  }

  fun addStockItem(
    name: String,
    unit: String,
    quantity: Double,
    buyPrice: Double,
    sellPrice: Double,
    lowStockThreshold: Double,
    supplierId: String = "",
    supplierName: String = "",
  ) = launchAction {
    repository.addStockItem(
      currentUserId,
      name,
      unit,
      quantity,
      buyPrice,
      sellPrice,
      lowStockThreshold,
      supplierId,
      supplierName,
    )
  }

  fun updateStockItem(
    itemId: String,
    name: String,
    unit: String,
    quantity: Double,
    buyPrice: Double,
    sellPrice: Double,
    lowStockThreshold: Double,
    supplierId: String,
    supplierName: String,
  ) = launchAction {
    repository.updateStockItem(
      currentUserId,
      itemId,
      name,
      unit,
      quantity,
      buyPrice,
      sellPrice,
      lowStockThreshold,
      supplierId,
      supplierName,
    )
  }

  fun adjustStockQuantity(item: StockItem, delta: Double) = launchAction {
    repository.adjustStockQuantity(currentUserId, item, delta)
  }

  fun deleteStockItem(itemId: String) = launchAction {
    repository.deleteStockItem(currentUserId, itemId)
  }

  fun addTask(
    title: String,
    note: String = "",
    dueDateMillis: Long = 0L,
    reminderTime: String = "",
    repeatRule: String = "ONCE",
    customerId: String = "",
    customerName: String = "",
    assigneeName: String = "",
  ) = launchAction {
    repository.addTask(
      currentUserId,
      title,
      note,
      dueDateMillis,
      reminderTime,
      repeatRule,
      customerId,
      customerName,
      assigneeName,
    )
  }

  fun updateTask(
    taskId: String,
    title: String,
    note: String,
    dueDateMillis: Long,
    reminderTime: String,
    repeatRule: String,
    customerId: String,
    customerName: String,
    assigneeName: String,
  ) = launchAction {
    repository.updateTask(
      currentUserId,
      taskId,
      title,
      note,
      dueDateMillis,
      reminderTime,
      repeatRule,
      customerId,
      customerName,
      assigneeName,
    )
  }

  fun toggleTask(task: ShopTask) = launchAction {
    repository.toggleTask(currentUserId, task)
  }

  fun deleteTask(taskId: String) = launchAction {
    repository.deleteTask(currentUserId, taskId)
  }

  fun createPurchaseList(name: String, onCreated: (String) -> Unit) {
    viewModelScope.launch {
      repository.createPurchaseList(currentUserId, name)
        .onSuccess(onCreated)
        .onFailure { e ->
          _errorMessage.value = e.localizedMessage ?: "Operation failed"
        }
    }
  }

  fun renamePurchaseList(listId: String, newName: String) = launchAction {
    repository.renamePurchaseList(currentUserId, listId, newName)
  }

  fun setPurchaseListFinished(listId: String, finished: Boolean) = launchAction {
    repository.setPurchaseListFinished(currentUserId, listId, finished)
  }

  fun copyPurchaseList(
    sourceList: PurchaseList,
    sourceItems: List<PurchaseItem>,
    newName: String,
    onCopied: (String) -> Unit,
  ) {
    viewModelScope.launch {
      repository.copyPurchaseList(currentUserId, sourceList, sourceItems, newName)
        .onSuccess(onCopied)
        .onFailure { e ->
          _errorMessage.value = e.localizedMessage ?: "Operation failed"
        }
    }
  }

  fun deletePurchaseList(listId: String, itemsInList: List<PurchaseItem>) = launchAction {
    repository.deletePurchaseList(currentUserId, listId, itemsInList)
  }

  fun addPurchaseItem(
    listId: String,
    name: String,
    quantityLabel: String,
    unit: String = "পিস",
    supplierId: String = "",
    supplierName: String = "",
  ) = launchAction {
    repository.addPurchaseItem(
      currentUserId,
      listId,
      name,
      quantityLabel,
      unit,
      supplierId,
      supplierName,
    )
  }

  fun togglePurchaseItem(item: PurchaseItem) = launchAction {
    repository.togglePurchaseItem(currentUserId, item)
  }

  fun deletePurchaseItem(itemId: String) = launchAction {
    repository.deletePurchaseItem(currentUserId, itemId)
  }

  private companion object {
    const val TAG = "ShopDashboardVM"
  }
}
