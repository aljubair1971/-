package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.DailyReportStore
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.SettingsStore
import com.example.data.StockHistoryEntry
import com.example.data.StockHistoryStore
import com.example.data.TransactionKind
import com.example.data.UserProfile
import com.example.data.copyFor
import com.example.data.dashboardCopyFor
import com.example.data.signOutUser
import com.example.ui.components.FeedbackTone
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.ShopDashboardViewModel
import com.google.firebase.auth.FirebaseUser

private enum class DashboardTab {
  CUSTOMERS,
  TRANSACTIONS,
  REPORTS,
  SETTINGS,
}

private enum class TopBarDialog {
  CLOUD,
  SUPPORT,
  NOTIFICATIONS,
}

private sealed interface ReportOverlay {
  data class Expense(val dateKey: String) : ReportOverlay
  data class Income(val dateKey: String) : ReportOverlay
  data class Purchase(val dateKey: String) : ReportOverlay
  data class DailyClosing(val dateKey: String) : ReportOverlay
  data object Monthly : ReportOverlay
}

private sealed interface SettingsOverlay {
  data object Shops : SettingsOverlay
  data object Staff : SettingsOverlay
  data object AddStaff : SettingsOverlay
  data object Backup : SettingsOverlay
  data object CancelRequests : SettingsOverlay
  data object ConnectedShops : SettingsOverlay
  data object BadDebts : SettingsOverlay
  data object PickBadDebtors : SettingsOverlay
  data object Archived : SettingsOverlay
  data object Promises : SettingsOverlay
  data object Sms : SettingsOverlay
}

/**
 * Main authenticated dashboard shell matching user screenshot image_824c6cda.png.
 */
@Composable
fun MainDashboardScreen(
  user: FirebaseUser,
  profile: UserProfile?,
  viewModel: ShopDashboardViewModel,
  selectedLanguage: AppLanguage,
  onLanguageSelected: (AppLanguage) -> Unit,
  onEditShopInfo: () -> Unit,
  onReplayOnboarding: () -> Unit,
  onSignedOut: () -> Unit,
) {
  val copy = dashboardCopyFor(selectedLanguage)
  val appCopy = copyFor(selectedLanguage)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val feedback = LocalSuccessFeedback.current
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val parties by viewModel.parties.collectAsStateWithLifecycle()
  val transactions by viewModel.transactions.collectAsStateWithLifecycle()
  val stockItems by viewModel.stockItems.collectAsStateWithLifecycle()
  val tasks by viewModel.tasks.collectAsStateWithLifecycle()
  val purchaseLists by viewModel.purchaseLists.collectAsStateWithLifecycle()
  val purchaseItems by viewModel.purchaseItems.collectAsStateWithLifecycle()
  val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
  val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
  val handleRefresh: () -> Unit = {
    viewModel.refreshData { DailyReportStore.refresh() }
  }

  var currentTab by remember { mutableStateOf(DashboardTab.CUSTOMERS) }
  var activeQuickAction by remember { mutableStateOf<QuickActionType?>(null) }
  var addPartyDialogType by remember { mutableStateOf<PartyType?>(null) }
  var batchAddDialogType by remember { mutableStateOf<PartyType?>(null) }
  var selectedParty by remember { mutableStateOf<LedgerParty?>(null) }
  var selectedTransaction by remember { mutableStateOf<LedgerTransaction?>(null) }
  var messageTransaction by remember { mutableStateOf<LedgerTransaction?>(null) }
  val reportStack = remember { mutableStateListOf<ReportOverlay>() }
  val settingsStack = remember { mutableStateListOf<SettingsOverlay>() }
  var showReminderTimeSheet by remember { mutableStateOf(false) }
  var showSecurityPinSheet by remember { mutableStateOf(false) }
  var topBarDialog by remember { mutableStateOf<TopBarDialog?>(null) }

  val settingsRevision by SettingsStore.revision.collectAsState()
  val badDebtIds = remember(settingsRevision) { SettingsStore.getBadDebts(context).map { it.partyId }.toSet() }
  val archivedIds = remember(settingsRevision) { SettingsStore.getArchivedCustomers(context).map { it.partyId }.toSet() }
  val activeParties = remember(parties, archivedIds, badDebtIds) {
    parties.filter { it.id !in archivedIds && it.id !in badDebtIds }
  }
  // Keep suppliers available in quick actions (stock/purchase) while hiding archived & bad-debt customers from collection reminders
  val quickActionParties = remember(parties, archivedIds, badDebtIds) {
    parties.filter {
      it.partyType == PartyType.SUPPLIER.name || (it.id !in archivedIds && it.id !in badDebtIds)
    }
  }

  val lowStockCount = remember(stockItems) {
    stockItems.count { it.lowStockThreshold > 0.0 && it.quantity <= it.lowStockThreshold }
  }
  val pendingTasksCount = remember(tasks) { tasks.count { !it.completed } }
  val notificationCount = lowStockCount + pendingTasksCount

  val shopName = profile?.shopName?.takeIf { it.isNotBlank() } ?: appCopy.appName

  LaunchedEffect(errorMessage) {
    errorMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearError()
    }
  }

  val openQuick = activeQuickAction
  if (openQuick != null) {
    QuickActionScreenHost(
      action = openQuick,
      language = selectedLanguage,
      shopName = shopName,
      copy = copy,
      stockItems = stockItems,
      tasks = tasks,
      purchaseLists = purchaseLists,
      purchaseItems = purchaseItems,
      parties = quickActionParties,
      transactions = transactions,
      ownerMobile = profile?.mobileNumber.orEmpty(),
      onBack = { activeQuickAction = null },
      onAddStock = viewModel::addStockItem,
      onUpdateStock = viewModel::updateStockItem,
      onAdjustStock = viewModel::adjustStockQuantity,
      onDeleteStock = viewModel::deleteStockItem,
      onRecordShopExpense = { amount, note ->
        viewModel.addShopTransaction(com.example.data.TransactionKind.EXPENSE, amount, note)
      },
      onRecordSupplierDue = { supplier, amount, note ->
        viewModel.recordPartyTransaction(supplier, com.example.data.TransactionKind.DUE, amount, note)
      },
      onAddTask = viewModel::addTask,
      onUpdateTask = viewModel::updateTask,
      onToggleTask = viewModel::toggleTask,
      onDeleteTask = viewModel::deleteTask,
      onCreatePurchaseList = viewModel::createPurchaseList,
      onRenamePurchaseList = viewModel::renamePurchaseList,
      onSetPurchaseListFinished = viewModel::setPurchaseListFinished,
      onCopyPurchaseList = viewModel::copyPurchaseList,
      onDeletePurchaseList = viewModel::deletePurchaseList,
      onAddPurchaseItem = viewModel::addPurchaseItem,
      onTogglePurchaseItem = viewModel::togglePurchaseItem,
      onDeletePurchaseItem = viewModel::deletePurchaseItem,
      isRefreshing = isRefreshing,
      onRefresh = handleRefresh,
    )
    return
  }

  val openBatch = batchAddDialogType
  if (openBatch != null) {
    OldLedgerImportFlow(
      initialPartyType = openBatch,
      language = selectedLanguage,
      onBack = { batchAddDialogType = null },
      onSaveBatch = { partyType, entries, dueNote ->
        viewModel.addPartiesBatchDetailed(
          partyType = partyType,
          entries = entries,
          dueNote = dueNote,
          onSuccess = {
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "যোগ হয়েছে" else "Added"
            feedback.show(msg) {
              batchAddDialogType = null
            }
          },
        )
      },
    )
    return
  }

  val openAddParty = addPartyDialogType
  if (openAddParty != null) {
    AddPartyScreen(
      partyType = openAddParty,
      language = selectedLanguage,
      onBack = { addPartyDialogType = null },
      onOpenBatchImport = {
        addPartyDialogType = null
        batchAddDialogType = openAddParty
      },
      onSaveParty = { name, mobile, address, localPhotoPath ->
        viewModel.addParty(
          partyType = openAddParty,
          name = name,
          mobile = mobile,
          address = address,
          openingDue = 0.0,
          onCreated = { partyId ->
            if (!localPhotoPath.isNullOrBlank()) {
              com.example.data.PartyPhotoStore.attachPhoto(context, partyId, localPhotoPath)
            }
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "যোগ হয়েছে" else "Added"
            feedback.show(msg) {
              addPartyDialogType = null
            }
          },
        )
      },
    )
    return
  }

  val openParty = selectedParty
  if (openParty != null) {
    val liveParty = parties.firstOrNull { it.id == openParty.id } ?: openParty
    PartyDetailScreen(
      party = liveParty,
      transactions = transactions,
      language = selectedLanguage,
      onBack = { selectedParty = null },
      onRecordTransaction = { kind, amount, txNote ->
        viewModel.recordPartyTransaction(liveParty, kind, amount, txNote)
        val msg = if (selectedLanguage == AppLanguage.BANGLA) "সংরক্ষণ হয়েছে" else "Saved"
        feedback.show(msg, durationMillis = 560L)
      },
      onCreatePromiseTask = { taskTitle, dueDateMillis ->
        viewModel.addTask(
          title = taskTitle,
          dueDateMillis = dueDateMillis,
          customerId = liveParty.id,
          customerName = liveParty.name,
        )
        val msg = if (selectedLanguage == AppLanguage.BANGLA) "কাজ সংরক্ষিত" else "Task saved"
        feedback.show(msg, durationMillis = 560L)
      },
      onDeleteParty = {
        viewModel.deleteParty(liveParty.id)
        val msg = if (selectedLanguage == AppLanguage.BANGLA) "মুছে ফেলা হয়েছে" else "Deleted"
        feedback.show(msg, tone = FeedbackTone.DESTRUCTIVE) {
          selectedParty = null
        }
      },
    )
    return
  }

  val openTxMsg = messageTransaction
  if (openTxMsg != null) {
    val liveTx = transactions.firstOrNull { it.id == openTxMsg.id } ?: openTxMsg
    val liveParty = parties.firstOrNull { it.id == liveTx.partyId }
    TransactionMessageScreen(
      transaction = liveTx,
      party = liveParty,
      shopName = shopName,
      ownerMobile = profile?.mobileNumber.orEmpty(),
      language = selectedLanguage,
      onBack = { messageTransaction = null },
    )
    return
  }

  val openTx = selectedTransaction
  if (openTx != null) {
    val liveTx = transactions.firstOrNull { it.id == openTx.id } ?: openTx
    val liveParty = parties.firstOrNull { it.id == liveTx.partyId }
    TransactionEntryDetailScreen(
      transaction = liveTx,
      party = liveParty,
      language = selectedLanguage,
      onBack = { selectedTransaction = null },
      onSendMessage = { tx -> messageTransaction = tx },
      onUpdate = { newAmount, newNote, newDateMillis ->
        viewModel.updateTransaction(
          transaction = liveTx,
          newAmount = newAmount,
          newNote = newNote,
          newDateMillis = newDateMillis,
          onSuccess = {
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "সংশোধন হয়েছে" else "Updated"
            feedback.show(msg) {
              selectedTransaction = null
            }
          },
        )
      },
      onDelete = {
        viewModel.deleteTransaction(
          transaction = liveTx,
          onSuccess = {
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "বাতিল হয়েছে" else "Cancelled"
            feedback.show(msg, tone = FeedbackTone.DESTRUCTIVE) {
              selectedTransaction = null
            }
          },
        )
      },
    )
    return
  }

  val topReport = reportStack.lastOrNull()
  if (topReport != null) {
    val popReport = {
      if (reportStack.isNotEmpty()) reportStack.removeAt(reportStack.lastIndex)
    }
    when (topReport) {
      is ReportOverlay.Expense -> {
        ExpenseAddScreen(
          language = selectedLanguage,
          dateKey = topReport.dateKey,
          onClose = { popReport() },
          onSaveExpense = { amount, category, source, note, addAnother ->
            DailyReportStore.addEntry(
              context = context,
              dateKey = topReport.dateKey,
              kind = DailyReportStore.KIND_EXPENSE,
              amount = amount,
              category = category,
              source = source,
              note = note,
            )
            val fullNote = listOf(category, note).filter { it.isNotBlank() }.joinToString(" · ")
            if (source == DailyReportStore.SOURCE_CASH) {
              viewModel.addShopTransaction(TransactionKind.EXPENSE, amount, fullNote)
            }
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "খরচ যোগ হয়েছে" else "Expense added"
            if (addAnother) {
              feedback.show(msg, durationMillis = 520L)
            } else {
              feedback.show(msg) { popReport() }
            }
          },
        )
      }

      is ReportOverlay.Income -> {
        IncomeAddScreen(
          language = selectedLanguage,
          dateKey = topReport.dateKey,
          onClose = { popReport() },
          onSaveIncome = { amount, category, source, note, addAnother ->
            DailyReportStore.addEntry(
              context = context,
              dateKey = topReport.dateKey,
              kind = DailyReportStore.KIND_INCOME,
              amount = amount,
              category = category,
              source = source,
              note = note,
            )
            val fullNote = listOf(category, note).filter { it.isNotBlank() }.joinToString(" · ")
            if (source == DailyReportStore.SOURCE_CASH) {
              viewModel.addShopTransaction(TransactionKind.SALE, amount, fullNote)
            }
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "আয় যোগ হয়েছে" else "Income added"
            if (addAnother) {
              feedback.show(msg, durationMillis = 520L)
            } else {
              feedback.show(msg) { popReport() }
            }
          },
        )
      }

      is ReportOverlay.Purchase -> {
        val todayPurchases = DailyReportStore.getAllEntries(context)
          .filter { it.dateKey == topReport.dateKey && it.kind == DailyReportStore.KIND_PURCHASE }
          .sumOf { it.amount }
        val suppliers = parties.filter { it.partyType == PartyType.SUPPLIER.name }
        PurchaseAddScreen(
          language = selectedLanguage,
          initialDateKey = topReport.dateKey,
          todayPurchaseTotal = todayPurchases,
          suppliers = suppliers,
          stockItems = stockItems,
          onClose = { popReport() },
          onOpenDailyClosing = { key ->
            reportStack.add(ReportOverlay.DailyClosing(key))
          },
          onSavePurchase = { dateKey, amount, source, supplier, note, stockLines, addAnother ->
            DailyReportStore.addEntry(
              context = context,
              dateKey = dateKey,
              kind = DailyReportStore.KIND_PURCHASE,
              amount = amount,
              category = if (selectedLanguage == AppLanguage.BANGLA) "মাল কেনা" else "Stock purchase",
              source = source,
              note = note,
              supplierId = supplier?.id.orEmpty(),
              supplierName = supplier?.name.orEmpty(),
            )
            stockLines.forEach { line ->
              viewModel.adjustStockQuantity(line.item, line.quantity)
              StockHistoryStore.addEntry(
                context = context,
                itemId = line.item.id,
                entry = StockHistoryEntry(
                  kind = StockHistoryStore.KIND_RECEIVE,
                  qtyText = formatPlainAmountInput(line.quantity, selectedLanguage),
                  unit = line.item.unit,
                  timestampMillis = System.currentTimeMillis(),
                  note = note,
                ),
              )
            }
            if (source == DailyReportStore.SOURCE_DUE && supplier != null) {
              viewModel.recordPartyTransaction(
                supplier,
                TransactionKind.DUE,
                amount,
                note.ifBlank { if (selectedLanguage == AppLanguage.BANGLA) "মাল কেনা" else "Stock purchase" },
              )
            } else if (source == DailyReportStore.SOURCE_CASH) {
              viewModel.addShopTransaction(
                TransactionKind.EXPENSE,
                amount,
                note.ifBlank { if (selectedLanguage == AppLanguage.BANGLA) "মাল কেনা" else "Stock purchase" },
              )
            }
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "সংরক্ষণ হয়েছে" else "Saved"
            if (addAnother) {
              feedback.show(msg, durationMillis = 520L)
            } else {
              feedback.show(msg) { popReport() }
            }
          },
        )
      }

      is ReportOverlay.DailyClosing -> {
        DailyClosingScreen(
          initialDateKey = topReport.dateKey,
          transactions = transactions,
          language = selectedLanguage,
          onBack = { popReport() },
          onChangeDate = { newKey ->
            if (reportStack.isNotEmpty()) {
              reportStack[reportStack.lastIndex] = ReportOverlay.DailyClosing(newKey)
            }
          },
          onAddExpenseClick = { key -> reportStack.add(ReportOverlay.Expense(key)) },
          onAddIncomeClick = { key -> reportStack.add(ReportOverlay.Income(key)) },
          onBuyStockClick = { key -> reportStack.add(ReportOverlay.Purchase(key)) },
          onSaved = {
            val msg = if (selectedLanguage == AppLanguage.BANGLA) "সংরক্ষণ হয়েছে" else "Saved"
            feedback.show(msg) { popReport() }
          },
        )
      }

      ReportOverlay.Monthly -> {
        MonthlyReportScreen(
          parties = activeParties,
          transactions = transactions,
          shopName = shopName,
          language = selectedLanguage,
          notificationCount = notificationCount,
          onBack = { popReport() },
          onNotificationsClick = { topBarDialog = TopBarDialog.NOTIFICATIONS },
          onAddExpenseClick = { key -> reportStack.add(ReportOverlay.Expense(key)) },
          onAddIncomeClick = { key -> reportStack.add(ReportOverlay.Income(key)) },
          onOpenDayClosing = { key -> reportStack.add(ReportOverlay.DailyClosing(key)) },
          isRefreshing = isRefreshing,
          onRefresh = handleRefresh,
        )
      }
    }
    return
  }

  val topSettings = settingsStack.lastOrNull()
  if (topSettings != null) {
    val popSettings: () -> Unit = {
      if (settingsStack.isNotEmpty()) settingsStack.removeAt(settingsStack.lastIndex)
    }
    when (topSettings) {
      SettingsOverlay.Shops -> ShopSwitchScreen(
        shopName = shopName,
        parties = parties,
        transactions = transactions,
        language = selectedLanguage,
        onBack = popSettings,
        onEditCurrentShop = {
          settingsStack.clear()
          onEditShopInfo()
        },
      )
      SettingsOverlay.Staff -> StaffListScreen(
        language = selectedLanguage,
        onBack = popSettings,
        onAddStaff = { settingsStack.add(SettingsOverlay.AddStaff) },
      )
      SettingsOverlay.AddStaff -> AddStaffScreen(
        language = selectedLanguage,
        onBack = popSettings,
        onSaved = {
          feedback.show(if (selectedLanguage == AppLanguage.BANGLA) "সংরক্ষণ হয়েছে" else "Saved") {
            popSettings()
          }
        },
      )
      SettingsOverlay.Backup -> ShopBackupScreen(
        shopName = shopName,
        parties = parties,
        transactions = transactions,
        stockItems = stockItems,
        tasks = tasks,
        purchaseLists = purchaseLists,
        purchaseItems = purchaseItems,
        language = selectedLanguage,
        onBack = popSettings,
      )
      SettingsOverlay.CancelRequests -> CancelRequestsScreen(
        language = selectedLanguage,
        onBack = popSettings,
      )
      SettingsOverlay.ConnectedShops -> ConnectedShopsScreen(
        language = selectedLanguage,
        onBack = popSettings,
      )
      SettingsOverlay.BadDebts -> BadDebtListScreen(
        parties = parties,
        language = selectedLanguage,
        onBack = popSettings,
        onPickBadDebtors = { settingsStack.add(SettingsOverlay.PickBadDebtors) },
      )
      SettingsOverlay.PickBadDebtors -> PickBadDebtorsScreen(
        parties = parties,
        language = selectedLanguage,
        onBack = popSettings,
        onMarked = {
          feedback.show(if (selectedLanguage == AppLanguage.BANGLA) "অনাদায়ীতে রাখা হয়েছে" else "Marked bad debt") {
            popSettings()
          }
        },
      )
      SettingsOverlay.Archived -> ArchivedCustomersScreen(
        parties = parties,
        language = selectedLanguage,
        onBack = popSettings,
        onDeletePartyPermanently = { id ->
          viewModel.deleteParty(id)
          feedback.show(
            message = if (selectedLanguage == AppLanguage.BANGLA) "মুছে ফেলা হয়েছে" else "Deleted",
            tone = FeedbackTone.DESTRUCTIVE,
            durationMillis = 560L,
          )
        },
      )
      SettingsOverlay.Promises -> PaymentPromisesScreen(
        tasks = tasks,
        language = selectedLanguage,
        onBack = popSettings,
        onToggleTaskDone = { task ->
          viewModel.toggleTask(task)
          feedback.show(if (selectedLanguage == AppLanguage.BANGLA) "সম্পন্ন" else "Done", durationMillis = 520L)
        },
      )
      SettingsOverlay.Sms -> SmsSettingsScreen(
        shopName = shopName,
        language = selectedLanguage,
        onBack = popSettings,
      )
    }
    return
  }

  BackHandler(enabled = currentTab != DashboardTab.CUSTOMERS) {
    currentTab = DashboardTab.CUSTOMERS
  }

  Scaffold(
    containerColor = SurfaceWhite,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    bottomBar = {
      DashboardBottomBar(
        currentTab = currentTab,
        copy = copy,
        onTabSelected = { currentTab = it },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding(),
    ) {
      AnimatedContent(
        targetState = currentTab,
        transitionSpec = {
          val forward = targetState.ordinal >= initialState.ordinal
          val slideIn = slideInHorizontally(
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> if (forward) fullWidth / 14 else -fullWidth / 14 },
          ) + fadeIn(animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing))
          val slideOut = slideOutHorizontally(
            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 16 else fullWidth / 16 },
          ) + fadeOut(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing))
          (slideIn togetherWith slideOut).using(SizeTransform(clip = false))
        },
        label = "dashboard_tab_transition",
      ) { tab ->
        when (tab) {
        DashboardTab.CUSTOMERS -> DashboardHomeTab(
          appTitle = appCopy.appName,
          shopName = shopName,
          selectedLanguage = selectedLanguage,
          copy = copy,
          parties = activeParties,
          notificationCount = notificationCount,
          onShopEditClick = onEditShopInfo,
          onCloudClick = { topBarDialog = TopBarDialog.CLOUD },
          onSupportClick = { topBarDialog = TopBarDialog.SUPPORT },
          onNotificationsClick = { topBarDialog = TopBarDialog.NOTIFICATIONS },
          onQuickAction = { activeQuickAction = it },
          onAddSingleParty = { addPartyDialogType = it },
          onAddBatchParties = { batchAddDialogType = it },
          onPartyClick = { selectedParty = it },
          isRefreshing = isRefreshing,
          onRefresh = handleRefresh,
        )

        DashboardTab.TRANSACTIONS -> TransactionsTab(
          shopName = shopName,
          parties = parties,
          transactions = transactions,
          notificationCount = notificationCount,
          onShopEditClick = onEditShopInfo,
          onCloudClick = { topBarDialog = TopBarDialog.CLOUD },
          onSupportClick = { topBarDialog = TopBarDialog.SUPPORT },
          onNotificationsClick = { topBarDialog = TopBarDialog.NOTIFICATIONS },
          onTransactionClick = { selectedTransaction = it },
          language = selectedLanguage,
          isRefreshing = isRefreshing,
          onRefresh = handleRefresh,
        )

        DashboardTab.REPORTS -> ReportsTab(
          shopName = shopName,
          parties = activeParties,
          transactions = transactions,
          notificationCount = notificationCount,
          language = selectedLanguage,
          onShopEditClick = onEditShopInfo,
          onCloudClick = { topBarDialog = TopBarDialog.CLOUD },
          onSupportClick = { topBarDialog = TopBarDialog.SUPPORT },
          onNotificationsClick = { topBarDialog = TopBarDialog.NOTIFICATIONS },
          onOpenMonthlyReport = { reportStack.add(ReportOverlay.Monthly) },
          onOpenDailyClosing = { key -> reportStack.add(ReportOverlay.DailyClosing(key)) },
          onAddExpense = { key -> reportStack.add(ReportOverlay.Expense(key)) },
          onAddIncome = { key -> reportStack.add(ReportOverlay.Income(key)) },
          onBuyStock = { key -> reportStack.add(ReportOverlay.Purchase(key)) },
          onPartyClick = { selectedParty = it },
          onSendReminderClick = { activeQuickAction = QuickActionType.COLLECTION_MESSAGE },
          isRefreshing = isRefreshing,
          onRefresh = handleRefresh,
        )

        DashboardTab.SETTINGS -> SettingsTab(
          user = user,
          profile = profile,
          selectedLanguage = selectedLanguage,
          shopName = shopName,
          stockItems = stockItems,
          purchaseLists = purchaseLists,
          notificationCount = notificationCount,
          isRefreshing = isRefreshing,
          onRefresh = handleRefresh,
          onShopEditClick = onEditShopInfo,
          onCloudClick = { topBarDialog = TopBarDialog.CLOUD },
          onSupportClick = { topBarDialog = TopBarDialog.SUPPORT },
          onNotificationsClick = { topBarDialog = TopBarDialog.NOTIFICATIONS },
          onLanguageSelected = onLanguageSelected,
          onOpenShops = { settingsStack.add(SettingsOverlay.Shops) },
          onOpenStaff = { settingsStack.add(SettingsOverlay.Staff) },
          onOpenBackup = { settingsStack.add(SettingsOverlay.Backup) },
          onOpenCancelRequests = { settingsStack.add(SettingsOverlay.CancelRequests) },
          onOpenConnectedShops = { settingsStack.add(SettingsOverlay.ConnectedShops) },
          onOpenBadDebts = { settingsStack.add(SettingsOverlay.BadDebts) },
          onOpenArchived = { settingsStack.add(SettingsOverlay.Archived) },
          onOpenPromises = { settingsStack.add(SettingsOverlay.Promises) },
          onOpenTaskBook = { activeQuickAction = QuickActionType.TASK_BOOK },
          onOpenStock = { activeQuickAction = QuickActionType.STOCK },
          onOpenPurchaseList = { activeQuickAction = QuickActionType.PURCHASE_LIST },
          onOpenMonthlyReport = { reportStack.add(ReportOverlay.Monthly) },
          onOpenCollectionMessages = { activeQuickAction = QuickActionType.COLLECTION_MESSAGE },
          onOpenSms = { settingsStack.add(SettingsOverlay.Sms) },
          onOpenReminderTimePicker = { showReminderTimeSheet = true },
          onOpenPinSheet = { showSecurityPinSheet = true },
          onSignOut = {
            signOutUser(
              credentialManager = credentialManager,
              scope = scope,
              onSignOutComplete = onSignedOut,
            )
          },
        )
      }
      }
    }
  }

  topBarDialog?.let { dialogType ->
    val (title, body) = when (dialogType) {
      TopBarDialog.CLOUD -> copy.cloudBackupTitle to copy.cloudBackupDesc
      TopBarDialog.SUPPORT -> copy.helpTitle to copy.helpDesc
      TopBarDialog.NOTIFICATIONS -> {
        val summary = buildString {
          if (lowStockCount > 0) append("• ${copy.lowStockBadge}: $lowStockCount\n")
          if (pendingTasksCount > 0) append("• ${copy.taskBook}: $pendingTasksCount\n")
        }.ifBlank { copy.notificationsEmpty }
        copy.notificationsTitle to summary.trim()
      }
    }
    SimpleInfoDialog(
      title = title,
      body = body,
      closeText = copy.closeButton,
      onDismiss = { topBarDialog = null },
    )
  }

  if (showReminderTimeSheet) {
    ReminderTimePickerSheet(
      language = selectedLanguage,
      onDismiss = { showReminderTimeSheet = false },
      onSaved = {
        showReminderTimeSheet = false
        feedback.show(if (selectedLanguage == AppLanguage.BANGLA) "সময় সেভ হয়েছে" else "Time saved", durationMillis = 560L)
      },
    )
  }

  if (showSecurityPinSheet) {
    SecurityPinSheet(
      language = selectedLanguage,
      onDismiss = { showSecurityPinSheet = false },
      onCompleted = { msg ->
        showSecurityPinSheet = false
        feedback.show(msg, durationMillis = 620L)
      },
    )
  }
}

@Composable
private fun DashboardBottomBar(
  currentTab: DashboardTab,
  copy: com.example.data.DashboardCopy,
  onTabSelected: (DashboardTab) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SurfaceWhite)
      .navigationBarsPadding(),
  ) {
    HorizontalDivider(color = MockupBezel, thickness = 1.dp)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceAround,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BottomNavItem(
        icon = Icons.Outlined.Group,
        label = copy.tabCustomers,
        selected = currentTab == DashboardTab.CUSTOMERS,
        onClick = { onTabSelected(DashboardTab.CUSTOMERS) },
        modifier = Modifier.weight(1f),
        testTag = "nav_customers",
      )
      BottomNavItem(
        icon = Icons.Outlined.SwapVert,
        label = copy.tabTransactions,
        selected = currentTab == DashboardTab.TRANSACTIONS,
        onClick = { onTabSelected(DashboardTab.TRANSACTIONS) },
        modifier = Modifier.weight(1f),
        testTag = "nav_transactions",
      )
      BottomNavItem(
        icon = Icons.Outlined.Leaderboard,
        label = copy.tabReports,
        selected = currentTab == DashboardTab.REPORTS,
        onClick = { onTabSelected(DashboardTab.REPORTS) },
        modifier = Modifier.weight(1f),
        testTag = "nav_reports",
      )
      BottomNavItem(
        icon = Icons.Outlined.Tune,
        label = copy.tabSettings,
        selected = currentTab == DashboardTab.SETTINGS,
        onClick = { onTabSelected(DashboardTab.SETTINGS) },
        modifier = Modifier.weight(1f),
        testTag = "nav_settings",
      )
    }
  }
}

@Composable
private fun BottomNavItem(
  icon: ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  val pillColor by animateColorAsState(
    targetValue = if (selected) MintContainer else Color.Transparent,
    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
    label = "nav_pill_color",
  )
  val pillWidth by animateDpAsState(
    targetValue = if (selected) 64.dp else 36.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "nav_pill_width",
  )
  val contentColor by animateColorAsState(
    targetValue = if (selected) EmeraldPrimary else InkSecondary,
    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
    label = "nav_content_color",
  )
  val iconScale by animateFloatAsState(
    targetValue = if (selected) 1.07f else 1.0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "nav_icon_scale",
  )

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .width(pillWidth)
        .height(34.dp)
        .clip(RoundedCornerShape(50))
        .background(pillColor),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier
          .size(23.dp)
          .scale(iconScale),
      )
    }
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      ),
      color = contentColor,
      maxLines = 1,
    )
  }
}
