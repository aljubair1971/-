package com.example.ui.screens

import android.content.Context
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyPhotoStore
import com.example.data.SettingsStore
import com.example.data.TransactionAttachmentStore
import com.example.data.TransactionKind
import com.example.data.TxAttachment
import com.example.data.addPartyCopyFor
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.MockupPill
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.io.File
import java.net.URLEncoder
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

// --- Bangladesh Time (Asia/Dhaka) Formatting Helpers ---

private val bdTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

private val bdMonths = arrayOf(
  "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
  "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
)

private val enMonths = arrayOf(
  "January", "February", "March", "April", "May", "June",
  "July", "August", "September", "October", "November", "December",
)

internal fun toBdDigits(input: String, language: AppLanguage): String {
  if (language != AppLanguage.BANGLA) return input
  val map = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
  return buildString(input.length) {
    for (c in input) {
      if (c in '0'..'9') append(map[c - '0']) else append(c)
    }
  }
}

internal fun fromBdDigits(input: String): String {
  return buildString(input.length) {
    for (c in input) {
      when (c) {
        in '০'..'৯' -> append(('0' + (c - '০')))
        else -> append(c)
      }
    }
  }
}

internal fun isSameDayInDhaka(aMillis: Long, bMillis: Long): Boolean {
  val ca = Calendar.getInstance(bdTimeZone).apply { timeInMillis = aMillis }
  val cb = Calendar.getInstance(bdTimeZone).apply { timeInMillis = bMillis }
  return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
    ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

internal fun isYesterdayInDhaka(millis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
  val yesterday = Calendar.getInstance(bdTimeZone).apply {
    timeInMillis = nowMillis
    add(Calendar.DAY_OF_YEAR, -1)
  }
  return isSameDayInDhaka(millis, yesterday.timeInMillis)
}

internal fun formatBdTime12h(millis: Long?, language: AppLanguage): String {
  if (millis == null || millis <= 0L) return ""
  val cal = Calendar.getInstance(bdTimeZone).apply { timeInMillis = millis }
  val hour24 = cal.get(Calendar.HOUR_OF_DAY)
  val hour12 = when {
    hour24 == 0 -> 12
    hour24 > 12 -> hour24 - 12
    else -> hour24
  }
  val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
  val amPm = if (hour24 < 12) "AM" else "PM"
  val clock = toBdDigits("$hour12:$min", language)
  return "$clock $amPm"
}

internal fun formatBdDayMonth(millis: Long?, language: AppLanguage): String {
  if (millis == null || millis <= 0L) return ""
  val cal = Calendar.getInstance(bdTimeZone).apply { timeInMillis = millis }
  val day = formatNumberFor(cal.get(Calendar.DAY_OF_MONTH), language)
  val monthName = if (language == AppLanguage.BANGLA) {
    bdMonths[cal.get(Calendar.MONTH)]
  } else {
    enMonths[cal.get(Calendar.MONTH)]
  }
  return "$day $monthName"
}

internal fun formatBdDateSlash(millis: Long?, language: AppLanguage): String {
  val ts = millis ?: System.currentTimeMillis()
  val cal = Calendar.getInstance(bdTimeZone).apply { timeInMillis = ts }
  val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
  val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
  val y = cal.get(Calendar.YEAR).toString()
  return toBdDigits("$d/$m/$y", language)
}

internal fun formatBdDayLabel(
  millis: Long?,
  language: AppLanguage,
  nowMillis: Long = System.currentTimeMillis(),
): String {
  if (millis == null || millis <= 0L) return ""
  return when {
    isSameDayInDhaka(millis, nowMillis) -> if (language == AppLanguage.BANGLA) "আজ" else "Today"
    isYesterdayInDhaka(millis, nowMillis) -> if (language == AppLanguage.BANGLA) "গতকাল" else "Yesterday"
    else -> formatBdDayMonth(millis, language)
  }
}

internal fun formatBdTimePeriodAndClock(millis: Long?, language: AppLanguage): String {
  if (millis == null || millis <= 0L) return ""
  val cal = Calendar.getInstance(bdTimeZone).apply { timeInMillis = millis }
  val hour24 = cal.get(Calendar.HOUR_OF_DAY)
  val hour12 = when {
    hour24 == 0 -> 12
    hour24 > 12 -> hour24 - 12
    else -> hour24
  }
  val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
  if (language != AppLanguage.BANGLA) {
    val amPm = if (hour24 < 12) "AM" else "PM"
    return "$hour12:$min $amPm"
  }
  val period = when (hour24) {
    in 4..11 -> "সকাল"
    in 12..14 -> "দুপুর"
    in 15..17 -> "বিকাল"
    in 18..19 -> "সন্ধ্যা"
    else -> "রাত"
  }
  return "$period ${toBdDigits("$hour12:$min", language)}"
}

internal fun formatTxKindTitle(kind: String, language: AppLanguage): String {
  val isBn = language == AppLanguage.BANGLA
  return when (kind) {
    TransactionKind.DUE.name -> if (isBn) "বাকি যোগ" else "Due added"
    TransactionKind.PAYMENT.name -> if (isBn) "আদায়" else "Payment"
    TransactionKind.SALE.name -> if (isBn) "নগদ বিক্রি" else "Cash sale"
    else -> if (isBn) "খরচ" else "Expense"
  }
}

internal fun formatTxKindShort(kind: String, language: AppLanguage): String {
  val isBn = language == AppLanguage.BANGLA
  return when (kind) {
    TransactionKind.DUE.name -> if (isBn) "বাকি" else "Due"
    TransactionKind.PAYMENT.name -> if (isBn) "আদায়" else "Paid"
    TransactionKind.SALE.name -> if (isBn) "বিক্রি" else "Sale"
    else -> if (isBn) "খরচ" else "Expense"
  }
}

internal fun formatPlainAmountInput(amount: Double, language: AppLanguage): String {
  val raw = if (amount % 1.0 == 0.0) {
    amount.toLong().toString()
  } else {
    String.format(java.util.Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
  }
  return toBdDigits(raw, language)
}

internal fun mergeDateKeepingBdTime(pickedDateMillis: Long, originalMillis: Long): Long {
  val picked = Calendar.getInstance(bdTimeZone).apply { timeInMillis = pickedDateMillis }
  val orig = Calendar.getInstance(bdTimeZone).apply { timeInMillis = originalMillis }
  picked.set(Calendar.HOUR_OF_DAY, orig.get(Calendar.HOUR_OF_DAY))
  picked.set(Calendar.MINUTE, orig.get(Calendar.MINUTE))
  picked.set(Calendar.SECOND, orig.get(Calendar.SECOND))
  picked.set(Calendar.MILLISECOND, 0)
  return picked.timeInMillis.coerceAtMost(System.currentTimeMillis() - 1000L)
}

internal fun buildTransactionShareMessage(
  tx: LedgerTransaction,
  partyBalance: Double?,
  shopName: String,
  ownerMobile: String,
  language: AppLanguage,
): String {
  val isBn = language == AppLanguage.BANGLA
  val ts = tx.createdAt?.toDate()?.time ?: System.currentTimeMillis()
  val dayMonth = formatBdDayMonth(ts, language)
  val periodClock = formatBdTimePeriodAndClock(ts, language)
  val amountTxt = formatTaka(tx.amount, language)
  val balanceTxt = formatTaka((partyBalance ?: 0.0).coerceAtLeast(0.0), language)
  val name = tx.partyName.ifBlank { if (isBn) "গ্রাহক" else "Customer" }

  return if (isBn) {
    val payInfo = if (ownerMobile.isNotBlank()) " বিকাশ: ${ownerMobile.trim()}।" else ""
    when (tx.kind) {
      TransactionKind.DUE.name ->
        "$name, $dayMonth $periodClock-এ $amountTxt বাকি যোগ হয়েছে। আপনার বর্তমান বাকি $balanceTxt। সুবিধামতো পরিশোধ করবেন।$payInfo ধন্যবাদ — $shopName"
      TransactionKind.PAYMENT.name ->
        "$name, $dayMonth $periodClock-এ $amountTxt জমা পাওয়া গেছে। আপনার বর্তমান বাকি $balanceTxt। ধন্যবাদ — $shopName"
      TransactionKind.SALE.name ->
        "$shopName — $dayMonth $periodClock-এ নগদ বিক্রি $amountTxt।" + if (tx.note.isNotBlank()) " নোট: ${tx.note}।" else ""
      else ->
        "$shopName — $dayMonth $periodClock-এ খরচ $amountTxt।" + if (tx.note.isNotBlank()) " নোট: ${tx.note}।" else ""
    }
  } else {
    val payInfo = if (ownerMobile.isNotBlank()) " Payment: ${ownerMobile.trim()}." else ""
    when (tx.kind) {
      TransactionKind.DUE.name ->
        "$name, $amountTxt due added on $dayMonth at $periodClock. Current due: $balanceTxt. Please pay at your convenience.$payInfo Thanks — $shopName"
      TransactionKind.PAYMENT.name ->
        "$name, received $amountTxt on $dayMonth at $periodClock. Current due: $balanceTxt. Thanks — $shopName"
      TransactionKind.SALE.name ->
        "$shopName — Cash sale $amountTxt on $dayMonth at $periodClock." + if (tx.note.isNotBlank()) " Note: ${tx.note}." else ""
      else ->
        "$shopName — Expense $amountTxt on $dayMonth at $periodClock." + if (tx.note.isNotBlank()) " Note: ${tx.note}." else ""
    }
  }
}

@Composable
internal fun TxInitialAvatar(
  partyId: String,
  partyName: String,
  size: Dp = 44.dp,
) {
  val context = LocalContext.current
  val photoPath = remember(partyId) {
    if (partyId.isNotBlank()) PartyPhotoStore.getPhotoPath(context, partyId) else null
  }
  val initial = remember(partyName) {
    partyName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
  }
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .background(SoftBlueTint),
    contentAlignment = Alignment.Center,
  ) {
    if (!photoPath.isNullOrBlank()) {
      AsyncImage(
        model = File(photoPath),
        contentDescription = partyName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Text(
        text = initial,
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
        ),
        color = InkDark,
      )
    }
  }
}

// --- Screen 3: এন্ট্রি বিস্তারিত (image_a643b335.png) ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionEntryDetailScreen(
  transaction: LedgerTransaction,
  party: LedgerParty?,
  language: AppLanguage,
  onBack: () -> Unit,
  onSendMessage: (LedgerTransaction) -> Unit,
  onUpdate: (newAmount: Double, newNote: String, newDateMillis: Long) -> Unit,
  onDelete: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val addCopy = remember(language) { addPartyCopyFor(language) }

  val initialDateMillis = remember(transaction.id, transaction.createdAt) {
    transaction.createdAt?.toDate()?.time ?: System.currentTimeMillis()
  }
  val initialAmountText = remember(transaction.id, transaction.amount, language) {
    formatPlainAmountInput(transaction.amount, language)
  }

  var amountText by remember(transaction.id) { mutableStateOf(initialAmountText) }
  var noteText by remember(transaction.id) { mutableStateOf(transaction.note) }
  var editedDateMillis by remember(transaction.id) { mutableLongStateOf(initialDateMillis) }
  var showDateSheet by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var pendingPinAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
  var attachments by remember(transaction.id) {
    mutableStateOf(TransactionAttachmentStore.getAttachments(context, transaction.id))
  }

  fun runWithPinGuard(actionHint: String, action: () -> Unit) {
    if (SettingsStore.hasPin(context)) {
      pendingPinAction = actionHint to action
    } else {
      action()
    }
  }

  val parsedAmount = remember(amountText) {
    fromBdDigits(amountText).replace(",", "").trim().toDoubleOrNull() ?: 0.0
  }
  val hasChanges = remember(parsedAmount, noteText, editedDateMillis, transaction, initialDateMillis) {
    abs(parsedAmount - transaction.amount) > 0.001 ||
      noteText.trim() != transaction.note.trim() ||
      !isSameDayInDhaka(editedDateMillis, initialDateMillis)
  }
  val canSave = hasChanges && parsedAmount > 0.0

  val isNegative = transaction.kind == TransactionKind.DUE.name || transaction.kind == TransactionKind.EXPENSE.name
  val amountColor = if (isNegative) DueRed else EmeraldPrimary
  val kindTitle = formatTxKindTitle(transaction.kind, language)
  val subtitleTime = formatBdTime12h(editedDateMillis, language)

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      TransactionAttachmentStore.copyPickedImage(context, transaction.id, uri)
      attachments = TransactionAttachmentStore.getAttachments(context, transaction.id)
    }
  }

  val filePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      TransactionAttachmentStore.addDocumentUri(context, transaction.id, uri)
      attachments = TransactionAttachmentStore.getAttachments(context, transaction.id)
    }
  }

  BackHandler { onBack() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Top bar matching image_a643b335.png
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("tx_detail_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = if (isBn) "ফিরে যান" else "Back",
          tint = InkDark,
        )
      }
      Text(
        text = if (isBn) "এন্ট্রি বিস্তারিত" else "Entry details",
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Surface(
        onClick = { onSendMessage(transaction) },
        shape = RoundedCornerShape(50),
        color = MintContainer,
        modifier = Modifier
          .padding(end = 8.dp)
          .height(48.dp)
          .testTag("tx_detail_send_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isBn) "পাঠান" else "Send",
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
            ),
            color = EmeraldPrimary,
          )
        }
      }
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Summary card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        shadowElevation = 2.dp,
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
              text = kindTitle,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
              ),
              color = InkDark,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = if (subtitleTime.isNotBlank()) "${transaction.partyName} · $subtitleTime" else transaction.partyName,
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
              color = InkSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = formatTaka(transaction.amount, language),
            style = MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 23.sp,
            ),
            color = amountColor,
          )
        }
      }

      // Edit form card (পরিমাণ, তারিখ, নোট)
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
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isBn) "পরিমাণ (৳)" else "Amount (৳)",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.5.sp,
                ),
                color = InkDark,
              )
              Spacer(modifier = Modifier.height(6.dp))
              OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                  amountText = raw.filter { c -> c.isDigit() || c in '০'..'৯' || c == '.' }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = SurfaceWhite,
                  unfocusedContainerColor = SurfaceWhite,
                  focusedBorderColor = EmeraldPrimary,
                  unfocusedBorderColor = MockupBezel,
                  focusedTextColor = InkDark,
                  unfocusedTextColor = InkDark,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("tx_detail_amount_input"),
              )
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isBn) "তারিখ" else "Date",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.5.sp,
                ),
                color = InkDark,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Surface(
                onClick = { showDateSheet = true },
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, MockupBezel),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(56.dp)
                  .testTag("tx_detail_date_button"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = formatBdDateSlash(editedDateMillis, language),
                    style = MaterialTheme.typography.bodyLarge.copy(
                      fontWeight = FontWeight.Medium,
                      fontSize = 15.sp,
                    ),
                    color = InkDark,
                    maxLines = 1,
                  )
                  Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = if (isBn) "তারিখ বাছুন" else "Pick date",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }

          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = if (isBn) "নোট (ঐচ্ছিক)" else "Note (optional)",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
              ),
              color = InkDark,
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
              value = noteText,
              onValueChange = { noteText = it },
              singleLine = false,
              maxLines = 3,
              shape = RoundedCornerShape(14.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceWhite,
                unfocusedContainerColor = SurfaceWhite,
                focusedBorderColor = EmeraldPrimary,
                unfocusedBorderColor = MockupBezel,
                focusedTextColor = InkDark,
                unfocusedTextColor = InkDark,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("tx_detail_note_input"),
            )
          }
        }
      }

      // Attachments card (সংযুক্তি)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        shadowElevation = 1.5.dp,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.AttachFile,
              contentDescription = null,
              tint = InkSecondary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isBn) {
                "সংযুক্তি (${formatNumberFor(attachments.size, language)})"
              } else {
                "Attachments (${attachments.size})"
              },
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              ),
              color = InkDark,
            )
          }

          if (attachments.isNotEmpty()) {
            FlowRow(
              modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              attachments.forEach { att ->
                AttachmentChipItem(
                  attachment = att,
                  onRemove = {
                    val hint = if (isBn) "সংযুক্তি মুছতে আপনার ৪ সংখ্যার পিন দিন।" else "Enter PIN to remove attachment."
                    runWithPinGuard(hint) {
                      TransactionAttachmentStore.removeAttachment(context, transaction.id, att)
                      attachments = TransactionAttachmentStore.getAttachments(context, transaction.id)
                    }
                  },
                )
              }
            }
          }

          HorizontalDivider(color = MockupBezel, thickness = 1.dp)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clickable {
                  val hint = if (isBn) "ছবি যোগ করতে আপনার ৪ সংখ্যার পিন দিন।" else "Enter PIN to add a photo."
                  runWithPinGuard(hint) {
                    photoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                  }
                }
                .testTag("tx_detail_add_photo"),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = null,
                tint = EmeraldPrimary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isBn) "ছবি যোগ" else "Add photo",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.5.sp,
                ),
                color = EmeraldPrimary,
              )
            }

            Box(
              modifier = Modifier
                .width(1.dp)
                .height(32.dp)
                .background(MockupBezel),
            )

            Row(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clickable {
                  val hint = if (isBn) "ফাইল যোগ করতে আপনার ৪ সংখ্যার পিন দিন।" else "Enter PIN to add a file."
                  runWithPinGuard(hint) {
                    filePicker.launch(arrayOf("*/*"))
                  }
                }
                .testTag("tx_detail_add_file"),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = InkSecondary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isBn) "ফাইল যোগ" else "Add file",
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 14.5.sp,
                ),
                color = InkDark,
              )
            }
          }
        }
      }

      // Action buttons row (সংশোধন করুন | বাতিল করুন)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Button(
          onClick = {
            if (canSave) {
              val hint = if (isBn) "সংশোধন সংরক্ষণ করতে আপনার ৪ সংখ্যার পিন দিন।" else "Enter PIN to save changes."
              runWithPinGuard(hint) {
                onUpdate(parsedAmount, noteText.trim(), editedDateMillis)
              }
            }
          },
          enabled = canSave,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = EmeraldPrimary,
            contentColor = SurfaceWhite,
            disabledContainerColor = MockupPill,
            disabledContentColor = InkSecondary,
          ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
          modifier = Modifier
            .weight(1.38f)
            .height(52.dp)
            .testTag("tx_detail_save_button"),
        ) {
          Text(
            text = if (isBn) "সংশোধন করুন" else "Update entry",
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 15.5.sp,
            ),
          )
        }

        OutlinedButton(
          onClick = { showDeleteDialog = true },
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, DueRed),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceWhite,
            contentColor = DueRed,
          ),
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .testTag("tx_detail_cancel_button"),
        ) {
          Text(
            text = if (isBn) "বাতিল করুন" else "Cancel entry",
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 15.5.sp,
            ),
          )
        }
      }

      // Honest helper caption
      Text(
        text = if (isBn) {
          "সংশোধন করলে হিসাবের ব্যালেন্স আপডেট হবে"
        } else {
          "Updating this entry will automatically update the balance"
        },
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = InkSecondary,
        modifier = Modifier.align(Alignment.CenterHorizontally),
      )

      Spacer(modifier = Modifier.height(16.dp))
    }
  }

  if (showDateSheet) {
    OldDueDateSheet(
      copy = addCopy,
      language = language,
      selectedDateMillis = editedDateMillis,
      titleOverride = if (isBn) "তারিখে যান" else "Pick date",
      blockFutureDates = true,
      onDismiss = { showDateSheet = false },
      onDateSelected = { pickedMillis ->
        editedDateMillis = mergeDateKeepingBdTime(pickedMillis, initialDateMillis)
        showDateSheet = false
      },
    )
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = if (isBn) "লেনদেন বাতিল করবেন?" else "Cancel this entry?",
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
      },
      text = {
        val partyNote = if (party != null) {
          if (isBn) "এটি মুছে ফেললে ${party.name}-এর বাকি হিসাব আপডেট হবে।"
          else "Deleting this will update ${party.name}'s balance."
        } else {
          if (isBn) "এই লেনদেনটি হিসাব থেকে স্থায়ীভাবে মুছে যাবে।"
          else "This entry will be permanently removed."
        }
        Text(text = partyNote, color = InkSecondary)
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            val hint = if (isBn) "লেনদেন বাতিল করতে আপনার ৪ সংখ্যার পিন দিন।" else "Enter PIN to cancel this entry."
            runWithPinGuard(hint) {
              TransactionAttachmentStore.clearForTransaction(context, transaction.id)
              onDelete()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = DueRed),
        ) {
          Text(if (isBn) "বাতিল করুন" else "Delete", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(if (isBn) "থাক" else "Keep", color = InkSecondary)
        }
      },
    )
  }

  pendingPinAction?.let { (hint, action) ->
    VerifySecurityPinSheet(
      language = language,
      actionHint = hint,
      onDismiss = { pendingPinAction = null },
      onVerified = {
        pendingPinAction = null
        action()
      },
    )
  }
}

@Composable
private fun AttachmentChipItem(
  attachment: TxAttachment,
  onRemove: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = SoftBlueTint.copy(alpha = 0.65f),
    border = BorderStroke(1.dp, MockupBezel),
  ) {
    Row(
      modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (attachment.isImage) {
        val model: Any = if (attachment.pathOrUri.startsWith("content://")) {
          Uri.parse(attachment.pathOrUri)
        } else {
          File(attachment.pathOrUri)
        }
        AsyncImage(
          model = model,
          contentDescription = attachment.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp)),
        )
      } else {
        Icon(
          imageVector = Icons.Outlined.Description,
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = attachment.name,
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = InkDark,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(end = 2.dp),
      )
      IconButton(
        onClick = onRemove,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = "Remove attachment",
          tint = InkSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

// --- Screen 4: লেনদেনের মেসেজ (image_dd73e149.png) ---

private enum class TxMessageChannel {
  WHATSAPP,
  IMO,
  SMS,
  SHARE,
}

@Composable
fun TransactionMessageScreen(
  transaction: LedgerTransaction,
  party: LedgerParty?,
  shopName: String,
  ownerMobile: String,
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val defaultMessage = remember(transaction.id, party?.balance, shopName, ownerMobile, language) {
    buildTransactionShareMessage(
      tx = transaction,
      partyBalance = party?.balance,
      shopName = shopName,
      ownerMobile = ownerMobile,
      language = language,
    )
  }

  var messageText by remember(transaction.id, defaultMessage) { mutableStateOf(defaultMessage) }
  var isEditing by remember { mutableStateOf(false) }
  var selectedChannel by remember { mutableStateOf(TxMessageChannel.WHATSAPP) }

  val ts = transaction.createdAt?.toDate()?.time ?: System.currentTimeMillis()
  val kindTitle = formatTxKindTitle(transaction.kind, language)
  val dayMonth = formatBdDayMonth(ts, language)
  val clock12 = formatBdTime12h(ts, language)
  val subMeta = "$kindTitle ${formatTaka(transaction.amount, language)} · $dayMonth, $clock12"

  BackHandler { onBack() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Top bar matching image_dd73e149.png
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("tx_message_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = if (isBn) "ফিরে যান" else "Back",
          tint = InkDark,
        )
      }
      Text(
        text = if (isBn) "লেনদেনের মেসেজ" else "Transaction message",
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Party header row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TxInitialAvatar(
          partyId = transaction.partyId,
          partyName = transaction.partyName,
          size = 44.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = transaction.partyName,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
            ),
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subMeta,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (party != null) {
          Spacer(modifier = Modifier.width(10.dp))
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = if (isBn) "এখন বাকি" else "Current due",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
              color = InkSecondary,
            )
            Text(
              text = formatTaka(party.balance.coerceAtLeast(0.0), language),
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
              ),
              color = if (party.balance > 0.0) DueRed else EmeraldPrimary,
            )
          }
        }
      }

      // Editable message card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        shadowElevation = 1.5.dp,
        border = BorderStroke(if (isEditing) 1.5.dp else 1.dp, if (isEditing) EmeraldPrimary else MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 4.dp),
          verticalAlignment = Alignment.Top,
        ) {
          if (isEditing) {
            BasicTextField(
              value = messageText,
              onValueChange = { messageText = it },
              textStyle = TextStyle(
                color = InkDark,
                fontSize = 15.sp,
                lineHeight = 23.sp,
                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
              ),
              cursorBrush = SolidColor(EmeraldPrimary),
              modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp)
                .testTag("tx_message_editor"),
            )
          } else {
            Text(
              text = messageText,
              style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 23.sp,
              ),
              color = InkDark,
              modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp),
            )
          }
          IconButton(
            onClick = { isEditing = !isEditing },
            modifier = Modifier
              .size(48.dp)
              .testTag("tx_message_edit_toggle"),
          ) {
            Icon(
              imageVector = if (isEditing) Icons.Outlined.Check else Icons.Outlined.Edit,
              contentDescription = if (isEditing) "Done editing" else "Edit message",
              tint = EmeraldPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // 4-tab segmented channel switcher (WhatsApp | imo | SMS | শেয়ার)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MockupPill,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          TxMessageChannel.entries.forEach { channel ->
            val selected = selectedChannel == channel
            val label = when (channel) {
              TxMessageChannel.WHATSAPP -> "WhatsApp"
              TxMessageChannel.IMO -> "imo"
              TxMessageChannel.SMS -> "SMS"
              TxMessageChannel.SHARE -> if (isBn) "শেয়ার" else "Share"
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (selected) MintContainer else MockupPill)
                .clickable { selectedChannel = channel }
                .testTag("tx_channel_${channel.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  fontSize = 13.5.sp,
                ),
                color = if (selected) EmeraldPrimary else InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Action buttons row (WhatsApp-এ পাঠান | বন্ধ করুন)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        val sendLabel = when (selectedChannel) {
          TxMessageChannel.WHATSAPP -> if (isBn) "WhatsApp-এ পাঠান" else "Send via WhatsApp"
          TxMessageChannel.IMO -> if (isBn) "imo-তে পাঠান" else "Send via imo"
          TxMessageChannel.SMS -> if (isBn) "SMS পাঠান" else "Send SMS"
          TxMessageChannel.SHARE -> if (isBn) "শেয়ার করুন" else "Share"
        }
        val sendIcon = when (selectedChannel) {
          TxMessageChannel.WHATSAPP, TxMessageChannel.IMO -> Icons.Outlined.ChatBubbleOutline
          TxMessageChannel.SMS -> Icons.Outlined.Sms
          TxMessageChannel.SHARE -> Icons.Outlined.Share
        }

        Button(
          onClick = {
            val phone = party?.mobile.orEmpty()
            when (selectedChannel) {
              TxMessageChannel.WHATSAPP -> openTxWhatsApp(context, phone, messageText)
              TxMessageChannel.IMO -> openTxImo(context, messageText)
              TxMessageChannel.SMS -> openTxSms(context, phone, messageText)
              TxMessageChannel.SHARE -> openTxShare(context, messageText)
            }
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
          modifier = Modifier
            .weight(1.1f)
            .height(52.dp)
            .testTag("tx_message_send_action"),
        ) {
          Icon(
            imageVector = sendIcon,
            contentDescription = null,
            tint = SurfaceWhite,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = sendLabel,
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
            ),
            color = SurfaceWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          onClick = onBack,
          shape = RoundedCornerShape(14.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .weight(0.95f)
            .height(52.dp)
            .testTag("tx_message_close_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = if (isBn) "বন্ধ করুন" else "Close",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              ),
              color = EmeraldPrimary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

private fun normalizeTxPhoneForWhatsApp(raw: String): String {
  val digits = raw.filter { it.isDigit() }
  return when {
    digits.startsWith("880") -> digits
    digits.startsWith("01") -> "88$digits"
    else -> digits
  }
}

private fun openTxWhatsApp(context: Context, phone: String, message: String) {
  val encoded = URLEncoder.encode(message, "UTF-8")
  val waPhone = normalizeTxPhoneForWhatsApp(phone)
  val uri = if (waPhone.isNotBlank()) {
    Uri.parse("https://wa.me/$waPhone?text=$encoded")
  } else {
    Uri.parse("https://api.whatsapp.com/send?text=$encoded")
  }
  val intent = Intent(Intent.ACTION_VIEW, uri).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    openTxShare(context, message)
  }
}

private fun openTxImo(context: Context, message: String) {
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, message)
    setPackage("com.imo.android.imoim")
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    openTxShare(context, message)
  }
}

private fun openTxSms(context: Context, phone: String, message: String) {
  val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
    putExtra("sms_body", message)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    openTxShare(context, message)
  }
}

private fun openTxShare(context: Context, message: String) {
  val share = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, message)
  }
  context.startActivity(
    Intent.createChooser(share, null).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    },
  )
}
