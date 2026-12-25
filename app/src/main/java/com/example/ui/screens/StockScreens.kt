package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.PurchaseItem
import com.example.data.PurchaseList
import com.example.data.STOCK_UNIT_PRESETS
import com.example.data.StockCopy
import com.example.data.StockHistoryStore
import com.example.data.StockItem
import com.example.data.formatCleanDecimal
import com.example.data.formatNumberString
import com.example.data.formatQty
import com.example.data.formatTaka
import com.example.ui.components.HisabPullToRefreshBox
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.MockupPill
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite

private val CreamBadgeBg = Color(0xFFFBF3D5)
private val CreamBadgeText = Color(0xFF7A5600)
private val CartIconAmber = Color(0xFF8C6200)
private val MutedAmountGrey = Color(0xFF98A2B3)
private val AlertDotRed = Color(0xFFE53935)
private val EditTotalMintBg = Color(0xFFF1FAF5)

@Composable
fun StockInventoryScreen(
  language: AppLanguage,
  copy: StockCopy,
  items: List<StockItem>,
  purchaseLists: List<PurchaseList>,
  purchaseItems: List<PurchaseItem> = emptyList(),
  onBack: () -> Unit,
  onAddNewProduct: () -> Unit,
  onCountAll: () -> Unit,
  onOpenProduct: (StockItem) -> Unit,
  onOpenPurchaseList: () -> Unit,
  isRefreshing: Boolean = false,
  onRefresh: () -> Unit = {},
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  var showAlertsDialog by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }

  val totalValue = remember(items) { items.sumOf { (it.quantity * it.buyPrice).coerceAtLeast(0.0) } }
  val lowStockItems = remember(items) {
    items.filter { it.lowStockThreshold > 0.0 && it.quantity <= it.lowStockThreshold }
  }
  val openLists = remember(purchaseLists) { purchaseLists.filter { !it.finished } }
  val openListIds = remember(openLists) { openLists.map { it.id }.toSet() }
  val openListItems = remember(purchaseItems, openListIds) {
    purchaseItems.filter { it.listId in openListIds }
  }
  val openBoughtCount = remember(openListItems) { openListItems.count { it.purchased } }
  val lastCountMillis = remember(items) { StockHistoryStore.getLastCountMillis(context) }
  val lastCountText = remember(lastCountMillis, language) {
    StockHistoryStore.formatLastCountLabel(lastCountMillis, language)
  }

  val filteredItems = remember(items, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) items else items.filter {
      it.name.lowercase().contains(q) || it.supplierName.lowercase().contains(q)
    }
  }

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Top Bar matching image_9667185a.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("stock_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = copy.title,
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
          shape = RoundedCornerShape(50),
          color = CreamBadgeBg,
        ) {
          Text(
            text = copy.countBadge(items.size),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 12.5.sp,
            ),
            color = CreamBadgeText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { showAlertsDialog = true }
            .testTag("stock_alerts_button"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(MintContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.NotificationsNone,
              contentDescription = copy.lowStockAlertsTitle,
              tint = EmeraldPrimary,
              modifier = Modifier.size(21.dp),
            )
          }
          if (lowStockItems.isNotEmpty()) {
            Box(
              modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-6).dp, y = 6.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(AlertDotRed),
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
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        // Summary Card matching image_9667185a.png
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            shadowElevation = 2.5.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
              Text(
                text = copy.currentStockPrice,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = InkSecondary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = formatTaka(totalValue, language),
                style = MaterialTheme.typography.headlineMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 30.sp,
                ),
                color = if (totalValue > 0.0) EmeraldPrimary else MutedAmountGrey,
              )
              Spacer(modifier = Modifier.height(4.dp))
              val subtitleText = buildString {
                append(copy.productCount(items.size))
                if (lastCountText.isNotBlank()) {
                  append(" · ${copy.lastCountPrefix} $lastCountText")
                }
              }
              Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = InkSecondary,
              )

              if (items.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Button(
                    onClick = onAddNewProduct,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = EmeraldPrimary,
                      contentColor = SurfaceWhite,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(50.dp)
                      .testTag("stock_add_product_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Add,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = copy.addProduct,
                      style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                      ),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Surface(
                    onClick = onCountAll,
                    shape = RoundedCornerShape(14.dp),
                    color = SoftBlueTint,
                    modifier = Modifier
                      .weight(1f)
                      .height(50.dp)
                      .testTag("stock_count_all_button"),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = copy.countAllButton,
                        style = MaterialTheme.typography.titleSmall.copy(
                          fontWeight = FontWeight.Bold,
                          fontSize = 15.sp,
                        ),
                        color = EmeraldPrimary,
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

        // Purchase List Shortcut Card matching image_9667185a.png
        item {
          Surface(
            onClick = onOpenPurchaseList,
            shape = RoundedCornerShape(18.dp),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("stock_purchase_list_card"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(RoundedCornerShape(13.dp))
                  .background(CreamBadgeBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.ShoppingCart,
                  contentDescription = null,
                  tint = CartIconAmber,
                  modifier = Modifier.size(23.dp),
                )
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = copy.purchaseListTitle,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                  ),
                  color = InkDark,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val purchaseSubtitle = if (openLists.isEmpty()) {
                  copy.noOpenLists
                } else {
                  copy.runningListsSummary(openLists.size, openBoughtCount, openListItems.size)
                }
                Text(
                  text = purchaseSubtitle,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                  color = InkSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }

        // Empty State Card OR Search + All Products list
        if (items.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = SurfaceWhite,
              shadowElevation = 2.dp,
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 20.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(
                  modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MintContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    painter = painterResource(id = R.drawable.ic_quick_stock_cube),
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(34.dp),
                  )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                  text = copy.noProductsYet,
                  style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                  ),
                  color = InkDark,
                  textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                  onClick = onAddNewProduct,
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = SurfaceWhite,
                  ),
                  elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                  contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                  modifier = Modifier
                    .height(52.dp)
                    .testTag("stock_add_first_product_button"),
                ) {
                  Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = copy.addFirstProduct,
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 15.5.sp,
                    ),
                  )
                }
              }
            }
          }
        } else {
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
                Text(text = copy.searchProductHint, color = MutedAmountGrey)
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
                .testTag("stock_search_input"),
            )
          }

          item {
            Text(
              text = copy.allProductsHeader,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
              ),
              color = InkSecondary,
              modifier = Modifier.padding(top = 2.dp),
            )
          }

          items(filteredItems, key = { it.id }) { item ->
            val isLow = item.lowStockThreshold > 0.0 && item.quantity <= item.lowStockThreshold
            StockProductCard(
              item = item,
              isLow = isLow,
              language = language,
              copy = copy,
              onClick = { onOpenProduct(item) },
            )
          }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        }
      }
    }
  }

  if (showAlertsDialog) {
    AlertDialog(
      onDismissRequest = { showAlertsDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = copy.lowStockAlertsTitle,
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
      },
      text = {
        if (lowStockItems.isEmpty()) {
          Text(text = copy.noLowStockAlerts, color = InkSecondary)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lowStockItems.forEach { lowItem ->
              Text(
                text = "• ${lowItem.name}: ${formatNumberString(formatQty(lowItem.quantity), language)} ${lowItem.unit}",
                color = DueRed,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAlertsDialog = false }) {
          Text(text = copy.cancelButton, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

@Composable
private fun StockProductCard(
  item: StockItem,
  isLow: Boolean,
  language: AppLanguage,
  copy: StockCopy,
  onClick: () -> Unit,
) {
  val itemTotal = (item.quantity * item.buyPrice).coerceAtLeast(0.0)
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = SurfaceWhite,
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, if (isLow) DueRed.copy(alpha = 0.45f) else MockupBezel),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("stock_product_card_${item.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(if (isLow) DueRedContainer else SoftBlueTint),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_quick_stock_cube),
          contentDescription = null,
          tint = if (isLow) DueRed else InkDark,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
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
          text = "${copy.totalPrefix} ${formatTaka(itemTotal, language)}",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
          color = InkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "${formatNumberString(formatQty(item.quantity), language)} ${item.unit}",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          ),
          color = if (isLow) DueRed else InkDark,
        )
        if (item.buyPrice > 0.0) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${formatTaka(item.buyPrice, language)}/${item.unit}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = InkSecondary,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NewProductScreen(
  existingItem: StockItem?,
  language: AppLanguage,
  copy: StockCopy,
  parties: List<LedgerParty>,
  onBack: () -> Unit,
  onSave: (
    name: String,
    unit: String,
    qty: Double,
    buyPrice: Double,
    lowStockLimit: Double,
    supplierId: String,
    supplierName: String,
  ) -> Unit,
  onDelete: ((String) -> Unit)? = null,
) {
  BackHandler(onBack = onBack)

  val initialIsOther = remember(existingItem) {
    existingItem != null && existingItem.unit.isNotBlank() && existingItem.unit !in STOCK_UNIT_PRESETS
  }
  var productName by remember(existingItem) { mutableStateOf(existingItem?.name.orEmpty()) }
  var selectedUnitPreset by remember(existingItem) {
    mutableStateOf(
      when {
        existingItem == null -> STOCK_UNIT_PRESETS.first()
        initialIsOther -> ""
        existingItem.unit in STOCK_UNIT_PRESETS -> existingItem.unit
        else -> STOCK_UNIT_PRESETS.first()
      },
    )
  }
  var isOtherUnitSelected by remember(existingItem) { mutableStateOf(initialIsOther) }
  var customUnitName by remember(existingItem) {
    mutableStateOf(if (initialIsOther) existingItem?.unit.orEmpty() else "")
  }
  var quantityText by remember(existingItem) {
    mutableStateOf(existingItem?.let { formatCleanDecimal(it.quantity) }.orEmpty())
  }
  var buyingPriceText by remember(existingItem) {
    mutableStateOf(existingItem?.let { formatCleanDecimal(it.buyPrice) }.orEmpty())
  }
  var lowStockText by remember(existingItem) {
    mutableStateOf(existingItem?.let { formatCleanDecimal(it.lowStockThreshold) }.orEmpty())
  }
  var totalValueText by remember(existingItem) {
    val initTotal = if (existingItem != null) existingItem.quantity * existingItem.buyPrice else 0.0
    mutableStateOf(formatCleanDecimal(initTotal))
  }
  var selectedSupplierId by remember(existingItem) { mutableStateOf(existingItem?.supplierId.orEmpty()) }
  var selectedSupplierName by remember(existingItem) { mutableStateOf(existingItem?.supplierName.orEmpty()) }
  var showSupplierSheet by remember { mutableStateOf(false) }
  var showArchiveConfirm by remember { mutableStateOf(false) }
  val isEditing = existingItem != null

  val effectiveUnitLabel = if (isOtherUnitSelected) {
    customUnitName.trim().ifBlank { STOCK_UNIT_PRESETS.first() }
  } else {
    selectedUnitPreset.ifBlank { STOCK_UNIT_PRESETS.first() }
  }

  val suppliers = remember(parties) {
    parties.filter { it.partyType == PartyType.SUPPLIER.name }
  }

  fun sanitizeDecimal(input: String): String {
    var seenDot = false
    return buildString {
      for (ch in input) {
        if (ch.isDigit()) {
          append(ch)
        } else if (ch == '.' && !seenDot) {
          seenDot = true
          append(ch)
        }
      }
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
      // Top Bar matching image_90093da3.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("new_product_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (existingItem == null) copy.newProductTitle else copy.editProductTitle,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
        )
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        // Product name
        FieldSectionLabel(copy.productNameLabel)
        OutlinedTextField(
          value = productName,
          onValueChange = { productName = it },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = productFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("product_name_input"),
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Unit Chips
        FieldSectionLabel(copy.unitSectionLabel)
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          STOCK_UNIT_PRESETS.forEach { preset ->
            val selected = !isOtherUnitSelected && selectedUnitPreset == preset
            UnitPillChip(
              label = preset,
              selected = selected,
              onClick = {
                isOtherUnitSelected = false
                selectedUnitPreset = preset
              },
              testTag = "unit_chip_$preset",
            )
          }
          UnitPillChip(
            label = copy.otherUnitChip,
            selected = isOtherUnitSelected,
            onClick = { isOtherUnitSelected = true },
            testTag = "unit_chip_other",
          )
        }

        // Animated custom unit field matching image_32628c8e.png
        AnimatedVisibility(visible = isOtherUnitSelected) {
          Column(modifier = Modifier.padding(top = 14.dp)) {
            FieldSectionLabel(copy.unitNameLabel)
            OutlinedTextField(
              value = customUnitName,
              onValueChange = { customUnitName = it },
              placeholder = {
                Text(
                  text = copy.unitNamePlaceholder,
                  color = MutedAmountGrey,
                )
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = productFieldColors(),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_unit_name_input"),
            )
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Row 1: Quantity now (editable when new, greyed read-only when editing) | Buying price (per <unit>)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            FieldSectionLabel(if (isEditing) copy.currentQtyLabel else copy.quantityNowLabel)
            if (isEditing && existingItem != null) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MockupPill,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(56.dp),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                  contentAlignment = Alignment.CenterStart,
                ) {
                  Text(
                    text = "${formatNumberString(formatQty(existingItem.quantity), language)} $effectiveUnitLabel",
                    style = MaterialTheme.typography.bodyLarge.copy(
                      fontWeight = FontWeight.Medium,
                      fontSize = 16.sp,
                    ),
                    color = InkSecondary,
                  )
                }
              }
            } else {
              OutlinedTextField(
                value = quantityText,
                onValueChange = { raw ->
                  val clean = sanitizeDecimal(raw)
                  quantityText = clean
                  val q = clean.toDoubleOrNull() ?: 0.0
                  val p = buyingPriceText.toDoubleOrNull() ?: 0.0
                  totalValueText = formatCleanDecimal(q * p)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = productFieldColors(),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("product_qty_input"),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            FieldSectionLabel(copy.buyingPriceLabel(effectiveUnitLabel))
            OutlinedTextField(
              value = buyingPriceText,
              onValueChange = { raw ->
                val clean = sanitizeDecimal(raw)
                buyingPriceText = clean
                val q = if (isEditing && existingItem != null) existingItem.quantity else (quantityText.toDoubleOrNull() ?: 0.0)
                val p = clean.toDoubleOrNull() ?: 0.0
                totalValueText = formatCleanDecimal(q * p)
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(14.dp),
              colors = productFieldColors(),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("product_buy_price_input"),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Row 2: Low-stock limit | Total value (soft-mint read-only when editing)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            FieldSectionLabel(copy.lowStockLimitLabel)
            OutlinedTextField(
              value = lowStockText,
              onValueChange = { lowStockText = sanitizeDecimal(it) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(14.dp),
              colors = productFieldColors(),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("product_low_limit_input"),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            FieldSectionLabel(copy.totalValueLabel)
            if (isEditing && existingItem != null) {
              val computedTotal = existingItem.quantity * (buyingPriceText.toDoubleOrNull() ?: 0.0)
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = EditTotalMintBg,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(56.dp),
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                  contentAlignment = Alignment.CenterStart,
                ) {
                  Text(
                    text = formatTaka(computedTotal, language),
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 17.sp,
                    ),
                    color = EmeraldPrimary,
                  )
                }
              }
            } else {
              OutlinedTextField(
                value = totalValueText,
                onValueChange = { raw ->
                  val clean = sanitizeDecimal(raw)
                  totalValueText = clean
                  val t = clean.toDoubleOrNull() ?: 0.0
                  val q = quantityText.toDoubleOrNull() ?: 0.0
                  if (q > 0.0) {
                    buyingPriceText = formatCleanDecimal(t / q)
                  }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = productFieldColors(),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("product_total_value_input"),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Supplier selector card matching image_90093da3.png
        Surface(
          onClick = { showSupplierSheet = true },
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          shadowElevation = 1.5.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("product_supplier_picker"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MintContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.Storefront,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = copy.supplierLabel,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
              color = InkDark,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = selectedSupplierName.ifBlank { copy.chooseLabel },
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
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

        Spacer(modifier = Modifier.height(22.dp))

        // Action Buttons Row matching image_3884c1e4.png (Archive + Save when editing)
        val handleSave: () -> Unit = {
          if (productName.isNotBlank()) {
            val qty = if (existingItem != null) existingItem.quantity else (quantityText.toDoubleOrNull() ?: 0.0)
            val buy = buyingPriceText.toDoubleOrNull() ?: 0.0
            val limit = lowStockText.toDoubleOrNull() ?: 0.0
            onSave(
              productName.trim(),
              effectiveUnitLabel,
              qty,
              buy,
              limit,
              selectedSupplierId,
              selectedSupplierName,
            )
          }
        }

        if (isEditing && onDelete != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedButton(
              onClick = { showArchiveConfirm = true },
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.2.dp, DueRed),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = SurfaceWhite,
                contentColor = DueRed,
              ),
              modifier = Modifier
                .weight(0.42f)
                .height(54.dp)
                .testTag("product_archive_button"),
            ) {
              Text(
                text = copy.archiveButton,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.5.sp,
                ),
                color = DueRed,
                maxLines = 1,
              )
            }
            Button(
              onClick = handleSave,
              enabled = productName.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = SurfaceWhite,
                disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
                disabledContentColor = SurfaceWhite,
              ),
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
              modifier = Modifier
                .weight(0.58f)
                .height(54.dp)
                .testTag("product_save_button"),
            ) {
              Text(
                text = copy.saveButton,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp,
                ),
                maxLines = 1,
              )
            }
          }
        } else {
          Button(
            onClick = handleSave,
            enabled = productName.isNotBlank(),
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
              .testTag("product_save_button"),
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

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }

  if (showArchiveConfirm && existingItem != null && onDelete != null) {
    AlertDialog(
      onDismissRequest = { showArchiveConfirm = false },
      containerColor = SurfaceWhite,
      title = {
        Text(text = copy.archiveConfirmTitle, fontWeight = FontWeight.Bold, color = InkDark)
      },
      text = {
        Text(text = copy.archiveConfirmMessage, color = InkSecondary)
      },
      confirmButton = {
        Button(
          onClick = {
            showArchiveConfirm = false
            onDelete(existingItem.id)
          },
          colors = ButtonDefaults.buttonColors(containerColor = DueRed),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(text = copy.archiveButton, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showArchiveConfirm = false }) {
          Text(text = copy.cancelButton, color = InkSecondary)
        }
      },
    )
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
}

@Composable
private fun FieldSectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge.copy(
      fontWeight = FontWeight.Bold,
      fontSize = 14.5.sp,
    ),
    color = InkDark,
    modifier = Modifier.padding(bottom = 8.dp),
  )
}

@Composable
private fun productFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedContainerColor = SurfaceWhite,
  unfocusedContainerColor = SurfaceWhite,
  focusedBorderColor = EmeraldPrimary,
  unfocusedBorderColor = OutlineLight,
  cursorColor = EmeraldPrimary,
)

@Composable
private fun UnitPillChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (selected) EmeraldPrimary else SurfaceWhite,
    border = if (selected) null else BorderStroke(1.dp, OutlineLight),
    modifier = Modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 18.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 14.5.sp,
        ),
        color = if (selected) SurfaceWhite else InkDark,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseSupplierBottomSheet(
  copy: StockCopy,
  suppliers: List<LedgerParty>,
  selectedSupplierId: String,
  onDismiss: () -> Unit,
  onSelect: (LedgerParty?) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }

  val filtered = remember(suppliers, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) suppliers else suppliers.filter {
      it.name.lowercase().contains(q) || it.mobile.lowercase().contains(q)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SurfaceWhite,
    dragHandle = null,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
      Text(
        text = copy.chooseSupplierTitle,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = InkSecondary,
          )
        },
        placeholder = {
          Text(text = copy.searchNameHint, color = InkSecondary)
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = productFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("supplier_search_input"),
      )

      Spacer(modifier = Modifier.height(8.dp))

      // None option
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable { onSelect(null) }
          .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = copy.noneOption,
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
          color = InkDark,
          modifier = Modifier.weight(1f),
        )
        if (selectedSupplierId.isBlank()) {
          Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      if (filtered.isEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = copy.noSuppliersHint,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
          color = InkSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        )
      } else {
        HorizontalDivider(color = MockupBezel)
        filtered.forEach { supplier ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelect(supplier) }
              .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = supplier.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = InkDark,
              )
              if (supplier.mobile.isNotBlank()) {
                Text(
                  text = supplier.mobile,
                  style = MaterialTheme.typography.bodySmall,
                  color = InkSecondary,
                )
              }
            }
            if (selectedSupplierId == supplier.id) {
              Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
