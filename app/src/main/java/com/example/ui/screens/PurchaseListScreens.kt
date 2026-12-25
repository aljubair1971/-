package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AppLanguage
import com.example.data.PurchaseItem
import com.example.data.PurchaseList
import com.example.data.StockCopy
import com.example.data.StockHistoryStore
import com.example.data.formatShortDate
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SurfaceWhite

private val ListCreamBg = Color(0xFFFBF3D5)
private val ListCartAmber = Color(0xFF8C6200)
private val ProgressTrackBg = Color(0xFFE9EEF5)

@Composable
fun PurchaseListOverviewScreen(
  language: AppLanguage,
  copy: StockCopy,
  lists: List<PurchaseList>,
  allItems: List<PurchaseItem>,
  onBack: () -> Unit,
  onOpenList: (PurchaseList) -> Unit,
  onCreateList: (String) -> Unit,
) {
  BackHandler(onBack = onBack)
  var showNewListDialog by remember { mutableStateOf(false) }

  val openLists = remember(lists) { lists.filter { !it.finished } }
  val finishedLists = remember(lists) { lists.filter { it.finished } }

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Top Bar matching image_60d4f22d.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("purchase_overview_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = copy.purchaseListTitle,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
        )
      }

      if (lists.isEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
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
                  .background(ListCreamBg),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.ShoppingCart,
                  contentDescription = null,
                  tint = ListCartAmber,
                  modifier = Modifier.size(34.dp),
                )
              }
              Spacer(modifier = Modifier.height(18.dp))
              Text(
                text = copy.noListsYet,
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 20.sp,
                ),
                color = InkDark,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(18.dp))
              Button(
                onClick = { showNewListDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = EmeraldPrimary,
                  contentColor = SurfaceWhite,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
                modifier = Modifier
                  .height(52.dp)
                  .testTag("purchase_create_first_list_button"),
              ) {
                Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = copy.createFirstList,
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
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Top full-width + নতুন তালিকা button matching image_60d4f22d.png
          item {
            Button(
              onClick = { showNewListDialog = true },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = SurfaceWhite,
              ),
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("purchase_create_new_list_top"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = copy.createNewList,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.sp,
                ),
              )
            }
          }

          if (openLists.isNotEmpty()) {
            item {
              Text(
                text = copy.openListsHeader,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.5.sp,
                ),
                color = InkSecondary,
                modifier = Modifier.padding(top = 4.dp),
              )
            }
            items(openLists, key = { it.id }) { list ->
              val itemsForList = remember(allItems, list.id) { allItems.filter { it.listId == list.id } }
              PurchaseListSummaryCard(
                list = list,
                totalCount = itemsForList.size,
                boughtCount = itemsForList.count { it.purchased },
                language = language,
                copy = copy,
                onClick = { onOpenList(list) },
              )
            }
          }
          if (finishedLists.isNotEmpty()) {
            item {
              Text(
                text = copy.finishedListsHeader,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = InkSecondary,
                modifier = Modifier.padding(top = 8.dp),
              )
            }
            items(finishedLists, key = { it.id }) { list ->
              val itemsForList = remember(allItems, list.id) { allItems.filter { it.listId == list.id } }
              PurchaseListSummaryCard(
                list = list,
                totalCount = itemsForList.size,
                boughtCount = itemsForList.count { it.purchased },
                language = language,
                copy = copy,
                onClick = { onOpenList(list) },
              )
            }
          }
        }
      }
    }
  }

  if (showNewListDialog) {
    PurchaseListNameDialog(
      title = copy.newListTitle,
      label = copy.listNameLabel,
      initialText = copy.defaultListName,
      presets = copy.presets,
      cancelText = copy.cancelButton,
      confirmText = copy.createButton,
      showCartIconOnConfirm = false,
      onDismiss = { showNewListDialog = false },
      onConfirm = { chosenName ->
        showNewListDialog = false
        onCreateList(chosenName)
      },
    )
  }
}

@Composable
private fun PurchaseListSummaryCard(
  list: PurchaseList,
  totalCount: Int,
  boughtCount: Int,
  language: AppLanguage,
  copy: StockCopy,
  onClick: () -> Unit,
) {
  val progress = if (totalCount == 0) 0f else (boughtCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
  val dateLabel = StockHistoryStore.formatPurchaseDateLabel(
    list.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    language,
  )

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = SurfaceWhite,
    shadowElevation = 2.dp,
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
          .size(46.dp)
          .clip(RoundedCornerShape(13.dp))
          .background(if (list.finished) MintContainer else ListCreamBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (list.finished) Icons.Outlined.Check else Icons.Outlined.ShoppingCart,
          contentDescription = null,
          tint = if (list.finished) EmeraldPrimary else ListCartAmber,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = list.name,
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
          text = "${copy.boughtProgress(boughtCount, totalCount)} · $dateLabel",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
          color = InkSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
          progress = { progress },
          color = EmeraldPrimary,
          trackColor = ProgressTrackBg,
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      if (list.finished) {
        Surface(shape = RoundedCornerShape(50), color = MintContainer) {
          Text(
            text = copy.finishedBadge,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = EmeraldPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      } else {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PurchaseListNameDialog(
  title: String,
  label: String,
  initialText: String,
  presets: List<String>,
  cancelText: String,
  confirmText: String,
  showCartIconOnConfirm: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var nameField by remember {
    mutableStateOf(
      TextFieldValue(
        text = initialText,
        selection = TextRange(0, initialText.length),
      ),
    )
  }
  val focusRequester = remember { FocusRequester() }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = SurfaceWhite,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 22.dp, vertical = 22.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
          ),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          ),
          color = InkDark,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        OutlinedTextField(
          value = nameField,
          onValueChange = { nameField = it },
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
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("purchase_list_name_input"),
        )

        if (presets.isNotEmpty()) {
          Spacer(modifier = Modifier.height(14.dp))
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            presets.forEach { preset ->
              Surface(
                onClick = {
                  nameField = TextFieldValue(
                    text = preset,
                    selection = TextRange(preset.length),
                  )
                },
                shape = RoundedCornerShape(50),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineLight),
                modifier = Modifier.height(48.dp),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 16.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = preset,
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 13.5.sp,
                    ),
                    color = InkDark,
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, OutlineLight),
            modifier = Modifier
              .weight(1f)
              .height(50.dp),
          ) {
            Text(
              text = cancelText,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              color = InkDark,
            )
          }
          Button(
            onClick = {
              val clean = nameField.text.trim()
              if (clean.isNotBlank()) onConfirm(clean)
            },
            enabled = nameField.text.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("purchase_list_dialog_confirm"),
          ) {
            if (showCartIconOnConfirm) {
              Icon(imageVector = Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
              text = confirmText,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
  }
}

@Composable
fun PurchaseListDetailScreen(
  language: AppLanguage,
  copy: StockCopy,
  list: PurchaseList,
  items: List<PurchaseItem>,
  onBack: () -> Unit,
  onAddItem: (name: String) -> Unit,
  onOpenAddItemForm: () -> Unit,
  onToggleItem: (PurchaseItem) -> Unit,
  onDeleteItem: (String) -> Unit,
  onRenameList: (String) -> Unit,
  onToggleFinished: (Boolean) -> Unit,
  onCopyToNewList: () -> Unit,
  onDeleteList: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var itemInput by remember { mutableStateOf("") }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var showRenameDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  val boughtCount = remember(items) { items.count { it.purchased } }
  val totalCount = items.size
  val progress = if (totalCount == 0) 0f else (boughtCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      // Top Bar matching image_76cefd81.png & image_8cc1871b.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("purchase_detail_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = list.name,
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
            modifier = Modifier.testTag("purchase_detail_more_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.MoreVert,
              contentDescription = "More options",
              tint = InkDark,
            )
          }

          DropdownMenu(
            expanded = showOverflowMenu,
            onDismissRequest = { showOverflowMenu = false },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.width(224.dp),
          ) {
            DropdownMenuItem(
              text = {
                Text(
                  text = copy.menuRename,
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                  color = InkDark,
                )
              },
              leadingIcon = {
                Icon(imageVector = Icons.Outlined.Edit, contentDescription = null, tint = InkDark)
              },
              onClick = {
                showOverflowMenu = false
                showRenameDialog = true
              },
            )
            HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)
            DropdownMenuItem(
              text = {
                Text(
                  text = if (list.finished) copy.menuReopenList else copy.menuFinishList,
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                  color = InkDark,
                )
              },
              leadingIcon = {
                Icon(imageVector = Icons.Outlined.Check, contentDescription = null, tint = InkDark)
              },
              onClick = {
                showOverflowMenu = false
                onToggleFinished(!list.finished)
              },
            )
            HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)
            DropdownMenuItem(
              text = {
                Text(
                  text = copy.menuCopyToNewList,
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                  color = InkDark,
                )
              },
              leadingIcon = {
                Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null, tint = InkDark)
              },
              onClick = {
                showOverflowMenu = false
                onCopyToNewList()
              },
            )
            HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)
            DropdownMenuItem(
              text = {
                Text(
                  text = copy.menuDeleteList,
                  style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                  color = DueRed,
                )
              },
              leadingIcon = {
                Icon(imageVector = Icons.Outlined.DeleteOutline, contentDescription = null, tint = DueRed)
              },
              onClick = {
                showOverflowMenu = false
                showDeleteConfirm = true
              },
            )
          }
        }
      }

      // Progress Header
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = copy.boughtProgress(boughtCount, totalCount),
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
            ),
            color = InkDark,
          )
          Text(
            text = StockHistoryStore.formatPurchaseDateLabel(
              list.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
              language,
            ),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = InkSecondary,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
          progress = { progress },
          color = EmeraldPrimary,
          trackColor = ProgressTrackBg,
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
        )
      }

      // Add Item Row matching image_76cefd81.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = itemInput,
          onValueChange = { itemInput = it },
          placeholder = {
            Text(
              text = copy.itemNameAndQtyHint,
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
            .testTag("purchase_item_input"),
        )
        Box(
          modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(EmeraldPrimary)
            .clickable {
              val clean = itemInput.trim()
              if (clean.isNotEmpty()) {
                onAddItem(clean)
                itemInput = ""
              } else {
                onOpenAddItemForm()
              }
            }
            .testTag("purchase_item_add_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = "Add item",
            tint = SurfaceWhite,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      if (items.isEmpty()) {
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(items, key = { it.id }) { item ->
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Checkbox(
                  checked = item.purchased,
                  onCheckedChange = { onToggleItem(item) },
                  colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                      textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None,
                      fontWeight = if (item.purchased) FontWeight.Normal else FontWeight.Medium,
                    ),
                    color = if (item.purchased) InkSecondary else InkDark,
                  )
                  val sub = listOf(item.quantityLabel, item.supplierName)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                  if (sub.isNotBlank()) {
                    Text(
                      text = sub,
                      style = MaterialTheme.typography.bodySmall,
                      color = InkSecondary,
                    )
                  }
                }
                IconButton(onClick = { onDeleteItem(item.id) }) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = copy.deleteButton,
                    tint = InkSecondary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showRenameDialog) {
    PurchaseListNameDialog(
      title = copy.renameListTitle,
      label = copy.listNameLabel,
      initialText = list.name,
      presets = emptyList(),
      cancelText = copy.cancelButton,
      confirmText = copy.saveNameButton,
      onDismiss = { showRenameDialog = false },
      onConfirm = { newName ->
        showRenameDialog = false
        onRenameList(newName)
      },
    )
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = SurfaceWhite,
      title = {
        Text(text = copy.deleteConfirmTitle, fontWeight = FontWeight.Bold, color = InkDark)
      },
      text = {
        Text(text = copy.deleteConfirmMessage, color = InkSecondary)
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDeleteList()
          },
          colors = ButtonDefaults.buttonColors(containerColor = DueRed),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(text = copy.deleteButton, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text(text = copy.cancelButton, color = InkSecondary)
        }
      },
    )
  }
}
