package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.STOCK_UNIT_PRESETS
import com.example.data.StockCopy
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SurfaceWhite

/**
 * Exact screen matching image_739c8013.png (তালিকায় জিনিস যোগ) & image_309c1737.png (সাপ্লায়ার বাছুন).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PurchaseListAddItemScreen(
  copy: StockCopy,
  parties: List<LedgerParty>,
  onBack: () -> Unit,
  onAdd: (
    name: String,
    quantityLabel: String,
    unit: String,
    supplierId: String,
    supplierName: String,
  ) -> Unit,
) {
  BackHandler(onBack = onBack)

  var itemName by remember { mutableStateOf("") }
  var quantityText by remember { mutableStateOf("") }
  var selectedUnit by remember { mutableStateOf(STOCK_UNIT_PRESETS.first()) }
  var selectedSupplierId by remember { mutableStateOf("") }
  var selectedSupplierName by remember { mutableStateOf("") }
  var showSupplierSheet by remember { mutableStateOf(false) }

  val suppliers = remember(parties) {
    parties.filter { it.partyType == PartyType.SUPPLIER.name }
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
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("add_list_item_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = copy.addItemToListTitle,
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
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        Text(
          text = copy.itemNameLabel,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
          color = InkDark,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        OutlinedTextField(
          value = itemName,
          onValueChange = { itemName = it },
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
            .testTag("list_item_name_input"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = copy.itemQtyLabel(selectedUnit),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
          color = InkDark,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        OutlinedTextField(
          value = quantityText,
          onValueChange = { raw -> quantityText = raw.filter { it.isDigit() || it == '.' } },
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
            .testTag("list_item_qty_input"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          STOCK_UNIT_PRESETS.forEach { preset ->
            val selected = selectedUnit == preset
            Surface(
              onClick = { selectedUnit = preset },
              shape = RoundedCornerShape(50),
              color = if (selected) EmeraldPrimary else SurfaceWhite,
              border = if (selected) null else BorderStroke(1.dp, OutlineLight),
              modifier = Modifier.height(48.dp),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = preset,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                  ),
                  color = if (selected) SurfaceWhite else InkDark,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Supplier selector card matching image_739c8013.png
        Surface(
          onClick = { showSupplierSheet = true },
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("list_item_supplier_picker"),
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
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
              color = InkDark,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = selectedSupplierName.ifBlank { copy.chooseLabel },
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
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

        Button(
          onClick = {
            val cleanName = itemName.trim()
            if (cleanName.isNotEmpty()) {
              val qtyLabel = if (quantityText.isNotBlank()) "${quantityText.trim()} $selectedUnit" else ""
              onAdd(cleanName, qtyLabel, selectedUnit, selectedSupplierId, selectedSupplierName)
            }
          },
          enabled = itemName.isNotBlank(),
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
            .testTag("list_item_add_button"),
        ) {
          Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = copy.addToListButton,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.5.sp),
          )
        }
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
}
