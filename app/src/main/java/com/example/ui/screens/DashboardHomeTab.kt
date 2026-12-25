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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.DashboardCopy
import com.example.data.LedgerParty
import com.example.data.PartyPhotoStore
import com.example.data.PartyType
import java.io.File
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.ui.components.HisabKhataLogoBadge
import com.example.ui.components.HisabPullToRefreshBox
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite

enum class QuickActionType {
  STOCK,
  TASK_BOOK,
  COLLECTION_MESSAGE,
  PURCHASE_LIST,
}

enum class PartyFilter {
  ALL,
  DUE_ONLY,
  SETTLED,
}

private val AlertBadgeRed = Color(0xFFE53935)

/**
 * Pixel-faithful main home screen matching user screenshots image_09b7298b.png & image_824c6cda.png.
 */
@Composable
fun DashboardHomeTab(
  appTitle: String,
  shopName: String,
  selectedLanguage: AppLanguage,
  copy: DashboardCopy,
  parties: List<LedgerParty>,
  notificationCount: Int,
  onShopEditClick: () -> Unit,
  onCloudClick: () -> Unit,
  onSupportClick: () -> Unit,
  onNotificationsClick: () -> Unit,
  onQuickAction: (QuickActionType) -> Unit,
  onAddSingleParty: (PartyType) -> Unit,
  onAddBatchParties: (PartyType) -> Unit,
  onPartyClick: (LedgerParty) -> Unit,
  isRefreshing: Boolean = false,
  onRefresh: () -> Unit = {},
) {
  var selectedPartyType by remember { mutableStateOf(PartyType.CUSTOMER) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember { mutableStateOf(PartyFilter.ALL) }
  var showFilterMenu by remember { mutableStateOf(false) }

  val customers = remember(parties) { parties.filter { it.partyType == PartyType.CUSTOMER.name } }
  val suppliers = remember(parties) { parties.filter { it.partyType == PartyType.SUPPLIER.name } }

  val totalCustomerDue = remember(customers) { customers.sumOf { it.balance.coerceAtLeast(0.0) } }
  val totalSupplierDue = remember(suppliers) { suppliers.sumOf { it.balance.coerceAtLeast(0.0) } }

  val displayedList = remember(customers, suppliers, selectedPartyType, searchQuery, selectedFilter) {
    val base = if (selectedPartyType == PartyType.CUSTOMER) customers else suppliers
    val q = searchQuery.trim().lowercase()
    base.filter { party ->
      val matchesSearch = q.isEmpty() ||
        party.name.lowercase().contains(q) ||
        party.mobile.lowercase().contains(q)
      val matchesFilter = when (selectedFilter) {
        PartyFilter.ALL -> true
        PartyFilter.DUE_ONLY -> party.balance > 0.0
        PartyFilter.SETTLED -> party.balance <= 0.0
      }
      matchesSearch && matchesFilter
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite),
  ) {
    // 1. Top Header Bar matching screenshot
    DashboardTopBar(
      appTitle = appTitle,
      shopName = shopName,
      selectedLanguage = selectedLanguage,
      notificationCount = notificationCount,
      onShopClick = onShopEditClick,
      onCloudClick = onCloudClick,
      onSupportClick = onSupportClick,
      onNotificationsClick = onNotificationsClick,
    )

    // Scrollable main body with pull-to-refresh
    HisabPullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = onRefresh,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
      // 2. Quick Actions Card (Stock, Task book, Collection message, Purchase list)
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = SurfaceWhite,
          shadowElevation = 2.5.dp,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            QuickActionTile(
              painter = painterResource(id = R.drawable.ic_quick_stock_cube),
              label = copy.stock,
              onClick = { onQuickAction(QuickActionType.STOCK) },
              modifier = Modifier.weight(1f),
              testTag = "quick_action_stock",
            )
            QuickActionTile(
              painter = rememberVectorPainter(Icons.Outlined.AssignmentTurnedIn),
              label = copy.taskBook,
              onClick = { onQuickAction(QuickActionType.TASK_BOOK) },
              modifier = Modifier.weight(1f),
              testTag = "quick_action_task_book",
            )
            QuickActionTile(
              painter = painterResource(id = R.drawable.ic_quick_collection_msg),
              label = copy.collectionMessage,
              onClick = { onQuickAction(QuickActionType.COLLECTION_MESSAGE) },
              modifier = Modifier.weight(1f),
              testTag = "quick_action_collection",
            )
            QuickActionTile(
              painter = rememberVectorPainter(Icons.Outlined.ShoppingCart),
              label = copy.purchaseList,
              onClick = { onQuickAction(QuickActionType.PURCHASE_LIST) },
              modifier = Modifier.weight(1f),
              testTag = "quick_action_purchase",
            )
          }
        }
      }

      // 3. Summary Totals Row (Total owed by customers / Total owed to suppliers)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SummaryTotalCard(
            label = copy.owedByCustomers,
            amountText = formatTaka(totalCustomerDue, selectedLanguage),
            amountColor = DueRed,
            modifier = Modifier.weight(1f),
          )
          SummaryTotalCard(
            label = copy.owedToSuppliers,
            amountText = formatTaka(totalSupplierDue, selectedLanguage),
            amountColor = EmeraldPrimary,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // 4. Segmented Pills (ক্রেতা ০ / সরবরাহকারী ০)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PartyTypePill(
            label = "${copy.customers} ${formatNumberFor(customers.size, selectedLanguage)}",
            selected = selectedPartyType == PartyType.CUSTOMER,
            onClick = { selectedPartyType = PartyType.CUSTOMER },
            testTag = "tab_customers_pill",
          )
          PartyTypePill(
            label = "${copy.suppliers} ${formatNumberFor(suppliers.size, selectedLanguage)}",
            selected = selectedPartyType == PartyType.SUPPLIER,
            onClick = { selectedPartyType = PartyType.SUPPLIER },
            testTag = "tab_suppliers_pill",
          )
        }
      }

      // 5. Search bar + Filter icon button
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text(
                text = copy.searchHint,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = SurfaceWhite,
              unfocusedContainerColor = SurfaceWhite,
              focusedBorderColor = EmeraldPrimary,
              unfocusedBorderColor = OutlineLight,
              cursorColor = EmeraldPrimary,
            ),
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("search_party_input"),
          )

          Box {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (selectedFilter == PartyFilter.ALL) SurfaceWhite else MintContainer,
              border = BorderStroke(1.dp, if (selectedFilter == PartyFilter.ALL) OutlineLight else EmeraldPrimary),
              modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { showFilterMenu = true }
                .testTag("party_filter_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.FilterAlt,
                  contentDescription = "Filter",
                  tint = EmeraldPrimary,
                  modifier = Modifier.size(24.dp),
                )
              }
            }

            DropdownMenu(
              expanded = showFilterMenu,
              onDismissRequest = { showFilterMenu = false },
              containerColor = SurfaceWhite,
            ) {
              val options = listOf(
                PartyFilter.ALL to copy.filterAll,
                PartyFilter.DUE_ONLY to copy.filterDueOnly,
                PartyFilter.SETTLED to copy.filterSettled,
              )
              options.forEach { (filter, label) ->
                DropdownMenuItem(
                  text = {
                    Text(
                      text = label,
                      fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Normal,
                      color = if (selectedFilter == filter) EmeraldPrimary else InkDark,
                    )
                  },
                  onClick = {
                    selectedFilter = filter
                    showFilterMenu = false
                  },
                )
              }
            }
          }
        }
      }

      // 6. Empty State Card OR Real Customer/Supplier List
      if (displayedList.isEmpty()) {
        item {
          OldDuesEmptyCard(
            copy = copy,
            onAddAllAtOnce = { onAddBatchParties(selectedPartyType) },
            onAddOne = { onAddSingleParty(selectedPartyType) },
          )
        }
      } else {
        items(displayedList, key = { it.id }) { party ->
          PartyListRow(
            party = party,
            selectedLanguage = selectedLanguage,
            copy = copy,
            onClick = { onPartyClick(party) },
          )
        }
      }
      }
    }

    // 7. Full-width primary green CTA button right above bottom navigation bar
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      Button(
        onClick = { onAddSingleParty(selectedPartyType) },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = EmeraldPrimary,
          contentColor = SurfaceWhite,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("add_new_party_cta"),
      ) {
        Text(
          text = if (selectedPartyType == PartyType.CUSTOMER) {
            copy.addNewCustomer
          } else {
            copy.addNewSupplier
          },
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.5.sp,
          ),
        )
      }
    }
  }
}

@Composable
internal fun DashboardTopBar(
  appTitle: String,
  shopName: String,
  selectedLanguage: AppLanguage,
  notificationCount: Int,
  onShopClick: () -> Unit,
  onCloudClick: () -> Unit,
  onSupportClick: () -> Unit,
  onNotificationsClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    HisabKhataLogoBadge(size = 46.dp, cornerRadius = 13.dp)

    Spacer(modifier = Modifier.width(12.dp))

    Column(
      modifier = Modifier
        .weight(1f)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onShopClick)
        .padding(vertical = 2.dp),
    ) {
      Text(
        text = appTitle,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = shopName.ifBlank { appTitle },
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          ),
          color = EmeraldPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = Icons.Filled.ArrowDropDown,
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Cloud backup badge (mint circle with emerald CloudDone icon matching image_09b7298b.png)
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .clickable(onClick = onCloudClick)
        .testTag("top_cloud_button"),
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
          imageVector = Icons.Outlined.CloudDone,
          contentDescription = "Cloud backup",
          tint = EmeraldPrimary,
          modifier = Modifier.size(21.dp),
        )
      }
    }

    // Support headset badge (solid emerald circle matching screenshot)
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .clickable(onClick = onSupportClick)
        .testTag("top_support_button"),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(EmeraldPrimary),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.HeadsetMic,
          contentDescription = "Support",
          tint = SurfaceWhite,
          modifier = Modifier.size(21.dp),
        )
      }
    }

    // Notification bell with dynamic red badge
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .clickable(onClick = onNotificationsClick)
        .testTag("top_notifications_button"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Outlined.NotificationsNone,
        contentDescription = "Notifications",
        tint = InkDark,
        modifier = Modifier.size(26.dp),
      )
      if (notificationCount > 0) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = (-4).dp, y = 4.dp)
            .clip(CircleShape)
            .background(AlertBadgeRed)
            .padding(horizontal = 5.dp, vertical = 1.dp),
          contentAlignment = Alignment.Center,
        ) {
          val badgeText = if (notificationCount > 9) {
            if (selectedLanguage == AppLanguage.BANGLA) "৯+" else "9+"
          } else {
            formatNumberFor(notificationCount, selectedLanguage)
          }
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = SurfaceWhite,
          )
        }
      }
    }
  }
}

@Composable
private fun QuickActionTile(
  painter: Painter,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp, horizontal = 1.dp)
      .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(50.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(SoftBlueTint),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painter,
        contentDescription = label,
        tint = EmeraldPrimary,
        modifier = Modifier.size(25.dp),
      )
    }
    Spacer(modifier = Modifier.height(7.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 14.sp,
        letterSpacing = (-0.1).sp,
      ),
      color = InkDark,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun SummaryTotalCard(
  label: String,
  amountText: String,
  amountColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = SurfaceWhite,
    shadowElevation = 2.dp,
    border = BorderStroke(1.dp, MockupBezel),
    modifier = modifier.height(98.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall.copy(
          fontSize = 13.5.sp,
          lineHeight = 18.sp,
        ),
        color = InkSecondary,
        maxLines = 2,
      )
      Text(
        text = amountText,
        style = MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 23.sp,
        ),
        color = amountColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PartyTypePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = if (selected) EmeraldPrimary else SurfaceWhite,
    border = if (selected) null else BorderStroke(1.dp, OutlineLight),
    modifier = Modifier
      .height(48.dp)
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 22.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        ),
        color = if (selected) SurfaceWhite else InkDark,
      )
    }
  }
}

@Composable
private fun OldDuesEmptyCard(
  copy: DashboardCopy,
  onAddAllAtOnce: () -> Unit,
  onAddOne: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, MockupBezel),
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(MintContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_ledger_note),
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(28.dp),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = copy.oldDuesHeading,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 19.sp,
        ),
        color = InkDark,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onAddAllAtOnce,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = SurfaceWhite,
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
          contentPadding = PaddingValues(horizontal = 10.dp),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("empty_add_all_button"),
        ) {
          Icon(
            painter = painterResource(id = R.drawable.ic_ledger_note),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = copy.addAllAtOnce,
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
            ),
            maxLines = 1,
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onAddOne)
            .testTag("empty_add_one_button"),
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = null,
              tint = EmeraldPrimary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = copy.addOne,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
              ),
              color = EmeraldPrimary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PartyListRow(
  party: LedgerParty,
  selectedLanguage: AppLanguage,
  copy: DashboardCopy,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
    border = BorderStroke(1.dp, MockupBezel),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val context = LocalContext.current
      val photoPath = remember(party.id) { PartyPhotoStore.getPhotoPath(context, party.id) }
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(MintContainer),
        contentAlignment = Alignment.Center,
      ) {
        if (photoPath != null) {
          AsyncImage(
            model = File(photoPath),
            contentDescription = party.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = party.name.take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = EmeraldPrimary,
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = party.name,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
          ),
          color = InkDark,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (party.mobile.isNotBlank()) {
          Text(
            text = party.mobile,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
          )
        }
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = if (party.balance > 0) formatTaka(party.balance, selectedLanguage) else copy.noDueBalance,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
          ),
          color = when {
            party.balance <= 0 -> InkSecondary
            party.partyType == PartyType.CUSTOMER.name -> DueRed
            else -> EmeraldPrimary
          },
        )
      }
    }
  }
}
