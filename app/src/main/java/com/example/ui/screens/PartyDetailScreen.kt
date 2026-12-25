package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyPhotoStore
import com.example.data.PartyType
import com.example.data.TransactionKind
import com.example.data.addPartyCopyFor
import com.example.data.evaluateCalculatorExpression
import com.example.data.formatCalcNumber
import com.example.data.formatDateMillis
import com.example.data.formatNumberFor
import com.example.data.formatPhoneForLanguage
import com.example.data.formatTaka
import com.example.data.formatTransactionDateTimeAndAge
import com.example.data.toBanglaDigits
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.io.File

private val RedPreviewBg = Color(0xFFFDF3F2)
private val MutedSaveEmerald = Color(0xFF83B9A6)

private data class TxWithRunningBalance(
  val tx: LedgerTransaction,
  val runningBalance: Double,
)

/**
 * Full-screen Customer/Supplier ledger detail screen matching exact screenshots
 * image_5d0bab3d.png and image_a6469d4b.png.
 */
@Composable
fun PartyDetailScreen(
  party: LedgerParty,
  transactions: List<LedgerTransaction>,
  language: AppLanguage,
  onBack: () -> Unit,
  onRecordTransaction: (kind: TransactionKind, amount: Double, note: String) -> Unit,
  onCreatePromiseTask: (title: String, dueDateMillis: Long) -> Unit,
  onDeleteParty: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val addPartyCopy = remember(language) { addPartyCopyFor(language) }
  val isCustomer = party.partyType == PartyType.CUSTOMER.name
  val isBn = language == AppLanguage.BANGLA

  // Active mode: DUE (red) vs PAYMENT (emerald)
  var activeKind by remember { mutableStateOf(TransactionKind.DUE) }
  var dueExpression by remember { mutableStateOf("") }
  var paymentExpression by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }
  var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var promiseDateMillis by remember { mutableStateOf<Long?>(null) }
  var attachedPhotoPath by remember { mutableStateOf<String?>(null) }
  var showKeypad by remember { mutableStateOf(true) }

  var showMenu by remember { mutableStateOf(false) }
  var showDateSheet by remember { mutableStateOf(false) }
  var showPromiseSheet by remember { mutableStateOf(false) }
  var showProfileSheet by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  val attachmentPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      PartyPhotoStore.saveFromUri(context, uri)?.let { savedPath ->
        attachedPhotoPath = savedPath
      }
    }
  }

  val partyPhotoPath = remember(party.id) { PartyPhotoStore.getPhotoPath(context, party.id) }

  val activeExpression = if (activeKind == TransactionKind.DUE) dueExpression else paymentExpression
  val activeAmount = remember(activeExpression) { evaluateCalculatorExpression(activeExpression) }
  val canSave = activeAmount > 0.0

  // Compute running balance per transaction chronologically (ascending), then display newest first
  val partyTxsWithBalance = remember(transactions, party.id) {
    val partyTxs = transactions.filter { it.partyId == party.id }
    val chronological = partyTxs.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
    var running = 0.0
    val withBal = chronological.map { tx ->
      val delta = if (tx.kind == TransactionKind.DUE.name) tx.amount else -tx.amount
      running = (running + delta).coerceAtLeast(0.0)
      TxWithRunningBalance(tx = tx, runningBalance = running)
    }
    withBal.reversed()
  }

  fun handleKeypadInput(token: String) {
    val current = if (activeKind == TransactionKind.DUE) dueExpression else paymentExpression
    val next = when (token) {
      "AC" -> ""
      "BACK" -> if (current.isNotEmpty()) current.dropLast(1) else ""
      "=" -> formatCalcNumber(evaluateCalculatorExpression(current))
      else -> current + token
    }
    if (activeKind == TransactionKind.DUE) {
      dueExpression = next
    } else {
      paymentExpression = next
    }
  }

  fun handleSave() {
    if (!canSave) return
    val parts = mutableListOf<String>()
    if (note.isNotBlank()) parts.add(note.trim())
    val dateLabel = formatDateMillis(selectedDateMillis, language)
    if (!com.example.data.isSameDay(selectedDateMillis, System.currentTimeMillis())) {
      parts.add(if (isBn) "তারিখ $dateLabel" else "Date $dateLabel")
    }
    promiseDateMillis?.let { pMillis ->
      val pLabel = formatDateMillis(pMillis, language)
      parts.add(if (isBn) "প্রতিশ্রুতি $pLabel" else "Promise $pLabel")
      val taskTitle = if (isBn) {
        "${party.name}-এর কাছ থেকে বাকি আদায়"
      } else {
        "Collect due from ${party.name}"
      }
      onCreatePromiseTask(taskTitle, pMillis)
    }
    if (attachedPhotoPath != null) {
      parts.add(if (isBn) "ছবি সংযুক্ত" else "Photo attached")
    }

    onRecordTransaction(activeKind, activeAmount, parts.joinToString(" · "))
    dueExpression = ""
    paymentExpression = ""
    note = ""
    promiseDateMillis = null
    attachedPhotoPath = null
  }

  val balanceTitle = when {
    isCustomer && isBn -> "বর্তমান পাওনা "
    !isCustomer && isBn -> "বর্তমান দেনা "
    isCustomer -> "Current due "
    else -> "Current payable "
  }
  val dueFieldLabel = when {
    isCustomer && isBn -> "পাওনা যোগ (দিলাম)"
    !isCustomer && isBn -> "দেনা যোগ (নিলাম)"
    isCustomer -> "Add due (gave)"
    else -> "Add payable (took)"
  }
  val paymentFieldLabel = when {
    isCustomer && isBn -> "আদায় (পেলাম)"
    !isCustomer && isBn -> "পরিশোধ (দিলাম)"
    isCustomer -> "Collection (got)"
    else -> "Payment (paid)"
  }
  val notePlaceholder = if (isBn) "বিবরণ (ঐচ্ছিক)" else "Note (optional)"
  val dateChipLabel = if (isBn) "তারিখ" else "Date"
  val fileChipLabel = if (isBn) "ছবি/ফাইল" else "Photo/File"
  val promiseChipLabel = if (isBn) "প্রতিশ্রুতি" else "Promise"
  val saveLabel = if (isBn) "সংরক্ষণ করুন" else "Save"
  val txSectionTitle = if (isBn) "${party.name}-এর লেনদেন" else "${party.name}'s transactions"
  val profileLinkText = if (isBn) "প্রোফাইল" else "Profile"
  val balanceColor = if (isCustomer) DueRed else EmeraldPrimary

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // 1. Top Bar: Back | Avatar | Name | 3-dot Menu
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("party_detail_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = if (isBn) "ফিরে যান" else "Back",
          tint = InkDark,
        )
      }

      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(SoftBlueTint)
          .border(1.dp, OutlineLight, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (partyPhotoPath != null) {
          AsyncImage(
            model = File(partyPhotoPath),
            contentDescription = party.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Text(
            text = party.name.trim().take(1).uppercase().ifBlank { "?" },
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 17.sp,
            ),
            color = InkDark,
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Text(
        text = party.name,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )

      Box {
        IconButton(
          onClick = { showMenu = true },
          modifier = Modifier
            .size(48.dp)
            .testTag("party_detail_menu"),
        ) {
          Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = if (isBn) "আরো অপশন" else "More options",
            tint = InkDark,
          )
        }

        DropdownMenu(
          expanded = showMenu,
          onDismissRequest = { showMenu = false },
          containerColor = SurfaceWhite,
        ) {
          DropdownMenuItem(
            leadingIcon = {
              Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = InkDark)
            },
            text = { Text(profileLinkText, color = InkDark, fontWeight = FontWeight.Medium) },
            onClick = {
              showMenu = false
              showProfileSheet = true
            },
          )
          if (party.mobile.isNotBlank()) {
            DropdownMenuItem(
              leadingIcon = {
                Icon(Icons.Outlined.Call, contentDescription = null, tint = EmeraldPrimary)
              },
              text = {
                Text(
                  if (isBn) "কল করুন" else "Call",
                  color = EmeraldPrimary,
                  fontWeight = FontWeight.Medium,
                )
              },
              onClick = {
                showMenu = false
                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${party.mobile}"))
                context.startActivity(dial)
              },
            )
          }
          DropdownMenuItem(
            leadingIcon = {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = DueRed)
            },
            text = {
              Text(
                if (isBn) "মুছে ফেলুন" else "Delete",
                color = DueRed,
                fontWeight = FontWeight.Medium,
              )
            },
            onClick = {
              showMenu = false
              showDeleteDialog = true
            },
          )
        }
      }
    }

    // 2. Scrollable Content Area (Balance, Dual inputs, Note, 3 Chips, Save, Transactions)
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Current Balance Header
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(top = 4.dp),
        ) {
          Text(
            text = balanceTitle,
            style = MaterialTheme.typography.bodyLarge.copy(
              fontSize = 15.5.sp,
              fontWeight = FontWeight.Normal,
            ),
            color = InkSecondary,
          )
          Text(
            text = formatTaka(party.balance, language),
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 18.5.sp,
            ),
            color = balanceColor,
          )
        }
      }

      // Dual Entry Boxes: পাওনা যোগ (দিলাম) | আদায় (পেলাম)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AmountEntryBox(
            label = dueFieldLabel,
            labelColor = DueRed,
            expression = dueExpression,
            language = language,
            active = activeKind == TransactionKind.DUE,
            activeBorderColor = DueRed,
            onClick = {
              activeKind = TransactionKind.DUE
              showKeypad = true
            },
            modifier = Modifier
              .weight(1f)
              .testTag("party_detail_due_box"),
          )
          AmountEntryBox(
            label = paymentFieldLabel,
            labelColor = EmeraldPrimary,
            expression = paymentExpression,
            language = language,
            active = activeKind == TransactionKind.PAYMENT,
            activeBorderColor = EmeraldPrimary,
            onClick = {
              activeKind = TransactionKind.PAYMENT
              showKeypad = true
            },
            modifier = Modifier
              .weight(1f)
              .testTag("party_detail_payment_box"),
          )
        }
      }

      // Note Input: বিবরণ (ঐচ্ছিক)
      item {
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          placeholder = {
            Text(
              text = notePlaceholder,
              style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.5.sp),
              color = InkSecondary,
            )
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = if (activeKind == TransactionKind.DUE) DueRed else EmeraldPrimary,
            unfocusedBorderColor = OutlineLight,
            cursorColor = EmeraldPrimary,
            focusedTextColor = InkDark,
            unfocusedTextColor = InkDark,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("party_detail_note_input"),
        )
      }

      // Action Chips Row: তারিখ | ছবি/ফাইল | প্রতিশ্রুতি
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DetailActionChip(
            icon = Icons.Outlined.CalendarToday,
            label = dateChipLabel,
            highlighted = !com.example.data.isSameDay(selectedDateMillis, System.currentTimeMillis()),
            onClick = { showDateSheet = true },
            testTag = "party_detail_date_chip",
          )
          Spacer(modifier = Modifier.weight(1f))
          DetailActionChip(
            icon = Icons.Outlined.AttachFile,
            label = fileChipLabel,
            highlighted = attachedPhotoPath != null,
            onClick = {
              attachmentPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
              )
            },
            testTag = "party_detail_file_chip",
          )
          DetailActionChip(
            icon = Icons.Outlined.Alarm,
            label = promiseChipLabel,
            highlighted = promiseDateMillis != null,
            onClick = { showPromiseSheet = true },
            testTag = "party_detail_promise_chip",
          )
        }
      }

      // Date Caption: তারিখ ২৪ ডিসেম্বর
      item {
        val dateText = formatDateMillis(selectedDateMillis, language)
        val caption = buildString {
          append(if (isBn) "তারিখ $dateText" else "Date $dateText")
          promiseDateMillis?.let { pMillis ->
            val pLabel = formatDateMillis(pMillis, language)
            append(if (isBn) " · প্রতিশ্রুতি $pLabel" else " · Promise $pLabel")
          }
          if (attachedPhotoPath != null) {
            append(if (isBn) " · ছবি যুক্ত" else " · Photo added")
          }
        }
        Text(
          text = caption,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
          color = InkSecondary,
          modifier = Modifier.padding(top = 0.dp),
        )
      }

      // Save Button: সংরক্ষণ করুন
      item {
        Button(
          onClick = ::handleSave,
          enabled = canSave,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = SurfaceWhite,
            disabledContainerColor = MutedSaveEmerald,
            disabledContentColor = SurfaceWhite.copy(alpha = 0.9f),
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("party_detail_save_button"),
        ) {
          Text(
            text = saveLabel,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 16.5.sp,
            ),
          )
        }
      }

      // Transactions Section Header: Jubair-এর লেনদেন | প্রোফাইল ›
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = txSectionTitle,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 17.5.sp,
            ),
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .clickable { showProfileSheet = true }
              .padding(horizontal = 6.dp, vertical = 8.dp)
              .testTag("party_detail_profile_link"),
          ) {
            Text(
              text = profileLinkText,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              ),
              color = EmeraldPrimary,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = EmeraldPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      // Transaction Rows
      if (partyTxsWithBalance.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = if (isBn) "এখনো কোনো লেনদেন নেই" else "No transactions yet",
              style = MaterialTheme.typography.bodyMedium,
              color = InkSecondary,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
      } else {
        items(partyTxsWithBalance, key = { it.tx.id }) { item ->
          PartyTransactionCard(
            item = item,
            language = language,
            isCustomer = isCustomer,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(6.dp)) }
    }

    // 3. Bottom Custom Bengali Calculator Keypad (Red when DUE active, Green when PAYMENT active)
    if (showKeypad) {
      val accent = if (activeKind == TransactionKind.DUE) DueRed else EmeraldPrimary
      val previewBg = if (activeKind == TransactionKind.DUE) RedPreviewBg else Color(0xFFF3FBF7)
      BengaliCalculatorKeypad(
        expression = activeExpression,
        language = language,
        accentColor = accent,
        previewBgColor = previewBg,
        onToggleCollapse = { showKeypad = false },
        onKeyPress = ::handleKeypadInput,
      )
    }
  }

  // Transaction Date Picker Sheet
  if (showDateSheet) {
    OldDueDateSheet(
      copy = addPartyCopy,
      language = language,
      selectedDateMillis = selectedDateMillis,
      titleOverride = if (isBn) "লেনদেনের তারিখ" else "Transaction date",
      blockFutureDates = true,
      onDismiss = { showDateSheet = false },
      onDateSelected = {
        selectedDateMillis = it
        showDateSheet = false
      },
    )
  }

  // Promise / Reminder Date Sheet (allows future dates!)
  if (showPromiseSheet) {
    OldDueDateSheet(
      copy = addPartyCopy,
      language = language,
      selectedDateMillis = promiseDateMillis ?: System.currentTimeMillis(),
      titleOverride = if (isBn) "প্রতিশ্রুতির তারিখ" else "Promise date",
      blockFutureDates = false,
      onDismiss = { showPromiseSheet = false },
      onDateSelected = {
        promiseDateMillis = it
        showPromiseSheet = false
      },
    )
  }

  // Profile Bottom Sheet
  if (showProfileSheet) {
    PartyProfileSheet(
      party = party,
      photoPath = partyPhotoPath,
      language = language,
      onDismiss = { showProfileSheet = false },
      onCall = {
        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${party.mobile}"))
        context.startActivity(dial)
      },
      onDelete = {
        showProfileSheet = false
        showDeleteDialog = true
      },
    )
  }

  // Delete Confirmation Dialog
  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = if (isBn) "মুছে ফেলবেন?" else "Delete contact?",
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
      },
      text = {
        Text(
          text = if (isBn) {
            "${party.name}-এর নাম তালিকা থেকে মুছে ফেলা হবে।"
          } else {
            "${party.name} will be removed from your list."
          },
          color = InkSecondary,
        )
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(if (isBn) "বাতিল" else "Cancel", color = InkSecondary)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDeleteParty()
          },
          colors = ButtonDefaults.buttonColors(containerColor = DueRed, contentColor = SurfaceWhite),
        ) {
          Text(if (isBn) "মুছে ফেলুন" else "Delete", fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

@Composable
private fun AmountEntryBox(
  label: String,
  labelColor: Color,
  expression: String,
  language: AppLanguage,
  active: Boolean,
  activeBorderColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 14.5.sp,
      ),
      color = labelColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = SurfaceWhite,
      border = BorderStroke(
        width = if (active) 1.8.dp else 1.dp,
        color = if (active) activeBorderColor else OutlineLight,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick),
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "৳",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
          ),
          color = if (expression.isNotBlank()) InkDark else InkSecondary.copy(alpha = 0.7f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        val display = if (language == AppLanguage.BANGLA) expression.toBanglaDigits() else expression
        Text(
          text = display,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
          ),
          color = InkDark,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun DetailActionChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  highlighted: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (highlighted) MintContainer else SurfaceWhite,
    border = BorderStroke(1.dp, if (highlighted) EmeraldPrimary else OutlineLight),
    modifier = Modifier
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = if (highlighted) EmeraldPrimary else InkDark,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 14.5.sp,
        ),
        color = if (highlighted) EmeraldPrimary else InkDark,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun PartyTransactionCard(
  item: TxWithRunningBalance,
  language: AppLanguage,
  isCustomer: Boolean,
) {
  val tx = item.tx
  val isPayment = tx.kind == TransactionKind.PAYMENT.name
  val isBn = language == AppLanguage.BANGLA

  val title = when {
    isPayment && isBn -> "জমা"
    !isPayment && isBn -> "বাকি"
    isPayment -> "Payment"
    else -> "Due"
  }
  val dateTimeAge = formatTransactionDateTimeAndAge(tx.createdAt?.toDate()?.time, language)
  val noteText = tx.note.takeIf { it.isNotBlank() && it != "Opening due" }
  val amtText = if (isPayment) {
    "- ${formatTaka(tx.amount, language)}"
  } else {
    "+ ${formatTaka(tx.amount, language)}"
  }
  val balLabel = when {
    isBn && isCustomer -> "বাকি ${formatTaka(item.runningBalance, language)}"
    isBn && !isCustomer -> "দেনা ${formatTaka(item.runningBalance, language)}"
    else -> "Bal ${formatTaka(item.runningBalance, language)}"
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = SurfaceWhite,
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
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(if (isPayment) MintContainer else DueRedContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isPayment) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
          contentDescription = title,
          tint = if (isPayment) EmeraldPrimary else DueRed,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          ),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = dateTimeAge,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (noteText != null) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = noteText,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
            color = InkSecondary.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = amtText,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          ),
          color = if (isPayment) EmeraldPrimary else DueRed,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = balLabel,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
          color = InkSecondary,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartyProfileSheet(
  party: LedgerParty,
  photoPath: String?,
  language: AppLanguage,
  onDismiss: () -> Unit,
  onCall: () -> Unit,
  onDelete: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val isBn = language == AppLanguage.BANGLA

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SurfaceWhite,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(SoftBlueTint)
            .border(1.dp, OutlineLight, CircleShape),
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
              text = party.name.trim().take(1).uppercase().ifBlank { "?" },
              style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
              color = InkDark,
            )
          }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = party.name,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = InkDark,
          )
          if (party.mobile.isNotBlank()) {
            Text(
              text = formatPhoneForLanguage(party.mobile, language),
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
              color = EmeraldPrimary,
            )
          }
        }
      }

      if (party.address.isNotBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MockupBezel)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = if (isBn) "পরিচয় বা ঠিকানা" else "Identity or address",
          style = MaterialTheme.typography.labelLarge,
          color = InkSecondary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = party.address,
          style = MaterialTheme.typography.bodyLarge,
          color = InkDark,
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (party.mobile.isNotBlank()) {
          Button(
            onClick = onCall,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp),
          ) {
            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isBn) "কল করুন" else "Call", fontWeight = FontWeight.Bold)
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = DueRedContainer,
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onDelete),
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = DueRed,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isBn) "মুছে ফেলুন" else "Delete",
              color = DueRed,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}
