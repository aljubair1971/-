package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PartyType {
  CUSTOMER,
  SUPPLIER,
}

enum class TransactionKind {
  DUE,
  PAYMENT,
  SALE,
  EXPENSE,
}

@Keep
@IgnoreExtraProperties
data class LedgerParty(
  @DocumentId val id: String = "",
  val userId: String = "",
  val partyType: String = PartyType.CUSTOMER.name,
  val name: String = "",
  val mobile: String = "",
  val address: String = "",
  val balance: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val partyId: String = "",
  val partyName: String = "",
  val partyType: String = "SHOP",
  val kind: String = TransactionKind.SALE.name,
  val amount: Double = 0.0,
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StockItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val unit: String = "পিস",
  val quantity: Double = 0.0,
  val buyPrice: Double = 0.0,
  val sellPrice: Double = 0.0,
  val lowStockThreshold: Double = 0.0,
  val supplierId: String = "",
  val supplierName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ShopTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val note: String = "",
  val completed: Boolean = false,
  val dueDateMillis: Long = 0L,
  val reminderTime: String = "",
  val repeatRule: String = TaskRepeatRule.ONCE.name,
  val customerId: String = "",
  val customerName: String = "",
  val assigneeName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PurchaseList(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val finished: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PurchaseItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val listId: String = "",
  val name: String = "",
  val quantityLabel: String = "",
  val unit: String = "পিস",
  val supplierId: String = "",
  val supplierName: String = "",
  val purchased: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
