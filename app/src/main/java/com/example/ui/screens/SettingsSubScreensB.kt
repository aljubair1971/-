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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.SettingsStore
import com.example.data.SmsAfterEntryMode
import com.example.data.formatNumberFor
import com.example.data.formatTaka
import com.example.ui.components.FeedbackTone
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite

// 1. অনাদায়ী বাকি (image_5ab1c93e.png)
@Composable
fun BadDebtListScreen(
  parties: List<LedgerParty>,
  language: AppLanguage,
  onBack: () -> Unit,
  onPickBadDebtors: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val feedback = LocalSuccessFeedback.current
  val rev by SettingsStore.revision.collectAsState()
  val badRecords = remember(rev) { SettingsStore.getBadDebts(context) }
  val badItems = remember(badRecords, parties) {
    val map = parties.associateBy { it.id }
    badRecords.mapNotNull { rec -> map[rec.partyId]?.let { it to rec } }
  }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "অনাদায়ী বাকি" else "Bad debts", onBack = onBack)

    if (badItems.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.TopCenter,
      ) {
        Text(
          text = if (isBn) "কোনো অনাদায়ী ক্রেতা নেই" else "No bad-debt customers",
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
          color = InkSecondary,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(badItems, key = { it.first.id }) { (party, rec) ->
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TxInitialAvatar(partyId = party.id, partyName = party.name, size = 42.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(party.name, fontWeight = FontWeight.Bold, color = InkDark, fontSize = 15.sp)
                val sub = if (rec.reason.isNotBlank()) rec.reason else (if (isBn) "অনাদায়ী" else "Bad debt")
                Text(sub, color = InkSecondary, fontSize = 12.sp)
              }
              Text(formatTaka(party.balance, language), fontWeight = FontWeight.Bold, color = DueRed, fontSize = 15.sp)
              IconButton(
                onClick = {
                  SettingsStore.restoreBadDebt(context, party.id)
                  feedback.show(if (isBn) "ফিরিয়ে আনা হয়েছে" else "Restored", durationMillis = 560L)
                },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = EmeraldPrimary)
              }
            }
          }
        }
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      Button(
        onClick = onPickBadDebtors,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = SurfaceWhite),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isBn) "অনাদায়ী ক্রেতা যোগ করুন" else "Add bad-debt customer",
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp,
        )
      }
    }
  }
}

// 2. পুরোনো বাকিদার বাছুন (image_2988171f.png & image_c9dea9a6.png)
private enum class DebtorAgeFilter { OVER_6M, OVER_1Y, ALL }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PickBadDebtorsScreen(
  parties: List<LedgerParty>,
  language: AppLanguage,
  onBack: () -> Unit,
  onMarked: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val rev by SettingsStore.revision.collectAsState()
  val existingBadIds = remember(rev) { SettingsStore.getBadDebts(context).map { it.partyId }.toSet() }

  var search by remember { mutableStateOf("") }
  var ageFilter by remember { mutableStateOf(DebtorAgeFilter.ALL) }
  val selectedIds = remember { mutableStateListOf<String>() }
  var showConfirm by remember { mutableStateOf(false) }
  var selectedReason by remember { mutableStateOf("") }

  val nowMs = remember { System.currentTimeMillis() }
  val sixMonthsMs = 180L * 86_400_000L
  val oneYearMs = 365L * 86_400_000L

  val eligibleDebtors = remember(parties, existingBadIds, search, ageFilter) {
    val q = search.trim().lowercase()
    parties.filter { p ->
      p.partyType == PartyType.CUSTOMER.name &&
        p.balance > 0.0 &&
        p.id !in existingBadIds &&
        (q.isEmpty() || p.name.lowercase().contains(q) || p.mobile.lowercase().contains(q)) &&
        when (ageFilter) {
          DebtorAgeFilter.ALL -> true
          DebtorAgeFilter.OVER_6M -> {
            val ms = p.updatedAt?.toDate()?.time ?: nowMs
            nowMs - ms >= sixMonthsMs
          }
          DebtorAgeFilter.OVER_1Y -> {
            val ms = p.updatedAt?.toDate()?.time ?: nowMs
            nowMs - ms >= oneYearMs
          }
        }
    }
  }

  val selectedParties = eligibleDebtors.filter { it.id in selectedIds }
  val selectedTotal = selectedParties.sumOf { it.balance }
  val reasons = if (isBn) listOf("এলাকা ছেড়েছেন", "মারা গেছেন", "যোগাযোগ নেই", "অন্যান্য")
  else listOf("Left area", "Passed away", "No contact", "Other")

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "পুরোনো বাকিদার বাছুন" else "Pick old debtors", onBack = onBack)

    OutlinedTextField(
      value = search,
      onValueChange = { search = it },
      leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = InkSecondary) },
      placeholder = { Text(if (isBn) "নাম বা মোবাইল দিয়ে খুঁজুন" else "Search by name or phone", color = InkSecondary) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = MockupBezel,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SettingsFilterPill(
        label = if (isBn) "৬ মাসের বেশি" else "6+ months",
        selected = ageFilter == DebtorAgeFilter.OVER_6M,
        onClick = { ageFilter = DebtorAgeFilter.OVER_6M },
      )
      SettingsFilterPill(
        label = if (isBn) "১ বছরের বেশি" else "1+ year",
        selected = ageFilter == DebtorAgeFilter.OVER_1Y,
        onClick = { ageFilter = DebtorAgeFilter.OVER_1Y },
      )
      SettingsFilterPill(
        label = if (isBn) "সব বাকিদার" else "All debtors",
        selected = ageFilter == DebtorAgeFilter.ALL,
        onClick = { ageFilter = DebtorAgeFilter.ALL },
      )
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(eligibleDebtors, key = { it.id }) { party ->
        val checked = party.id in selectedIds
        val updatedMs = party.updatedAt?.toDate()?.time ?: nowMs
        val ageMonths = ((nowMs - updatedMs).coerceAtLeast(0L) / (30L * 86_400_000L)).toInt()
        val ageLabel = if (ageMonths <= 0) {
          if (isBn) "১ মাসের কম" else "Less than 1 month"
        } else {
          if (isBn) "${formatNumberFor(ageMonths, language)} মাস" else "$ageMonths months"
        }
        Surface(
          onClick = { if (checked) selectedIds.remove(party.id) else selectedIds.add(party.id) },
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, if (checked) EmeraldPrimary else MockupBezel),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) EmeraldPrimary else SurfaceWhite)
                .border(1.5.dp, if (checked) EmeraldPrimary else MockupBezel, RoundedCornerShape(7.dp)),
              contentAlignment = Alignment.Center,
            ) {
              if (checked) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            TxInitialAvatar(partyId = party.id, partyName = party.name, size = 40.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(party.name, fontWeight = FontWeight.Bold, color = InkDark, fontSize = 15.sp)
              Text(ageLabel, color = InkSecondary, fontSize = 12.sp)
            }
            Text(formatTaka(party.balance, language), fontWeight = FontWeight.Bold, color = DueRed, fontSize = 15.sp)
          }
        }
      }
    }

    HorizontalDivider(color = MockupBezel)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = if (isBn) "${formatNumberFor(selectedIds.size, language)} জন" else "${selectedIds.size} selected",
          fontWeight = FontWeight.Bold,
          color = InkDark,
          fontSize = 14.sp,
        )
        Text(
          text = formatTaka(selectedTotal, language),
          fontWeight = FontWeight.Bold,
          color = DueRed,
          fontSize = 15.sp,
        )
      }
      Button(
        onClick = { showConfirm = true },
        enabled = selectedIds.isNotEmpty(),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = EmeraldPrimary,
          contentColor = SurfaceWhite,
          disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
          disabledContentColor = SurfaceWhite,
        ),
        modifier = Modifier.height(48.dp),
      ) {
        Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (isBn) "অনাদায়ীতে রাখুন" else "Mark bad debt", fontWeight = FontWeight.Bold)
      }
    }
  }

  if (showConfirm) {
    val nameTitle = if (selectedParties.size == 1) selectedParties.first().name
    else if (isBn) "${formatNumberFor(selectedParties.size, language)} জনকে" else "${selectedParties.size} customers"

    AlertDialog(
      onDismissRequest = { showConfirm = false },
      containerColor = SurfaceWhite,
      shape = RoundedCornerShape(22.dp),
      title = {
        Text(
          text = if (isBn) "$nameTitle-কে অনাদায়ীতে রাখবেন?" else "Mark $nameTitle as bad debt?",
          fontWeight = FontWeight.Bold,
          color = InkDark,
          fontSize = 19.sp,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = if (isBn) "অনাদায়ী মানে যে বাকি আর পাওয়ার আশা নেই।" else "Bad debt means due unlikely to be recovered.",
            color = InkSecondary,
            fontSize = 13.sp,
          )
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
              val bullets = if (isBn) listOf(
                "মোট পাওনা থেকে ${formatTaka(selectedTotal, language)} বাদ যাবে",
                "হিসাব মুছবে না, সব এন্ট্রি থাকবে",
                "অটো SMS ও আদায় বার্তার তালিকায় থাকবেন না",
                "যেকোনো সময় ফিরিয়ে আনতে পারবেন",
              ) else listOf(
                "${formatTaka(selectedTotal, language)} excluded from total due",
                "Entries remain preserved",
                "Hidden from reminder lists",
                "Can restore anytime",
              )
              bullets.forEachIndexed { idx, line ->
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier = Modifier
                      .size(22.dp)
                      .clip(CircleShape)
                      .background(MintContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(14.dp))
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(line, color = InkDark, fontSize = 13.sp)
                }
                if (idx < bullets.lastIndex) HorizontalDivider(color = MockupBezel.copy(alpha = 0.5f))
              }
            }
          }
          Text(
            text = if (isBn) "কারণ (না দিলেও চলবে)" else "Reason (optional)",
            fontWeight = FontWeight.Bold,
            color = InkDark,
            fontSize = 13.sp,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reasons.forEach { r ->
              val active = selectedReason == r
              Surface(
                onClick = { selectedReason = if (active) "" else r },
                shape = RoundedCornerShape(50),
                color = if (active) EmeraldPrimary else SurfaceWhite,
                border = if (active) null else BorderStroke(1.dp, MockupBezel),
                modifier = Modifier.height(40.dp),
              ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                  Text(r, color = if (active) SurfaceWhite else InkDark, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showConfirm = false },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MockupBezel),
          modifier = Modifier.height(46.dp),
        ) {
          Text(if (isBn) "বাতিল" else "Cancel", color = InkDark, fontWeight = FontWeight.Bold)
        }
      },
      confirmButton = {
        Button(
          onClick = {
            SettingsStore.markBadDebts(context, selectedIds.toSet(), selectedReason)
            showConfirm = false
            onMarked()
          },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
          modifier = Modifier.height(46.dp),
        ) {
          Text(if (isBn) "ঠিক আছে" else "Confirm", fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

// 3. SMS Settings Screen (image_0c969b11.png)
private data class SmsPack(val count: Int, val price: Int, val perSmsPaisaBn: String, val perSmsEn: String)

@Composable
fun SmsSettingsScreen(
  shopName: String,
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val feedback = LocalSuccessFeedback.current
  val rev by SettingsStore.revision.collectAsState()

  val balance = remember(rev) { SettingsStore.getSmsBalance(context) }
  val afterMode = remember(rev) { SettingsStore.getSmsAfterMode(context) }
  val promiseAuto = remember(rev) { SettingsStore.isSmsPromiseAutoEnabled(context) }
  val selectedPack = remember(rev) { SettingsStore.getSelectedSmsPack(context) }

  val packs = remember {
    listOf(
      SmsPack(50, 39, "প্রতিটা ৭৮ পয়সা", "৳0.78 per SMS"),
      SmsPack(100, 69, "প্রতিটা ৬৯ পয়সা", "৳0.69 per SMS"),
      SmsPack(250, 149, "প্রতিটা ৬০ পয়সা", "৳0.60 per SMS"),
      SmsPack(500, 279, "প্রতিটা ৫৬ পয়সা", "৳0.56 per SMS"),
      SmsPack(1000, 499, "প্রতিটা ৫০ পয়সা", "৳0.50 per SMS"),
    )
  }
  val activePackObj = packs.firstOrNull { it.count == selectedPack } ?: packs[1]

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = "SMS", onBack = onBack)

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Emerald balance hero card
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldPrimary,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(if (isBn) "ব্যালান্স" else "Balance", color = SurfaceWhite.copy(alpha = 0.85f), fontSize = 12.5.sp)
            Surface(shape = RoundedCornerShape(50), color = SurfaceWhite) {
              Text(
                text = if (isBn) "+ SMS কিনুন" else "+ Buy SMS",
                color = EmeraldPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "${formatNumberFor(balance, language)} SMS",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp),
            color = SurfaceWhite,
          )
          Text(
            text = if (isBn) "শেষ ৩০ দিনে অটো SMS গেছে ০টা" else "0 auto SMS sent in last 30 days",
            color = SurfaceWhite.copy(alpha = 0.85f),
            fontSize = 12.sp,
          )
        }
      }

      // History row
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
              .size(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MintContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Outlined.History, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(if (isBn) "পাঠানোর ইতিহাস" else "Delivery history", fontWeight = FontWeight.Bold, color = InkDark, fontSize = 14.5.sp)
            Text(if (isBn) "কাকে কখন SMS গেছে · শেষ ৯০ দিন" else "Last 90 days", color = InkSecondary, fontSize = 12.sp)
          }
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = InkSecondary)
        }
      }

      Text(
        text = if (isBn) "এন্ট্রির পর ক্রেতাকে মেসেজ" else "Message customer after entry",
        fontWeight = FontWeight.Bold,
        color = InkDark,
        fontSize = 14.sp,
      )
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          SmsAfterEntryMode.entries.forEachIndexed { idx, mode ->
            val icon: ImageVector = when (mode) {
              SmsAfterEntryMode.SHOW_SHEET -> Icons.Outlined.ChatBubbleOutline
              SmsAfterEntryMode.AUTO_SMS -> Icons.Outlined.Bolt
              SmsAfterEntryMode.NONE -> Icons.Outlined.RemoveCircleOutline
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { SettingsStore.setSmsAfterMode(context, mode) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MintContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(19.dp))
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(if (isBn) mode.titleBn else mode.titleEn, fontWeight = FontWeight.Bold, color = InkDark, fontSize = 14.5.sp)
                Text(if (isBn) mode.subtitleBn else mode.subtitleEn, color = InkSecondary, fontSize = 12.sp)
              }
              RadioButton(
                selected = afterMode == mode,
                onClick = { SettingsStore.setSmsAfterMode(context, mode) },
                colors = RadioButtonDefaults.colors(selectedColor = EmeraldPrimary),
              )
            }
            if (idx < SmsAfterEntryMode.entries.lastIndex) HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          }
        }
      }

      Text(
        text = if (isBn) "প্রতিশ্রুতির দিনে" else "On promise date",
        fontWeight = FontWeight.Bold,
        color = InkDark,
        fontSize = 14.sp,
      )
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MintContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(19.dp))
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(if (isBn) "অটো SMS" else "Auto SMS", fontWeight = FontWeight.Bold, color = InkDark, fontSize = 14.5.sp)
            Text(if (isBn) "সেদিন সকাল ৯টায়, বাকি থাকলে" else "At 9:00 AM if due remains", color = InkSecondary, fontSize = 12.sp)
          }
          Switch(
            checked = promiseAuto,
            onCheckedChange = { SettingsStore.setSmsPromiseAutoEnabled(context, it) },
            colors = SwitchDefaults.colors(checkedThumbColor = SurfaceWhite, checkedTrackColor = EmeraldPrimary),
          )
        }
      }

      Text(
        text = if (isBn) "অটো SMS যেমন যায়" else "Sample auto SMS",
        fontWeight = FontWeight.Bold,
        color = InkDark,
        fontSize = 14.sp,
      )
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "[লেনদেন হিসাব] করিম - বাকি 500৳, মোট বাকি 1,440৳ - $shopName",
          color = InkDark,
          fontSize = 13.5.sp,
          modifier = Modifier.padding(14.dp),
        )
      }

      Text(
        text = if (isBn) "SMS কিনুন" else "SMS packs",
        fontWeight = FontWeight.Bold,
        color = InkDark,
        fontSize = 14.sp,
      )
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          packs.forEachIndexed { idx, p ->
            val selected = p.count == selectedPack
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) MintContainer.copy(alpha = 0.45f) else SurfaceWhite)
                .clickable { SettingsStore.setSelectedSmsPack(context, p.count) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MintContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("${formatNumberFor(p.count, language)} SMS", fontWeight = FontWeight.Bold, color = InkDark, fontSize = 14.5.sp)
                Text(if (isBn) p.perSmsPaisaBn else p.perSmsEn, color = InkSecondary, fontSize = 12.sp)
              }
              Text(formatTaka(p.price.toDouble(), language), fontWeight = FontWeight.Bold, color = InkDark, fontSize = 15.sp)
              RadioButton(
                selected = selected,
                onClick = { SettingsStore.setSelectedSmsPack(context, p.count) },
                colors = RadioButtonDefaults.colors(selectedColor = EmeraldPrimary),
              )
            }
            if (idx < packs.lastIndex) HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          }
        }
      }

      Button(
        onClick = {
          feedback.show(
            message = if (isBn) "অনলাইন পেমেন্ট চালু হলে কেনা যাবে" else "Online SMS purchase coming soon",
            tone = FeedbackTone.SUCCESS,
            durationMillis = 1100L,
          )
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = SurfaceWhite),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Icon(Icons.Outlined.CreditCard, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isBn) "${formatTaka(activePackObj.price.toDouble(), language)} দিয়ে কিনুন"
          else "Buy for ${formatTaka(activePackObj.price.toDouble(), language)}",
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp,
        )
      }
      Text(
        text = if (isBn) "বিকাশ · নগদ · কার্ড" else "bKash · Nagad · Card",
        color = InkSecondary,
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

// 4. রিমাইন্ডারের সময় Bottom Sheet (image_52eca3a3.png)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onSaved: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val current = remember { SettingsStore.getReminderTime(context) }

  var selectedHour by remember { mutableIntStateOf(current.hour12) }
  var selectedMin by remember { mutableIntStateOf(current.minute) }
  var isMorning by remember { mutableStateOf(current.isMorning) }

  val hours = remember { (1..12).toList() }
  val mins = remember { (0..55 step 5).toList() }
  val hourListState = rememberLazyListState(
    initialFirstVisibleItemIndex = hours.indexOf(selectedHour).coerceAtLeast(0),
  )
  val minListState = rememberLazyListState(
    initialFirstVisibleItemIndex = mins.indexOf(selectedMin).takeIf { it >= 0 }
      ?: mins.indices.minByOrNull { kotlin.math.abs(mins[it] - selectedMin) }
      ?: 0,
  )
  val preview = SettingsStore.ReminderTime(selectedHour, selectedMin, isMorning).formatted(language)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = SurfaceWhite,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (isBn) "রিমাইন্ডারের সময়" else "Reminder time",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.5.sp),
          color = InkDark,
        )
        Text(
          text = preview,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
          color = EmeraldPrimary,
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        Text(if (isBn) "ঘণ্টা" else "Hour", color = InkSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        Text(if (isBn) "মিনিট" else "Minute", color = InkSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        Text(if (isBn) "সময়" else "Period", color = InkSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
      }
      Spacer(modifier = Modifier.height(8.dp))

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(SoftBlueTint.copy(alpha = 0.45f)),
      ) {
        // Highlight bar in center
        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MintContainer),
        )
        Row(modifier = Modifier.fillMaxSize()) {
          LazyColumn(
            state = hourListState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 82.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            items(hours) { h ->
              val sel = h == selectedHour
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .clickable { selectedHour = h },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = formatNumberFor(h, language),
                  fontSize = if (sel) 19.sp else 15.5.sp,
                  fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                  color = if (sel) EmeraldPrimary else InkSecondary.copy(alpha = 0.7f),
                )
              }
            }
          }
          LazyColumn(
            state = minListState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 82.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            items(mins) { m ->
              val sel = m == selectedMin
              val mText = String.format(java.util.Locale.US, "%02d", m).let {
                if (isBn) buildString { it.forEach { c -> append('০' + (c - '0')) } } else it
              }
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .clickable { selectedMin = m },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = mText,
                  fontSize = if (sel) 19.sp else 15.5.sp,
                  fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                  color = if (sel) EmeraldPrimary else InkSecondary.copy(alpha = 0.7f),
                )
              }
            }
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(vertical = 82.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            listOf(true to (if (isBn) "সকাল" else "AM"), false to (if (isBn) "দুপুর-রাত" else "PM")).forEach { (am, label) ->
              val sel = isMorning == am
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .clickable { isMorning = am },
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  fontSize = if (sel) 16.sp else 13.5.sp,
                  fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                  color = if (sel) EmeraldPrimary else InkSecondary.copy(alpha = 0.7f),
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = {
          SettingsStore.setReminderTime(context, selectedHour, selectedMin, isMorning)
          onSaved()
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = SurfaceWhite),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Text(if (isBn) "ঠিক আছে" else "Save", fontWeight = FontWeight.Bold, fontSize = 16.sp)
      }
    }
  }
}

// 5. 4-digit Bengali Security PIN Pad Bottom Sheet (image_f50ee382.png)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityPinSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
  onCompleted: (String) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val alreadyHasPin = remember { SettingsStore.hasPin(context) }

  // Steps: "VERIFY_OFF" (if already has PIN), "NEW", "CONFIRM"
  var step by remember { mutableStateOf(if (alreadyHasPin) "VERIFY_OFF" else "NEW") }
  var firstPin by remember { mutableStateOf("") }
  var entered by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var errorCount by remember { mutableIntStateOf(0) }

  val title = when (step) {
    "VERIFY_OFF" -> if (isBn) "পিন বন্ধ করতে পিন দিন" else "Enter PIN to disable"
    "CONFIRM" -> if (isBn) "আবার একই পিন দিন" else "Confirm your PIN"
    else -> if (isBn) "নতুন পিন বানান" else "Create new PIN"
  }
  val subtitle = when (step) {
    "VERIFY_OFF" -> if (isBn) "বর্তমান ৪ সংখ্যার পিন দিন।" else "Enter your current 4-digit PIN."
    "CONFIRM" -> if (isBn) "নিশ্চিত করতে পিনটি পুনরায় লিখুন।" else "Re-enter the 4 digits to confirm."
    else -> if (isBn) "এন্ট্রি বাতিল বা সংশোধনের আগে এই পিন চাওয়া হবে। ৪টি সংখ্যা দিন।" else "This PIN protects deleting or editing entries."
  }

  fun onDigit(d: Char) {
    if (entered.length >= 4) return
    errorText = null
    val next = entered + d
    entered = next
    if (next.length == 4) {
      when (step) {
        "VERIFY_OFF" -> {
          if (SettingsStore.verifyPin(context, next)) {
            SettingsStore.clearPin(context)
            onCompleted(if (isBn) "পিন বন্ধ হয়েছে" else "PIN disabled")
          } else {
            errorText = if (isBn) "পিন মেলেনি, আবার চেষ্টা করুন" else "Wrong PIN, try again"
            errorCount++
            entered = ""
          }
        }
        "NEW" -> {
          firstPin = next
          entered = ""
          step = "CONFIRM"
        }
        "CONFIRM" -> {
          if (next == firstPin) {
            SettingsStore.setPin(context, next)
            onCompleted(if (isBn) "পিন চালু হয়েছে" else "PIN enabled")
          } else {
            errorText = if (isBn) "পিন মেলেনি, আবার নতুন পিন দিন" else "PIN did not match"
            errorCount++
            firstPin = ""
            entered = ""
            step = "NEW"
          }
        }
      }
    }
  }

  PinPadModalContent(
    title = title,
    subtitle = subtitle,
    enteredLength = entered.length,
    errorText = errorText,
    errorTrigger = errorCount,
    isBn = isBn,
    onDigit = ::onDigit,
    onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
    onDismiss = onDismiss,
  )
}

/**
 * Reusable 4-digit PIN verification modal enforced before editing, deleting,
 * or changing attachments on a transaction entry when a security PIN is set.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifySecurityPinSheet(
  language: AppLanguage,
  actionHint: String? = null,
  onDismiss: () -> Unit,
  onVerified: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  var entered by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var errorCount by remember { mutableIntStateOf(0) }

  fun onDigit(d: Char) {
    if (entered.length >= 4) return
    errorText = null
    val next = entered + d
    entered = next
    if (next.length == 4) {
      if (SettingsStore.verifyPin(context, next)) {
        onVerified()
      } else {
        errorText = if (isBn) "পিন মেলেনি, আবার চেষ্টা করুন" else "Wrong PIN, try again"
        errorCount++
        entered = ""
      }
    }
  }

  PinPadModalContent(
    title = if (isBn) "সুরক্ষা পিন দিন" else "Enter security PIN",
    subtitle = actionHint ?: if (isBn) {
      "এই পরিবর্তনের আগে আপনার ৪ সংখ্যার পিন দিন।"
    } else {
      "Enter your 4-digit PIN to continue."
    },
    enteredLength = entered.length,
    errorText = errorText,
    errorTrigger = errorCount,
    isBn = isBn,
    onDigit = ::onDigit,
    onBackspace = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
    onDismiss = onDismiss,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PinPadModalContent(
  title: String,
  subtitle: String,
  enteredLength: Int,
  errorText: String?,
  errorTrigger: Int,
  isBn: Boolean,
  onDigit: (Char) -> Unit,
  onBackspace: () -> Unit,
  onDismiss: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val shakeOffset = remember { Animatable(0f) }

  LaunchedEffect(errorTrigger) {
    if (errorTrigger > 0) {
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      val offsets = listOf(14f, -14f, 10f, -10f, 5f, -5f, 0f)
      offsets.forEach { target ->
        shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 36))
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = SurfaceWhite,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 26.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = InkSecondary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(16.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.graphicsLayer { translationX = shakeOffset.value },
      ) {
        repeat(4) { idx ->
          val filled = idx < enteredLength
          val dotScale by animateFloatAsState(
            targetValue = if (filled) 1.15f else 1.0f,
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
            label = "pin_dot_scale",
          )
          val dotColor by animateColorAsState(
            targetValue = when {
              errorText != null -> DueRed
              filled -> EmeraldPrimary
              else -> SurfaceWhite
            },
            animationSpec = tween(durationMillis = 150),
            label = "pin_dot_color",
          )
          val borderColor by animateColorAsState(
            targetValue = if (errorText != null) DueRed else EmeraldPrimary,
            animationSpec = tween(durationMillis = 150),
            label = "pin_dot_border",
          )
          Box(
            modifier = Modifier
              .size(16.dp)
              .scale(dotScale)
              .clip(CircleShape)
              .background(dotColor)
              .border(2.dp, borderColor, CircleShape),
          )
        }
      }

      if (errorText != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(errorText, color = DueRed, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
      }

      Spacer(modifier = Modifier.height(22.dp))

      val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
      )
      rows.forEach { rowDigits ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          rowDigits.forEach { digit ->
            PinKeyButton(
              label = if (isBn) ('০' + (digit - '0')).toString() else digit.toString(),
              onClick = { onDigit(digit) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Spacer(modifier = Modifier.weight(1f))
        PinKeyButton(
          label = if (isBn) "০" else "0",
          onClick = { onDigit('0') },
          modifier = Modifier.weight(1f),
        )
        Surface(
          onClick = onBackspace,
          shape = RoundedCornerShape(14.dp),
          color = SoftBlueTint,
          modifier = Modifier
            .weight(1f)
            .height(54.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Backspace,
              contentDescription = "Backspace",
              tint = InkDark,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = SoftBlueTint,
    modifier = modifier.height(54.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        color = InkDark,
      )
    }
  }
}
