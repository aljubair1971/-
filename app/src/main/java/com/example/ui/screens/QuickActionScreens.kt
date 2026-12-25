package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.DashboardCopy
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.PurchaseItem
import com.example.data.PurchaseList
import com.example.data.ShopTask
import com.example.data.StockHistoryStore
import com.example.data.StockItem
import com.example.data.formatTaka
import com.example.data.stockCopyFor
import com.example.data.taskBookCopyFor
import com.example.ui.components.FeedbackTone
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.launch

private enum class SubOrigin {
  STOCK,
  PURCHASE_LIST,
  TASK_BOOK,
}

private sealed interface QuickSubRoute {
  data object Root : QuickSubRoute
  data object StockCountAll : QuickSubRoute
  data class ProductDetail(val itemId: String) : QuickSubRoute
  data class ProductEditor(val existingItem: StockItem?, val returnToDetailId: String? = null) : QuickSubRoute
  data object PurchaseOverviewFromStock : QuickSubRoute
  data class PurchaseDetail(val listId: String, val origin: SubOrigin) : QuickSubRoute
  data class PurchaseAddItem(val listId: String, val origin: SubOrigin) : QuickSubRoute
  data class TaskAddEntry(val segment: AddEntrySegment, val editingTask: ShopTask?) : QuickSubRoute
}

@Composable
fun QuickActionScreenHost(
  action: QuickActionType,
  language: AppLanguage,
  shopName: String,
  copy: DashboardCopy,
  stockItems: List<StockItem>,
  tasks: List<ShopTask>,
  purchaseLists: List<PurchaseList>,
  purchaseItems: List<PurchaseItem>,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction> = emptyList(),
  ownerMobile: String = "",
  onBack: () -> Unit,
  onAddStock: (
    name: String,
    unit: String,
    qty: Double,
    buy: Double,
    sell: Double,
    threshold: Double,
    supplierId: String,
    supplierName: String,
  ) -> Unit,
  onUpdateStock: (
    itemId: String,
    name: String,
    unit: String,
    qty: Double,
    buy: Double,
    sell: Double,
    threshold: Double,
    supplierId: String,
    supplierName: String,
  ) -> Unit,
  onAdjustStock: (StockItem, Double) -> Unit,
  onDeleteStock: (String) -> Unit,
  onRecordShopExpense: (amount: Double, note: String) -> Unit = { _, _ -> },
  onRecordSupplierDue: (supplier: LedgerParty, amount: Double, note: String) -> Unit = { _, _, _ -> },
  onAddTask: (
    title: String,
    note: String,
    dueDateMillis: Long,
    reminderTime: String,
    repeatRule: String,
    customerId: String,
    customerName: String,
    assigneeName: String,
  ) -> Unit,
  onUpdateTask: (
    taskId: String,
    title: String,
    note: String,
    dueDateMillis: Long,
    reminderTime: String,
    repeatRule: String,
    customerId: String,
    customerName: String,
    assigneeName: String,
  ) -> Unit,
  onToggleTask: (ShopTask) -> Unit,
  onDeleteTask: (String) -> Unit,
  onCreatePurchaseList: (name: String, onCreated: (String) -> Unit) -> Unit,
  onRenamePurchaseList: (listId: String, newName: String) -> Unit,
  onSetPurchaseListFinished: (listId: String, finished: Boolean) -> Unit,
  onCopyPurchaseList: (PurchaseList, List<PurchaseItem>, String, (String) -> Unit) -> Unit,
  onDeletePurchaseList: (listId: String, itemsInList: List<PurchaseItem>) -> Unit,
  onAddPurchaseItem: (
    listId: String,
    name: String,
    qtyLabel: String,
    unit: String,
    supplierId: String,
    supplierName: String,
  ) -> Unit,
  onTogglePurchaseItem: (PurchaseItem) -> Unit,
  onDeletePurchaseItem: (String) -> Unit,
  isRefreshing: Boolean = false,
  onRefresh: () -> Unit = {},
) {
  val context = LocalContext.current
  val feedback = LocalSuccessFeedback.current
  val stockCopy = remember(language) { stockCopyFor(language) }
  val taskCopy = remember(language) { taskBookCopyFor(language) }
  var subRoute by remember(action) { mutableStateOf<QuickSubRoute>(QuickSubRoute.Root) }
  val isBn = language == AppLanguage.BANGLA

  @Composable
  fun RenderPurchaseDetail(listId: String, origin: SubOrigin) {
    val activeList = purchaseLists.find { it.id == listId }
    val backToParent: () -> Unit = {
      subRoute = when (origin) {
        SubOrigin.STOCK -> QuickSubRoute.PurchaseOverviewFromStock
        SubOrigin.PURCHASE_LIST -> QuickSubRoute.Root
        SubOrigin.TASK_BOOK -> QuickSubRoute.Root
      }
    }
    if (activeList == null) {
      PurchaseListOverviewScreen(
        language = language,
        copy = stockCopy,
        lists = purchaseLists,
        allItems = purchaseItems,
        onBack = { if (origin == SubOrigin.STOCK) subRoute = QuickSubRoute.Root else onBack() },
        onOpenList = { list -> subRoute = QuickSubRoute.PurchaseDetail(list.id, origin) },
        onCreateList = { name ->
          onCreatePurchaseList(name) { createdId ->
            subRoute = QuickSubRoute.PurchaseDetail(createdId, origin)
          }
        },
      )
    } else {
      val itemsInList = remember(purchaseItems, activeList.id) {
        purchaseItems.filter { it.listId == activeList.id }
      }
      PurchaseListDetailScreen(
        language = language,
        copy = stockCopy,
        list = activeList,
        items = itemsInList,
        onBack = backToParent,
        onAddItem = { text -> onAddPurchaseItem(activeList.id, text, "", "পিস", "", "") },
        onOpenAddItemForm = { subRoute = QuickSubRoute.PurchaseAddItem(activeList.id, origin) },
        onToggleItem = onTogglePurchaseItem,
        onDeleteItem = onDeletePurchaseItem,
        onRenameList = { newName ->
          onRenamePurchaseList(activeList.id, newName)
          feedback.show(if (isBn) "নাম বদলানো হয়েছে" else "Renamed", durationMillis = 560L)
        },
        onToggleFinished = { finished ->
          onSetPurchaseListFinished(activeList.id, finished)
          val msg = if (finished) {
            if (isBn) "তালিকা সম্পন্ন" else "List finished"
          } else {
            if (isBn) "আবার খোলা হয়েছে" else "Reopened"
          }
          feedback.show(msg) {
            if (finished) backToParent()
          }
        },
        onCopyToNewList = {
          val copyName = "${activeList.name} ${stockCopy.copyListSuffix}".trim()
          onCopyPurchaseList(activeList, itemsInList, copyName) { newListId ->
            feedback.show(if (isBn) "কপি হয়েছে" else "Copied") {
              subRoute = QuickSubRoute.PurchaseDetail(newListId, origin)
            }
          }
        },
        onDeleteList = {
          onDeletePurchaseList(activeList.id, itemsInList)
          feedback.show(
            message = if (isBn) "মুছে ফেলা হয়েছে" else "Deleted",
            tone = FeedbackTone.DESTRUCTIVE,
          ) {
            backToParent()
          }
        },
      )
    }
  }

  when (action) {
    QuickActionType.STOCK -> {
      when (val route = subRoute) {
        QuickSubRoute.Root -> StockInventoryScreen(
          language = language,
          copy = stockCopy,
          items = stockItems,
          purchaseLists = purchaseLists,
          purchaseItems = purchaseItems,
          onBack = onBack,
          onAddNewProduct = { subRoute = QuickSubRoute.ProductEditor(null) },
          onCountAll = { subRoute = QuickSubRoute.StockCountAll },
          onOpenProduct = { item -> subRoute = QuickSubRoute.ProductDetail(item.id) },
          onOpenPurchaseList = { subRoute = QuickSubRoute.PurchaseOverviewFromStock },
          isRefreshing = isRefreshing,
          onRefresh = onRefresh,
        )

        QuickSubRoute.StockCountAll -> StockCountAllScreen(
          language = language,
          copy = stockCopy,
          items = stockItems,
          onBack = { subRoute = QuickSubRoute.Root },
          onSaveCounts = { updates ->
            updates.forEach { (item, countedQty) ->
              onUpdateStock(
                item.id,
                item.name,
                item.unit,
                countedQty,
                item.buyPrice,
                item.sellPrice,
                item.lowStockThreshold,
                item.supplierId,
                item.supplierName,
              )
            }
            feedback.show(if (isBn) "গণনা সংরক্ষিত" else "Count saved") {
              subRoute = QuickSubRoute.Root
            }
          },
        )

        is QuickSubRoute.ProductDetail -> {
          val liveItem = stockItems.firstOrNull { it.id == route.itemId }
          if (liveItem == null) {
            LaunchedEffect(route.itemId) {
              subRoute = QuickSubRoute.Root
            }
          } else {
            StockProductDetailScreen(
              language = language,
              copy = stockCopy,
              item = liveItem,
              parties = parties,
              onBack = { subRoute = QuickSubRoute.Root },
              onEditProduct = { item ->
                subRoute = QuickSubRoute.ProductEditor(existingItem = item, returnToDetailId = item.id)
              },
              onUpdateStockItem = onUpdateStock,
              onRecordShopExpense = onRecordShopExpense,
              onRecordSupplierDue = onRecordSupplierDue,
            )
          }
        }

        is QuickSubRoute.ProductEditor -> NewProductScreen(
          existingItem = route.existingItem,
          language = language,
          copy = stockCopy,
          parties = parties,
          onBack = {
            subRoute = route.returnToDetailId?.let { QuickSubRoute.ProductDetail(it) } ?: QuickSubRoute.Root
          },
          onSave = { name, unit, qty, buy, limit, supplierId, supplierName ->
            val existing = route.existingItem
            if (existing == null) {
              onAddStock(name, unit, qty, buy, 0.0, limit, supplierId, supplierName)
            } else {
              onUpdateStock(existing.id, name, unit, qty, buy, existing.sellPrice, limit, supplierId, supplierName)
            }
            feedback.show(if (isBn) "সংরক্ষণ হয়েছে" else "Saved") {
              subRoute = route.returnToDetailId?.let { QuickSubRoute.ProductDetail(it) } ?: QuickSubRoute.Root
            }
          },
          onDelete = route.existingItem?.let {
            { id ->
              StockHistoryStore.removeItemHistory(context, id)
              onDeleteStock(id)
              feedback.show(
                message = if (isBn) "আর্কাইভ হয়েছে" else "Archived",
                tone = FeedbackTone.DESTRUCTIVE,
              ) {
                subRoute = QuickSubRoute.Root
              }
            }
          },
        )

        QuickSubRoute.PurchaseOverviewFromStock -> PurchaseListOverviewScreen(
          language = language,
          copy = stockCopy,
          lists = purchaseLists,
          allItems = purchaseItems,
          onBack = { subRoute = QuickSubRoute.Root },
          onOpenList = { list -> subRoute = QuickSubRoute.PurchaseDetail(list.id, SubOrigin.STOCK) },
          onCreateList = { name ->
            onCreatePurchaseList(name) { createdId ->
              feedback.show(if (isBn) "তালিকা তৈরি হয়েছে" else "List created") {
                subRoute = QuickSubRoute.PurchaseDetail(createdId, SubOrigin.STOCK)
              }
            }
          },
        )

        is QuickSubRoute.PurchaseDetail -> RenderPurchaseDetail(route.listId, route.origin)

        is QuickSubRoute.PurchaseAddItem -> PurchaseListAddItemScreen(
          copy = stockCopy,
          parties = parties,
          onBack = { subRoute = QuickSubRoute.PurchaseDetail(route.listId, route.origin) },
          onAdd = { name, qtyLabel, unit, supplierId, supplierName ->
            onAddPurchaseItem(route.listId, name, qtyLabel, unit, supplierId, supplierName)
            feedback.show(if (isBn) "যোগ হয়েছে" else "Added") {
              subRoute = QuickSubRoute.PurchaseDetail(route.listId, route.origin)
            }
          },
        )

        is QuickSubRoute.TaskAddEntry -> Unit
      }
    }

    QuickActionType.PURCHASE_LIST -> {
      when (val route = subRoute) {
        is QuickSubRoute.PurchaseDetail -> RenderPurchaseDetail(route.listId, SubOrigin.PURCHASE_LIST)

        is QuickSubRoute.PurchaseAddItem -> PurchaseListAddItemScreen(
          copy = stockCopy,
          parties = parties,
          onBack = { subRoute = QuickSubRoute.PurchaseDetail(route.listId, SubOrigin.PURCHASE_LIST) },
          onAdd = { name, qtyLabel, unit, supplierId, supplierName ->
            onAddPurchaseItem(route.listId, name, qtyLabel, unit, supplierId, supplierName)
            feedback.show(if (isBn) "যোগ হয়েছে" else "Added") {
              subRoute = QuickSubRoute.PurchaseDetail(route.listId, SubOrigin.PURCHASE_LIST)
            }
          },
        )

        else -> PurchaseListOverviewScreen(
          language = language,
          copy = stockCopy,
          lists = purchaseLists,
          allItems = purchaseItems,
          onBack = onBack,
          onOpenList = { list -> subRoute = QuickSubRoute.PurchaseDetail(list.id, SubOrigin.PURCHASE_LIST) },
          onCreateList = { name ->
            onCreatePurchaseList(name) { createdId ->
              feedback.show(if (isBn) "তালিকা তৈরি হয়েছে" else "List created") {
                subRoute = QuickSubRoute.PurchaseDetail(createdId, SubOrigin.PURCHASE_LIST)
              }
            }
          },
        )
      }
    }

    QuickActionType.TASK_BOOK -> {
      when (val route = subRoute) {
        is QuickSubRoute.TaskAddEntry -> AddTaskOrPurchaseListScreen(
          language = language,
          copy = taskCopy,
          initialSegment = route.segment,
          editingTask = route.editingTask,
          parties = parties,
          onBack = { subRoute = QuickSubRoute.Root },
          onSaveTask = { title, note, dueDateMillis, reminderTime, repeatRule, customerId, customerName, assigneeName ->
            val existing = route.editingTask
            if (existing == null) {
              onAddTask(title, note, dueDateMillis, reminderTime, repeatRule, customerId, customerName, assigneeName)
            } else {
              onUpdateTask(existing.id, title, note, dueDateMillis, reminderTime, repeatRule, customerId, customerName, assigneeName)
            }
            feedback.show(if (isBn) "কাজ সংরক্ষিত" else "Task saved") {
              subRoute = QuickSubRoute.Root
            }
          },
          onCreatePurchaseList = { listName ->
            onCreatePurchaseList(listName) { createdId ->
              feedback.show(if (isBn) "তালিকা তৈরি হয়েছে" else "List created") {
                subRoute = QuickSubRoute.PurchaseDetail(createdId, SubOrigin.TASK_BOOK)
              }
            }
          },
        )

        is QuickSubRoute.PurchaseDetail -> RenderPurchaseDetail(route.listId, SubOrigin.TASK_BOOK)

        is QuickSubRoute.PurchaseAddItem -> PurchaseListAddItemScreen(
          copy = stockCopy,
          parties = parties,
          onBack = { subRoute = QuickSubRoute.PurchaseDetail(route.listId, SubOrigin.TASK_BOOK) },
          onAdd = { name, qtyLabel, unit, supplierId, supplierName ->
            onAddPurchaseItem(route.listId, name, qtyLabel, unit, supplierId, supplierName)
            feedback.show(if (isBn) "যোগ হয়েছে" else "Added") {
              subRoute = QuickSubRoute.PurchaseDetail(route.listId, SubOrigin.TASK_BOOK)
            }
          },
        )

        else -> TaskBookScreen(
          language = language,
          copy = taskCopy,
          tasks = tasks,
          onBack = onBack,
          onOpenAddNew = { segment -> subRoute = QuickSubRoute.TaskAddEntry(segment, null) },
          onEditTask = { task -> subRoute = QuickSubRoute.TaskAddEntry(AddEntrySegment.TASK, task) },
          onToggleTask = onToggleTask,
          onDeleteTask = { id ->
            onDeleteTask(id)
            feedback.show(
              message = if (isBn) "মুছে ফেলা হয়েছে" else "Deleted",
              tone = FeedbackTone.DESTRUCTIVE,
              durationMillis = 560L,
            )
          },
        )
      }
    }

    QuickActionType.COLLECTION_MESSAGE -> {
      CollectionMessageFlow(
        language = language,
        shopName = shopName,
        ownerMobile = ownerMobile,
        parties = parties,
        transactions = transactions,
        tasks = tasks,
        onBack = onBack,
      )
    }
  }
}

@Composable
private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack) {
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
        contentDescription = "Back",
        tint = InkDark,
      )
    }
    Text(
      text = title.replace("\n", " "),
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      color = InkDark,
    )
  }
}

@Composable
private fun CollectionMessageScreen(
  language: AppLanguage,
  shopName: String,
  copy: DashboardCopy,
  parties: List<LedgerParty>,
  onBack: () -> Unit,
) {
  val dueCustomers = remember(parties) {
    parties.filter { it.partyType == PartyType.CUSTOMER.name && it.balance > 0.0 }
  }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  Scaffold(
    containerColor = SurfaceWhite,
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      SubScreenTopBar(title = copy.collectionMessage, onBack = onBack)

      if (dueCustomers.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(32.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = copy.collectionEmpty, color = InkSecondary, textAlign = TextAlign.Center)
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(dueCustomers, key = { it.id }) { customer ->
            val message = "${customer.name} - বাকি ${formatTaka(customer.balance, language)} - $shopName"
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = customer.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkDark,
                  )
                  Text(
                    text = formatTaka(customer.balance, language),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = DueRed,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = message, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                  onClick = {
                    clipboardManager.setText(AnnotatedString(message))
                    scope.launch { snackbarHostState.showSnackbar(copy.reminderCopied) }
                  },
                  shape = RoundedCornerShape(10.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(copy.copyReminder, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}
