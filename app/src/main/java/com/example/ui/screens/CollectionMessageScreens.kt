package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyPhotoStore
import com.example.data.PartyType
import com.example.data.ShopTask
import com.example.data.TransactionKind
import com.example.data.formatDateMillis
import com.example.data.formatNumberFor
import com.example.data.formatTaka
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
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLEncoder
import java.util.Calendar
import java.util.TimeZone

private val TemplateSoftMint = Color(0xFFF1FAF5)
private val MutedActionEmerald = Color(0xFF83B9A6)

private enum class DueFilter {
  ALL,
  OVER_30_DAYS,
  PROMISE_OVERDUE,
  OVER_500,
}

private enum class MessageTemplateTab {
  POLITE,
  URGENT,
  PROMISE,
  CUSTOM,
}

private enum class SendChannel {
  WHATSAPP,
  IMO,
  SMS,
}

private object CollectionMessageLog {
  private const val PREFS_NAME = "collection_message_sent_log"

  fun markSent(context: Context, partyId: String, millis: Long = System.currentTimeMillis()) {
    if (partyId.isBlank()) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putLong(partyId, millis)
      .apply()
  }

  fun getAll(context: Context): Map<String, Long> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.all.mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
  }

  fun formatSentAgo(sentMillis: Long, language: AppLanguage): String {
    val diffMs = (System.currentTimeMillis() - sentMillis).coerceAtLeast(0L)
    val mins = (diffMs / 60_000L).toInt()
    val hours = (diffMs / 3_600_000L).toInt()
    val days = (diffMs / 86_400_000L).toInt()
    return if (language == AppLanguage.BANGLA) {
      when {
        mins < 1 -> "মাত্র পাঠানো"
        hours < 1 -> "${formatNumberFor(mins, language)} মিনিট আগে পাঠানো"
        days < 1 -> "${formatNumberFor(hours, language)} ঘণ্টা আগে পাঠানো"
        days == 1 -> "১ দিন আগে পাঠানো"
        else -> "${formatNumberFor(days, language)} দিন আগে পাঠানো"
      }
    } else {
      when {
        mins < 1 -> "Just sent"
        hours < 1 -> "Sent ${mins}m ago"
        days < 1 -> "Sent ${hours}h ago"
        days == 1 -> "Sent 1 day ago"
        else -> "Sent $days days ago"
      }
    }
  }
}

/**
 * Full-screen Collection Message flow matching exact screenshots:
 * - image_2010ac72.png, image_5bc98325.png, image_05e585c5.png, image_13433f41.png, image_a76b6518.png (আদায় বার্তা পাঠান)
 * - image_98f37755.png, image_f3d909c5.png, image_a6679a2f.png, image_c020c849.png (আদায় বার্তা পাঠানো চলছে)
 */
@Composable
fun CollectionMessageFlow(
  language: AppLanguage,
  shopName: String,
  ownerMobile: String,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  tasks: List<ShopTask>,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val isBn = language == AppLanguage.BANGLA
  val sentLog = remember {
    mutableStateMapOf<String, Long>().apply { putAll(CollectionMessageLog.getAll(context)) }
  }

  var activeTemplate by remember { mutableStateOf(MessageTemplateTab.POLITE) }
  var customTemplate by remember { mutableStateOf(if (isBn) "{নাম}, " else "{name}, ") }
  var sendQueue by remember { mutableStateOf<List<LedgerParty>?>(null) }

  val promiseDateByParty = remember(tasks) {
    tasks
      .filter { !it.completed && it.customerId.isNotBlank() && it.dueDateMillis > 0L }
      .groupBy { it.customerId }
      .mapValues { (_, list) -> list.minOf { it.dueDateMillis } }
  }

  fun resolveMessage(
    party: LedgerParty,
    tab: MessageTemplateTab,
    customRaw: String,
  ): String {
    val amt = formatTaka(party.balance, language)
    val promiseDate = promiseDateByParty[party.id]?.let { formatDateMillis(it, language) }
      ?: if (isBn) "নির্ধারিত" else "promised"
    val bkashPart = if (ownerMobile.isNotBlank()) {
      if (isBn) " বিকাশ: $ownerMobile।" else " bKash: $ownerMobile."
    } else ""

    return when (tab) {
      MessageTemplateTab.POLITE -> if (isBn) {
        "${party.name}, আপনার বর্তমান বাকি $amt। সুবিধামতো পরিশোধ করবেন।$bkashPart ধন্যবাদ — $shopName"
      } else {
        "${party.name}, your current due is $amt. Please pay at your convenience.$bkashPart Thanks — $shopName"
      }

      MessageTemplateTab.URGENT -> if (isBn) {
        "${party.name}, আপনার $amt বাকি জরুরি ভিত্তিতে পরিশোধ করা প্রয়োজন। অনুগ্রহ করে আজই যোগাযোগ করুন।$bkashPart — $shopName"
      } else {
        "${party.name}, your due of $amt requires urgent payment. Please contact us today.$bkashPart — $shopName"
      }

      MessageTemplateTab.PROMISE -> if (isBn) {
        "${party.name}, আপনি $promiseDate তারিখে পরিশোধের কথা বলেছিলেন। আপনার বর্তমান বাকি $amt।$bkashPart — $shopName"
      } else {
        "${party.name}, you promised to pay on $promiseDate. Your current due is $amt.$bkashPart — $shopName"
      }

      MessageTemplateTab.CUSTOM -> customRaw
        .replace("{নাম}", party.name)
        .replace("{name}", party.name)
        .replace("{বাকি}", amt)
        .replace("{due}", amt)
        .replace("{বিকাশ}", ownerMobile)
        .replace("{bkash}", ownerMobile)
        .replace("{দোকান}", shopName)
        .replace("{shop}", shopName)
        .replace("{তারিখ}", promiseDate)
    }
  }

  val activeQueue = sendQueue
  if (activeQueue != null && activeQueue.isNotEmpty()) {
    CollectionSendingScreen(
      language = language,
      shopName = shopName,
      queue = activeQueue,
      initialTemplate = activeTemplate,
      customTemplate = customTemplate,
      onCustomTemplateChange = { customTemplate = it },
      resolveMessage = ::resolveMessage,
      onMarkSent = { partyId ->
        val now = System.currentTimeMillis()
        CollectionMessageLog.markSent(context, partyId, now)
        sentLog[partyId] = now
      },
      onStop = { sendQueue = null },
    )
  } else {
    CollectionSelectScreen(
      language = language,
      shopName = shopName,
      parties = parties,
      transactions = transactions,
      promiseDateByParty = promiseDateByParty,
      sentLog = sentLog,
      activeTemplate = activeTemplate,
      onTemplateChange = { activeTemplate = it },
      onBack = onBack,
      onStartSending = { selectedList ->
        if (selectedList.isNotEmpty()) sendQueue = selectedList
      },
      onBulkSms = { selectedList ->
        val phones = selectedList.mapNotNull { it.mobile.trim().takeIf(String::isNotBlank) }
        val body = if (selectedList.size == 1) {
          resolveMessage(selectedList.first(), activeTemplate, customTemplate)
        } else {
          if (isBn) {
            "আসসালামু আলাইকুম, আপনার দোকানের বাকি টাকা সুবিধামতো পরিশোধ করবেন। ধন্যবাদ — $shopName"
          } else {
            "Hello, please pay your shop due at your convenience. Thanks — $shopName"
          }
        }
        launchSmsComposer(context, phones.joinToString(";"), body)
        val now = System.currentTimeMillis()
        selectedList.forEach {
          CollectionMessageLog.markSent(context, it.id, now)
          sentLog[it.id] = now
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun CollectionSelectScreen(
  language: AppLanguage,
  shopName: String,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  promiseDateByParty: Map<String, Long>,
  sentLog: Map<String, Long>,
  activeTemplate: MessageTemplateTab,
  onTemplateChange: (MessageTemplateTab) -> Unit,
  onBack: () -> Unit,
  onStartSending: (List<LedgerParty>) -> Unit,
  onBulkSms: (List<LedgerParty>) -> Unit,
) {
  BackHandler(onBack = onBack)
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var selectedFilter by remember { mutableStateOf(DueFilter.ALL) }
  var showInfoDialog by remember { mutableStateOf(false) }
  val selectedIds = remember { mutableStateListOf<String>() }

  val bdTz = remember { TimeZone.getTimeZone("Asia/Dhaka") }
  val todayStartMillis = remember {
    Calendar.getInstance(bdTz).apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  val oldestDueByParty = remember(transactions) {
    transactions
      .filter { it.kind == TransactionKind.DUE.name && it.partyId.isNotBlank() }
      .groupBy { it.partyId }
      .mapValues { (_, list) -> list.minOfOrNull { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE } ?: Long.MAX_VALUE }
  }

  val dueCustomers = remember(parties) {
    parties.filter { it.partyType == PartyType.CUSTOMER.name && it.balance > 0.0 }
  }

  val filteredCustomers = remember(dueCustomers, selectedFilter, oldestDueByParty, promiseDateByParty, todayStartMillis) {
    val thirtyDaysAgo = System.currentTimeMillis() - 30L * 86_400_000L
    dueCustomers.filter { party ->
      when (selectedFilter) {
        DueFilter.ALL -> true
        DueFilter.OVER_30_DAYS -> (oldestDueByParty[party.id] ?: Long.MAX_VALUE) <= thirtyDaysAgo
        DueFilter.PROMISE_OVERDUE -> {
          val pDate = promiseDateByParty[party.id] ?: 0L
          pDate in 1L until todayStartMillis
        }
        DueFilter.OVER_500 -> party.balance > 500.0
      }
    }
  }

  val selectedParties = remember(filteredCustomers, selectedIds.size, selectedIds.toList()) {
    filteredCustomers.filter { selectedIds.contains(it.id) }
  }
  val selectedTotal = remember(selectedParties) { selectedParties.sumOf { it.balance } }
  val allVisibleSelected = filteredCustomers.isNotEmpty() && selectedParties.size == filteredCustomers.size

  val previewText = remember(activeTemplate, shopName, isBn) {
    when (activeTemplate) {
      MessageTemplateTab.POLITE -> if (isBn) {
        "\"{নাম}, আপনার বর্তমান বাকি {বাকি}। সুবিধামতো পরিশোধ করবেন। ধন্যবাদ — $shopName\""
      } else {
        "\"{name}, your current due is {due}. Please pay at your convenience. Thanks — $shopName\""
      }

      MessageTemplateTab.URGENT -> if (isBn) {
        "\"{নাম}, আপনার {বাকি} বাকি জরুরি ভিত্তিতে পরিশোধ করা প্রয়োজন।...\""
      } else {
        "\"{name}, your due of {due} requires urgent payment....\""
      }

      MessageTemplateTab.PROMISE -> if (isBn) {
        "\"{নাম}, আপনি {তারিখ} তারিখে পরিশোধের কথা বলেছিলেন। আপনার বর্তমান বাকি {বাকি}।...\""
      } else {
        "\"{name}, you promised to pay on {date}. Your current due is {due}....\""
      }

      MessageTemplateTab.CUSTOM -> if (isBn) {
        "একবার লিখুন, সবার কাছে যাবে। {নাম}, {বাকি}, {বিকাশ} জায়গায় প্রতিজনের তথ্য বসবে।"
      } else {
        "Write once for everyone. {name}, {due}, {bkash} will be filled automatically."
      }
    }
  }

  Scaffold(
    containerColor = SurfaceWhite,
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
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
            .testTag("collection_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (isBn) "ফিরে যান" else "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (isBn) "আদায় বার্তা পাঠান" else "Send collection message",
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { showInfoDialog = true }
            .testTag("collection_bell_button"),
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
              contentDescription = if (isBn) "তথ্য" else "Info",
              tint = EmeraldPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Filter Chips (2-row wrap matching screenshots)
        item {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val filters = listOf(
              DueFilter.ALL to (if (isBn) "সব বাকিদার" else "All due"),
              DueFilter.OVER_30_DAYS to (if (isBn) "৩০+ দিনের বাকি" else "30+ days due"),
              DueFilter.PROMISE_OVERDUE to (if (isBn) "প্রতিশ্রুতির দিন পার" else "Promise overdue"),
              DueFilter.OVER_500 to (if (isBn) "৫০০ টাকার বেশি" else "Over ৳500"),
            )
            filters.forEach { (filter, label) ->
              val selected = selectedFilter == filter
              Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) EmeraldPrimary else SurfaceWhite,
                border = if (selected) null else BorderStroke(1.dp, OutlineLight),
                modifier = Modifier
                  .height(48.dp)
                  .clip(RoundedCornerShape(50))
                  .clickable { selectedFilter = filter },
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
          }
        }

        // Section Label: কোন মেসেজ যাবে
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = if (isBn) "কোন মেসেজ যাবে" else "Which message to send",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              ),
              color = InkDark,
              modifier = Modifier.padding(top = 2.dp),
            )
            TemplateSegmentedBar(
              selected = activeTemplate,
              isBn = isBn,
              onSelect = onTemplateChange,
            )
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = TemplateSoftMint,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = previewText,
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontSize = 14.5.sp,
                  lineHeight = 22.sp,
                ),
                color = InkDark,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              )
            }
          }
        }

        // Selection Summary Card
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable(enabled = filteredCustomers.isNotEmpty()) {
                    if (allVisibleSelected) {
                      selectedIds.removeAll(filteredCustomers.map { it.id }.toSet())
                    } else {
                      filteredCustomers.forEach { if (!selectedIds.contains(it.id)) selectedIds.add(it.id) }
                    }
                  }
                  .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                SelectionCheckbox(checked = allVisibleSelected)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = if (isBn) {
                      "${formatNumberFor(selectedParties.size, language)} জন বাছাই"
                    } else {
                      "${selectedParties.size} selected"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 16.5.sp,
                    ),
                    color = InkDark,
                  )
                  Text(
                    text = if (isBn) {
                      "মোট বাকি ${formatTaka(selectedTotal, language)}"
                    } else {
                      "Total due ${formatTaka(selectedTotal, language)}"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                    color = InkSecondary,
                  )
                }
              }

              // Primary button: পাঠানো শুরু করুন (১)
              val hasSelected = selectedParties.isNotEmpty()
              Button(
                onClick = { onStartSending(selectedParties) },
                enabled = hasSelected,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = EmeraldPrimary,
                  contentColor = SurfaceWhite,
                  disabledContainerColor = MutedActionEmerald,
                  disabledContentColor = SurfaceWhite.copy(alpha = 0.9f),
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("collection_start_sending"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.ChatBubbleOutline,
                  contentDescription = null,
                  modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isBn) {
                    "পাঠানো শুরু করুন (${formatNumberFor(selectedParties.size, language)})"
                  } else {
                    "Start sending (${selectedParties.size})"
                  },
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                  ),
                )
              }

              // Secondary button when >= 1 selected: এক চাপে ১ জনকে SMS
              if (hasSelected) {
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = SoftBlueTint,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                      val withPhone = selectedParties.filter { it.mobile.isNotBlank() }
                      if (withPhone.isEmpty()) {
                        scope.launch {
                          snackbarHostState.showSnackbar(
                            if (isBn) "নির্বাচিত ক্রেতার মোবাইল নাম্বার নেই।" else "Selected customers have no mobile number.",
                          )
                        }
                      } else {
                        onBulkSms(withPhone)
                      }
                    }
                    .testTag("collection_bulk_sms"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.ChatBubbleOutline,
                      contentDescription = null,
                      tint = EmeraldPrimary,
                      modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = if (isBn) {
                        "এক চাপে ${formatNumberFor(selectedParties.size, language)} জনকে SMS"
                      } else {
                        "Send SMS to ${selectedParties.size} at once"
                      },
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                      ),
                      color = EmeraldPrimary,
                    )
                  }
                }
                Text(
                  text = if (isBn) {
                    "ফোনের SMS অ্যাপে সবার নাম্বারসহ মেসেজ তৈরি হবে"
                  } else {
                    "Opens your phone's SMS app with prefilled message"
                  },
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                  color = InkSecondary,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }

        // Filtered Customers List
        if (filteredCustomers.isEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = if (isBn) "এই ফিল্টারে কোনো বাকিদার নেই" else "No due customers in this filter",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
              )
            }
          }
        } else {
          items(filteredCustomers, key = { it.id }) { party ->
            val checked = selectedIds.contains(party.id)
            val sentMillis = sentLog[party.id]
            val photoPath = remember(party.id) { PartyPhotoStore.getPhotoPath(context, party.id) }

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, MockupBezel),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                  if (checked) selectedIds.remove(party.id) else selectedIds.add(party.id)
                },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                SelectionCheckbox(checked = checked)
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                  modifier = Modifier
                    .size(44.dp)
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
                      style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                      ),
                      color = InkDark,
                    )
                  }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = party.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 16.sp,
                    ),
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (sentMillis != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = DueRedContainer,
                    ) {
                      Text(
                        text = CollectionMessageLog.formatSentAgo(sentMillis, language),
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.Bold,
                          fontSize = 11.5.sp,
                        ),
                        color = DueRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = formatTaka(party.balance, language),
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                  ),
                  color = DueRed,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showInfoDialog) {
    AlertDialog(
      onDismissRequest = { showInfoDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = if (isBn) "আদায় বার্তা নির্দেশিকা" else "Collection message guide",
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
      },
      text = {
        Text(
          text = if (isBn) {
            "তালিকা থেকে এক বা একাধিক বাকিদার বাছাই করুন, পছন্দের মেসেজ ধরন বেছে নিন এবং WhatsApp, imo বা ফোনের SMS অ্যাপ দিয়ে সহজেই তাগাদা পাঠান।"
          } else {
            "Select one or more due customers, pick a message style, and send reminders easily via WhatsApp, imo, or phone SMS."
          },
          color = InkSecondary,
        )
      },
      confirmButton = {
        TextButton(onClick = { showInfoDialog = false }) {
          Text(if (isBn) "ঠিক আছে" else "OK", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

@Composable
private fun CollectionSendingScreen(
  language: AppLanguage,
  shopName: String,
  queue: List<LedgerParty>,
  initialTemplate: MessageTemplateTab,
  customTemplate: String,
  onCustomTemplateChange: (String) -> Unit,
  resolveMessage: (LedgerParty, MessageTemplateTab, String) -> String,
  onMarkSent: (String) -> Unit,
  onStop: () -> Unit,
) {
  BackHandler(onBack = onStop)
  val context = LocalContext.current
  val isBn = language == AppLanguage.BANGLA

  var currentIndex by remember { mutableIntStateOf(0) }
  var activeTemplate by remember { mutableStateOf(initialTemplate) }
  var activeChannel by remember { mutableStateOf(SendChannel.WHATSAPP) }
  var editingMessage by remember { mutableStateOf(false) }
  var editedText by remember { mutableStateOf("") }

  val total = queue.size
  val done = currentIndex.coerceAtMost(total)
  val remaining = (total - done).coerceAtLeast(0)
  val currentParty = queue.getOrNull(currentIndex)

  if (currentParty == null) {
    onStop()
    return
  }

  val photoPath = remember(currentParty.id) { PartyPhotoStore.getPhotoPath(context, currentParty.id) }
  val resolvedForCurrent = remember(currentParty.id, activeTemplate, customTemplate) {
    resolveMessage(currentParty, activeTemplate, customTemplate)
  }
  val finalMessage = when {
    activeTemplate == MessageTemplateTab.CUSTOM -> resolvedForCurrent
    editingMessage -> editedText
    else -> resolvedForCurrent
  }

  fun advance() {
    editingMessage = false
    if (currentIndex + 1 >= total) {
      onStop()
    } else {
      currentIndex += 1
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
        onClick = onStop,
        modifier = Modifier
          .size(48.dp)
          .testTag("collection_sending_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = if (isBn) "ফিরে যান" else "Back",
          tint = InkDark,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (isBn) "আদায় বার্তা পাঠানো চলছে" else "Sending collection messages",
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
        modifier = Modifier.weight(1f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape),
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
            imageVector = Icons.Outlined.NotificationsNone,
            contentDescription = null,
            tint = InkDark,
            modifier = Modifier.size(21.dp),
          )
        }
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Progress counter & bar
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isBn) {
              "${formatNumberFor(done, language)} / ${formatNumberFor(total, language)} হয়ে গেছে"
            } else {
              "$done / $total done"
            },
            style = MaterialTheme.typography.titleSmall.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
            ),
            color = InkDark,
          )
          Text(
            text = if (isBn) {
              "বাকি ${formatNumberFor(remaining, language)} জন"
            } else {
              "$remaining left"
            },
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
            color = InkSecondary,
          )
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50))
            .background(SoftBlueTint),
        ) {
          val fraction = if (total > 0) done.toFloat() / total.toFloat() else 0f
          if (fraction > 0f) {
            Box(
              modifier = Modifier
                .fillMaxWidth(fraction)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(EmeraldPrimary),
            )
          }
        }
      }

      // Active Customer Card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Header: avatar + name + phone + due amount
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SoftBlueTint)
                .border(1.dp, OutlineLight, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              if (photoPath != null) {
                AsyncImage(
                  model = File(photoPath),
                  contentDescription = currentParty.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                Text(
                  text = currentParty.name.trim().take(1).uppercase().ifBlank { "?" },
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                  ),
                  color = InkDark,
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentParty.name,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 17.sp,
                ),
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (currentParty.mobile.isNotBlank()) {
                Text(
                  text = currentParty.mobile,
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                  color = InkSecondary,
                )
              }
            }
            Text(
              text = formatTaka(currentParty.balance, language),
              style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
              ),
              color = DueRed,
            )
          }

          // Template tabs
          TemplateSegmentedBar(
            selected = activeTemplate,
            isBn = isBn,
            onSelect = { tab ->
              activeTemplate = tab
              editingMessage = false
            },
          )

          // Message Editor / Preview Box
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = TemplateSoftMint,
            modifier = Modifier.fillMaxWidth(),
          ) {
            if (activeTemplate == MessageTemplateTab.CUSTOM) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Top,
              ) {
                BasicTextField(
                  value = customTemplate,
                  onValueChange = onCustomTemplateChange,
                  textStyle = TextStyle(
                    color = InkDark,
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                  ),
                  cursorBrush = SolidColor(EmeraldPrimary),
                  modifier = Modifier
                    .weight(1f)
                    .height(82.dp),
                )
                Icon(
                  imageVector = Icons.Outlined.Edit,
                  contentDescription = null,
                  tint = EmeraldPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
            } else if (editingMessage) {
              BasicTextField(
                value = editedText,
                onValueChange = { editedText = it },
                textStyle = TextStyle(
                  color = InkDark,
                  fontSize = 15.5.sp,
                  lineHeight = 23.sp,
                ),
                cursorBrush = SolidColor(EmeraldPrimary),
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp)
                  .height(92.dp),
              )
            } else {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Text(
                  text = resolvedForCurrent,
                  style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 23.sp,
                  ),
                  color = InkDark,
                  modifier = Modifier.weight(1f),
                )
                IconButton(
                  onClick = {
                    editedText = resolvedForCurrent
                    editingMessage = true
                  },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = if (isBn) "সম্পাদনা" else "Edit",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }

          // Variable chips when custom template active (matching image_98f37755.png)
          if (activeTemplate == MessageTemplateTab.CUSTOM) {
            val vars = if (isBn) {
              listOf("+ নাম" to "{নাম}", "+ বাকি" to "{বাকি}", "+ বিকাশ নম্বর" to "{বিকাশ}", "+ দোকান" to "{দোকান}")
            } else {
              listOf("+ Name" to "{name}", "+ Due" to "{due}", "+ bKash" to "{bkash}", "+ Shop" to "{shop}")
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              vars.forEach { (label, token) ->
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MintContainer,
                  modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                      val spacer = if (customTemplate.isEmpty() || customTemplate.endsWith(" ")) "" else " "
                      onCustomTemplateChange(customTemplate + spacer + token)
                    },
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                      ),
                      color = EmeraldPrimary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
            Text(
              text = (if (isBn) "যাবে: " else "Preview: ") + resolvedForCurrent,
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
              color = InkSecondary,
            )
          }

          // Channel Switcher (WhatsApp | imo | SMS)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MockupPill,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            ) {
              ChannelTab(
                label = "WhatsApp",
                selected = activeChannel == SendChannel.WHATSAPP,
                onClick = { activeChannel = SendChannel.WHATSAPP },
                modifier = Modifier.weight(1f),
              )
              ChannelTab(
                label = "imo",
                selected = activeChannel == SendChannel.IMO,
                onClick = { activeChannel = SendChannel.IMO },
                modifier = Modifier.weight(1f),
              )
              ChannelTab(
                label = "SMS",
                selected = activeChannel == SendChannel.SMS,
                onClick = { activeChannel = SendChannel.SMS },
                modifier = Modifier.weight(1f),
              )
            }
          }

          // SMS channel note (honest phone SMS mode — matching image_c020c849.png style)
          if (activeChannel == SendChannel.SMS) {
            Surface(
              shape = RoundedCornerShape(50),
              color = TemplateSoftMint,
              border = BorderStroke(1.2.dp, EmeraldPrimary),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (isBn) "ফোনের SMS অ্যাপ দিয়ে পাঠানো হবে" else "Sent using your phone's SMS app",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                  ),
                  color = EmeraldPrimary,
                )
              }
            }
          }

          // Action Row: Send | বাদ দিন
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            val sendBtnText = when (activeChannel) {
              SendChannel.WHATSAPP -> if (isBn) "WhatsApp-এ পাঠান" else "Send on WhatsApp"
              SendChannel.IMO -> if (isBn) "imo-এ পাঠান" else "Send on imo"
              SendChannel.SMS -> if (isBn) "SMS-এ পাঠান" else "Send via SMS"
            }
            Button(
              onClick = {
                when (activeChannel) {
                  SendChannel.WHATSAPP -> launchWhatsApp(context, currentParty.mobile, finalMessage)
                  SendChannel.IMO -> launchImo(context, finalMessage)
                  SendChannel.SMS -> launchSmsComposer(context, currentParty.mobile, finalMessage)
                }
                onMarkSent(currentParty.id)
                advance()
              },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = SurfaceWhite,
              ),
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
              contentPadding = PaddingValues(horizontal = 12.dp),
              modifier = Modifier
                .weight(1.35f)
                .height(52.dp)
                .testTag("collection_send_channel_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = sendBtnText,
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = SoftBlueTint,
              modifier = Modifier
                .weight(0.85f)
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { advance() }
                .testTag("collection_skip_button"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = if (isBn) "বাদ দিন" else "Skip",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                  ),
                  color = EmeraldPrimary,
                )
              }
            }
          }
        }
      }

      // Stop button: এখানেই থামুন
      OutlinedButton(
        onClick = onStop,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, DueRed),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DueRed),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("collection_stop_button"),
      ) {
        Text(
          text = if (isBn) "এখানেই থামুন" else "Stop here",
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
          ),
          color = DueRed,
        )
      }
    }
  }
}

@Composable
private fun TemplateSegmentedBar(
  selected: MessageTemplateTab,
  isBn: Boolean,
  onSelect: (MessageTemplateTab) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MockupPill,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
    ) {
      val tabs = listOf(
        MessageTemplateTab.POLITE to (if (isBn) "ভদ্র" else "Polite"),
        MessageTemplateTab.URGENT to (if (isBn) "জরুরি" else "Urgent"),
        MessageTemplateTab.PROMISE to (if (isBn) "প্রতিশ্রুতি" else "Promise"),
        MessageTemplateTab.CUSTOM to (if (isBn) "নিজে লিখুন" else "Custom"),
      )
      tabs.forEach { (tab, label) ->
        val isSel = selected == tab
        Box(
          modifier = Modifier
            .weight(if (tab == MessageTemplateTab.CUSTOM) 1.25f else 1f)
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (isSel) MintContainer else Color.Transparent)
            .clickable { onSelect(tab) },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 14.sp,
            ),
            color = if (isSel) EmeraldPrimary else InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun ChannelTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(11.dp))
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
    )
  }
}

@Composable
private fun SelectionCheckbox(checked: Boolean) {
  Box(
    modifier = Modifier
      .size(26.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(if (checked) EmeraldPrimary else SurfaceWhite)
      .border(
        width = 1.6.dp,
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

private fun normalizeBdPhoneForWhatsApp(raw: String): String {
  val digits = raw.filter { it.isDigit() }
  return when {
    digits.startsWith("880") -> digits
    digits.startsWith("01") -> "88$digits"
    else -> digits
  }
}

private fun launchWhatsApp(context: Context, phone: String, message: String) {
  val encoded = URLEncoder.encode(message, "UTF-8")
  val waPhone = normalizeBdPhoneForWhatsApp(phone)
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
    launchShareChooser(context, message)
  }
}

private fun launchImo(context: Context, message: String) {
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, message)
    setPackage("com.imo.android.imoim")
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    launchShareChooser(context, message)
  }
}

private fun launchSmsComposer(context: Context, phones: String, message: String) {
  val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phones")).apply {
    putExtra("sms_body", message)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  try {
    context.startActivity(intent)
  } catch (_: Exception) {
    launchShareChooser(context, message)
  }
}

private fun launchShareChooser(context: Context, message: String) {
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
