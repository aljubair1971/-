package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.CashEntryRecord
import com.example.data.CustomBoxLine
import com.example.data.DailyClosingRecord
import com.example.data.DailyReportStore
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.MonthlyPdfData
import com.example.data.MonthlyPdfDayRow
import com.example.data.PdfReportExporter
import com.example.data.TransactionKind
import com.example.data.addPartyCopyFor
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.ui.components.BengaliCalcKeypad
import com.example.ui.components.FeedbackTone
import com.example.ui.components.HisabPullToRefreshBox
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.components.formatCalcNumber
import kotlinx.coroutines.launch
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.util.Calendar
import java.util.UUID

private val SoftAmberBg = Color(0xFFFFF4DC)
private val SoftAmberInk = Color(0xFF9E6B00)
private val SoftRedPillBg = Color(0xFFFFF6F5)
private val SoftMintPillBg = Color(0xFFF1FAF5)

private enum class DailyActiveField {
  COUNTED_CASH,
  BKASH,
  OWNER_WITHDRAW,
  OWNER_DEPOSIT,
  OPENING_CASH,
}

private val bdWeekdaysShort = arrayOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")
private val enWeekdaysShort = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val bdMonthsFull = arrayOf(
  "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
  "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
)
private val enMonthsFull = arrayOf(
  "January", "February", "March", "April", "May", "June",
  "July", "August", "September", "October", "November", "December",
)

// --- 1. দিনের হিসাব (image_fda8fe01.png, image_50f66dce.png, image_0e9ec5af.png) ---

@Composable
fun DailyClosingScreen(
  initialDateKey: String,
  transactions: List<LedgerTransaction>,
  language: AppLanguage,
  onBack: () -> Unit,
  onChangeDate: (String) -> Unit,
  onAddExpenseClick: (String) -> Unit,
  onAddIncomeClick: (String) -> Unit,
  onBuyStockClick: (String) -> Unit,
  onSaved: (DailyClosingRecord) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val addCopy = remember(language) { addPartyCopyFor(language) }
  val storeRevision by DailyReportStore.revision.collectAsState()

  val existingClosing = remember(initialDateKey, storeRevision) {
    DailyReportStore.getAllClosings(context)[initialDateKey]
  }
  val dayEntries = remember(initialDateKey, storeRevision) {
    DailyReportStore.getAllEntries(context).filter { it.dateKey == initialDateKey }
  }

  val expenses = remember(dayEntries) { dayEntries.filter { it.kind == DailyReportStore.KIND_EXPENSE } }
  val incomes = remember(dayEntries) { dayEntries.filter { it.kind == DailyReportStore.KIND_INCOME } }
  val purchases = remember(dayEntries) { dayEntries.filter { it.kind == DailyReportStore.KIND_PURCHASE } }

  val dateMillis = remember(initialDateKey) { DailyReportStore.dayMillisFromKey(initialDateKey) }
  val todayKey = remember { DailyReportStore.dateKeyOf(System.currentTimeMillis()) }
  val isToday = initialDateKey == todayKey

  var countedCash by remember(initialDateKey) { mutableDoubleStateOf(existingClosing?.countedCash ?: 0.0) }
  var countedEntered by remember(initialDateKey) { mutableStateOf(existingClosing?.countedCash != null) }
  var includeBkash by remember(initialDateKey) { mutableStateOf(existingClosing?.includeBkash ?: false) }
  var bkashAmount by remember(initialDateKey) { mutableDoubleStateOf(existingClosing?.bkashAmount ?: 0.0) }
  var ownerWithdraw by remember(initialDateKey) { mutableDoubleStateOf(existingClosing?.ownerWithdraw ?: 0.0) }
  var showOwnerDeposit by remember(initialDateKey) { mutableStateOf((existingClosing?.ownerDeposit ?: 0.0) > 0.0) }
  var ownerDeposit by remember(initialDateKey) { mutableDoubleStateOf(existingClosing?.ownerDeposit ?: 0.0) }
  var openingCash by remember(initialDateKey) { mutableDoubleStateOf(existingClosing?.openingCash ?: 0.0) }
  val customLines = remember(initialDateKey) {
    mutableStateListOf<CustomBoxLine>().apply {
      addAll(existingClosing?.customLines.orEmpty())
    }
  }

  var activeField by remember { mutableStateOf(DailyActiveField.COUNTED_CASH) }
  var calcExpression by remember(initialDateKey) {
    mutableStateOf(
      existingClosing?.countedCash?.let { formatCalcNumber(it) }.orEmpty(),
    )
  }
  var showDateSheet by remember { mutableStateOf(false) }
  var showCustomLineDialog by remember { mutableStateOf(false) }

  // Auto figures from Firestore ledger for this Bangladesh date
  val dayTx = remember(transactions, initialDateKey) {
    transactions.filter { tx ->
      val ms = tx.createdAt?.toDate()?.time ?: return@filter false
      DailyReportStore.dateKeyOf(ms) == initialDateKey
    }
  }
  val collectedToday = remember(dayTx) {
    dayTx.filter { it.kind == TransactionKind.PAYMENT.name && it.partyType == PartyType.CUSTOMER.name }
      .sumOf { it.amount }
  }
  val supplierPaidToday = remember(dayTx) {
    dayTx.filter { it.kind == TransactionKind.PAYMENT.name && it.partyType == PartyType.SUPPLIER.name }
      .sumOf { it.amount }
  }
  val cashExpenses = remember(expenses) {
    expenses.filter { it.source == DailyReportStore.SOURCE_CASH }.sumOf { it.amount }
  }
  val cashOtherIncome = remember(incomes) {
    incomes.filter { it.source == DailyReportStore.SOURCE_CASH }.sumOf { it.amount }
  }
  val cashPurchases = remember(purchases) {
    purchases.filter { it.source == DailyReportStore.SOURCE_CASH }.sumOf { it.amount }
  }
  val customIn = customLines.filter { it.isAddition }.sumOf { it.amount }
  val customOut = customLines.filter { !it.isAddition }.sumOf { it.amount }

  val totalNowInBox = countedCash + if (includeBkash) bkashAmount else 0.0
  val calculatedCashSale = (totalNowInBox + cashExpenses + cashPurchases + supplierPaidToday + ownerWithdraw + customOut) -
    (openingCash + collectedToday + cashOtherIncome + ownerDeposit + customIn)

  fun switchActiveField(field: DailyActiveField, currentVal: Double) {
    activeField = field
    calcExpression = formatCalcNumber(currentVal)
  }

  fun applyCalcResult(value: Double) {
    when (activeField) {
      DailyActiveField.COUNTED_CASH -> {
        countedCash = value
        countedEntered = value > 0.0 || calcExpression.isNotEmpty()
      }
      DailyActiveField.BKASH -> bkashAmount = value
      DailyActiveField.OWNER_WITHDRAW -> ownerWithdraw = value
      DailyActiveField.OWNER_DEPOSIT -> ownerDeposit = value
      DailyActiveField.OPENING_CASH -> openingCash = value
    }
  }

  BackHandler { onBack() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = if (isBn) "ফিরে যান" else "Back",
          tint = InkDark,
        )
      }
      Text(
        text = if (isBn) "দিনের হিসাব" else "Daily report",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        color = InkDark,
        modifier = Modifier.weight(1f),
      )
      Surface(
        onClick = { showDateSheet = true },
        shape = RoundedCornerShape(50),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier
          .padding(end = 8.dp)
          .height(48.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.CalendarToday,
            contentDescription = null,
            tint = InkSecondary,
            modifier = Modifier.size(16.dp),
          )
          val dm = formatBdDayMonth(dateMillis, language)
          Text(
            text = if (isToday) (if (isBn) "আজ, $dm" else "Today, $dm") else dm,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = InkDark,
          )
        }
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Step 1: বাক্সে গুনে কত পেলেন?
      StepHeaderRow(number = if (isBn) "১" else "1", title = if (isBn) "বাক্সে গুনে কত পেলেন?" else "Counted cash in box?")
      InlineMoneyField(
        amount = countedCash,
        focused = activeField == DailyActiveField.COUNTED_CASH,
        language = language,
        onClick = { switchActiveField(DailyActiveField.COUNTED_CASH, countedCash) },
      )

      if (!includeBkash) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .drawBehind {
              drawRoundRect(
                color = MockupBezel,
                cornerRadius = CornerRadius(50.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)),
              )
            }
            .clickable {
              includeBkash = true
              switchActiveField(DailyActiveField.BKASH, bkashAmount)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
          Text(
            text = if (isBn) "+ বিকাশ/নগদের টাকাও দোকানের টাকায় ধরি" else "+ Include bKash/Nagad balance",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 12.5.sp),
            color = InkDark,
          )
        }
      } else {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isBn) "+ বিকাশ/নগদে এখন আছে" else "+ bKash/Nagad now",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
              color = InkDark,
              modifier = Modifier.weight(1f),
            )
            CompactMoneyBox(
              amount = bkashAmount,
              focused = activeField == DailyActiveField.BKASH,
              language = language,
              onClick = { switchActiveField(DailyActiveField.BKASH, bkashAmount) },
            )
            IconButton(
              onClick = {
                includeBkash = false
                bkashAmount = 0.0
                if (activeField == DailyActiveField.BKASH) {
                  switchActiveField(DailyActiveField.COUNTED_CASH, countedCash)
                }
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = InkSecondary, modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      // Step 2: আজকের খরচ
      StepHeaderRow(
        number = if (isBn) "২" else "2",
        title = if (isBn) "আজকের খরচ" else "Today's expenses",
        actionLabel = if (isBn) "+ খরচ যোগ" else "+ Add expense",
        onAction = { onAddExpenseClick(initialDateKey) },
      )
      EntrySummaryListCard(
        entries = expenses,
        emptyText = if (isBn) "আজ কোনো খরচ লেখা হয়নি" else "No expenses added today",
        amountColor = DueRed,
        language = language,
        onDelete = { DailyReportStore.deleteEntry(context, it.id) },
      )

      // Step 3: অন্য আয়
      StepHeaderRow(
        number = if (isBn) "৩" else "3",
        title = if (isBn) "অন্য আয়" else "Other income",
        actionLabel = if (isBn) "+ আয় যোগ" else "+ Add income",
        onAction = { onAddIncomeClick(initialDateKey) },
      )
      EntrySummaryListCard(
        entries = incomes,
        emptyText = if (isBn) "কমিশন, সার্ভিস বা ভাড়া পেলে লিখুন" else "Commission, service or rent income",
        amountColor = EmeraldPrimary,
        language = language,
        onDelete = { DailyReportStore.deleteEntry(context, it.id) },
      )

      // Step 4: আজ মাল কেনা
      StepHeaderRow(
        number = if (isBn) "৪" else "4",
        title = if (isBn) "আজ মাল কেনা" else "Stock bought",
        actionLabel = if (isBn) "মাল কিনলাম" else "Buy stock",
        showCartIcon = true,
        onAction = { onBuyStockClick(initialDateKey) },
      )
      EntrySummaryListCard(
        entries = purchases,
        emptyText = if (isBn) "আজ কোনো মাল কেনা লেখা হয়নি" else "No stock purchases today",
        amountColor = SoftAmberInk,
        language = language,
        onDelete = { DailyReportStore.deleteEntry(context, it.id) },
      )

      // Owner withdrawal row
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isBn) "- মালিক নিলেন (বাড়ি/নিজের কাজে)" else "- Owner took (personal)",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = InkDark,
            modifier = Modifier.weight(1f),
          )
          CompactMoneyBox(
            amount = ownerWithdraw,
            focused = activeField == DailyActiveField.OWNER_WITHDRAW,
            language = language,
            onClick = { switchActiveField(DailyActiveField.OWNER_WITHDRAW, ownerWithdraw) },
          )
        }
      }

      if (showOwnerDeposit) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isBn) "+ মালিক দিলেন (পুঁজি)" else "+ Owner added (capital)",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
              color = InkDark,
              modifier = Modifier.weight(1f),
            )
            CompactMoneyBox(
              amount = ownerDeposit,
              focused = activeField == DailyActiveField.OWNER_DEPOSIT,
              language = language,
              onClick = { switchActiveField(DailyActiveField.OWNER_DEPOSIT, ownerDeposit) },
            )
            IconButton(
              onClick = {
                showOwnerDeposit = false
                ownerDeposit = 0.0
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = InkSecondary, modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      customLines.forEach { line ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${if (line.isAddition) "+" else "-"} ${line.label}",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = InkDark,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = formatTaka(line.amount, language),
              fontWeight = FontWeight.Bold,
              color = if (line.isAddition) EmeraldPrimary else DueRed,
            )
            IconButton(onClick = { customLines.remove(line) }, modifier = Modifier.size(48.dp)) {
              Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = InkSecondary, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      // Extra box adjustments row
      Text(
        text = if (isBn) "বাক্সে আর কিছু এসেছে/গেছে?" else "Anything else in/out of box?",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = InkSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!showOwnerDeposit) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .drawBehind {
                drawRoundRect(
                  color = MockupBezel,
                  cornerRadius = CornerRadius(50.dp.toPx()),
                  style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)),
                )
              }
              .clickable {
                showOwnerDeposit = true
                switchActiveField(DailyActiveField.OWNER_DEPOSIT, ownerDeposit)
              }
              .padding(horizontal = 14.dp, vertical = 10.dp),
          ) {
            Text(
              text = if (isBn) "+ মালিক দিলেন (পুঁজি)" else "+ Owner deposit",
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
              color = InkDark,
            )
          }
        }
        Surface(
          onClick = { showCustomLineDialog = true },
          shape = RoundedCornerShape(50),
          color = SurfaceWhite,
          border = BorderStroke(1.2.dp, EmeraldPrimary),
          modifier = Modifier.height(48.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Edit, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
            Text(
              text = if (isBn) "নিজে লিখুন" else "Custom note",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
              color = EmeraldPrimary,
            )
          }
        }
      }

      // Summary card (সকালে বাক্সে ছিল + auto line + নগদ বিক্রি preview)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        shadowElevation = 1.5.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (includeBkash) {
                if (isBn) "সকালে বাক্স ও বিকাশে ছিল" else "Opening box & bKash"
              } else {
                if (isBn) "সকালে বাক্সে ছিল" else "Opening cash in box"
              },
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
              color = InkSecondary,
              modifier = Modifier.weight(1f),
            )
            CompactMoneyBox(
              amount = openingCash,
              focused = activeField == DailyActiveField.OPENING_CASH,
              language = language,
              onClick = { switchActiveField(DailyActiveField.OPENING_CASH, openingCash) },
            )
          }
          Text(
            text = if (isBn) {
              "খাতা ও স্টক থেকে নিজে: আদায় +${formatTaka(collectedToday, language)} · পরিশোধ -${formatTaka(supplierPaidToday, language)} · মাল কেনা -${formatTaka(cashPurchases, language)}"
            } else {
              "Auto from ledger: Collected +${formatTaka(collectedToday, language)} · Paid -${formatTaka(supplierPaidToday, language)} · Bought -${formatTaka(cashPurchases, language)}"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
            color = InkSecondary,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(SoftMintPillBg)
              .padding(horizontal = 14.dp, vertical = 11.dp),
          ) {
            val footer = if (!countedEntered) {
              if (isBn) "বাক্সে গুনে লিখলে আজকের নগদ বিক্রি নিজে বের হবে" else "Enter counted cash to calculate today's cash sale"
            } else {
              if (isBn) "আজকের আনুমানিক নগদ বিক্রি: ${formatTaka(calculatedCashSale.coerceAtLeast(0.0), language)}"
              else "Calculated cash sale: ${formatTaka(calculatedCashSale.coerceAtLeast(0.0), language)}"
            }
            Text(
              text = footer,
              style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (countedEntered) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.5.sp,
              ),
              color = if (countedEntered) EmeraldPrimary else InkSecondary,
            )
          }
        }
      }

      // Save button
      Button(
        onClick = {
          val record = DailyClosingRecord(
            dateKey = initialDateKey,
            countedCash = if (countedEntered) countedCash else null,
            includeBkash = includeBkash,
            bkashAmount = bkashAmount,
            openingCash = openingCash,
            ownerWithdraw = ownerWithdraw,
            ownerDeposit = ownerDeposit,
            customLines = customLines.toList(),
          )
          DailyReportStore.saveClosing(context, record)
          onSaved(record)
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("daily_closing_save_button"),
      ) {
        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isBn) "সংরক্ষণ করুন" else "Save",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
        )
      }

      Spacer(modifier = Modifier.height(6.dp))
    }

    BengaliCalcKeypad(
      expression = calcExpression,
      language = language,
      accentColor = EmeraldPrimary,
      onExpressionChange = { calcExpression = it },
      onEvaluateResult = ::applyCalcResult,
    )
  }

  if (showDateSheet) {
    OldDueDateSheet(
      copy = addCopy,
      language = language,
      selectedDateMillis = dateMillis,
      titleOverride = if (isBn) "তারিখে যান" else "Go to date",
      blockFutureDates = true,
      onDismiss = { showDateSheet = false },
      onDateSelected = { picked ->
        showDateSheet = false
        onChangeDate(DailyReportStore.dateKeyOf(picked))
      },
    )
  }

  if (showCustomLineDialog) {
    var label by remember { mutableStateOf("") }
    var amt by remember { mutableStateOf("") }
    var isAdd by remember { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { showCustomLineDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(if (isBn) "বাক্সের অন্য হিসাব" else "Custom box entry", fontWeight = FontWeight.Bold, color = InkDark)
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              onClick = { isAdd = true },
              shape = RoundedCornerShape(50),
              color = if (isAdd) MintContainer else SurfaceWhite,
              border = BorderStroke(1.dp, if (isAdd) EmeraldPrimary else MockupBezel),
              modifier = Modifier.height(48.dp),
            ) {
              Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(if (isBn) "+ এসেছে" else "+ Cash in", color = if (isAdd) EmeraldPrimary else InkDark, fontWeight = FontWeight.Bold)
              }
            }
            Surface(
              onClick = { isAdd = false },
              shape = RoundedCornerShape(50),
              color = if (!isAdd) SoftRedPillBg else SurfaceWhite,
              border = BorderStroke(1.dp, if (!isAdd) DueRed else MockupBezel),
              modifier = Modifier.height(48.dp),
            ) {
              Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text(if (isBn) "- গেছে" else "- Cash out", color = if (!isAdd) DueRed else InkDark, fontWeight = FontWeight.Bold)
              }
            }
          }
          OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text(if (isBn) "বিবরণ" else "Description") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = amt,
            onValueChange = { amt = it.filter { c -> c.isDigit() || c in '০'..'৯' || c == '.' } },
            label = { Text(if (isBn) "পরিমাণ (৳)" else "Amount (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val v = fromBdDigits(amt).toDoubleOrNull() ?: 0.0
            if (label.isNotBlank() && v > 0.0) {
              customLines.add(CustomBoxLine(UUID.randomUUID().toString(), label.trim(), v, isAdd))
              showCustomLineDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        ) {
          Text(if (isBn) "যোগ করুন" else "Add", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCustomLineDialog = false }) {
          Text(if (isBn) "বাতিল" else "Cancel", color = InkSecondary)
        }
      },
    )
  }
}

// --- 2. মাসের হিসাব (image_7250c0cd.png) ---

@Composable
fun MonthlyReportScreen(
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  shopName: String,
  language: AppLanguage,
  notificationCount: Int,
  onBack: () -> Unit,
  onNotificationsClick: () -> Unit,
  onAddExpenseClick: (String) -> Unit,
  onAddIncomeClick: (String) -> Unit,
  onOpenDayClosing: (String) -> Unit,
  isRefreshing: Boolean = false,
  onRefresh: () -> Unit = {},
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val feedback = LocalSuccessFeedback.current
  val storeRevision by DailyReportStore.revision.collectAsState()

  val nowCal = remember { Calendar.getInstance(DailyReportStore.bdTimeZone) }
  var shownYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
  var shownMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
  var showMarginDialog by remember { mutableStateOf(false) }
  var isExportingPdf by remember { mutableStateOf(false) }

  val isCurrentMonthOrFuture = shownYear > nowCal.get(Calendar.YEAR) ||
    (shownYear == nowCal.get(Calendar.YEAR) && shownMonth >= nowCal.get(Calendar.MONTH))

  val allEntries = remember(storeRevision) { DailyReportStore.getAllEntries(context) }
  val allClosings = remember(storeRevision) { DailyReportStore.getAllClosings(context) }
  val profitMargin = remember(storeRevision) { DailyReportStore.getProfitMarginPercent(context) }

  val monthPrefix = remember(shownYear, shownMonth) {
    String.format(java.util.Locale.US, "%04d-%02d-", shownYear, shownMonth + 1)
  }

  val monthEntries = remember(allEntries, monthPrefix) { allEntries.filter { it.dateKey.startsWith(monthPrefix) } }
  val monthTx = remember(transactions, monthPrefix) {
    transactions.filter { tx ->
      val ms = tx.createdAt?.toDate()?.time ?: return@filter false
      DailyReportStore.dateKeyOf(ms).startsWith(monthPrefix)
    }
  }

  val customerTotalDue = remember(parties) {
    parties.filter { it.partyType == PartyType.CUSTOMER.name }.sumOf { it.balance.coerceAtLeast(0.0) }
  }
  val dueCustomerCount = remember(parties) {
    parties.count { it.partyType == PartyType.CUSTOMER.name && it.balance > 0.0 }
  }

  val cashSales = remember(monthTx) {
    monthTx.filter { it.kind == TransactionKind.SALE.name }.sumOf { it.amount }
  }
  val creditSales = remember(monthTx) {
    monthTx.filter { it.kind == TransactionKind.DUE.name && it.partyType == PartyType.CUSTOMER.name }
      .sumOf { it.amount }
  }
  val collected = remember(monthTx) {
    monthTx.filter { it.kind == TransactionKind.PAYMENT.name && it.partyType == PartyType.CUSTOMER.name }
      .sumOf { it.amount }
  }
  val otherIncome = remember(monthEntries) {
    monthEntries.filter { it.kind == DailyReportStore.KIND_INCOME }.sumOf { it.amount }
  }
  val totalExpense = remember(monthEntries) {
    monthEntries.filter { it.kind == DailyReportStore.KIND_EXPENSE }.sumOf { it.amount }
  }
  val purchaseCash = remember(monthEntries) {
    monthEntries.filter { it.kind == DailyReportStore.KIND_PURCHASE && it.source != DailyReportStore.SOURCE_DUE }
      .sumOf { it.amount }
  }
  val purchaseDue = remember(monthEntries) {
    monthEntries.filter { it.kind == DailyReportStore.KIND_PURCHASE && it.source == DailyReportStore.SOURCE_DUE }
      .sumOf { it.amount }
  }
  val ownerWithdrawMonth = remember(allClosings, monthPrefix) {
    allClosings.filterKeys { it.startsWith(monthPrefix) }.values.sumOf { it.ownerWithdraw }
  }
  val latestClosing = remember(storeRevision) { DailyReportStore.getLatestCountedClosing(context) }

  val totalSales = cashSales + creditSales
  val monthCashIncome = cashSales + collected + otherIncome
  val totalPurchase = purchaseCash + purchaseDue

  // Days in this month that have activity or closing
  val activeDayKeys = remember(monthTx, monthEntries, allClosings, monthPrefix) {
    buildSet {
      monthTx.forEach { it.createdAt?.toDate()?.time?.let { ms -> add(DailyReportStore.dateKeyOf(ms)) } }
      monthEntries.forEach { add(it.dateKey) }
      allClosings.keys.filter { it.startsWith(monthPrefix) }.forEach { add(it) }
    }.sortedDescending()
  }

  val monthTitle = "${if (isBn) bdMonthsFull[shownMonth] else enMonthsFull[shownMonth]} ${formatNumberFor(shownYear, language)}"

  val currentCashDateLabel = remember(latestClosing, language) {
    if (latestClosing != null) {
      formatBdDayMonth(DailyReportStore.dayMillisFromKey(latestClosing.dateKey), language)
    } else {
      if (isBn) "এখনো গোনা হয়নি" else "Not counted yet"
    }
  }

  val pdfDayRows = remember(activeDayKeys, monthTx, monthEntries, allClosings, language) {
    activeDayKeys.map { dateKey ->
      val cal = Calendar.getInstance(DailyReportStore.bdTimeZone).apply {
        timeInMillis = DailyReportStore.dayMillisFromKey(dateKey)
      }
      val wName = if (isBn) bdWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK) - 1] else enWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK) - 1]
      val dayNum = formatNumberFor(cal.get(Calendar.DAY_OF_MONTH), language)
      val closed = allClosings[dateKey]?.countedCash != null
      val dayCash = monthTx.filter {
        it.createdAt?.toDate()?.time?.let { ms -> DailyReportStore.dateKeyOf(ms) } == dateKey &&
          it.kind == TransactionKind.SALE.name
      }.sumOf { it.amount }
      val dayDue = monthTx.filter {
        it.createdAt?.toDate()?.time?.let { ms -> DailyReportStore.dateKeyOf(ms) } == dateKey &&
          it.kind == TransactionKind.DUE.name && it.partyType == PartyType.CUSTOMER.name
      }.sumOf { it.amount }
      val dayExpense = monthEntries.filter {
        it.dateKey == dateKey && it.kind == DailyReportStore.KIND_EXPENSE
      }.sumOf { it.amount }
      val dayPurchase = monthEntries.filter {
        it.dateKey == dateKey && it.kind == DailyReportStore.KIND_PURCHASE
      }.sumOf { it.amount }

      MonthlyPdfDayRow(
        dateLabel = "$wName, $dayNum",
        cashSale = dayCash,
        dueSale = dayDue,
        expense = dayExpense,
        purchase = dayPurchase,
        cashCounted = closed,
      )
    }
  }

  val latestPdfData by rememberUpdatedState(
    MonthlyPdfData(
      shopName = shopName,
      monthTitle = monthTitle,
      language = language,
      customerTotalDue = customerTotalDue,
      dueCustomerCount = dueCustomerCount,
      cashIncome = monthCashIncome,
      cashSales = cashSales,
      collected = collected,
      otherIncome = otherIncome,
      creditSales = creditSales,
      totalSales = totalSales,
      totalExpense = totalExpense,
      totalPurchase = totalPurchase,
      purchaseCash = purchaseCash,
      purchaseDue = purchaseDue,
      ownerWithdraw = ownerWithdrawMonth,
      currentCash = latestClosing?.countedCash,
      currentCashDateLabel = currentCashDateLabel,
      profitMarginPercent = profitMargin,
      dayRows = pdfDayRows,
    ),
  )

  val pdfSaver = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    isExportingPdf = true
    val dataToExport = latestPdfData
    scope.launch {
      val result = PdfReportExporter.exportMonthlyPdfToUri(context, uri, dataToExport)
      isExportingPdf = false
      if (result.isSuccess) {
        feedback.show(if (isBn) "পিডিএফ সেভ হয়েছে" else "PDF saved")
      } else {
        feedback.show(
          message = if (isBn) "পিডিএফ সেভ হয়নি" else "Failed to save PDF",
          tone = FeedbackTone.DESTRUCTIVE,
        )
      }
    }
  }

  BackHandler { onBack() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = InkDark)
      }
      Text(
        text = if (isBn) "মাসের হিসাব" else "Monthly report",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        color = InkDark,
        modifier = Modifier.weight(1f),
      )
      Surface(
        onClick = onNotificationsClick,
        shape = CircleShape,
        color = MintContainer,
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(Icons.Outlined.NotificationsNone, contentDescription = "Notifications", tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
        }
      }
      IconButton(
        onClick = {
          if (!isExportingPdf) {
            val fileName = "HisabKhata_${shownYear}_${(shownMonth + 1).toString().padStart(2, '0')}.pdf"
            pdfSaver.launch(fileName)
          }
        },
        enabled = !isExportingPdf,
        modifier = Modifier
          .size(48.dp)
          .testTag("monthly_report_pdf_download"),
      ) {
        if (isExportingPdf) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = EmeraldPrimary,
          )
        } else {
          Icon(
            Icons.Outlined.Download,
            contentDescription = if (isBn) "পিডিএফ ডাউনলোড" else "Download PDF",
            tint = InkDark,
          )
        }
      }
    }

    HisabPullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
      // Month switcher
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            onClick = {
              if (shownMonth == 0) { shownMonth = 11; shownYear -= 1 } else shownMonth -= 1
            },
            shape = CircleShape,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev month", tint = InkDark)
            }
          }
          Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
            color = InkDark,
          )
          Surface(
            onClick = {
              if (!isCurrentMonthOrFuture) {
                if (shownMonth == 11) { shownMonth = 0; shownYear += 1 } else shownMonth += 1
              }
            },
            shape = CircleShape,
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel.copy(alpha = if (isCurrentMonthOrFuture) 0.5f else 1f)),
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next month",
                tint = if (isCurrentMonthOrFuture) InkSecondary.copy(alpha = 0.4f) else InkDark,
              )
            }
          }
        }
      }

      // আনুমানিক লাভ card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          shadowElevation = 2.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = if (isBn) "আনুমানিক লাভ" else "Estimated profit",
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
              color = InkDark,
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (profitMargin < 0.0) {
              Text(
                text = if (isBn) "১০০ টাকা বিক্রিতে গড়ে লাভ কত? বা লাভের হার কত?" else "What is your average profit per ৳100 sale?",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = InkSecondary,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = { showMarginDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.fillMaxWidth().height(48.dp),
              ) {
                Text(if (isBn) "লাভের হার দিন" else "Set profit margin", fontWeight = FontWeight.Bold)
              }
            } else {
              val estProfit = (totalSales * (profitMargin / 100.0)) - totalExpense
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column {
                  Text(
                    text = formatTaka(estProfit.coerceAtLeast(0.0), language),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (estProfit >= 0.0) EmeraldPrimary else DueRed,
                  )
                  Text(
                    text = if (isBn) "লাভের হার ${formatPlainAmountInput(profitMargin, language)}%" else "Margin ${formatPlainAmountInput(profitMargin, language)}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                  )
                }
                TextButton(onClick = { showMarginDialog = true }) {
                  Text(if (isBn) "বদলান" else "Edit", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // + খরচ লিখুন | + আয় লিখুন
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val todayKey = DailyReportStore.dateKeyOf()
          Surface(
            onClick = { onAddExpenseClick(todayKey) },
            shape = RoundedCornerShape(12.dp),
            color = SoftRedPillBg,
            border = BorderStroke(1.dp, DueRed.copy(alpha = 0.3f)),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(if (isBn) "+ খরচ লিখুন" else "+ Add expense", fontWeight = FontWeight.Bold, color = DueRed, fontSize = 14.sp)
            }
          }
          Surface(
            onClick = { onAddIncomeClick(todayKey) },
            shape = RoundedCornerShape(12.dp),
            color = SoftMintPillBg,
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f)),
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(if (isBn) "+ আয় লিখুন" else "+ Add income", fontWeight = FontWeight.Bold, color = EmeraldPrimary, fontSize = 14.sp)
            }
          }
        }
      }

      // Total due card
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          shadowElevation = 1.5.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = if (isBn) {
                "মোট বকেয়া · ${formatNumberFor(dueCustomerCount, language)} জন ক্রেতার কাছে"
              } else {
                "Total due · $dueCustomerCount customers"
              },
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
              color = InkSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = formatTaka(customerTotalDue, language),
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
              color = DueRed,
            )
          }
        }
      }

      // 2x3 metrics grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthMetricCard(
              title = if (isBn) "মাসের নগদ আয়" else "Cash income",
              value = formatTaka(monthCashIncome, language),
              valueColor = EmeraldPrimary,
              subtitle = if (isBn) "বিক্রি ${formatPlainAmountInput(cashSales, language)} + আদায় ${formatPlainAmountInput(collected, language)} + অন্য ${formatPlainAmountInput(otherIncome, language)}"
              else "Sales ${formatPlainAmountInput(cashSales, language)} + Paid ${formatPlainAmountInput(collected, language)}",
              modifier = Modifier.weight(1f),
            )
            MonthMetricCard(
              title = if (isBn) "বাকিতে বিক্রয়" else "Credit sales",
              value = formatTaka(creditSales, language),
              valueColor = DueRed,
              subtitle = if (isBn) "মাসে আদায় ${formatPlainAmountInput(collected, language)}" else "Collected ${formatPlainAmountInput(collected, language)}",
              modifier = Modifier.weight(1f),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthMetricCard(
              title = if (isBn) "মোট বিক্রয়" else "Total sales",
              value = formatTaka(totalSales, language),
              valueColor = EmeraldPrimary,
              subtitle = if (isBn) "নগদ ${formatPlainAmountInput(cashSales, language)} + বাকিতে ${formatPlainAmountInput(creditSales, language)}"
              else "Cash ${formatPlainAmountInput(cashSales, language)} + Due ${formatPlainAmountInput(creditSales, language)}",
              modifier = Modifier.weight(1f),
            )
            MonthMetricCard(
              title = if (isBn) "মোট খরচ" else "Total expense",
              value = formatTaka(totalExpense, language),
              valueColor = InkDark,
              subtitle = "",
              modifier = Modifier.weight(1f),
            )
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonthMetricCard(
              title = if (isBn) "মাল কেনা" else "Purchases",
              value = formatTaka(totalPurchase, language),
              valueColor = InkDark,
              subtitle = if (isBn) "নগদ ${formatPlainAmountInput(purchaseCash, language)} + বাকিতে ${formatPlainAmountInput(purchaseDue, language)}"
              else "Cash ${formatPlainAmountInput(purchaseCash, language)} + Due ${formatPlainAmountInput(purchaseDue, language)}",
              modifier = Modifier.weight(1f),
            )
            MonthMetricCard(
              title = if (isBn) "মালিক নিলেন" else "Owner withdrew",
              value = formatTaka(ownerWithdrawMonth, language),
              valueColor = InkDark,
              subtitle = "",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // বর্তমান ক্যাশ
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          shadowElevation = 1.5.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = if (isBn) "বর্তমান ক্যাশ" else "Current cash",
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
              color = InkSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = latestClosing?.countedCash?.let { formatTaka(it, language) } ?: "—",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
              color = InkDark,
            )
            Text(
              text = if (latestClosing != null) {
                formatBdDayMonth(DailyReportStore.dayMillisFromKey(latestClosing.dateKey), language)
              } else {
                if (isBn) "এখনো গোনা হয়নি" else "Not counted yet"
              },
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
              color = InkSecondary,
            )
          }
        }
      }

      // দিনের হিসাব list header
      item {
        Text(
          text = if (isBn) "দিনের হিসাব" else "Daily entries",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
          color = InkDark,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      if (activeDayKeys.isEmpty()) {
        item {
          Text(
            text = if (isBn) "এই মাসে কোনো হিসাব পাওয়া যায়নি" else "No entries recorded this month",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        }
      } else {
        items(activeDayKeys, key = { it }) { dateKey ->
          val cal = Calendar.getInstance(DailyReportStore.bdTimeZone).apply {
            timeInMillis = DailyReportStore.dayMillisFromKey(dateKey)
          }
          val wName = if (isBn) bdWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK) - 1] else enWeekdaysShort[cal.get(Calendar.DAY_OF_WEEK) - 1]
          val dayNum = formatNumberFor(cal.get(Calendar.DAY_OF_MONTH), language)
          val closed = allClosings[dateKey]?.countedCash != null
          val dayDue = monthTx.filter {
            it.createdAt?.toDate()?.time?.let { ms -> DailyReportStore.dateKeyOf(ms) } == dateKey &&
              it.kind == TransactionKind.DUE.name && it.partyType == PartyType.CUSTOMER.name
          }.sumOf { it.amount }
          val dayCash = monthTx.filter {
            it.createdAt?.toDate()?.time?.let { ms -> DailyReportStore.dateKeyOf(ms) } == dateKey &&
              it.kind == TransactionKind.SALE.name
          }.sumOf { it.amount }

          Surface(
            onClick = { onOpenDayClosing(dateKey) },
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "$wName, $dayNum",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                  color = InkDark,
                )
                val sub = if (dayCash <= 0.0 && dayDue > 0.0) {
                  if (isBn) "বিক্রি ${formatTaka(dayDue, language)} (শুধু বাকিতে)" else "Sales ${formatTaka(dayDue, language)} (due only)"
                } else {
                  if (isBn) "বিক্রি ${formatTaka(dayCash + dayDue, language)}" else "Sales ${formatTaka(dayCash + dayDue, language)}"
                }
                Text(text = sub, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = InkSecondary)
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = if (closed) MintContainer else SoftAmberBg,
              ) {
                Text(
                  text = if (closed) (if (isBn) "লেখা হয়েছে" else "Recorded") else (if (isBn) "লেখা হয়নি" else "Not logged"),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.5.sp),
                  color = if (closed) EmeraldPrimary else SoftAmberInk,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }
      }
      }
    }
  }

  if (showMarginDialog) {
    var marginTxt by remember { mutableStateOf(if (profitMargin >= 0.0) formatPlainAmountInput(profitMargin, language) else "") }
    AlertDialog(
      onDismissRequest = { showMarginDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(if (isBn) "লাভের হার দিন (%)" else "Set profit margin (%)", fontWeight = FontWeight.Bold, color = InkDark)
      },
      text = {
        OutlinedTextField(
          value = marginTxt,
          onValueChange = { marginTxt = it.filter { c -> c.isDigit() || c in '০'..'৯' || c == '.' } },
          label = { Text(if (isBn) "১০০ টাকায় লাভ কত?" else "Profit per ৳100 sale") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val pct = fromBdDigits(marginTxt).toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
            DailyReportStore.setProfitMarginPercent(context, pct)
            showMarginDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        ) {
          Text(if (isBn) "সংরক্ষণ করুন" else "Save", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showMarginDialog = false }) {
          Text(if (isBn) "বাতিল" else "Cancel", color = InkSecondary)
        }
      },
    )
  }
}

// --- Shared Helpers ---

@Composable
private fun StepHeaderRow(
  number: String,
  title: String,
  actionLabel: String? = null,
  showCartIcon: Boolean = false,
  onAction: (() -> Unit)? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(EmeraldPrimary),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        color = SurfaceWhite,
      )
    }
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
      color = InkDark,
      modifier = Modifier.weight(1f),
    )
    if (actionLabel != null && onAction != null) {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onAction)
          .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showCartIcon) {
          Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
          color = EmeraldPrimary,
        )
      }
    }
  }
}

@Composable
private fun InlineMoneyField(
  amount: Double,
  focused: Boolean,
  language: AppLanguage,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = SurfaceWhite,
    border = BorderStroke(if (focused) 1.6.dp else 1.dp, if (focused) EmeraldPrimary else MockupBezel),
    modifier = Modifier
      .fillMaxWidth()
      .height(54.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Text(
        text = formatTaka(amount, language),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        color = if (amount > 0.0) InkDark else InkSecondary.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
private fun CompactMoneyBox(
  amount: Double,
  focused: Boolean,
  language: AppLanguage,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = SurfaceWhite,
    border = BorderStroke(if (focused) 1.5.dp else 1.dp, if (focused) EmeraldPrimary else MockupBezel),
    modifier = Modifier
      .width(104.dp)
      .height(44.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp),
      contentAlignment = Alignment.CenterEnd,
    ) {
      Text(
        text = formatPlainAmountInput(amount, language),
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        color = if (amount > 0.0) InkDark else InkSecondary.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
private fun EntrySummaryListCard(
  entries: List<CashEntryRecord>,
  emptyText: String,
  amountColor: Color,
  language: AppLanguage,
  onDelete: (CashEntryRecord) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, MockupBezel),
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (entries.isEmpty()) {
      Text(
        text = emptyText,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = InkSecondary,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
      )
    } else {
      Column(modifier = Modifier.fillMaxWidth()) {
        entries.forEachIndexed { idx, e ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = e.category.ifBlank { e.note.ifBlank { e.supplierName.ifBlank { "—" } } },
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontSize = 13.5.sp),
              color = InkDark,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = formatTaka(e.amount, language),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
              color = amountColor,
            )
            IconButton(onClick = { onDelete(e) }, modifier = Modifier.size(48.dp)) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = InkSecondary, modifier = Modifier.size(18.dp))
            }
          }
          if (idx < entries.lastIndex) HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)
        }
      }
    }
  }
}

@Composable
private fun MonthMetricCard(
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
    modifier = modifier.height(98.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
        color = InkSecondary,
        maxLines = 1,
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
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
