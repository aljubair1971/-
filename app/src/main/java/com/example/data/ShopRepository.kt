package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ShopRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private val auth: FirebaseAuth = FirebaseAuth.getInstance()

  private fun requireUserId(expectedUid: String): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    check(uid == expectedUid) { "Signed-in user mismatch." }
    return uid
  }

  private fun <T> Flow<T>.handleStreamError(userId: String, path: String): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == userId) {
      handleFirestoreError(toLog, OperationType.LIST, path)
    }
    throw error
  }

  // --- Real-time Observers ---

  fun observeParties(userId: String): Flow<List<LedgerParty>> =
    db.collection("users").document(userId).collection("parties")
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap -> snap.toObjects(LedgerParty::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
      .handleStreamError(userId, "users/$userId/parties")

  fun observeTransactions(userId: String): Flow<List<LedgerTransaction>> =
    db.collection("users").document(userId).collection("transactions")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap -> snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
      .handleStreamError(userId, "users/$userId/transactions")

  fun observeStockItems(userId: String): Flow<List<StockItem>> =
    db.collection("users").document(userId).collection("stock_items")
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap -> snap.toObjects(StockItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
      .handleStreamError(userId, "users/$userId/stock_items")

  fun observeTasks(userId: String): Flow<List<ShopTask>> =
    db.collection("users").document(userId).collection("tasks")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap -> snap.toObjects(ShopTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
      .handleStreamError(userId, "users/$userId/tasks")

  fun observePurchaseLists(userId: String): Flow<List<PurchaseList>> =
    db.collection("users").document(userId).collection("purchase_lists")
      .orderBy("updatedAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap -> snap.toObjects(PurchaseList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
      .handleStreamError(userId, "users/$userId/purchase_lists")

  fun observePurchaseItems(userId: String): Flow<List<PurchaseItem>> =
    db.collection("users").document(userId).collection("purchase_items")
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .snapshots()
      .map { snap -> snap.toObjects(PurchaseItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
      .handleStreamError(userId, "users/$userId/purchase_items")

  /**
   * Forces a server sync across all shop collections so pull-to-refresh fetches the
   * latest cloud state into Firestore's cache and updates active snapshot listeners.
   */
  suspend fun refreshAll(userId: String): Result<Unit> = try {
    val uid = requireUserId(userId)
    val userDoc = db.collection("users").document(uid)
    val collections = listOf(
      "parties",
      "transactions",
      "stock_items",
      "tasks",
      "purchase_lists",
      "purchase_items",
    )
    coroutineScope {
      collections.map { name ->
        async {
          userDoc.collection(name).get(Source.SERVER).await()
        }
      }.awaitAll()
    }
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    // Gracefully fail without crashing when offline; cached listeners stay active.
    Result.failure(e)
  }

  // --- Party & Transaction Mutations ---

  suspend fun addParty(
    userId: String,
    partyType: PartyType,
    name: String,
    mobile: String,
    address: String,
    openingDue: Double,
  ): Result<String> {
    var path = "users/$userId/parties"
    return try {
      val uid = requireUserId(userId)
      val cleanName = name.trim().take(120)
      require(cleanName.isNotBlank()) { "Party name is required" }

      val partyRef = db.collection("users").document(uid).collection("parties").document()
      path = partyRef.path
      val batch = db.batch()
      batch.set(
        partyRef,
        mapOf(
          "userId" to uid,
          "partyType" to partyType.name,
          "name" to cleanName,
          "mobile" to mobile.trim().take(30),
          "address" to address.trim().take(240),
          "balance" to openingDue.coerceAtLeast(0.0),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      if (openingDue > 0.0) {
        val txRef = db.collection("users").document(uid).collection("transactions").document()
        batch.set(
          txRef,
          mapOf(
            "userId" to uid,
            "partyId" to partyRef.id,
            "partyName" to cleanName,
            "partyType" to partyType.name,
            "kind" to TransactionKind.DUE.name,
            "amount" to openingDue,
            "note" to "Opening due",
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(partyRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun addPartiesBatch(
    userId: String,
    partyType: PartyType,
    entries: List<Triple<String, String, Double>>,
  ): Result<Unit> = addPartiesBatchDetailed(
    userId = userId,
    partyType = partyType,
    entries = entries.map { (name, mobile, due) ->
      BatchPartyEntry(name = name, mobile = mobile, address = "", openingDue = due)
    },
    dueNote = "Opening due",
  )

  suspend fun addPartiesBatchDetailed(
    userId: String,
    partyType: PartyType,
    entries: List<BatchPartyEntry>,
    dueNote: String,
  ): Result<Unit> {
    val path = "users/$userId/parties"
    return try {
      val uid = requireUserId(userId)
      val validEntries = entries.filter { it.name.isNotBlank() }.take(40)
      if (validEntries.isEmpty()) return Result.success(Unit)

      val cleanNote = dueNote.trim().ifBlank { "Opening due" }.take(300)
      val batch = db.batch()
      validEntries.forEach { entry ->
        val cleanName = entry.name.trim().take(120)
        val partyRef = db.collection("users").document(uid).collection("parties").document()
        val safeDue = entry.openingDue.coerceAtLeast(0.0)
        batch.set(
          partyRef,
          mapOf(
            "userId" to uid,
            "partyType" to partyType.name,
            "name" to cleanName,
            "mobile" to entry.mobile.trim().take(30),
            "address" to entry.address.trim().take(240),
            "balance" to safeDue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        if (safeDue > 0.0) {
          val txRef = db.collection("users").document(uid).collection("transactions").document()
          batch.set(
            txRef,
            mapOf(
              "userId" to uid,
              "partyId" to partyRef.id,
              "partyName" to cleanName,
              "partyType" to partyType.name,
              "kind" to TransactionKind.DUE.name,
              "amount" to safeDue,
              "note" to cleanNote,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun recordPartyTransaction(
    userId: String,
    party: LedgerParty,
    kind: TransactionKind,
    amount: Double,
    note: String,
  ): Result<Unit> {
    val path = "users/$userId/parties/${party.id}"
    return try {
      val uid = requireUserId(userId)
      require(party.id.isNotBlank() && amount > 0.0) { "Invalid party transaction" }
      val delta = if (kind == TransactionKind.DUE) amount else -amount
      val newBalance = (party.balance + delta).coerceAtLeast(0.0)

      val batch = db.batch()
      val partyRef = db.collection("users").document(uid).collection("parties").document(party.id)
      batch.update(
        partyRef,
        mapOf(
          "balance" to newBalance,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      val txRef = db.collection("users").document(uid).collection("transactions").document()
      batch.set(
        txRef,
        mapOf(
          "userId" to uid,
          "partyId" to party.id,
          "partyName" to party.name.take(120),
          "partyType" to party.partyType,
          "kind" to kind.name,
          "amount" to amount,
          "note" to note.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteParty(userId: String, partyId: String): Result<Unit> {
    val path = "users/$userId/parties/$partyId"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("parties").document(partyId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addShopTransaction(
    userId: String,
    kind: TransactionKind,
    amount: Double,
    note: String,
  ): Result<Unit> {
    val path = "users/$userId/transactions"
    return try {
      val uid = requireUserId(userId)
      require(amount > 0.0) { "Amount must be positive" }
      val ref = db.collection("users").document(uid).collection("transactions").document()
      val label = if (kind == TransactionKind.SALE) "Shop Sale" else "Shop Expense"
      ref.set(
        mapOf(
          "userId" to uid,
          "partyId" to "",
          "partyName" to label,
          "partyType" to "SHOP",
          "kind" to kind.name,
          "amount" to amount,
          "note" to note.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateTransaction(
    userId: String,
    transaction: LedgerTransaction,
    newAmount: Double,
    newNote: String,
    newDateMillis: Long,
  ): Result<Unit> {
    val path = "users/$userId/transactions/${transaction.id}"
    return try {
      val uid = requireUserId(userId)
      require(transaction.id.isNotBlank() && newAmount > 0.0) { "Invalid transaction update" }
      val safeDateMillis = newDateMillis.coerceAtMost(System.currentTimeMillis() - 1000L).coerceAtLeast(0L)
      val txRef = db.collection("users").document(uid).collection("transactions").document(transaction.id)

      db.runTransaction { txn ->
        val txSnap = txn.get(txRef)
        if (!txSnap.exists()) {
          throw IllegalStateException("Transaction no longer exists")
        }
        val oldAmount = txSnap.getDouble("amount") ?: transaction.amount
        val txKind = txSnap.getString("kind") ?: transaction.kind
        val partyId = txSnap.getString("partyId").orEmpty().ifBlank { transaction.partyId }

        val partyRef = if (partyId.isNotBlank()) {
          db.collection("users").document(uid).collection("parties").document(partyId)
        } else {
          null
        }
        val partySnap = partyRef?.let { txn.get(it) }

        if (partyRef != null && partySnap != null && partySnap.exists() &&
          (txKind == TransactionKind.DUE.name || txKind == TransactionKind.PAYMENT.name)
        ) {
          val oldEffect = if (txKind == TransactionKind.DUE.name) oldAmount else -oldAmount
          val newEffect = if (txKind == TransactionKind.DUE.name) newAmount else -newAmount
          val currentBalance = partySnap.getDouble("balance") ?: 0.0
          val nextBalance = (currentBalance - oldEffect + newEffect).coerceAtLeast(0.0)
          txn.update(
            partyRef,
            mapOf(
              "balance" to nextBalance,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        txn.update(
          txRef,
          mapOf(
            "amount" to newAmount,
            "note" to newNote.trim().take(300),
            "createdAt" to Timestamp(Date(safeDateMillis)),
          ),
        )
        null
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTransaction(
    userId: String,
    transaction: LedgerTransaction,
  ): Result<Unit> {
    val path = "users/$userId/transactions/${transaction.id}"
    return try {
      val uid = requireUserId(userId)
      require(transaction.id.isNotBlank()) { "Invalid transaction ID" }
      val txRef = db.collection("users").document(uid).collection("transactions").document(transaction.id)

      db.runTransaction { txn ->
        val txSnap = txn.get(txRef)
        if (!txSnap.exists()) return@runTransaction null

        val oldAmount = txSnap.getDouble("amount") ?: transaction.amount
        val txKind = txSnap.getString("kind") ?: transaction.kind
        val partyId = txSnap.getString("partyId").orEmpty().ifBlank { transaction.partyId }

        val partyRef = if (partyId.isNotBlank()) {
          db.collection("users").document(uid).collection("parties").document(partyId)
        } else {
          null
        }
        val partySnap = partyRef?.let { txn.get(it) }

        if (partyRef != null && partySnap != null && partySnap.exists() &&
          (txKind == TransactionKind.DUE.name || txKind == TransactionKind.PAYMENT.name)
        ) {
          val oldEffect = if (txKind == TransactionKind.DUE.name) oldAmount else -oldAmount
          val currentBalance = partySnap.getDouble("balance") ?: 0.0
          val nextBalance = (currentBalance - oldEffect).coerceAtLeast(0.0)
          txn.update(
            partyRef,
            mapOf(
              "balance" to nextBalance,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        txn.delete(txRef)
        null
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Stock Mutations ---

  suspend fun addStockItem(
    userId: String,
    name: String,
    unit: String,
    quantity: Double,
    buyPrice: Double,
    sellPrice: Double,
    lowStockThreshold: Double,
    supplierId: String = "",
    supplierName: String = "",
  ): Result<Unit> {
    val path = "users/$userId/stock_items"
    return try {
      val uid = requireUserId(userId)
      val ref = db.collection("users").document(uid).collection("stock_items").document()
      ref.set(
        mapOf(
          "userId" to uid,
          "name" to name.trim().take(120),
          "unit" to unit.trim().ifBlank { "পিস" }.take(30),
          "quantity" to quantity.coerceAtLeast(0.0),
          "buyPrice" to buyPrice.coerceAtLeast(0.0),
          "sellPrice" to sellPrice.coerceAtLeast(0.0),
          "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0.0),
          "supplierId" to supplierId.trim().take(128),
          "supplierName" to supplierName.trim().take(120),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateStockItem(
    userId: String,
    itemId: String,
    name: String,
    unit: String,
    quantity: Double,
    buyPrice: Double,
    sellPrice: Double,
    lowStockThreshold: Double,
    supplierId: String,
    supplierName: String,
  ): Result<Unit> {
    val path = "users/$userId/stock_items/$itemId"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("stock_items").document(itemId)
        .update(
          mapOf(
            "name" to name.trim().take(120),
            "unit" to unit.trim().ifBlank { "পিস" }.take(30),
            "quantity" to quantity.coerceAtLeast(0.0),
            "buyPrice" to buyPrice.coerceAtLeast(0.0),
            "sellPrice" to sellPrice.coerceAtLeast(0.0),
            "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0.0),
            "supplierId" to supplierId.trim().take(128),
            "supplierName" to supplierName.trim().take(120),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adjustStockQuantity(userId: String, item: StockItem, delta: Double): Result<Unit> {
    val path = "users/$userId/stock_items/${item.id}"
    return try {
      val uid = requireUserId(userId)
      val nextQty = (item.quantity + delta).coerceAtLeast(0.0)
      db.collection("users").document(uid).collection("stock_items").document(item.id)
        .update(
          mapOf(
            "quantity" to nextQty,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteStockItem(userId: String, itemId: String): Result<Unit> {
    val path = "users/$userId/stock_items/$itemId"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("stock_items").document(itemId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Task Book Mutations ---

  suspend fun addTask(
    userId: String,
    title: String,
    note: String = "",
    dueDateMillis: Long = 0L,
    reminderTime: String = "",
    repeatRule: String = TaskRepeatRule.ONCE.name,
    customerId: String = "",
    customerName: String = "",
    assigneeName: String = "",
  ): Result<Unit> {
    val path = "users/$userId/tasks"
    return try {
      val uid = requireUserId(userId)
      val ref = db.collection("users").document(uid).collection("tasks").document()
      val safeRepeat = if (repeatRule in listOf("ONCE", "DAILY", "WEEKLY", "MONTHLY")) repeatRule else "ONCE"
      ref.set(
        mapOf(
          "userId" to uid,
          "title" to title.trim().take(200),
          "note" to note.trim().take(500),
          "completed" to false,
          "dueDateMillis" to dueDateMillis.coerceAtLeast(0L),
          "reminderTime" to reminderTime.trim().take(30),
          "repeatRule" to safeRepeat,
          "customerId" to customerId.trim().take(128),
          "customerName" to customerName.trim().take(120),
          "assigneeName" to assigneeName.trim().take(120),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateTask(
    userId: String,
    taskId: String,
    title: String,
    note: String,
    dueDateMillis: Long,
    reminderTime: String,
    repeatRule: String,
    customerId: String,
    customerName: String,
    assigneeName: String,
  ): Result<Unit> {
    val path = "users/$userId/tasks/$taskId"
    return try {
      val uid = requireUserId(userId)
      val safeRepeat = if (repeatRule in listOf("ONCE", "DAILY", "WEEKLY", "MONTHLY")) repeatRule else "ONCE"
      db.collection("users").document(uid).collection("tasks").document(taskId)
        .update(
          mapOf(
            "title" to title.trim().take(200),
            "note" to note.trim().take(500),
            "dueDateMillis" to dueDateMillis.coerceAtLeast(0L),
            "reminderTime" to reminderTime.trim().take(30),
            "repeatRule" to safeRepeat,
            "customerId" to customerId.trim().take(128),
            "customerName" to customerName.trim().take(120),
            "assigneeName" to assigneeName.trim().take(120),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleTask(userId: String, task: ShopTask): Result<Unit> {
    val path = "users/$userId/tasks/${task.id}"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("tasks").document(task.id)
        .update(
          mapOf(
            "completed" to !task.completed,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
    val path = "users/$userId/tasks/$taskId"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("tasks").document(taskId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Purchase List & Item Mutations ---

  suspend fun createPurchaseList(userId: String, name: String): Result<String> {
    val path = "users/$userId/purchase_lists"
    return try {
      val uid = requireUserId(userId)
      val cleanName = name.trim().take(120)
      require(cleanName.isNotBlank()) { "List name is required" }
      val ref = db.collection("users").document(uid).collection("purchase_lists").document()
      ref.set(
        mapOf(
          "userId" to uid,
          "name" to cleanName,
          "finished" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun renamePurchaseList(userId: String, listId: String, newName: String): Result<Unit> {
    val path = "users/$userId/purchase_lists/$listId"
    return try {
      val uid = requireUserId(userId)
      val cleanName = newName.trim().take(120)
      require(cleanName.isNotBlank()) { "List name is required" }
      db.collection("users").document(uid).collection("purchase_lists").document(listId)
        .update(
          mapOf(
            "name" to cleanName,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setPurchaseListFinished(userId: String, listId: String, finished: Boolean): Result<Unit> {
    val path = "users/$userId/purchase_lists/$listId"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("purchase_lists").document(listId)
        .update(
          mapOf(
            "finished" to finished,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun copyPurchaseList(
    userId: String,
    sourceList: PurchaseList,
    sourceItems: List<PurchaseItem>,
    newName: String,
  ): Result<String> {
    val path = "users/$userId/purchase_lists"
    return try {
      val uid = requireUserId(userId)
      val cleanName = newName.trim().take(120).ifBlank { sourceList.name }
      val newListRef = db.collection("users").document(uid).collection("purchase_lists").document()
      val batch = db.batch()
      batch.set(
        newListRef,
        mapOf(
          "userId" to uid,
          "name" to cleanName,
          "finished" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      sourceItems.forEach { item ->
        val itemRef = db.collection("users").document(uid).collection("purchase_items").document()
        batch.set(
          itemRef,
          mapOf(
            "userId" to uid,
            "listId" to newListRef.id,
            "name" to item.name.trim().take(160),
            "quantityLabel" to item.quantityLabel.trim().take(60),
            "unit" to item.unit.trim().ifBlank { "পিস" }.take(30),
            "supplierId" to item.supplierId.trim().take(128),
            "supplierName" to item.supplierName.trim().take(120),
            "purchased" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(newListRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePurchaseList(userId: String, listId: String, itemsInList: List<PurchaseItem>): Result<Unit> {
    val path = "users/$userId/purchase_lists/$listId"
    return try {
      val uid = requireUserId(userId)
      val batch = db.batch()
      itemsInList.forEach { item ->
        val itemRef = db.collection("users").document(uid).collection("purchase_items").document(item.id)
        batch.delete(itemRef)
      }
      val listRef = db.collection("users").document(uid).collection("purchase_lists").document(listId)
      batch.delete(listRef)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addPurchaseItem(
    userId: String,
    listId: String,
    name: String,
    quantityLabel: String,
    unit: String = "পিস",
    supplierId: String = "",
    supplierName: String = "",
  ): Result<Unit> {
    val path = "users/$userId/purchase_items"
    return try {
      val uid = requireUserId(userId)
      val ref = db.collection("users").document(uid).collection("purchase_items").document()
      ref.set(
        mapOf(
          "userId" to uid,
          "listId" to listId.trim().take(128),
          "name" to name.trim().take(160),
          "quantityLabel" to quantityLabel.trim().take(60),
          "unit" to unit.trim().ifBlank { "পিস" }.take(30),
          "supplierId" to supplierId.trim().take(128),
          "supplierName" to supplierName.trim().take(120),
          "purchased" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun togglePurchaseItem(userId: String, item: PurchaseItem): Result<Unit> {
    val path = "users/$userId/purchase_items/${item.id}"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("purchase_items").document(item.id)
        .update(
          mapOf(
            "purchased" to !item.purchased,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePurchaseItem(userId: String, itemId: String): Result<Unit> {
    val path = "users/$userId/purchase_items/$itemId"
    return try {
      val uid = requireUserId(userId)
      db.collection("users").document(uid).collection("purchase_items").document(itemId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
