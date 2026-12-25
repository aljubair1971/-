package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AddPartyCopy
import com.example.data.AppLanguage
import com.example.data.BatchPartyEntry
import com.example.data.DeviceContact
import com.example.data.PartyType
import com.example.data.addPartyCopyFor
import com.example.data.evaluateCalculatorExpression
import com.example.data.formatCalcNumber
import com.example.data.formatDateMillis
import com.example.data.formatMonthYear
import com.example.data.formatNumberFor
import com.example.data.formatPhoneForLanguage
import com.example.data.hasReadContactsPermission
import com.example.data.isSameDay
import com.example.data.loadDeviceContacts
import com.example.data.openAppSettings
import com.example.data.toBanglaDigits
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.MockupPill
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.util.Calendar
import java.util.UUID

private val CalcPreviewBg = Color(0xFFF3FBF7)
private val MutedEmerald = Color(0xFF83B9A6)
private val FutureDateText = Color(0xFFB5BCC7)

private data class DraftLedgerPerson(
  val key: String,
  val name: String,
  val mobile: String,
  val address: String = "",
  val amountExpression: String = "",
)

/**
 * Full-screen batch old-ledger import flow matching:
 * - image_f1ecd8bf.png / image_c442398e.png (পুরোনো খাতা তুলুন)
 * - image_16802281.png (পুরোনো দেনা লিখুন with custom Bengali calculator keypad)
 * - image_1faa6dc6.png (পুরোনো দেনা-এর তারিখ sheet)
 * - image_4c8d2742.png (ফোনবুকে নেই এমন কেউ sheet)
 */
@Composable
fun OldLedgerImportFlow(
  initialPartyType: PartyType,
  language: AppLanguage,
  onBack: () -> Unit,
  onSaveBatch: (partyType: PartyType, entries: List<BatchPartyEntry>, dueNote: String) -> Unit,
) {
  val copy = remember(language) { addPartyCopyFor(language) }
  var selectedPartyType by remember { mutableStateOf(initialPartyType) }
  var showAmountsStep by remember { mutableStateOf(false) }
  val draftPeople = remember { mutableStateListOf<DraftLedgerPerson>() }

  if (showAmountsStep) {
    OldLedgerAmountsScreen(
      copy = copy,
      language = language,
      people = draftPeople,
      onBack = { showAmountsStep = false },
      onAddManualPerson = { name, mobile, address, dueText ->
        draftPeople.add(
          DraftLedgerPerson(
            key = "manual_${UUID.randomUUID()}",
            name = name,
            mobile = mobile,
            address = address,
            amountExpression = dueText,
          ),
        )
      },
      onRemovePerson = { key ->
        draftPeople.removeAll { it.key == key }
      },
      onUpdateExpression = { key, expr ->
        val idx = draftPeople.indexOfFirst { it.key == key }
        if (idx >= 0) {
          draftPeople[idx] = draftPeople[idx].copy(amountExpression = expr)
        }
      },
      onSave = { selectedDateMillis ->
        val todayMillis = System.currentTimeMillis()
        val dateText = if (isSameDay(selectedDateMillis, todayMillis)) {
          copy.todayLabel
        } else {
          formatDateMillis(selectedDateMillis, language)
        }
        val entries = draftPeople.map { person ->
          BatchPartyEntry(
            name = person.name,
            mobile = person.mobile,
            address = person.address,
            openingDue = evaluateCalculatorExpression(person.amountExpression),
          )
        }
        onSaveBatch(
          selectedPartyType,
          entries,
          "${copy.oldDueNotePrefix} · $dateText",
        )
      },
    )
  } else {
    OldLedgerSelectScreen(
      copy = copy,
      language = language,
      selectedPartyType = selectedPartyType,
      selectedPeople = draftPeople,
      onPartyTypeChange = { selectedPartyType = it },
      onBack = onBack,
      onToggleContact = { contact ->
        val existingIdx = draftPeople.indexOfFirst { it.key == contact.id }
        if (existingIdx >= 0) {
          draftPeople.removeAt(existingIdx)
        } else {
          draftPeople.add(
            DraftLedgerPerson(
              key = contact.id,
              name = contact.name,
              mobile = contact.phone,
            ),
          )
        }
      },
      onAddManualPerson = { name, mobile, address, dueText ->
        draftPeople.add(
          DraftLedgerPerson(
            key = "manual_${UUID.randomUUID()}",
            name = name,
            mobile = mobile,
            address = address,
            amountExpression = dueText,
          ),
        )
      },
      onProceedToAmounts = {
        if (draftPeople.isNotEmpty()) showAmountsStep = true
      },
    )
  }
}

@Composable
private fun OldLedgerSelectScreen(
  copy: AddPartyCopy,
  language: AppLanguage,
  selectedPartyType: PartyType,
  selectedPeople: List<DraftLedgerPerson>,
  onPartyTypeChange: (PartyType) -> Unit,
  onBack: () -> Unit,
  onToggleContact: (DeviceContact) -> Unit,
  onAddManualPerson: (name: String, mobile: String, address: String, dueText: String) -> Unit,
  onProceedToAmounts: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current

  var searchQuery by remember { mutableStateOf("") }
  var hasPermission by remember { mutableStateOf(hasReadContactsPermission(context)) }
  var loading by remember { mutableStateOf(hasPermission) }
  var contacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }
  var showPermissionDialog by remember { mutableStateOf(false) }
  var showManualSheet by remember { mutableStateOf(false) }
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasPermission = hasReadContactsPermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
    if (!granted) {
      showPermissionDialog = true
    }
  }

  LaunchedEffect(hasPermission) {
    if (hasPermission) {
      loading = true
      contacts = loadDeviceContacts(context)
      loading = false
    } else {
      loading = false
    }
  }

  val selectedKeys = remember(selectedPeople.size, selectedPeople.map { it.key }) {
    selectedPeople.map { it.key }.toSet()
  }

  val filteredContacts = remember(contacts, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) contacts else contacts.filter {
      it.name.lowercase().contains(q) || it.phone.lowercase().contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Top bar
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
          .testTag("old_ledger_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = copy.cancelButton,
          tint = InkDark,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = copy.oldLedgerTitle,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 21.sp,
        ),
        color = InkDark,
      )
    }

    // Segmented Customer / Supplier tabs matching image_f1ecd8bf.png & image_c442398e.png
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MockupPill,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(4.dp),
      ) {
        LedgerSegmentTab(
          label = copy.tabCustomer,
          selected = selectedPartyType == PartyType.CUSTOMER,
          onClick = { onPartyTypeChange(PartyType.CUSTOMER) },
          modifier = Modifier.weight(1f),
          testTag = "old_ledger_tab_customer",
        )
        LedgerSegmentTab(
          label = copy.tabSupplier,
          selected = selectedPartyType == PartyType.SUPPLIER,
          onClick = { onPartyTypeChange(PartyType.SUPPLIER) },
          modifier = Modifier.weight(1f),
          testTag = "old_ledger_tab_supplier",
        )
      }
    }

    // Search input with emerald outline
    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = {
        Icon(
          imageVector = Icons.Outlined.Search,
          contentDescription = null,
          tint = InkSecondary,
          modifier = Modifier.size(22.dp),
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceWhite,
        unfocusedContainerColor = SurfaceWhite,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = EmeraldPrimary,
        cursorColor = EmeraldPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .height(54.dp)
        .testTag("old_ledger_search"),
    )

    // Selection toolbar card (০ জন বাছা | + | টাকা লিখুন ›)
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = SurfaceWhite,
      border = BorderStroke(1.dp, MockupBezel),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MintContainer,
        ) {
          Text(
            text = copy.selectedCountLabel(selectedPeople.size),
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
            ),
            color = EmeraldPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Manual "+" button opens ফোনবুকে নেই এমন কেউ sheet
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { showManualSheet = true }
            .testTag("old_ledger_add_manual_icon"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = copy.manualPersonTitle,
              tint = EmeraldPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // টাকা লিখুন › button
        val canProceed = selectedPeople.isNotEmpty()
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (canProceed) EmeraldPrimary else MutedEmerald,
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = canProceed, onClick = onProceedToAmounts)
            .testTag("old_ledger_enter_amount_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = copy.enterAmountButton,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              ),
              color = SurfaceWhite,
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = SurfaceWhite,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Contacts list or permission prompt
    when {
      !hasPermission -> {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = copy.allowContactsPrompt,
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
              color = InkSecondary,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = { permissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = SurfaceWhite,
              ),
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
              modifier = Modifier
                .height(48.dp)
                .testTag("old_ledger_allow_contacts"),
            ) {
              Text(
                text = copy.allowContactsButton,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      loading -> {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = EmeraldPrimary)
        }
      }

      filteredContacts.isEmpty() -> {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = copy.noContactsFound,
            style = MaterialTheme.typography.bodyLarge,
            color = InkSecondary,
          )
        }
      }

      else -> {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 2.dp),
          ) {
            itemsIndexed(filteredContacts, key = { idx, c -> "${c.id}_$idx" }) { index, contact ->
              val checked = selectedKeys.contains(contact.id)
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onToggleContact(contact) }
                  .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SoftBlueTint),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = contact.name.trim().take(1).uppercase().ifBlank { "?" },
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 18.sp,
                    ),
                    color = InkDark,
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = contact.name,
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
                    text = formatPhoneForLanguage(contact.phone, language),
                    style = MaterialTheme.typography.bodySmall.copy(
                      fontWeight = FontWeight.Medium,
                      fontSize = 13.5.sp,
                    ),
                    color = EmeraldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (checked) EmeraldPrimary else SurfaceWhite)
                    .border(
                      width = 1.5.dp,
                      color = if (checked) EmeraldPrimary else OutlineLight,
                      shape = RoundedCornerShape(8.dp),
                    ),
                  contentAlignment = Alignment.Center,
                ) {
                  if (checked) {
                    Icon(
                      imageVector = Icons.Outlined.Check,
                      contentDescription = null,
                      tint = SurfaceWhite,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
              if (index < filteredContacts.lastIndex) {
                HorizontalDivider(color = MockupBezel, thickness = 1.dp)
              }
            }
          }
        }
      }
    }
  }

  if (showPermissionDialog) {
    ContactsPermissionDialog(
      copy = copy,
      onDismiss = { showPermissionDialog = false },
      onOpenSettings = {
        showPermissionDialog = false
        openAppSettings(context)
      },
    )
  }

  if (showManualSheet) {
    ManualPersonSheet(
      copy = copy,
      onDismiss = { showManualSheet = false },
      onAddPerson = { name, mobile, address, dueText ->
        onAddManualPerson(name, mobile, address, dueText)
      },
    )
  }
}

@Composable
private fun LedgerSegmentTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(11.dp))
      .background(if (selected) MintContainer else Color.Transparent)
      .clickable(onClick = onClick)
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
      ),
      color = if (selected) EmeraldPrimary else InkSecondary,
    )
  }
}

/**
 * Full-screen old dues entry with custom Bengali calculator keypad matching screenshot image_16802281.png.
 */
@Composable
private fun OldLedgerAmountsScreen(
  copy: AddPartyCopy,
  language: AppLanguage,
  people: List<DraftLedgerPerson>,
  onBack: () -> Unit,
  onAddManualPerson: (name: String, mobile: String, address: String, dueText: String) -> Unit,
  onRemovePerson: (String) -> Unit,
  onUpdateExpression: (String, String) -> Unit,
  onSave: (Long) -> Unit,
) {
  BackHandler(onBack = onBack)

  var activeKey by remember {
    mutableStateOf(people.firstOrNull()?.key)
  }
  LaunchedEffect(people.map { it.key }) {
    if (activeKey == null || people.none { it.key == activeKey }) {
      activeKey = people.firstOrNull()?.key
    }
  }

  var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var showDateSheet by remember { mutableStateOf(false) }
  var showManualSheet by remember { mutableStateOf(false) }
  var showKeypad by remember { mutableStateOf(true) }

  val totalAmount = remember(people.map { it.amountExpression }) {
    people.sumOf { evaluateCalculatorExpression(it.amountExpression) }
  }
  val activeCountWithDue = remember(people.map { it.amountExpression }) {
    people.count { evaluateCalculatorExpression(it.amountExpression) > 0.0 }
  }
  val dateButtonLabel = remember(selectedDateMillis, language) {
    if (isSameDay(selectedDateMillis, System.currentTimeMillis())) {
      copy.todayLabel
    } else {
      formatDateMillis(selectedDateMillis, language)
    }
  }
  val activeExpression = people.firstOrNull { it.key == activeKey }?.amountExpression.orEmpty()

  fun handleKeypadInput(token: String) {
    val key = activeKey ?: return
    val current = people.firstOrNull { it.key == key }?.amountExpression.orEmpty()
    val next = when (token) {
      "AC" -> ""
      "BACK" -> if (current.isNotEmpty()) current.dropLast(1) else ""
      "=" -> {
        val evaluated = evaluateCalculatorExpression(current)
        formatCalcNumber(evaluated)
      }
      else -> current + token
    }
    onUpdateExpression(key, next)
  }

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
        .padding(horizontal = 6.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("old_dues_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = copy.cancelButton,
          tint = InkDark,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = copy.writeOldDueTitle,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 21.sp,
        ),
        color = InkDark,
      )
    }

    // Summary Card (মোট পুরোনো দেনা · ০ জন / ৳০ | আজ | সংরক্ষণ)
    Surface(
      shape = RoundedCornerShape(18.dp),
      color = SurfaceWhite,
      border = BorderStroke(1.dp, MockupBezel),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = copy.totalOldDueLabel(activeCountWithDue),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(2.dp))
          val totalText = formatCalcNumber(totalAmount).ifBlank { "0" }
          Text(
            text = "৳${if (language == AppLanguage.BANGLA) totalText.toBanglaDigits() else totalText}",
            style = MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 23.sp,
            ),
            color = EmeraldPrimary,
            maxLines = 1,
          )
        }

        // Date pill button
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, OutlineLight),
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { showDateSheet = true }
            .testTag("old_dues_date_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              tint = InkDark,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = dateButtonLabel,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              ),
              color = InkDark,
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Save button
        Button(
          onClick = { onSave(selectedDateMillis) },
          enabled = people.isNotEmpty(),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = SurfaceWhite,
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
          contentPadding = PaddingValues(horizontal = 16.dp),
          modifier = Modifier
            .height(48.dp)
            .testTag("old_dues_save_button"),
        ) {
          Text(
            text = copy.saveShortButton,
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 15.5.sp,
            ),
          )
        }
      }
    }

    // Selected people rows + manual add button + helper caption
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      itemsIndexed(people, key = { _, p -> p.key }) { _, person ->
        val isActive = person.key == activeKey
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 2.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { onRemovePerson(person.key) },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = copy.cancelButton,
                tint = InkSecondary,
                modifier = Modifier.size(20.dp),
              )
            }
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(SoftBlueTint),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = person.name.trim().take(1).uppercase().ifBlank { "?" },
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 18.sp,
                ),
                color = InkDark,
              )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = person.name,
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.5.sp,
                ),
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (person.mobile.isNotBlank()) {
                Text(
                  text = formatPhoneForLanguage(person.mobile, language),
                  style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                  ),
                  color = EmeraldPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            // Amount input box (emerald border when active)
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = SurfaceWhite,
              border = BorderStroke(
                width = if (isActive) 1.6.dp else 1.dp,
                color = if (isActive) EmeraldPrimary else OutlineLight,
              ),
              modifier = Modifier
                .width(114.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                  activeKey = person.key
                  showKeypad = true
                },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
              ) {
                val formatted = if (language == AppLanguage.BANGLA) {
                  person.amountExpression.toBanglaDigits()
                } else {
                  person.amountExpression
                }
                Text(
                  text = formatted,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                  ),
                  color = InkDark,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                  textAlign = TextAlign.End,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "৳",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                  ),
                  color = InkSecondary,
                )
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(2.dp))
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { showManualSheet = true }
            .testTag("old_dues_add_manual_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Add,
              contentDescription = null,
              tint = EmeraldPrimary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = copy.addManualPersonButton,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              ),
              color = EmeraldPrimary,
            )
          }
        }
      }

      item {
        Text(
          text = copy.oldDueHelperHint,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
          color = InkSecondary,
          modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
      }
    }

    // Custom Bengali Calculator Keypad matching image_16802281.png
    if (showKeypad) {
      BengaliCalculatorKeypad(
        expression = activeExpression,
        language = language,
        onToggleCollapse = { showKeypad = false },
        onKeyPress = ::handleKeypadInput,
      )
    }
  }

  if (showDateSheet) {
    OldDueDateSheet(
      copy = copy,
      language = language,
      selectedDateMillis = selectedDateMillis,
      onDismiss = { showDateSheet = false },
      onDateSelected = {
        selectedDateMillis = it
        showDateSheet = false
      },
    )
  }

  if (showManualSheet) {
    ManualPersonSheet(
      copy = copy,
      onDismiss = { showManualSheet = false },
      onAddPerson = { name, mobile, address, dueText ->
        onAddManualPerson(name, mobile, address, dueText)
      },
    )
  }
}

@Composable
internal fun BengaliCalculatorKeypad(
  expression: String,
  language: AppLanguage,
  accentColor: Color = EmeraldPrimary,
  previewBgColor: Color = CalcPreviewBg,
  onToggleCollapse: () -> Unit,
  onKeyPress: (String) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SurfaceWhite),
  ) {
    HorizontalDivider(color = MockupBezel, thickness = 1.dp)
    // Preview bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .background(previewBgColor)
        .padding(horizontal = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onToggleCollapse,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.OpenInFull,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
      val displayExpr = if (language == AppLanguage.BANGLA) expression.toBanglaDigits() else expression
      Text(
        text = "$displayExpr|",
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Medium,
          fontSize = 18.sp,
        ),
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    HorizontalDivider(color = MockupBezel, thickness = 1.dp)

    val rows = listOf(
      listOf("AC", "%", "÷", "BACK"),
      listOf("৭", "৮", "৯", "×"),
      listOf("৪", "৫", "৬", "−"),
      listOf("১", "২", "৩", "+"),
      listOf("০০", "০", ".", "="),
    )

    rows.forEachIndexed { rowIdx, row ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp),
      ) {
        row.forEachIndexed { colIdx, key ->
          val isEquals = key == "="
          val isOperator = key in listOf("÷", "×", "−", "+")
          val displayLabel = if (language == AppLanguage.ENGLISH) {
            when (key) {
              "৭" -> "7"; "৮" -> "8"; "৯" -> "9"
              "৪" -> "4"; "৫" -> "5"; "৬" -> "6"
              "১" -> "1"; "২" -> "2"; "৩" -> "3"
              "০০" -> "00"; "০" -> "0"
              else -> key
            }
          } else key

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .background(if (isEquals) accentColor else SurfaceWhite)
              .clickable { onKeyPress(key) },
            contentAlignment = Alignment.Center,
          ) {
            if (key == "BACK") {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Backspace",
                tint = InkDark,
                modifier = Modifier.size(22.dp),
              )
            } else {
              Text(
                text = displayLabel,
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = if (key == "AC" || isOperator || isEquals) FontWeight.Bold else FontWeight.SemiBold,
                  fontSize = if (key == "AC" || key == "%") 18.sp else if (isOperator || isEquals) 26.sp else 22.sp,
                ),
                color = when {
                  isEquals -> SurfaceWhite
                  isOperator -> EmeraldPrimary
                  else -> InkDark
                },
              )
            }
          }
          if (colIdx < row.lastIndex) {
            Box(
              modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MockupBezel),
            )
          }
        }
      }
      if (rowIdx < rows.lastIndex) {
        HorizontalDivider(color = MockupBezel, thickness = 1.dp)
      }
    }
  }
}

/**
 * Custom Bengali calendar bottom sheet matching screenshot image_1faa6dc6.png.
 * Blocks selecting future dates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OldDueDateSheet(
  copy: AddPartyCopy,
  language: AppLanguage,
  selectedDateMillis: Long,
  titleOverride: String? = null,
  blockFutureDates: Boolean = true,
  onDismiss: () -> Unit,
  onDateSelected: (Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val todayCal = remember {
    Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }
  }
  val initialCal = remember(selectedDateMillis) {
    Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
  }
  var shownYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
  var shownMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

  val isCurrentMonthOrFuture = shownYear > todayCal.get(Calendar.YEAR) ||
    (shownYear == todayCal.get(Calendar.YEAR) && shownMonth >= todayCal.get(Calendar.MONTH))

  // Build Saturday-first grid (Bangladesh week: শ র সো ম বু বৃ শু)
  val dayCells = remember(shownYear, shownMonth) {
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, shownYear)
      set(Calendar.MONTH, shownMonth)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Calendar.SATURDAY=7 -> 0, SUNDAY=1 -> 1, ..., FRIDAY=6 -> 6
    val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) % 7
    val cells = mutableListOf<Int?>()
    repeat(firstDayOffset) { cells.add(null) }
    for (d in 1..daysInMonth) cells.add(d)
    while (cells.size % 7 != 0) cells.add(null)
    cells.chunked(7)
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
        .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = titleOverride ?: copy.oldDueDateTitle,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
          ),
          color = InkDark,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onDateSelected(System.currentTimeMillis()) },
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = copy.todayLabel,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              ),
              color = EmeraldPrimary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Month switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = {
            if (shownMonth == 0) {
              shownMonth = 11
              shownYear -= 1
            } else {
              shownMonth -= 1
            }
          },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Previous month",
            tint = InkDark,
          )
        }
        Text(
          text = formatMonthYear(shownYear, shownMonth, language),
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
          ),
          color = InkDark,
        )
        IconButton(
          onClick = {
            if (!blockFutureDates || !isCurrentMonthOrFuture) {
              if (shownMonth == 11) {
                shownMonth = 0
                shownYear += 1
              } else {
                shownMonth += 1
              }
            }
          },
          enabled = !blockFutureDates || !isCurrentMonthOrFuture,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Next month",
            tint = if (blockFutureDates && isCurrentMonthOrFuture) FutureDateText else InkDark,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Weekday header
      Row(modifier = Modifier.fillMaxWidth()) {
        copy.weekdays.forEach { wd ->
          Text(
            text = wd,
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 13.5.sp,
            ),
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Calendar weeks
      dayCells.forEach { week ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          week.forEach { dayNum ->
            if (dayNum == null) {
              Spacer(modifier = Modifier.weight(1f))
            } else {
              val cellCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, shownYear)
                set(Calendar.MONTH, shownMonth)
                set(Calendar.DAY_OF_MONTH, dayNum)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
              }
              val isFuture = blockFutureDates && cellCal.timeInMillis > todayCal.timeInMillis
              val isSelected = isSameDay(cellCal.timeInMillis, selectedDateMillis)
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .clip(CircleShape)
                  .clickable(enabled = !isFuture) { onDateSelected(cellCal.timeInMillis) },
                contentAlignment = Alignment.Center,
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) EmeraldPrimary else Color.Transparent),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = formatNumberFor(dayNum, language),
                    style = MaterialTheme.typography.bodyMedium.copy(
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 15.sp,
                    ),
                    color = when {
                      isSelected -> SurfaceWhite
                      isFuture -> FutureDateText
                      else -> InkDark
                    },
                  )
                }
              }
            }
          }
        }
      }

      if (blockFutureDates) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = copy.noFutureDateHint,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
          color = InkSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}

/**
 * Manual person entry sheet matching screenshot image_4c8d2742.png (`ফোনবুকে নেই এমন কেউ`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualPersonSheet(
  copy: AddPartyCopy,
  onDismiss: () -> Unit,
  onAddPerson: (name: String, mobile: String, address: String, dueText: String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var dueText by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }

  fun submit(keepOpen: Boolean) {
    if (name.isBlank()) return
    onAddPerson(name.trim(), mobile.trim(), address.trim(), dueText.trim())
    if (keepOpen) {
      name = ""
      mobile = ""
      dueText = ""
      address = ""
    } else {
      onDismiss()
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
        .imePadding()
        .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = copy.manualPersonTitle,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
          ),
          color = InkDark,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onDismiss)
            .testTag("manual_person_close"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(SoftBlueTint),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = copy.cancelButton,
              tint = InkDark,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = copy.nameLabel,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        ),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(8.dp))
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = addPartyFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("manual_person_name"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(modifier = Modifier.weight(1.45f)) {
          Text(
            text = copy.mobileOptionalLabel,
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
            ),
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(14.dp),
            colors = addPartyFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("manual_person_mobile"),
          )
        }

        Column(modifier = Modifier.weight(0.95f)) {
          Text(
            text = copy.oldDueLabel,
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
            ),
            color = EmeraldPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = dueText,
            onValueChange = { dueText = it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            trailingIcon = {
              Text(
                text = "৳",
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 17.sp,
                ),
                color = InkSecondary,
              )
            },
            shape = RoundedCornerShape(14.dp),
            colors = addPartyFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .height(56.dp)
              .testTag("manual_person_due"),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Optional identity/address box matching screenshot image_4c8d2742.png
      OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = addPartyFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("manual_person_address"),
      )

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = name.isNotBlank()) { submit(keepOpen = true) }
            .testTag("manual_person_add_another"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = copy.addAnotherButton,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
              color = EmeraldPrimary,
            )
          }
        }

        Button(
          onClick = { submit(keepOpen = false) },
          enabled = name.isNotBlank(),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = SurfaceWhite,
            disabledContainerColor = EmeraldPrimary.copy(alpha = 0.85f),
            disabledContentColor = SurfaceWhite,
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .testTag("manual_person_confirm_add"),
        ) {
          Text(
            text = copy.addPersonButton,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
            ),
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
