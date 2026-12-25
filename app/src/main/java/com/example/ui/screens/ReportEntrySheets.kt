package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QuestionMark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.DailyReportStore
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.StockItem
import com.example.data.addPartyCopyFor
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.ui.components.BengaliCalcKeypad
import com.example.ui.components.formatCalcNumber
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.MockupPill
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite

private val SoftMintBanner = Color(0xFFF1FAF5)

data class SelectedStockPurchaseLine(
  val item: StockItem,
  val quantity: Double,
  val unitPrice: Double,
) {
  val total: Double get() = quantity * unitPrice
}

private val expenseCategoriesBn = listOf(
  "চা-নাস্তা",
  "দোকান ভাড়া",
  "বিদ্যুৎ/গ্যাস",
  "কর্মচারীর বেতন",
  "পরিবহন/ভাড়া",
  "মোবাইল/নেট",
  "মেরামত",
  "অন্য",
)

private val expenseCategoriesEn = listOf(
  "Tea/Snacks",
  "Shop rent",
  "Electric/Gas",
  "Staff salary",
  "Transport",
  "Mobile/Net",
  "Repair",
  "Other",
)

private val incomeCategoriesBn = listOf(
  "রিচার্জ/বিকাশ কমিশন",
  "সার্ভিস/মেরামত",
  "ভাড়া পেলাম",
  "কোম্পানির বোনাস",
  "অন্য",
)

private val incomeCategoriesEn = listOf(
  "Recharge/bKash",
  "Service/Repair",
  "Rent received",
  "Company bonus",
  "Other",
)

// --- 1. খরচ যোগ (image_e4897caf.png) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseAddScreen(
  language: AppLanguage,
  dateKey: String,
  onClose: () -> Unit,
  onSaveExpense: (amount: Double, category: String, source: String, note: String, addAnother: Boolean) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val categories = if (isBn) expenseCategoriesBn else expenseCategoriesEn

  var expression by remember { mutableStateOf("") }
  var amountValue by remember { mutableDoubleStateOf(0.0) }
  var selectedCategory by remember { mutableStateOf("") }
  var selectedSource by remember { mutableStateOf(DailyReportStore.SOURCE_CASH) }
  var note by remember { mutableStateOf("") }

  BackHandler { onClose() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (isBn) "খরচ যোগ" else "Add expense",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        color = InkDark,
        modifier = Modifier.weight(1f),
      )
      Surface(
        onClick = onClose,
        shape = CircleShape,
        color = SoftBlueTint.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = if (isBn) "বন্ধ করুন" else "Close",
            tint = InkDark,
            modifier = Modifier.size(20.dp),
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Big emerald-bordered amount box
      AmountDisplayBox(amount = amountValue, language = language)

      Text(
        text = if (isBn) "কিসে খরচ?" else "Expense category",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
        color = InkDark,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        categories.forEach { cat ->
          val active = selectedCategory == cat
          Surface(
            onClick = { selectedCategory = if (active) "" else cat },
            shape = RoundedCornerShape(50),
            color = if (active) MintContainer else SurfaceWhite,
            border = BorderStroke(1.dp, if (active) EmeraldPrimary else MockupBezel),
            modifier = Modifier.height(48.dp),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = cat,
                style = MaterialTheme.typography.bodySmall.copy(
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 13.sp,
                ),
                color = if (active) EmeraldPrimary else InkDark,
              )
            }
          }
        }
      }

      // টাকা দিলেন switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (isBn) "টাকা দিলেন" else "Paid from",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
        )
        SourceSegmentedBar(
          options = listOf(
            DailyReportStore.SOURCE_CASH to (if (isBn) "দোকানের ক্যাশ থেকে" else "Shop cash"),
            DailyReportStore.SOURCE_OTHER to (if (isBn) "অন্য উৎস থেকে" else "Other source"),
          ),
          selectedKey = selectedSource,
          onSelect = { selectedSource = it },
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        placeholder = {
          Text(
            text = if (isBn) "নোট (ঐচ্ছিক)" else "Note (optional)",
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
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      SheetSaveRow(
        addAnotherLabel = if (isBn) "আরেকটা" else "Add another",
        saveLabel = if (isBn) "যোগ করুন" else "Add",
        enabled = amountValue > 0.0,
        onAddAnother = {
          if (amountValue > 0.0) {
            onSaveExpense(amountValue, selectedCategory, selectedSource, note, true)
            expression = ""
            amountValue = 0.0
            selectedCategory = ""
            note = ""
          }
        },
        onSave = {
          if (amountValue > 0.0) {
            onSaveExpense(amountValue, selectedCategory, selectedSource, note, false)
          }
        },
      )

      Spacer(modifier = Modifier.height(6.dp))
    }

    BengaliCalcKeypad(
      expression = expression,
      language = language,
      accentColor = DueRed,
      onExpressionChange = { expression = it },
      onEvaluateResult = { amountValue = it },
    )
  }
}

// --- 2. আয় যোগ (image_3ce8afa7.png, image_2d29a8f4.png, image_142d5251.png) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomeAddScreen(
  language: AppLanguage,
  dateKey: String,
  onClose: () -> Unit,
  onSaveIncome: (amount: Double, category: String, source: String, note: String, addAnother: Boolean) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val categories = if (isBn) incomeCategoriesBn else incomeCategoriesEn

  var expression by remember { mutableStateOf("") }
  var amountValue by remember { mutableDoubleStateOf(0.0) }
  var selectedCategory by remember { mutableStateOf("") }
  var selectedSource by remember { mutableStateOf(DailyReportStore.SOURCE_CASH) }
  var note by remember { mutableStateOf("") }

  BackHandler { onClose() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (isBn) "আয় যোগ" else "Add income",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        color = InkDark,
        modifier = Modifier.weight(1f),
      )
      Surface(
        onClick = onClose,
        shape = CircleShape,
        color = SoftBlueTint.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = if (isBn) "বন্ধ করুন" else "Close",
            tint = InkDark,
            modifier = Modifier.size(20.dp),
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AmountDisplayBox(amount = amountValue, language = language)

      Text(
        text = if (isBn) "কিসের আয়?" else "Income category",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
        color = InkDark,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        categories.forEach { cat ->
          val active = selectedCategory == cat
          Surface(
            onClick = { selectedCategory = if (active) "" else cat },
            shape = RoundedCornerShape(50),
            color = if (active) MintContainer else SurfaceWhite,
            border = BorderStroke(1.dp, if (active) EmeraldPrimary else MockupBezel),
            modifier = Modifier.height(48.dp),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = cat,
                style = MaterialTheme.typography.bodySmall.copy(
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 13.sp,
                ),
                color = if (active) EmeraldPrimary else InkDark,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (isBn) "টাকা এলো" else "Received in",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
        )
        SourceSegmentedBar(
          options = listOf(
            DailyReportStore.SOURCE_CASH to (if (isBn) "দোকানের ক্যাশে" else "Shop cash"),
            DailyReportStore.SOURCE_BKASH_BANK to (if (isBn) "বিকাশ/ব্যাংকে" else "bKash/Bank"),
          ),
          selectedKey = selectedSource,
          onSelect = { selectedSource = it },
          modifier = Modifier.weight(1f),
        )
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        placeholder = {
          Text(
            text = if (isBn) "নোট (ঐচ্ছিক)" else "Note (optional)",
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
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      SheetSaveRow(
        addAnotherLabel = if (isBn) "আরেকটা" else "Add another",
        saveLabel = if (isBn) "যোগ করুন" else "Add",
        enabled = amountValue > 0.0,
        onAddAnother = {
          if (amountValue > 0.0) {
            onSaveIncome(amountValue, selectedCategory, selectedSource, note, true)
            expression = ""
            amountValue = 0.0
            selectedCategory = ""
            note = ""
          }
        },
        onSave = {
          if (amountValue > 0.0) {
            onSaveIncome(amountValue, selectedCategory, selectedSource, note, false)
          }
        },
      )

      Spacer(modifier = Modifier.height(6.dp))
    }

    BengaliCalcKeypad(
      expression = expression,
      language = language,
      accentColor = EmeraldPrimary,
      onExpressionChange = { expression = it },
      onEvaluateResult = { amountValue = it },
    )
  }
}

// --- 3. মাল কিনলাম (image_08be5e42.png, image_c04506d0.png) & স্টকের মাল বাছুন (image_474d6dfb.png) ---

@Composable
fun PurchaseAddScreen(
  language: AppLanguage,
  initialDateKey: String,
  todayPurchaseTotal: Double,
  suppliers: List<LedgerParty>,
  stockItems: List<StockItem>,
  onClose: () -> Unit,
  onOpenDailyClosing: (String) -> Unit,
  onSavePurchase: (
    dateKey: String,
    amount: Double,
    source: String,
    supplier: LedgerParty?,
    note: String,
    stockLines: List<SelectedStockPurchaseLine>,
    addAnother: Boolean,
  ) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val addCopy = remember(language) { addPartyCopyFor(language) }

  var selectedDateMillis by remember(initialDateKey) {
    mutableLongStateOf(DailyReportStore.dayMillisFromKey(initialDateKey))
  }
  val activeDateKey = remember(selectedDateMillis) { DailyReportStore.dateKeyOf(selectedDateMillis) }

  var expression by remember { mutableStateOf("") }
  var amountValue by remember { mutableDoubleStateOf(0.0) }
  var selectedSource by remember { mutableStateOf(DailyReportStore.SOURCE_CASH) }
  var selectedSupplier by remember { mutableStateOf<LedgerParty?>(null) }
  var note by remember { mutableStateOf("") }
  var selectedStockLines by remember { mutableStateOf<List<SelectedStockPurchaseLine>>(emptyList()) }

  var showDateSheet by remember { mutableStateOf(false) }
  var showSupplierPicker by remember { mutableStateOf(false) }
  var showStockPicker by remember { mutableStateOf(false) }

  if (showStockPicker) {
    PickStockForPurchaseScreen(
      language = language,
      stockItems = stockItems,
      initialSelected = selectedStockLines,
      onBack = { showStockPicker = false },
      onApply = { lines ->
        selectedStockLines = lines
        val sum = lines.sumOf { it.total }
        if (sum > 0.0) {
          amountValue = sum
          expression = formatCalcNumber(sum)
        }
        if (note.isBlank() && lines.isNotEmpty()) {
          note = lines.joinToString(", ") { it.item.name }
        }
        showStockPicker = false
      },
    )
    return
  }

  BackHandler { onClose() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Header with date pill and close circle
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (isBn) "মাল কিনলাম" else "Buy stock",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        color = InkDark,
        modifier = Modifier.weight(1f),
      )
      Surface(
        onClick = { showDateSheet = true },
        shape = RoundedCornerShape(50),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.height(48.dp),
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
          val dayTxt = formatBdDayLabel(selectedDateMillis, language)
          val dateTxt = formatBdDateSlash(selectedDateMillis, language)
          val dmTxt = formatBdDayMonth(selectedDateMillis, language)
          Text(
            text = if (dayTxt == "আজ" || dayTxt == "Today") "$dayTxt · $dmTxt" else dmTxt.ifBlank { dateTxt },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = InkDark,
          )
        }
      }
      Spacer(modifier = Modifier.width(6.dp))
      Surface(
        onClick = onClose,
        shape = CircleShape,
        color = SoftBlueTint.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = if (isBn) "বন্ধ করুন" else "Close",
            tint = InkDark,
            modifier = Modifier.size(20.dp),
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
      // Optional today total mint banner matching image_c04506d0.png
      if (todayPurchaseTotal > 0.0) {
        Surface(
          onClick = { onOpenDailyClosing(activeDateKey) },
          shape = RoundedCornerShape(12.dp),
          color = SoftMintBanner,
          border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isBn) {
                "আজ মাল কেনা ${formatTaka(todayPurchaseTotal, language)}"
              } else {
                "Stock bought today ${formatTaka(todayPurchaseTotal, language)}"
              },
              style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 13.sp),
              color = InkDark,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = if (isBn) "দিনের হিসাব ›" else "Daily report ›",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
              color = EmeraldPrimary,
            )
          }
        }
      }

      // টাকা দিলেন (ক্যাশ থেকে | অন্য উৎস | বাকিতে)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = if (isBn) "টাকা দিলেন" else "Paid",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
        )
        SourceSegmentedBar(
          options = listOf(
            DailyReportStore.SOURCE_CASH to (if (isBn) "ক্যাশ থেকে" else "Cash"),
            DailyReportStore.SOURCE_OTHER to (if (isBn) "অন্য উৎস" else "Other"),
            DailyReportStore.SOURCE_DUE to (if (isBn) "বাকিতে" else "On due"),
          ),
          selectedKey = selectedSource,
          onSelect = { selectedSource = it },
          modifier = Modifier.weight(1f),
        )
      }

      // Supplier picker row
      Surface(
        onClick = { showSupplierPicker = true },
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(SoftBlueTint),
            contentAlignment = Alignment.Center,
          ) {
            if (selectedSupplier != null) {
              Text(
                text = selectedSupplier!!.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                fontWeight = FontWeight.Bold,
                color = EmeraldPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.QuestionMark,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = selectedSupplier?.name ?: (if (isBn) "কার কাছ থেকে (ঐচ্ছিক)" else "Supplier (optional)"),
            style = MaterialTheme.typography.bodyMedium.copy(
              fontWeight = if (selectedSupplier != null) FontWeight.Bold else FontWeight.Normal,
              fontSize = 14.5.sp,
            ),
            color = if (selectedSupplier != null) InkDark else InkSecondary,
            modifier = Modifier.weight(1f),
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = InkSecondary,
          )
        }
      }

      AmountDisplayBox(amount = amountValue, language = language)

      // Dashed emerald stock picker button matching image_08be5e42.png
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(SoftMintBanner)
          .drawBehind {
            drawRoundRect(
              color = EmeraldPrimary.copy(alpha = 0.55f),
              cornerRadius = CornerRadius(14.dp.toPx()),
              style = Stroke(
                width = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
              ),
            )
          }
          .clickable { showStockPicker = true }
          .padding(horizontal = 14.dp, vertical = 12.dp)
          .testTag("purchase_pick_stock_button"),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.Inventory2,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            val stockCount = selectedStockLines.size
            Text(
              text = if (stockCount > 0) {
                if (isBn) "${formatNumberFor(stockCount, language)}টা স্টকের মাল বাছাই করা" else "$stockCount stock items selected"
              } else {
                if (isBn) "স্টকের মাল বাছুন" else "Pick stock items"
              },
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
              color = EmeraldPrimary,
            )
            Text(
              text = if (isBn) "টাকা নিজে যোগ হবে, স্টকেও উঠবে" else "Amount & stock update automatically",
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
              color = InkSecondary,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = EmeraldPrimary,
          )
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        placeholder = {
          Text(
            text = if (isBn) "কী মাল (ঐচ্ছিক) — যেমন চাল, তেল" else "Items (optional) — e.g. rice, oil",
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
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      SheetSaveRow(
        addAnotherLabel = if (isBn) "আরেকটা" else "Add another",
        saveLabel = if (isBn) "যোগ করুন" else "Add",
        enabled = amountValue > 0.0,
        onAddAnother = {
          if (amountValue > 0.0) {
            onSavePurchase(activeDateKey, amountValue, selectedSource, selectedSupplier, note, selectedStockLines, true)
            expression = ""
            amountValue = 0.0
            note = ""
            selectedStockLines = emptyList()
          }
        },
        onSave = {
          if (amountValue > 0.0) {
            onSavePurchase(activeDateKey, amountValue, selectedSource, selectedSupplier, note, selectedStockLines, false)
          }
        },
      )

      Spacer(modifier = Modifier.height(6.dp))
    }

    BengaliCalcKeypad(
      expression = expression,
      language = language,
      accentColor = DueRed,
      onExpressionChange = { expression = it },
      onEvaluateResult = { amountValue = it },
    )
  }

  if (showDateSheet) {
    OldDueDateSheet(
      copy = addCopy,
      language = language,
      selectedDateMillis = selectedDateMillis,
      titleOverride = if (isBn) "তারিখে যান" else "Pick date",
      blockFutureDates = true,
      onDismiss = { showDateSheet = false },
      onDateSelected = { picked ->
        selectedDateMillis = picked
        showDateSheet = false
      },
    )
  }

  if (showSupplierPicker) {
    AlertDialog(
      onDismissRequest = { showSupplierPicker = false },
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = if (isBn) "সরবরাহকারী বাছুন" else "Choose supplier",
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
      },
      text = {
        if (suppliers.isEmpty()) {
          Text(
            text = if (isBn) "কোনো সরবরাহকারী যোগ করা হয়নি।" else "No suppliers added yet.",
            color = InkSecondary,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(
              onClick = {
                selectedSupplier = null
                showSupplierPicker = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(if (isBn) "কেউ না (ঐচ্ছিক)" else "None (optional)", color = InkSecondary)
            }
            suppliers.forEach { sup ->
              Surface(
                onClick = {
                  selectedSupplier = sup
                  showSupplierPicker = false
                },
                shape = RoundedCornerShape(12.dp),
                color = if (selectedSupplier?.id == sup.id) MintContainer else SurfaceWhite,
                border = BorderStroke(1.dp, if (selectedSupplier?.id == sup.id) EmeraldPrimary else MockupBezel),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(sup.name, fontWeight = FontWeight.Bold, color = InkDark, modifier = Modifier.weight(1f))
                  Text(formatTaka(sup.balance, language), color = InkSecondary, fontSize = 13.sp)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSupplierPicker = false }) {
          Text(if (isBn) "বন্ধ" else "Close", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

// --- 4. স্টকের মাল বাছুন (image_474d6dfb.png) ---

@Composable
fun PickStockForPurchaseScreen(
  language: AppLanguage,
  stockItems: List<StockItem>,
  initialSelected: List<SelectedStockPurchaseLine>,
  onBack: () -> Unit,
  onApply: (List<SelectedStockPurchaseLine>) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  var query by remember { mutableStateOf("") }
  var lowOnly by remember { mutableStateOf(false) }

  val selectedMap = remember {
    mutableStateMapOf<String, Pair<Double, Double>>().apply {
      initialSelected.forEach { put(it.item.id, it.quantity to it.unitPrice) }
    }
  }

  val displayed = remember(stockItems, query, lowOnly) {
    val q = query.trim().lowercase()
    stockItems.filter { item ->
      val matchQ = q.isEmpty() || item.name.lowercase().contains(q)
      val matchLow = !lowOnly || (item.lowStockThreshold > 0.0 && item.quantity <= item.lowStockThreshold)
      matchQ && matchLow
    }
  }

  val totalLines = selectedMap.size
  val totalAmount = selectedMap.values.sumOf { (q, p) -> q * p }

  BackHandler { onBack() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onBack,
        shape = CircleShape,
        color = SoftBlueTint.copy(alpha = 0.7f),
        modifier = Modifier.size(48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (isBn) "ফিরে যান" else "Back",
            tint = InkDark,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = if (isBn) "স্টকের মাল বাছুন" else "Pick stock items",
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
        color = InkDark,
      )
    }

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      placeholder = { Text(if (isBn) "পণ্য খুঁজুন" else "Search product", color = InkSecondary) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceWhite,
        unfocusedContainerColor = SurfaceWhite,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = MockupBezel,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    )

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChipPill(
        label = if (isBn) "কম স্টক" else "Low stock",
        selected = lowOnly,
        onClick = { lowOnly = true },
      )
      FilterChipPill(
        label = if (isBn) "সব" else "All",
        selected = !lowOnly,
        onClick = { lowOnly = false },
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(displayed, key = { it.id }) { item ->
        val pair = selectedMap[item.id]
        val isChecked = pair != null
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          shadowElevation = 1.5.dp,
          border = BorderStroke(1.dp, if (isChecked) EmeraldPrimary else MockupBezel),
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              if (isChecked) {
                selectedMap.remove(item.id)
              } else {
                selectedMap[item.id] = 1.0 to item.buyPrice.coerceAtLeast(0.0)
              }
            },
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(RoundedCornerShape(7.dp))
                  .background(if (isChecked) EmeraldPrimary else SurfaceWhite)
                  .border(1.5.dp, if (isChecked) EmeraldPrimary else MockupBezel, RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center,
              ) {
                if (isChecked) {
                  Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
                  color = InkDark,
                )
                val qtyTxt = formatPlainAmountInput(item.quantity, language)
                Text(
                  text = if (isBn) "আছে $qtyTxt ${item.unit}" else "In stock $qtyTxt ${item.unit}",
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                  color = InkSecondary,
                )
              }
            }

            if (isChecked && pair != null) {
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                var qtyStr by remember(item.id) { mutableStateOf(formatPlainAmountInput(pair.first, language)) }
                var priceStr by remember(item.id) { mutableStateOf(formatPlainAmountInput(pair.second, language)) }

                OutlinedTextField(
                  value = qtyStr,
                  onValueChange = { raw ->
                    qtyStr = raw.filter { c -> c.isDigit() || c in '০'..'৯' || c == '.' }
                    val q = fromBdDigits(qtyStr).toDoubleOrNull() ?: 0.0
                    selectedMap[item.id] = q to (selectedMap[item.id]?.second ?: pair.second)
                  },
                  label = { Text(if (isBn) "পরিমাণ (${item.unit})" else "Qty (${item.unit})", fontSize = 12.sp) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = priceStr,
                  onValueChange = { raw ->
                    priceStr = raw.filter { c -> c.isDigit() || c in '০'..'৯' || c == '.' }
                    val p = fromBdDigits(priceStr).toDoubleOrNull() ?: 0.0
                    selectedMap[item.id] = (selectedMap[item.id]?.first ?: pair.first) to p
                  },
                  label = { Text(if (isBn) "দাম (৳)" else "Rate (৳)", fontSize = 12.sp) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      item {
        Text(
          text = if (isBn) "নতুন পণ্য স্টকের পাতা থেকে যোগ করুন।" else "Add new products from the Stock screen.",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
          modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
        )
      }
    }

    HorizontalDivider(color = MockupBezel, thickness = 1.dp)

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(SurfaceWhite)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isBn) "${formatNumberFor(totalLines, language)}টা মাল" else "$totalLines items",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
          color = InkDark,
        )
        Text(
          text = if (isBn) "মোট ${formatTaka(totalAmount, language)}" else "Total ${formatTaka(totalAmount, language)}",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
        )
      }
      Button(
        onClick = {
          val lines = selectedMap.mapNotNull { (id, qp) ->
            val stock = stockItems.firstOrNull { it.id == id } ?: return@mapNotNull null
            SelectedStockPurchaseLine(stock, qp.first, qp.second)
          }
          onApply(lines)
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        modifier = Modifier.height(50.dp),
      ) {
        Text(
          text = if (isBn) "বসান" else "Apply",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
          color = SurfaceWhite,
          modifier = Modifier.padding(horizontal = 12.dp),
        )
      }
    }
  }
}

// --- Shared Sheet UI Primitives ---

@Composable
private fun AmountDisplayBox(
  amount: Double,
  language: AppLanguage,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.6.dp, EmeraldPrimary),
    modifier = Modifier
      .fillMaxWidth()
      .height(58.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Text(
        text = formatTaka(amount, language),
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 22.sp,
        ),
        color = if (amount > 0.0) InkDark else InkSecondary.copy(alpha = 0.7f),
      )
    }
  }
}

@Composable
private fun SourceSegmentedBar(
  options: List<Pair<String, String>>,
  selectedKey: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = SoftBlueTint.copy(alpha = 0.65f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      options.forEach { (key, label) ->
        val selected = key == selectedKey
        Surface(
          onClick = { onSelect(key) },
          shape = RoundedCornerShape(11.dp),
          color = if (selected) SurfaceWhite else Color.Transparent,
          shadowElevation = if (selected) 1.dp else 0.dp,
          modifier = Modifier
            .weight(1f)
            .height(44.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp,
              ),
              color = if (selected) EmeraldPrimary else InkDark,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SheetSaveRow(
  addAnotherLabel: String,
  saveLabel: String,
  enabled: Boolean,
  onAddAnother: () -> Unit,
  onSave: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      onClick = onAddAnother,
      enabled = enabled,
      shape = RoundedCornerShape(14.dp),
      color = SoftBlueTint,
      modifier = Modifier
        .weight(1f)
        .height(50.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          tint = if (enabled) EmeraldPrimary else InkSecondary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = addAnotherLabel,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
          color = if (enabled) EmeraldPrimary else InkSecondary,
        )
      }
    }

    Button(
      onClick = onSave,
      enabled = enabled,
      shape = RoundedCornerShape(14.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = EmeraldPrimary,
        disabledContainerColor = MockupPill,
        disabledContentColor = InkSecondary,
      ),
      modifier = Modifier
        .weight(1f)
        .height(50.dp),
    ) {
      Text(
        text = saveLabel,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
      )
    }
  }
}

@Composable
private fun FilterChipPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (selected) MintContainer else SurfaceWhite,
    border = BorderStroke(1.dp, if (selected) EmeraldPrimary else MockupBezel),
    modifier = Modifier.height(48.dp),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 18.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          fontSize = 13.5.sp,
        ),
        color = if (selected) EmeraldPrimary else InkDark,
      )
    }
  }
}
