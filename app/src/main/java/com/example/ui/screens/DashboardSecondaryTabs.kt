package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DashboardCopy
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.ShopOptions
import com.example.data.StockItem
import com.example.data.TransactionKind
import com.example.data.UserProfile
import com.example.data.addPartyCopyFor
import com.example.data.copyFor
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.data.registrationCopyFor
import com.example.ui.components.HisabKhataLogoBadge
import com.example.ui.components.HisabPullToRefreshBox
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseUser

private enum class TxDayFilter {
  TODAY,
  YESTERDAY,
  CUSTOM,
}

@Composable
fun TransactionsTab(
  shopName: String,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  notificationCount: Int,
  onShopEditClick: () -> Unit,
  onCloudClick: () -> Unit,
  onSupportClick: () -> Unit,
  onNotificationsClick: () -> Unit,
  onTransactionClick: (LedgerTransaction) -> Unit,
  language: AppLanguage = AppLanguage.BANGLA,
  isRefreshing: Boolean = false,
  onRefresh: () -> Unit = {},
) {
  val isBn = language == AppLanguage.BANGLA
  val addCopy = remember(language) { addPartyCopyFor(language) }
  var selectedFilter by remember { mutableStateOf(TxDayFilter.TODAY) }
  var customDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var showDateSheet by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }

  val partyMap = remember(parties) { parties.associateBy { it.id } }
  val nowMillis = remember(transactions) { System.currentTimeMillis() }

  val filteredTransactions = remember(transactions, selectedFilter, customDateMillis, searchQuery, nowMillis) {
    val q = searchQuery.trim().lowercase()
    transactions.filter { tx ->
      val txMillis = tx.createdAt?.toDate()?.time ?: nowMillis
      val matchesDay = when (selectedFilter) {
        TxDayFilter.TODAY -> isSameDayInDhaka(txMillis, nowMillis)
        TxDayFilter.YESTERDAY -> isYesterdayInDhaka(txMillis, nowMillis)
        TxDayFilter.CUSTOM -> isSameDayInDhaka(txMillis, customDateMillis)
      }
      val matchesSearch = q.isEmpty() ||
        tx.partyName.lowercase().contains(q) ||
        tx.note.lowercase().contains(q)
      matchesDay && matchesSearch
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite),
  ) {
    DashboardTopBar(
      appTitle = if (isBn) "লেনদেন হিসাব" else "Transaction ledger",
      shopName = shopName,
      selectedLanguage = language,
      notificationCount = notificationCount,
      onShopClick = onShopEditClick,
      onCloudClick = onCloudClick,
      onSupportClick = onSupportClick,
      onNotificationsClick = onNotificationsClick,
    )

    // Section title & count matching image_336b2af8.png
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = if (isBn) "লেনদেনের ইতিহাস" else "Transaction history",
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 17.5.sp,
        ),
        color = InkDark,
      )
      Text(
        text = if (isBn) {
          "${formatNumberFor(filteredTransactions.size, language)}টি লেনদেন"
        } else {
          val n = filteredTransactions.size
          "$n ${if (n == 1) "transaction" else "transactions"}"
        },
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = InkSecondary,
      )
    }

    // Filter pills: আজ | গতকাল | তারিখ
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      TxFilterPill(
        label = if (isBn) "আজ" else "Today",
        selected = selectedFilter == TxDayFilter.TODAY,
        onClick = { selectedFilter = TxDayFilter.TODAY },
        testTag = "tx_filter_today",
      )
      TxFilterPill(
        label = if (isBn) "গতকাল" else "Yesterday",
        selected = selectedFilter == TxDayFilter.YESTERDAY,
        onClick = { selectedFilter = TxDayFilter.YESTERDAY },
        testTag = "tx_filter_yesterday",
      )
      val datePillLabel = if (selectedFilter == TxDayFilter.CUSTOM) {
        formatBdDayMonth(customDateMillis, language)
      } else {
        if (isBn) "তারিখ" else "Date"
      }
      TxFilterPill(
        label = datePillLabel,
        selected = selectedFilter == TxDayFilter.CUSTOM,
        onClick = { showDateSheet = true },
        testTag = "tx_filter_date",
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Search field matching image_336b2af8.png
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = {
        Text(
          text = if (isBn) "নাম দিয়ে খুঁজুন" else "Search by name",
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
          color = InkSecondary,
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceWhite,
        unfocusedContainerColor = SurfaceWhite,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = MockupBezel,
        focusedTextColor = InkDark,
        unfocusedTextColor = InkDark,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .testTag("tx_search_input"),
    )

    Spacer(modifier = Modifier.height(12.dp))

    HisabPullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      if (filteredTransactions.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 54.dp),
          contentAlignment = Alignment.TopCenter,
        ) {
          Text(
            text = if (isBn) "এই দিনে কোনো লেনদেন নেই" else "No transactions on this day",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = InkSecondary,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filteredTransactions, key = { it.id }) { tx ->
          val party = partyMap[tx.partyId]
          val txMillis = tx.createdAt?.toDate()?.time ?: nowMillis
          val kindShort = formatTxKindShort(tx.kind, language)
          val dayLabel = formatBdDayLabel(txMillis, language, nowMillis)
          val time12 = formatBdTime12h(txMillis, language)
          val subtitle = listOf(kindShort, dayLabel, time12).filter { it.isNotBlank() }.joinToString(" · ")

          val isDueOrExpense = tx.kind == TransactionKind.DUE.name || tx.kind == TransactionKind.EXPENSE.name
          val amountColor = if (isDueOrExpense) DueRed else EmeraldPrimary
          val amountPrefix = when (tx.kind) {
            TransactionKind.DUE.name -> "+ "
            TransactionKind.SALE.name -> "+ "
            else -> "- "
          }

          Surface(
            onClick = { onTransactionClick(tx) },
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tx_item_${tx.id}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TxInitialAvatar(
                partyId = tx.partyId,
                partyName = tx.partyName,
                size = 44.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = tx.partyName,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                  ),
                  color = InkDark,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                  color = InkSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "$amountPrefix${formatTaka(tx.amount, language)}",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                  ),
                  color = amountColor,
                )
                val rightSub = if (party != null) {
                  val dueWord = if (isBn) "বাকি" else "Due"
                  "$dueWord ${formatTaka(party.balance.coerceAtLeast(0.0), language)}"
                } else {
                  tx.note.takeIf { it.isNotBlank() && it != "Opening due" }.orEmpty()
                }
                if (rightSub.isNotBlank()) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = rightSub,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
      }
    }
  }

  if (showDateSheet) {
    OldDueDateSheet(
      copy = addCopy,
      language = language,
      selectedDateMillis = if (selectedFilter == TxDayFilter.CUSTOM) customDateMillis else System.currentTimeMillis(),
      titleOverride = if (isBn) "তারিখে যান" else "Go to date",
      blockFutureDates = true,
      onDismiss = { showDateSheet = false },
      onDateSelected = { pickedMillis ->
        customDateMillis = pickedMillis
        selectedFilter = TxDayFilter.CUSTOM
        showDateSheet = false
      },
    )
  }
}

@Composable
private fun TxFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (selected) EmeraldPrimary else SurfaceWhite,
    shadowElevation = if (selected) 1.5.dp else 0.5.dp,
    border = if (selected) null else BorderStroke(1.dp, MockupBezel),
    modifier = Modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 14.5.sp,
        ),
        color = if (selected) SurfaceWhite else InkDark,
        maxLines = 1,
      )
    }
  }
}


