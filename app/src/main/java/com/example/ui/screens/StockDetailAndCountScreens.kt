package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.StockCopy
import com.example.data.StockHistoryEntry
import com.example.data.StockHistoryStore
import com.example.data.StockItem
import com.example.data.addPartyCopyFor
import com.example.data.formatCleanDecimal
import com.example.data.formatDateMillis
import com.example.data.formatNumberString
import com.example.data.formatQty
import com.example.data.formatTaka
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.MockupPill
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite

private val CountProgressTrack = Color(0xFFE9EEF5)
private val MutedPlaceholderGrey = Color(0xFF98A2B3)

private enum class ProductDetailTab {
  COUNT,
  STOCK_IN,
}

private enum class StockInPaymentSource {
  CASH,
  OTHER,
  DUE,
}

private fun sanitizeStockDecimal(input: String): String {
  var seenDot = false
  return buildString {
    for (ch in input) {
      val normalized = when (ch) {
        '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
        '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
        else -> ch
      }
      if (normalized.isDigit()) {
        append(normalized)
      } else if (normalized == '.' && !seenDot) {
        seenDot = true
        append(normalized)
      }
    }
  }
}

@Composable
fun StockCountAllScreen(
  language: AppLanguage,
  copy: StockCopy,
  items: List<StockItem>,
  onBack: () -> Unit,
  onSaveCounts: (updates: List<Pair<StockItem, Double>>) -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  val enteredMap = remember { mutableStateMapOf<String, String>() }

  val filteredItems = remember(items, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) items else items.filter { it.name.lowercase().contains(q) }
  }

  val countedCount = items.count { item ->
    val txt = enteredMap[item.id].orEmpty()
    txt.isNotBlank() && txt.toDoubleOrNull() != null
  }
  val progress = if (items.isEmpty()) 0f else (countedCount.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
  val estimatedSales = items.sumOf { item ->
    val counted = enteredMap[item.id]?.toDoubleOrNull()
    if (counted != null && counted < item.quantity && item.buyPrice > 0.0) {
      (item.quantity - counted) * item.buyPrice
    } else {
      0.0
    }
  }

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      // Top bar matching image_1b45201b.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("count_all_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = copy.countAllButton,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Surface(
          onClick = {
            val now = System.currentTimeMillis()
            val updates = items.mapNotNull { item ->
              val counted = enteredMap[item.id]?.toDoubleOrNull() ?: return@mapNotNull null
              item to counted.coerceAtLeast(0.0)
            }
            if (updates.isNotEmpty()) {
              updates.forEach { (item, countedQty) ->
                StockHistoryStore.addEntry(
                  context = context,
                  itemId = item.id,
                  entry = StockHistoryEntry(
                    kind = StockHistoryStore.KIND_COUNT,
                    qtyText = formatQty(countedQty),
                    unit = item.unit,
                    timestampMillis = now,
                  ),
                )
              }
              StockHistoryStore.setLastCountMillis(context, now)
              onSaveCounts(updates)
            } else {
              StockHistoryStore.setLastCountMillis(context, now)
              onBack()
            }
          },
          shape = RoundedCornerShape(50),
          color = EmeraldPrimary,
          modifier = Modifier
            .padding(end = 8.dp)
            .height(48.dp)
            .testTag("count_all_save_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Check,
              contentDescription = null,
              tint = SurfaceWhite,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = copy.countAllSaveButton,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
              ),
              color = SurfaceWhite,
            )
          }
        }
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Progress Card
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = copy.countedProgress(countedCount, items.size),
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                  ),
                  color = InkDark,
                )
                Text(
                  text = "${copy.salesPrefix} ${formatTaka(estimatedSales, language)}",
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                  ),
                  color = InkSecondary,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              LinearProgressIndicator(
                progress = { progress },
                color = EmeraldPrimary,
                trackColor = CountProgressTrack,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(50)),
              )
            }
          }
        }

        // Search Bar
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = {
              Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = InkSecondary,
              )
            },
            placeholder = {
              Text(
                text = copy.searchProductHint,
                color = MutedPlaceholderGrey,
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = SurfaceWhite,
              unfocusedContainerColor = SurfaceWhite,
              focusedBorderColor = EmeraldPrimary,
              unfocusedBorderColor = MockupBezel,
              cursorColor = EmeraldPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("count_all_search_input"),
          )
        }

        items(filteredItems, key = { it.id }) { item ->
          val currentText = enteredMap[item.id].orEmpty()
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            shadowElevation = 1.5.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.name,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                  ),
                  color = InkDark,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${copy.recordedPrefix} ${formatNumberString(formatQty(item.quantity), language)} ${item.unit}",
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                  color = InkSecondary,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(
                  width = if (currentText.isNotBlank()) 1.5.dp else 1.dp,
                  color = if (currentText.isNotBlank()) EmeraldPrimary else OutlineLight,
                ),
                modifier = Modifier
                  .width(104.dp)
                  .height(48.dp),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  BasicTextField(
                    value = currentText,
                    onValueChange = { raw ->
                      enteredMap[item.id] = sanitizeStockDecimal(raw)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(EmeraldPrimary),
                    textStyle = TextStyle(
                      color = InkDark,
                      fontSize = 16.sp,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                    ),
                    decorationBox = { innerTextField ->
                      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        if (currentText.isEmpty()) {
                          Text(
                            text = "—",
                            color = MutedPlaceholderGrey,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                          )
                        }
                        innerTextField()
                      }
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("count_all_input_${item.id}"),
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

@Composable
fun StockProductDetailScreen(
  language: AppLanguage,
  copy: StockCopy,
  item: StockItem,
  parties: List<LedgerParty>,
  onBack: () -> Unit,
  onEditProduct: (StockItem) -> Unit,
  onUpdateStockItem: (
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
  onRecordShopExpense: (amount: Double, note: String) -> Unit,
  onRecordSupplierDue: (supplier: LedgerParty, amount: Double, note: String) -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val feedback = LocalSuccessFeedback.current
  val addPartyCopy = remember(language) { addPartyCopyFor(language) }

  var selectedTab by remember { mutableStateOf(ProductDetailTab.COUNT) }
  var showOverflowMenu by remember { mutableStateOf(false) }

  // History list persisted locally per item
  var historyRefreshKey by remember { mutableStateOf(0) }
  val historyEntries = remember(item.id, historyRefreshKey) {
    StockHistoryStore.getEntries(context, item.id)
  }

  // Count tab state
  var countedQtyText by remember(item.id) { mutableStateOf("") }
  val countedQtyValue = countedQtyText.toDoubleOrNull() ?: item.quantity
  val newStockValue = (countedQtyValue * item.buyPrice).coerceAtLeast(0.0)

  // Stock-in tab state
  var receivedQtyText by remember(item.id) { mutableStateOf("") }
  var unitBuyPriceText by remember(item.id, item.buyPrice) {
    mutableStateOf(formatCleanDecimal(item.buyPrice))
  }
  var totalCostText by remember(item.id) { mutableStateOf("") }
  var paymentSource by remember { mutableStateOf(StockInPaymentSource.CASH) }
  var selectedSupplierId by remember(item.id, item.supplierId) { mutableStateOf(item.supplierId) }
  var selectedSupplierName by remember(item.id, item.supplierName) { mutableStateOf(item.supplierName) }
  var showSupplierSheet by remember { mutableStateOf(false) }
  var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var showDateSheet by remember { mutableStateOf(false) }

  val suppliers = remember(parties) {
    parties.filter { it.partyType == PartyType.SUPPLIER.name }
  }
  val dateChipLabel = remember(selectedDateMillis, language) {
    val dateText = formatDateMillis(selectedDateMillis, language)
    if (StockHistoryStore.isTodayInDhaka(selectedDateMillis)) {
      "${copy.todayLabel} · $dateText"
    } else {
      dateText
    }
  }

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      // Top bar matching image_7ba4b024.png / image_b18e72f9.png / image_aa5bb0c7.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("product_detail_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box {
          IconButton(
            onClick = { showOverflowMenu = true },
            modifier = Modifier.testTag("product_detail_more_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.MoreVert,
              contentDescription = "More options",
              tint = InkDark,
            )
          }
          DropdownMenu(
            expanded = showOverflowMenu,
            onDismissRequest = { showOverflowMenu = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(180.dp),
          ) {
            DropdownMenuItem(
              text = {
                Text(
                  text = copy.editMenuLabel,
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                  color = InkDark,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Outlined.Edit,
                  contentDescription = null,
                  tint = InkDark,
                )
              },
              onClick = {
                showOverflowMenu = false
                onEditProduct(item)
              },
              modifier = Modifier.testTag("product_detail_edit_menu_item"),
            )
          }
        }
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 2-tab segmented switcher: গুনে লিখুন | মাল এসেছে
        item {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MockupPill,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              SegmentedTabPill(
                label = copy.tabCountWrite,
                selected = selectedTab == ProductDetailTab.COUNT,
                onClick = { selectedTab = ProductDetailTab.COUNT },
                modifier = Modifier
                  .weight(1f)
                  .testTag("product_tab_count"),
              )
              SegmentedTabPill(
                label = copy.tabStockIn,
                selected = selectedTab == ProductDetailTab.STOCK_IN,
                onClick = { selectedTab = ProductDetailTab.STOCK_IN },
                modifier = Modifier
                  .weight(1f)
                  .testTag("product_tab_stock_in"),
              )
            }
          }
        }

        if (selectedTab == ProductDetailTab.COUNT) {
          item {
            Column(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = copy.shelfQtyNowLabel(item.unit),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.5.sp,
                ),
                color = InkDark,
                modifier = Modifier.padding(bottom = 8.dp),
              )
              OutlinedTextField(
                value = countedQtyText,
                onValueChange = { countedQtyText = sanitizeStockDecimal(it) },
                placeholder = {
                  Text(
                    text = formatNumberString(formatQty(item.quantity), language),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedPlaceholderGrey,
                  )
                },
                textStyle = TextStyle(
                  fontSize = 24.sp,
                  fontWeight = FontWeight.Bold,
                  color = InkDark,
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = SurfaceWhite,
                  unfocusedContainerColor = SurfaceWhite,
                  focusedBorderColor = EmeraldPrimary,
                  unfocusedBorderColor = EmeraldPrimary,
                  cursorColor = EmeraldPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(68.dp)
                  .testTag("product_count_input"),
              )

              Spacer(modifier = Modifier.height(14.dp))

              // Summary card: হিসাবে ছিল | নতুন স্টকের দাম
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceWhite,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, MockupBezel),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = copy.wasInRecordLabel,
                      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                      color = InkSecondary,
                    )
                    Text(
                      text = "${formatNumberString(formatQty(item.quantity), language)} ${item.unit}",
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                      ),
                      color = InkDark,
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = copy.newStockValueLabel,
                      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                      color = InkSecondary,
                    )
                    Text(
                      text = formatTaka(newStockValue, language),
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                      ),
                      color = InkDark,
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              Button(
                onClick = {
                  val qtyToSave = (countedQtyText.toDoubleOrNull() ?: item.quantity).coerceAtLeast(0.0)
                  val now = System.currentTimeMillis()
                  onUpdateStockItem(
                    item.id,
                    item.name,
                    item.unit,
                    qtyToSave,
                    item.buyPrice,
                    item.sellPrice,
                    item.lowStockThreshold,
                    item.supplierId,
                    item.supplierName,
                  )
                  StockHistoryStore.addEntry(
                    context = context,
                    itemId = item.id,
                    entry = StockHistoryEntry(
                      kind = StockHistoryStore.KIND_COUNT,
                      qtyText = formatQty(qtyToSave),
                      unit = item.unit,
                      timestampMillis = now,
                    ),
                  )
                  countedQtyText = ""
                  historyRefreshKey++
                  feedback.show(if (language == AppLanguage.BANGLA) "গণনা সংরক্ষিত" else "Count saved") {
                    onBack()
                  }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = EmeraldPrimary,
                  contentColor = SurfaceWhite,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(54.dp)
                  .testTag("product_count_save_button"),
              ) {
                Text(
                  text = copy.saveButton,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                  ),
                )
              }
            }
          }
        } else {
          // মাল এসেছে tab matching image_b18e72f9.png
          item {
            Column(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = copy.howMuchCameLabel(
                  item.unit,
                  formatNumberString(formatQty(item.quantity), language),
                ),
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.5.sp,
                ),
                color = InkDark,
                modifier = Modifier.padding(bottom = 8.dp),
              )
              OutlinedTextField(
                value = receivedQtyText,
                onValueChange = { raw ->
                  val clean = sanitizeStockDecimal(raw)
                  receivedQtyText = clean
                  val q = clean.toDoubleOrNull() ?: 0.0
                  val p = unitBuyPriceText.toDoubleOrNull() ?: 0.0
                  totalCostText = if (q > 0.0 && p > 0.0) formatCleanDecimal(q * p) else ""
                },
                textStyle = TextStyle(
                  fontSize = 24.sp,
                  fontWeight = FontWeight.Bold,
                  color = InkDark,
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = SurfaceWhite,
                  unfocusedContainerColor = SurfaceWhite,
                  focusedBorderColor = EmeraldPrimary,
                  unfocusedBorderColor = EmeraldPrimary,
                  cursorColor = EmeraldPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(68.dp)
                  .testTag("product_stock_in_qty_input"),
              )

              Spacer(modifier = Modifier.height(14.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = copy.buyingPriceLabel(item.unit),
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 14.sp,
                    ),
                    color = InkDark,
                    modifier = Modifier.padding(bottom = 6.dp),
                  )
                  OutlinedTextField(
                    value = unitBuyPriceText,
                    onValueChange = { raw ->
                      val clean = sanitizeStockDecimal(raw)
                      unitBuyPriceText = clean
                      val q = receivedQtyText.toDoubleOrNull() ?: 0.0
                      val p = clean.toDoubleOrNull() ?: 0.0
                      totalCostText = if (q > 0.0 && p > 0.0) formatCleanDecimal(q * p) else ""
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = SurfaceWhite,
                      unfocusedContainerColor = SurfaceWhite,
                      focusedBorderColor = EmeraldPrimary,
                      unfocusedBorderColor = OutlineLight,
                      cursorColor = EmeraldPrimary,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("product_stock_in_price_input"),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = copy.totalLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 14.sp,
                    ),
                    color = InkDark,
                    modifier = Modifier.padding(bottom = 6.dp),
                  )
                  OutlinedTextField(
                    value = totalCostText,
                    onValueChange = { raw ->
                      val clean = sanitizeStockDecimal(raw)
                      totalCostText = clean
                      val total = clean.toDoubleOrNull() ?: 0.0
                      val q = receivedQtyText.toDoubleOrNull() ?: 0.0
                      if (q > 0.0 && total > 0.0) {
                        unitBuyPriceText = formatCleanDecimal(total / q)
                      }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedContainerColor = SurfaceWhite,
                      unfocusedContainerColor = SurfaceWhite,
                      focusedBorderColor = EmeraldPrimary,
                      unfocusedBorderColor = OutlineLight,
                      cursorColor = EmeraldPrimary,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("product_stock_in_total_input"),
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              // 3-tab payment source switcher: ক্যাশ থেকে | অন্য উৎস | বাকিতে
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MockupPill,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  SegmentedTabPill(
                    label = copy.payCash,
                    selected = paymentSource == StockInPaymentSource.CASH,
                    onClick = { paymentSource = StockInPaymentSource.CASH },
                    modifier = Modifier.weight(1f),
                  )
                  SegmentedTabPill(
                    label = copy.payOther,
                    selected = paymentSource == StockInPaymentSource.OTHER,
                    onClick = { paymentSource = StockInPaymentSource.OTHER },
                    modifier = Modifier.weight(1f),
                  )
                  SegmentedTabPill(
                    label = copy.payDue,
                    selected = paymentSource == StockInPaymentSource.DUE,
                    onClick = { paymentSource = StockInPaymentSource.DUE },
                    modifier = Modifier.weight(1f),
                  )
                }
              }

              if (paymentSource == StockInPaymentSource.DUE) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                  onClick = { showSupplierSheet = true },
                  shape = RoundedCornerShape(16.dp),
                  color = SurfaceWhite,
                  shadowElevation = 1.5.dp,
                  border = BorderStroke(1.dp, MockupBezel),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_in_supplier_picker"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Box(
                      modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MintContainer),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                      text = copy.supplierLabel,
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                      ),
                      color = InkDark,
                      modifier = Modifier.weight(1f),
                    )
                    Text(
                      text = selectedSupplierName.ifBlank { copy.chooseLabel },
                      style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp,
                      ),
                      color = if (selectedSupplierName.isNotBlank()) EmeraldPrimary else InkSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                      contentDescription = null,
                      tint = EmeraldPrimary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              // Date chip matching আজ · ২৪ ডিসেম্বর
              Surface(
                onClick = { showDateSheet = true },
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, MockupBezel),
                modifier = Modifier
                  .height(48.dp)
                  .testTag("stock_in_date_chip"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = InkDark,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = dateChipLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 14.5.sp,
                    ),
                    color = InkDark,
                  )
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              val addedQty = receivedQtyText.toDoubleOrNull() ?: 0.0
              Button(
                onClick = {
                  if (addedQty > 0.0) {
                    val newBuyPrice = unitBuyPriceText.toDoubleOrNull() ?: item.buyPrice
                    val totalAmount = totalCostText.toDoubleOrNull() ?: (addedQty * newBuyPrice)
                    val newQty = item.quantity + addedQty
                    val noteSummary = "${item.name} (+${formatNumberString(formatQty(addedQty), language)} ${item.unit})"

                    onUpdateStockItem(
                      item.id,
                      item.name,
                      item.unit,
                      newQty,
                      if (newBuyPrice > 0.0) newBuyPrice else item.buyPrice,
                      item.sellPrice,
                      item.lowStockThreshold,
                      selectedSupplierId.ifBlank { item.supplierId },
                      selectedSupplierName.ifBlank { item.supplierName },
                    )

                    if (totalAmount > 0.0) {
                      when (paymentSource) {
                        StockInPaymentSource.CASH -> {
                          onRecordShopExpense(totalAmount, noteSummary)
                        }
                        StockInPaymentSource.DUE -> {
                          val supplier = suppliers.firstOrNull { it.id == selectedSupplierId }
                          if (supplier != null) {
                            onRecordSupplierDue(supplier, totalAmount, noteSummary)
                          }
                        }
                        StockInPaymentSource.OTHER -> Unit
                      }
                    }

                    StockHistoryStore.addEntry(
                      context = context,
                      itemId = item.id,
                      entry = StockHistoryEntry(
                        kind = StockHistoryStore.KIND_RECEIVE,
                        qtyText = formatQty(addedQty),
                        unit = item.unit,
                        timestampMillis = selectedDateMillis,
                      ),
                    )
                    receivedQtyText = ""
                    totalCostText = ""
                    historyRefreshKey++
                    feedback.show(if (language == AppLanguage.BANGLA) "মাল যোগ হয়েছে" else "Stock added") {
                      onBack()
                    }
                  }
                },
                enabled = addedQty > 0.0,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = EmeraldPrimary,
                  contentColor = SurfaceWhite,
                  disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
                  disabledContentColor = SurfaceWhite,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(54.dp)
                  .testTag("product_stock_in_save_button"),
              ) {
                Text(
                  text = copy.saveButton,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                  ),
                )
              }
            }
          }
        }

        // History Section: ইতিহাস
        item {
          Text(
            text = copy.historyHeader,
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
            ),
            color = InkSecondary,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        if (historyEntries.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = copy.historyEmpty,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
              )
            }
          }
        } else {
          items(historyEntries) { entry ->
            val localizedQty = formatNumberString(entry.qtyText, language)
            val titleText = if (entry.kind == StockHistoryStore.KIND_RECEIVE) {
              copy.historyReceiveLabel(localizedQty, entry.unit)
            } else {
              copy.historyCountLabel(localizedQty, entry.unit)
            }
            val dateText = formatDateMillis(entry.timestampMillis, language)
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SurfaceWhite,
              shadowElevation = 1.5.dp,
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (entry.kind == StockHistoryStore.KIND_RECEIVE) MintContainer else SoftBlueTint),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.AssignmentTurnedIn,
                    contentDescription = null,
                    tint = if (entry.kind == StockHistoryStore.KIND_RECEIVE) EmeraldPrimary else InkDark,
                    modifier = Modifier.size(20.dp),
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 15.5.sp,
                    ),
                    color = InkDark,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = InkSecondary,
                  )
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }

  if (showSupplierSheet) {
    ChooseSupplierBottomSheet(
      copy = copy,
      suppliers = suppliers,
      selectedSupplierId = selectedSupplierId,
      onDismiss = { showSupplierSheet = false },
      onSelect = { party ->
        if (party == null) {
          selectedSupplierId = ""
          selectedSupplierName = ""
        } else {
          selectedSupplierId = party.id
          selectedSupplierName = party.name
        }
        showSupplierSheet = false
      },
    )
  }

  if (showDateSheet) {
    OldDueDateSheet(
      copy = addPartyCopy,
      language = language,
      selectedDateMillis = selectedDateMillis,
      blockFutureDates = true,
      onDismiss = { showDateSheet = false },
      onDateSelected = { millis ->
        selectedDateMillis = millis
        showDateSheet = false
      },
    )
  }
}

@Composable
private fun SegmentedTabPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(if (selected) MintContainer else Color.Transparent)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 14.5.sp,
      ),
      color = if (selected) EmeraldPrimary else InkSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
