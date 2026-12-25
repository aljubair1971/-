package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DailyReportStore
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.TransactionKind
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.ui.components.HisabPullToRefreshBox
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.MockupPill
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.util.Calendar

private val ChartDueRed = Color(0xFFE06E66)
private val ChartAmber = Color(0xFFF4B94F)
private val SoftAmberPillBg = Color(0xFFFFF4DC)
private val SoftAmberPillInk = Color(0xFF9E6B00)
private val SoftRedBtnBg = Color(0xFFFFF6F5)
private val SoftMintBtnBg = Color(0xFFF1FAF5)

private enum class ReportChartTab {
  DUE_COLLECTED,
  INCOME_EXPENSE,
  SALES,
}

private data class DayChartBucket(
  val dateKey: String,
  val dayLabel: String,
  val fullDayLabel: String,
  val slashDate: String,
  val isToday: Boolean,
  val dueGiven: Double,
  val collected: Double,
  val cashSale: Double,
  val otherIncome: Double,
  val expense: Double,
  val purchase: Double,
  val cashCounted: Boolean,
)

private val chartWeekdaysBn = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")
private val chartWeekdaysEn = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

/**
 * Redesigned Reports tab matching user screenshots
 * (image_562f524c.png, image_951b18c7.png, image_aa107627.png).
 */
@Composable
fun ReportsTab(
  shopName: String,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  notificationCount: Int,
  language: AppLanguage,
  onShopEditClick: () -> Unit,
  onCloudClick: () -> Unit,
  onSupportClick: () -> Unit,
  onNotificationsClick: () -> Unit,
  onOpenMonthlyReport: () -> Unit,
  onOpenDailyClosing: (String) -> Unit,
  onAddExpense: (String) -> Unit,
  onAddIncome: (String) -> Unit,
  onBuyStock: (String) -> Unit,
  onPartyClick: (LedgerParty) -> Unit,
  onSendReminderClick: (LedgerParty) -> Unit,
  isRefreshing: Boolean = false,
  onRefresh: () -> Unit = {},
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val storeRevision by DailyReportStore.revision.collectAsState()

  var activeChartTab by remember { mutableStateOf(ReportChartTab.DUE_COLLECTED) }
  var weekOffset by remember { mutableIntStateOf(0) } // 0 = ending today, -1 = previous 7 days
  var selectedDayIndex by remember { mutableIntStateOf(6) } // default rightmost day ("আজ")

  val nowCal = remember { Calendar.getInstance(DailyReportStore.bdTimeZone) }
  val todayKey = remember { DailyReportStore.dateKeyOf(nowCal.timeInMillis) }
  val currentDayOfMonth = remember { nowCal.get(Calendar.DAY_OF_MONTH) }
  val monthPrefix = remember {
    String.format(java.util.Locale.US, "%04d-%02d-", nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH) + 1)
  }

  val allEntries = remember(storeRevision) { DailyReportStore.getAllEntries(context) }
  val allClosings = remember(storeRevision) { DailyReportStore.getAllClosings(context) }
  val latestClosing = remember(storeRevision) { DailyReportStore.getLatestCountedClosing(context) }

  val closedDaysThisMonth = remember(allClosings, monthPrefix) {
    allClosings.filterKeys { it.startsWith(monthPrefix) }.values.count { it.countedCash != null }
  }
  val todayCounted = allClosings[todayKey]?.countedCash != null

  // Today metrics
  val todayTx = remember(transactions, todayKey) {
    transactions.filter { tx ->
      val ms = tx.createdAt?.toDate()?.time ?: return@filter false
      DailyReportStore.dateKeyOf(ms) == todayKey
    }
  }
  val todayDueGiven = remember(todayTx) {
    todayTx.filter { it.kind == TransactionKind.DUE.name && it.partyType == PartyType.CUSTOMER.name }.sumOf { it.amount }
  }
  val todayCollected = remember(todayTx) {
    todayTx.filter { it.kind == TransactionKind.PAYMENT.name && it.partyType == PartyType.CUSTOMER.name }.sumOf { it.amount }
  }
  val todayCashSale = remember(todayTx) {
    todayTx.filter { it.kind == TransactionKind.SALE.name }.sumOf { it.amount }
  }
  val todaySalesTotal = todayCashSale + todayDueGiven

  val customers = remember(parties) { parties.filter { it.partyType == PartyType.CUSTOMER.name } }
  val suppliers = remember(parties) { parties.filter { it.partyType == PartyType.SUPPLIER.name } }
  val totalCustomerDue = remember(customers) { customers.sumOf { it.balance.coerceAtLeast(0.0) } }
  val dueCustomerCount = remember(customers) { customers.count { it.balance > 0.0 } }
  val totalSupplierDue = remember(suppliers) { suppliers.sumOf { it.balance.coerceAtLeast(0.0) } }
  val dueSupplierCount = remember(suppliers) { suppliers.count { it.balance > 0.0 } }

  val topDueCustomers = remember(customers) {
    customers.filter { it.balance > 0.0 }.sortedByDescending { it.balance }.take(5)
  }

  // Build 7-day rolling buckets
  val buckets = remember(transactions, allEntries, allClosings, weekOffset, language) {
    val endCal = Calendar.getInstance(DailyReportStore.bdTimeZone).apply {
      add(Calendar.DAY_OF_YEAR, weekOffset * 7)
    }
    buildList {
      for (i in 6 downTo 0) {
        val c = (endCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }
        val key = DailyReportStore.dateKeyOf(c.timeInMillis)
        val isToday = key == todayKey
        val wd = if (isBn) chartWeekdaysBn[c.get(Calendar.DAY_OF_WEEK) - 1] else chartWeekdaysEn[c.get(Calendar.DAY_OF_WEEK) - 1]
        val dayShort = if (isToday) (if (isBn) "আজ" else "Today") else wd
        val dayTx = transactions.filter { tx ->
          val ms = tx.createdAt?.toDate()?.time ?: return@filter false
          DailyReportStore.dateKeyOf(ms) == key
        }
        val dayEnt = allEntries.filter { it.dateKey == key }
        add(
          DayChartBucket(
            dateKey = key,
            dayLabel = dayShort,
            fullDayLabel = wd,
            slashDate = formatBdDateSlash(c.timeInMillis, language),
            isToday = isToday,
            dueGiven = dayTx.filter { it.kind == TransactionKind.DUE.name && it.partyType == PartyType.CUSTOMER.name }.sumOf { it.amount },
            collected = dayTx.filter { it.kind == TransactionKind.PAYMENT.name && it.partyType == PartyType.CUSTOMER.name }.sumOf { it.amount },
            cashSale = dayTx.filter { it.kind == TransactionKind.SALE.name }.sumOf { it.amount },
            otherIncome = dayEnt.filter { it.kind == DailyReportStore.KIND_INCOME }.sumOf { it.amount },
            expense = dayEnt.filter { it.kind == DailyReportStore.KIND_EXPENSE }.sumOf { it.amount },
            purchase = dayEnt.filter { it.kind == DailyReportStore.KIND_PURCHASE }.sumOf { it.amount },
            cashCounted = allClosings[key]?.countedCash != null,
          ),
        )
      }
    }
  }

  val selectedBucket = buckets.getOrElse(selectedDayIndex.coerceIn(0, 6)) { buckets.last() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite),
  ) {
    DashboardTopBar(
      appTitle = if (isBn) "লেনদেন হিসাব" else "Reports",
      shopName = shopName,
      selectedLanguage = language,
      notificationCount = notificationCount,
      onShopClick = onShopEditClick,
      onCloudClick = onCloudClick,
      onSupportClick = onSupportClick,
      onNotificationsClick = onNotificationsClick,
    )

    HisabPullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
      // 1. দোকানের হিসাব summary card
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = SurfaceWhite,
          shadowElevation = 2.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (isBn) "দোকানের হিসাব" else "Shop summary",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.5.sp),
                color = InkDark,
                modifier = Modifier.weight(1f),
              )
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(MintContainer)
                  .clickable(onClick = onOpenMonthlyReport)
                  .padding(horizontal = 10.dp, vertical = 6.dp)
                  .testTag("reports_monthly_badge"),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (isBn) {
                    "${formatNumberFor(currentDayOfMonth, language)} দিনের মধ্যে ${formatNumberFor(closedDaysThisMonth, language)} দিন লেখা"
                  } else {
                    "$closedDaysThisMonth of $currentDayOfMonth days logged"
                  },
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                  color = EmeraldPrimary,
                )
              }
              Spacer(modifier = Modifier.width(2.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier
                  .size(20.dp)
                  .clickable(onClick = onOpenMonthlyReport),
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2-column split (আজকের বিক্রয় | বর্তমান দোকানের ক্যাশ)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isBn) "আজকের বিক্রয়" else "Today's sales",
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                  color = InkSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatTaka(todaySalesTotal, language),
                  style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp),
                  color = InkDark,
                )
                val salesSub = if (todayCashSale <= 0.0) {
                  if (isBn) "শুধু বাকিতে" else "Due only"
                } else {
                  if (isBn) "নগদ + বাকিতে" else "Cash + Due"
                }
                Text(
                  text = salesSub,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                  color = InkSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onOpenDailyClosing(todayKey) }
                    .testTag("reports_daily_closing_trigger"),
                ) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = if (todayCounted) MintContainer else SoftAmberPillBg,
                  ) {
                    Text(
                      text = if (todayCounted) {
                        if (isBn) "বাক্স গোনা হয়েছে" else "Box counted"
                      } else {
                        if (isBn) "বাক্স গোনা হয়নি" else "Not counted"
                      },
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                      color = if (todayCounted) EmeraldPrimary else SoftAmberPillInk,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                  Text(
                    text = if (isBn) "লিখুন ›" else "Log ›",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                    color = EmeraldPrimary,
                  )
                }
              }

              Box(
                modifier = Modifier
                  .padding(horizontal = 12.dp)
                  .width(1.dp)
                  .height(82.dp)
                  .background(MockupBezel),
              )

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isBn) "বর্তমান দোকানের ক্যাশ" else "Current shop cash",
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                  color = InkSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = latestClosing?.countedCash?.let { formatTaka(it, language) } ?: "—",
                  style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp),
                  color = InkDark,
                )
                Text(
                  text = if (latestClosing != null) {
                    formatBdDayMonth(DailyReportStore.dayMillisFromKey(latestClosing.dateKey), language)
                  } else {
                    if (isBn) "এখনো গোনা হয়নি" else "Not counted yet"
                  },
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                  color = InkSecondary,
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Action Pills: + খরচ | + আয় | 🛒 মাল কিনলাম
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                onClick = { onAddExpense(todayKey) },
                shape = RoundedCornerShape(12.dp),
                color = SoftRedBtnBg,
                border = BorderStroke(1.dp, DueRed.copy(alpha = 0.3f)),
                modifier = Modifier
                  .weight(0.95f)
                  .height(48.dp)
                  .testTag("reports_add_expense_btn"),
              ) {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Outlined.Add, contentDescription = null, tint = DueRed, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(if (isBn) "খরচ" else "Expense", fontWeight = FontWeight.Bold, color = DueRed, fontSize = 13.5.sp)
                }
              }

              Surface(
                onClick = { onAddIncome(todayKey) },
                shape = RoundedCornerShape(12.dp),
                color = SoftMintBtnBg,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                modifier = Modifier
                  .weight(0.95f)
                  .height(48.dp)
                  .testTag("reports_add_income_btn"),
              ) {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Outlined.Add, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(if (isBn) "আয়" else "Income", fontWeight = FontWeight.Bold, color = EmeraldPrimary, fontSize = 13.5.sp)
                }
              }

              Surface(
                onClick = { onBuyStock(todayKey) },
                shape = RoundedCornerShape(12.dp),
                color = SoftMintBtnBg,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
                modifier = Modifier
                  .weight(1.3f)
                  .height(48.dp)
                  .testTag("reports_buy_stock_btn"),
              ) {
                Row(
                  horizontalArrangement = Arrangement.Center,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = if (isBn) "মাল কিনলাম" else "Buy stock",
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary,
                    fontSize = 13.sp,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      // 2. 2x2 Metric Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReportSmallMetricCard(
              title = if (isBn) "আজ বাকি দিলাম" else "Due given today",
              value = formatTaka(todayDueGiven, language),
              valueColor = DueRed,
              subtitle = "",
              modifier = Modifier.weight(1f),
            )
            ReportSmallMetricCard(
              title = if (isBn) "আজ আদায়" else "Collected today",
              value = formatTaka(todayCollected, language),
              valueColor = EmeraldPrimary,
              subtitle = "",
              modifier = Modifier.weight(1f),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReportSmallMetricCard(
              title = if (isBn) "ক্রেতার কাছে পাওনা" else "Customer receivable",
              value = formatTaka(totalCustomerDue, language),
              valueColor = DueRed,
              subtitle = if (isBn) "${formatNumberFor(dueCustomerCount, language)} জন" else "$dueCustomerCount people",
              modifier = Modifier.weight(1f),
            )
            ReportSmallMetricCard(
              title = if (isBn) "সরবরাহকারীকে দেনা" else "Supplier payable",
              value = formatTaka(totalSupplierDue, language),
              valueColor = InkDark,
              subtitle = if (isBn) "${formatNumberFor(dueSupplierCount, language)} জন" else "$dueSupplierCount people",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // 3. Interactive 3-tab 7-Day Chart Card
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = SurfaceWhite,
          shadowElevation = 2.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            // Segmented tab switcher
            Surface(
              shape = RoundedCornerShape(13.dp),
              color = MockupPill,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(4.dp),
              ) {
                listOf(
                  ReportChartTab.DUE_COLLECTED to (if (isBn) "বাকি ও জমা" else "Due & Paid"),
                  ReportChartTab.INCOME_EXPENSE to (if (isBn) "আয় ও খরচ" else "Income & Exp"),
                  ReportChartTab.SALES to (if (isBn) "বিক্রি" else "Sales"),
                ).forEach { (tab, label) ->
                  val selected = activeChartTab == tab
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(44.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (selected) MintContainer else Color.Transparent)
                      .clickable { activeChartTab = tab }
                      .testTag("chart_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                      ),
                      color = if (selected) EmeraldPrimary else InkSecondary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Week navigation header
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = { weekOffset -= 1 },
                shape = CircleShape,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, MockupBezel),
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Prev week", tint = InkDark, modifier = Modifier.size(18.dp))
                }
              }

              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = if (weekOffset == 0) (if (isBn) "গত ৭ দিন" else "Last 7 days")
                  else "${buckets.first().slashDate.take(5)} – ${buckets.last().slashDate.take(5)}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                  color = InkDark,
                )
                val weekSub = when (activeChartTab) {
                  ReportChartTab.DUE_COLLECTED -> {
                    val wDue = buckets.sumOf { it.dueGiven }
                    val wCol = buckets.sumOf { it.collected }
                    if (isBn) "সপ্তাহে বাকি ${formatTaka(wDue, language)} · জমা ${formatTaka(wCol, language)}"
                    else "Week due ${formatTaka(wDue, language)} · paid ${formatTaka(wCol, language)}"
                  }
                  ReportChartTab.INCOME_EXPENSE -> {
                    val wInc = buckets.sumOf { it.cashSale + it.collected + it.otherIncome }
                    val wExp = buckets.sumOf { it.expense }
                    val wPur = buckets.sumOf { it.purchase }
                    if (isBn) "সপ্তাহে আয় ${formatTaka(wInc, language)} · খরচ ${formatTaka(wExp, language)}\nমাল কিনলাম ${formatTaka(wPur, language)}"
                    else "Week inc ${formatTaka(wInc, language)} · exp ${formatTaka(wExp, language)}\nBought ${formatTaka(wPur, language)}"
                  }
                  ReportChartTab.SALES -> {
                    val wSales = buckets.sumOf { it.cashSale + it.dueGiven }
                    if (isBn) "সপ্তাহে বিক্রি ${formatTaka(wSales, language)}"
                    else "Week sales ${formatTaka(wSales, language)}"
                  }
                }
                Text(
                  text = weekSub,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                  color = InkSecondary,
                  textAlign = TextAlign.Center,
                )
              }

              Surface(
                onClick = { if (weekOffset < 0) weekOffset += 1 },
                shape = CircleShape,
                color = SurfaceWhite,
                border = BorderStroke(1.dp, MockupBezel.copy(alpha = if (weekOffset >= 0) 0.45f else 1f)),
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next week",
                    tint = if (weekOffset >= 0) InkSecondary.copy(alpha = 0.4f) else InkDark,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7-day bar chart
            val maxValue = remember(buckets, activeChartTab) {
              val m = buckets.maxOfOrNull { b ->
                when (activeChartTab) {
                  ReportChartTab.DUE_COLLECTED -> maxOf(b.dueGiven, b.collected)
                  ReportChartTab.INCOME_EXPENSE -> maxOf(b.cashSale + b.collected + b.otherIncome, b.expense, b.purchase)
                  ReportChartTab.SALES -> maxOf(b.cashSale, b.dueGiven)
                }
              } ?: 0.0
              if (m <= 0.0) 1.0 else m
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom,
            ) {
              buckets.forEachIndexed { idx, bucket ->
                val isSelected = idx == selectedDayIndex
                val bars: List<Pair<Double, Color>> = when (activeChartTab) {
                  ReportChartTab.DUE_COLLECTED -> listOf(
                    bucket.dueGiven to ChartDueRed,
                    bucket.collected to EmeraldPrimary,
                  )
                  ReportChartTab.INCOME_EXPENSE -> listOf(
                    (bucket.cashSale + bucket.collected + bucket.otherIncome) to EmeraldPrimary,
                    bucket.expense to ChartDueRed,
                    bucket.purchase to ChartAmber,
                  )
                  ReportChartTab.SALES -> listOf(
                    bucket.cashSale to EmeraldPrimary,
                    bucket.dueGiven to ChartAmber,
                  )
                }

                Column(
                  modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) SoftBlueTint.copy(alpha = 0.85f) else Color.Transparent)
                    .clickable { selectedDayIndex = idx }
                    .padding(vertical = 6.dp, horizontal = 3.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Bottom,
                ) {
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom,
                  ) {
                    bars.forEach { (value, color) ->
                      if (value > 0.0) {
                        val frac = (value / maxValue).toFloat().coerceIn(0.08f, 1f)
                        Box(
                          modifier = Modifier
                            .padding(horizontal = 1.5.dp)
                            .width(8.dp)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(color),
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = bucket.dayLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                      fontSize = 11.5.sp,
                    ),
                    color = if (isSelected) InkDark else InkSecondary,
                    maxLines = 1,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              when (activeChartTab) {
                ReportChartTab.DUE_COLLECTED -> {
                  ChartLegendItem(ChartDueRed, if (isBn) "বাকি দিলাম" else "Due given")
                  ChartLegendItem(EmeraldPrimary, if (isBn) "জমা পেলাম" else "Collected")
                }
                ReportChartTab.INCOME_EXPENSE -> {
                  ChartLegendItem(EmeraldPrimary, if (isBn) "আয়" else "Income")
                  ChartLegendItem(ChartDueRed, if (isBn) "খরচ" else "Expense")
                  ChartLegendItem(ChartAmber, if (isBn) "মাল কিনলাম" else "Bought")
                }
                ReportChartTab.SALES -> {
                  ChartLegendItem(EmeraldPrimary, if (isBn) "নগদ বিক্রি" else "Cash sale")
                  ChartLegendItem(ChartAmber, if (isBn) "বাকিতে বিক্রি" else "Due sale")
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Selected day detail footer
            when (activeChartTab) {
              ReportChartTab.DUE_COLLECTED -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${selectedBucket.fullDayLabel} · ${selectedBucket.slashDate}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSecondary,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                      text = "${if (isBn) "বাকি" else "Due"} ${formatTaka(selectedBucket.dueGiven, language)}",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                      color = DueRed,
                    )
                    Text(
                      text = "${if (isBn) "জমা" else "Paid"} ${formatTaka(selectedBucket.collected, language)}",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                      color = EmeraldPrimary,
                    )
                  }
                }
              }
              ReportChartTab.INCOME_EXPENSE -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${selectedBucket.fullDayLabel} · ${selectedBucket.slashDate}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSecondary,
                  )
                  if (!selectedBucket.cashCounted) {
                    Surface(shape = RoundedCornerShape(50), color = SoftAmberPillBg) {
                      Text(
                        text = if (isBn) "নগদ লেখা হয়নি" else "Cash not logged",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = SoftAmberPillInk,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val dayIncome = selectedBucket.cashSale + selectedBucket.collected + selectedBucket.otherIncome
                ChartSummaryRow(if (isBn) "আয়" else "Income", formatTaka(dayIncome, language), EmeraldPrimary)
                ChartSummaryRow(if (isBn) "খরচ" else "Expense", formatTaka(selectedBucket.expense, language), DueRed)
                ChartSummaryRow(if (isBn) "মাল কিনলাম" else "Bought", formatTaka(selectedBucket.purchase, language), SoftAmberPillInk)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = if (isBn) "আয় = নগদ বিক্রি + বাকি আদায় + অন্য আয়। এটা লাভ নয়।" else "Income = cash sales + collections + other income (not profit).",
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                  color = InkSecondary,
                )
              }
              ReportChartTab.SALES -> {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${selectedBucket.fullDayLabel} · ${selectedBucket.slashDate}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSecondary,
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (!selectedBucket.cashCounted) {
                      Surface(shape = RoundedCornerShape(50), color = SoftAmberPillBg) {
                        Text(
                          text = if (isBn) "নগদ লেখা হয়নি" else "Cash not logged",
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                          color = SoftAmberPillInk,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                      }
                    }
                    Text(
                      text = "${if (isBn) "বাকিতে" else "Due"} ${formatTaka(selectedBucket.dueGiven, language)}",
                      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                      color = SoftAmberPillInk,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 4. সবচেয়ে বেশি বাকি section
      item {
        Text(
          text = if (isBn) "সবচেয়ে বেশি বাকি" else "Top due customers",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
          color = InkDark,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      if (topDueCustomers.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = if (isBn) "কোনো বকেয়া ক্রেতা নেই" else "No due customers right now",
              style = MaterialTheme.typography.bodySmall,
              color = InkSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(topDueCustomers, key = { it.id }) { party ->
          Surface(
            onClick = { onPartyClick(party) },
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            shadowElevation = 1.5.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TxInitialAvatar(partyId = party.id, partyName = party.name, size = 42.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = party.name,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                  color = InkDark,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (party.mobile.isNotBlank()) {
                  Text(
                    text = party.mobile,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSecondary,
                  )
                }
              }
              Text(
                text = formatTaka(party.balance, language),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = DueRed,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                onClick = { onSendReminderClick(party) },
                shape = RoundedCornerShape(50),
                color = MintContainer,
                modifier = Modifier.height(48.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (isBn) "বার্তা" else "Msg",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = EmeraldPrimary,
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
}

@Composable
private fun ReportSmallMetricCard(
  title: String,
  value: String,
  valueColor: Color,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = SurfaceWhite,
    shadowElevation = 1.5.dp,
    border = BorderStroke(1.dp, MockupBezel),
    modifier = modifier.height(if (subtitle.isNotBlank()) 88.dp else 74.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
        color = InkSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
          color = valueColor,
          maxLines = 1,
        )
        if (subtitle.isNotBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
            color = InkSecondary,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(RoundedCornerShape(2.dp))
        .background(color),
    )
    Text(text = label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = InkSecondary)
  }
}

@Composable
private fun ChartSummaryRow(label: String, value: String, valueColor: Color) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), color = InkDark)
    Text(text = value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp), color = valueColor)
  }
}
