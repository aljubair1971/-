package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestoreFromTrash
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.AppLanguage
import com.example.data.DailyReportStore
import com.example.data.LedgerParty
import com.example.data.LedgerTransaction
import com.example.data.PartyType
import com.example.data.PurchaseItem
import com.example.data.PurchaseList
import com.example.data.SettingsStore
import com.example.data.ShopTask
import com.example.data.StaffMemberRecord
import com.example.data.StockItem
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

// --- Shared sub-screen top bar ---
@Composable
internal fun SettingsSubTopBar(
  title: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
      Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = InkDark)
    }
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
      ),
      color = InkDark,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

// 1. দোকান (image_39c57ee7.png)
@Composable
fun ShopSwitchScreen(
  shopName: String,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  language: AppLanguage,
  onBack: () -> Unit,
  onEditCurrentShop: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val feedback = LocalSuccessFeedback.current
  val customerCount = remember(parties) { parties.count { it.partyType == PartyType.CUSTOMER.name } }
  val supplierCount = remember(parties) { parties.count { it.partyType == PartyType.SUPPLIER.name } }
  val initial = shopName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
  var showMultiShopInfo by remember { mutableStateOf(false) }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "দোকান" else "Shops", onBack = onBack)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        onClick = onEditCurrentShop,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.5.dp, EmeraldPrimary),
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
              .clip(CircleShape)
              .background(SoftBlueTint),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = initial,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
              color = InkDark,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = shopName,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
              color = InkDark,
            )
            val sub = if (isBn) {
              "ক্রেতা ${formatNumberFor(customerCount, language)} · সরবরাহকারী ${formatNumberFor(supplierCount, language)} · এন্ট্রি ${formatNumberFor(transactions.size, language)}"
            } else {
              "Customers $customerCount · Suppliers $supplierCount · Entries ${transactions.size}"
            }
            Text(text = sub, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp), color = InkSecondary)
          }
          Surface(shape = RoundedCornerShape(50), color = MintContainer) {
            Text(
              text = if (isBn) "বর্তমান" else "Current",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
              color = EmeraldPrimary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Text(
        text = if (isBn) "অন্য দোকানে চাপলে সেটি খুলবে। বর্তমান দোকানে চাপলে নাম বদলানো ও তথ্যের সেটিংস পাবেন।"
        else "Tap the current shop to rename or update shop details.",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = InkSecondary,
      )

      Button(
        onClick = { showMultiShopInfo = true },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE6EAF2), contentColor = InkSecondary),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isBn) "+ নতুন দোকান যোগ করুন" else "+ Add new shop",
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp,
        )
      }

      Text(
        text = if (isBn) "প্রতিটি দোকানের হিসাব আলাদা থাকে।" else "Each shop keeps its own separate ledger.",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = InkSecondary,
      )
    }
  }

  if (showMultiShopInfo) {
    AlertDialog(
      onDismissRequest = { showMultiShopInfo = false },
      containerColor = SurfaceWhite,
      title = {
        Text(if (isBn) "একাধিক দোকান" else "Multiple shops", fontWeight = FontWeight.Bold, color = InkDark)
      },
      text = {
        Text(
          text = if (isBn) "প্রতিটি দোকানের আলাদা হিসাব রাখতে অন্য একটি Google অ্যাকাউন্ট দিয়ে সাইন ইন করে নতুন দোকান তৈরি করতে পারেন।"
          else "To keep a separate ledger for another shop, sign in with another Google account.",
          color = InkSecondary,
        )
      },
      confirmButton = {
        TextButton(onClick = {
          showMultiShopInfo = false
          feedback.show(if (isBn) "বুঝেছি" else "Got it", durationMillis = 480L)
        }) {
          Text(if (isBn) "ঠিক আছে" else "OK", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

// 2. কর্মচারী (image_b06e98bf.png)
@Composable
fun StaffListScreen(
  language: AppLanguage,
  onBack: () -> Unit,
  onAddStaff: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val rev by SettingsStore.revision.collectAsState()
  val staffList = remember(rev) { SettingsStore.getStaffMembers(context) }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "কর্মচারী" else "Staff", onBack = onBack)

    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Button(
          onClick = onAddStaff,
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = SurfaceWhite),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("staff_add_button"),
        ) {
          Text(
            text = if (isBn) "+ কর্মচারী যোগ" else "+ Add staff",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
          )
        }
      }

      if (staffList.isEmpty()) {
        item {
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (isBn) "এখনও কোনো কর্মচারী নেই" else "No staff members yet",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
            color = InkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = if (isBn) "কর্মচারী নতুন এন্ট্রি যোগ করতে পারেন। এন্ট্রি বাতিল করতে হলে আপনার অনুমোদন লাগে (অনুমতি দিলে সরাসরিও পারেন)। অনুমতি বদলাতে বা বন্ধ করতে নামে চাপুন।"
            else "Staff can add entries. Deleting requires owner approval unless direct delete is enabled.",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = InkSecondary,
            modifier = Modifier.padding(horizontal = 2.dp),
          )
        }
      } else {
        items(staffList, key = { it.id }) { member ->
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
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = member.email,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                  color = InkDark,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                val info = buildList {
                  if (member.mobile.isNotBlank()) add(toBdDigits(member.mobile, language))
                  if (member.monthlySalary > 0.0) add("${if (isBn) "বেতন" else "Salary"} ${formatTaka(member.monthlySalary, language)}")
                  add(if (member.active) (if (isBn) "সক্রিয়" else "Active") else (if (isBn) "বন্ধ" else "Paused"))
                }.joinToString(" · ")
                Text(text = info, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = InkSecondary)
              }
              Switch(
                checked = member.active,
                onCheckedChange = { SettingsStore.toggleStaffActive(context, member.id) },
                colors = SwitchDefaults.colors(checkedThumbColor = SurfaceWhite, checkedTrackColor = EmeraldPrimary),
              )
              IconButton(
                onClick = { SettingsStore.removeStaffMember(context, member.id) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = DueRed, modifier = Modifier.size(20.dp))
              }
            }
          }
        }
      }
    }
  }
}

// 3. নতুন কর্মচারী (image_c07f024f.png)
@Composable
fun AddStaffScreen(
  language: AppLanguage,
  onBack: () -> Unit,
  onSaved: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current

  var email by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var salary by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  val offDays = remember { mutableStateListOf<String>() }

  var canEditCustomer by remember { mutableStateOf(false) }
  var canViewReports by remember { mutableStateOf(false) }
  var canDirectDelete by remember { mutableStateOf(false) }
  var canManageStock by remember { mutableStateOf(true) }
  var canManagePurchases by remember { mutableStateOf(true) }
  var canWriteDailyReport by remember { mutableStateOf(true) }
  var canSendReminder by remember { mutableStateOf(true) }

  val weekDays = if (isBn) listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
  else listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

  val canSubmit = email.trim().contains("@") && email.trim().contains(".")

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "নতুন কর্মচারী" else "New staff", onBack = onBack)

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column {
        Text(
          text = if (isBn) "কর্মচারীর Google ইমেইল" else "Staff Google email",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          placeholder = { Text("rahim@gmail.com", color = InkSecondary.copy(alpha = 0.65f)) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmeraldPrimary,
            unfocusedBorderColor = MockupBezel,
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = if (isBn) "কর্মচারী নিজের ফোনে অ্যাপ খুলে 'Google দিয়ে চালিয়ে যান' চাপবেন। আলাদা পাসওয়ার্ড লাগবে না।"
          else "Staff signs in with their Google account — no separate password needed.",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
          color = InkSecondary,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isBn) "মোবাইল (ঐচ্ছিক)" else "Mobile (optional)",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = InkDark,
          )
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = mobile,
            onValueChange = { mobile = it },
            placeholder = { Text("01XXXXXXXXX", color = InkSecondary.copy(alpha = 0.65f)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = EmeraldPrimary,
              unfocusedBorderColor = MockupBezel,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isBn) "মাসিক বেতন" else "Monthly salary",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = InkDark,
          )
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = salary,
            onValueChange = { salary = it.filter { c -> c.isDigit() || c in '০'..'৯' || c == '.' } },
            placeholder = { Text(if (isBn) "৳ ০" else "৳ 0", color = InkSecondary.copy(alpha = 0.65f)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = EmeraldPrimary,
              unfocusedBorderColor = MockupBezel,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      Column {
        Text(
          text = if (isBn) "ঠিকানা (ঐচ্ছিক)" else "Address (optional)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmeraldPrimary,
            unfocusedBorderColor = MockupBezel,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Column {
        Text(
          text = if (isBn) "সাপ্তাহিক ছুটি (ঐচ্ছিক)" else "Weekly off day (optional)",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          weekDays.forEach { d ->
            val selected = d in offDays
            Surface(
              onClick = { if (selected) offDays.remove(d) else offDays.add(d) },
              shape = RoundedCornerShape(50),
              color = if (selected) EmeraldPrimary else SurfaceWhite,
              border = if (selected) null else BorderStroke(1.dp, MockupBezel),
              modifier = Modifier
                .weight(1f)
                .height(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = d,
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                  color = if (selected) SurfaceWhite else InkDark,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      Text(
        text = if (isBn) "কর্মচারী যা যা করতে পারবেন" else "Staff permissions",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
        color = InkDark,
        modifier = Modifier.padding(top = 4.dp),
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          PermissionSwitchRow(
            title = if (isBn) "এন্ট্রি যোগ করা" else "Add entries",
            subtitle = if (isBn) "সবসময় চালু" else "Always on",
            checked = true,
            enabled = false,
            onCheckedChange = {},
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "ক্রেতার তথ্য সম্পাদনা" else "Edit customers",
            subtitle = if (isBn) "নাম, নাম্বার, পরিচয় নোট" else "Name, phone, notes",
            checked = canEditCustomer,
            onCheckedChange = { canEditCustomer = it },
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "প্রতিবেদন দেখা" else "View reports",
            subtitle = if (isBn) "আদায় ও বকেয়ার সারাংশ" else "Collection & due summary",
            checked = canViewReports,
            onCheckedChange = { canViewReports = it },
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "এন্ট্রি সরাসরি বাতিল" else "Direct entry delete",
            subtitle = if (isBn) "বন্ধ থাকলে মালিকের অনুমোদন লাগে" else "Needs approval when off",
            checked = canDirectDelete,
            onCheckedChange = { canDirectDelete = it },
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "স্টক সামলানো" else "Manage stock",
            subtitle = if (isBn) "পণ্য যোগ/বদল, গোনা, মাল এসেছে" else "Add/edit, count, receive",
            checked = canManageStock,
            onCheckedChange = { canManageStock = it },
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "কেনার তালিকা ও অর্ডার" else "Purchase lists & orders",
            subtitle = if (isBn) "তালিকা বানানো, অর্ডার পাঠানো" else "Create lists, send orders",
            checked = canManagePurchases,
            onCheckedChange = { canManagePurchases = it },
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "দিনের হিসাব লেখা" else "Daily cash closing",
            subtitle = if (isBn) "আজকের নগদ বিক্রি, খরচ, বাক্স" else "Cash sales, expenses, box",
            checked = canWriteDailyReport,
            onCheckedChange = { canWriteDailyReport = it },
          )
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.6f))
          PermissionSwitchRow(
            title = if (isBn) "আদায় বার্তা পাঠানো" else "Send collection messages",
            subtitle = if (isBn) "একসাথে অনেক ক্রেতাকে মেসেজ" else "Bulk reminders to debtors",
            checked = canSendReminder,
            onCheckedChange = { canSendReminder = it },
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
      Button(
        onClick = {
          SettingsStore.addStaffMember(
            context,
            StaffMemberRecord(
              id = UUID.randomUUID().toString(),
              email = email.trim(),
              mobile = mobile.trim(),
              monthlySalary = fromBdDigits(salary).toDoubleOrNull() ?: 0.0,
              address = address.trim(),
              weeklyOffDays = offDays.toList(),
              canEditCustomer = canEditCustomer,
              canViewReports = canViewReports,
              canDirectDelete = canDirectDelete,
              canManageStock = canManageStock,
              canManagePurchases = canManagePurchases,
              canWriteDailyReport = canWriteDailyReport,
              canSendReminder = canSendReminder,
            ),
          )
          onSaved()
        },
        enabled = canSubmit,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = EmeraldPrimary,
          contentColor = SurfaceWhite,
          disabledContainerColor = Color(0xFFE6EAF2),
          disabledContentColor = InkSecondary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isBn) "আমন্ত্রণ পাঠান" else "Save invitation",
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp,
        )
      }
    }
  }
}

@Composable
private fun PermissionSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  enabled: Boolean = true,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        color = InkDark,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
        color = InkSecondary,
      )
    }
    Switch(
      checked = checked,
      enabled = enabled,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = SurfaceWhite,
        checkedTrackColor = EmeraldPrimary,
        disabledCheckedThumbColor = SurfaceWhite,
        disabledCheckedTrackColor = EmeraldPrimary.copy(alpha = 0.65f),
      ),
    )
  }
}

// 4. দোকানের ব্যাকআপ (real zero-permission JSON export!)
@Composable
fun ShopBackupScreen(
  shopName: String,
  parties: List<LedgerParty>,
  transactions: List<LedgerTransaction>,
  stockItems: List<StockItem>,
  tasks: List<ShopTask>,
  purchaseLists: List<PurchaseList>,
  purchaseItems: List<PurchaseItem>,
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val feedback = LocalSuccessFeedback.current
  val rev by SettingsStore.revision.collectAsState()
  val lastBackupMs = remember(rev) { SettingsStore.getLastBackupMillis(context) }

  val backupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      val result = withContext(Dispatchers.IO) {
        runCatching {
          val json = JSONObject().apply {
            put("app", "Hisab Khata")
            put("shopName", shopName)
            put("exportedAtMillis", System.currentTimeMillis())
            put("partiesCount", parties.size)
            put("transactionsCount", transactions.size)
            put("stockItemsCount", stockItems.size)
            put("tasksCount", tasks.size)
            put("purchaseListsCount", purchaseLists.size)
            put("purchaseItemsCount", purchaseItems.size)
            put("parties", JSONArray().apply {
              parties.forEach { p ->
                put(JSONObject().apply {
                  put("id", p.id); put("name", p.name); put("type", p.partyType)
                  put("mobile", p.mobile); put("balance", p.balance)
                })
              }
            })
            put("transactions", JSONArray().apply {
              transactions.forEach { t ->
                put(JSONObject().apply {
                  put("id", t.id); put("partyName", t.partyName); put("kind", t.kind)
                  put("amount", t.amount); put("note", t.note)
                  put("createdAtMillis", t.createdAt?.toDate()?.time ?: 0L)
                })
              }
            })
            put("stockItems", JSONArray().apply {
              stockItems.forEach { s ->
                put(JSONObject().apply {
                  put("id", s.id); put("name", s.name); put("qty", s.quantity)
                  put("unit", s.unit); put("buyPrice", s.buyPrice)
                })
              }
            })
            put("dailyEntriesCount", DailyReportStore.getAllEntries(context).size)
          }
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toString(2).toByteArray(Charsets.UTF_8))
          } ?: error("Output stream unavailable")
        }
      }
      if (result.isSuccess) {
        SettingsStore.markBackedUpNow(context)
        feedback.show(if (isBn) "ব্যাকআপ সেভ হয়েছে" else "Backup saved")
      } else {
        feedback.show(if (isBn) "ব্যাকআপ সেভ হয়নি" else "Backup failed", tone = FeedbackTone.DESTRUCTIVE)
      }
    }
  }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "দোকানের ব্যাকআপ" else "Shop backup", onBack = onBack)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (isBn) "বর্তমান হিসাবের সারাংশ" else "Current shop snapshot",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.5.sp),
            color = InkDark,
          )
          Text(
            text = if (isBn) {
              "ক্রেতা/সরবরাহকারী: ${formatNumberFor(parties.size, language)} · লেনদেন: ${formatNumberFor(transactions.size, language)} · পণ্য: ${formatNumberFor(stockItems.size, language)}"
            } else {
              "Parties: ${parties.size} · Entries: ${transactions.size} · Products: ${stockItems.size}"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = InkSecondary,
          )
          Text(
            text = if (lastBackupMs > 0L) {
              val d = formatBdDayMonth(lastBackupMs, language)
              val t = SettingsStore.formatClock24(lastBackupMs, language)
              if (isBn) "সর্বশেষ ব্যাকআপ: $d, $t" else "Last backup: $d, $t"
            } else {
              if (isBn) "এখনও কোনো ফাইল ব্যাকআপ নেওয়া হয়নি" else "No local backup file exported yet"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary,
          )
        }
      }

      Button(
        onClick = {
          val todayKey = DailyReportStore.dateKeyOf()
          backupLauncher.launch("HisabKhata_Backup_$todayKey.json")
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = SurfaceWhite),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (isBn) "নতুন ব্যাকআপ ফাইল সেভ করুন" else "Export backup file", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
      }
    }
  }
}

// 5. বাতিলের অনুরোধ (image_0aae1d02.png)
@Composable
fun CancelRequestsScreen(
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  var showDone by remember { mutableStateOf(false) }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "বাতিলের অনুরোধ" else "Delete requests", onBack = onBack)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SettingsFilterPill(
        label = if (isBn) "অপেক্ষায়" else "Pending",
        selected = !showDone,
        onClick = { showDone = false },
      )
      SettingsFilterPill(
        label = if (isBn) "সম্পন্ন" else "Completed",
        selected = showDone,
        onClick = { showDone = true },
      )
    }
    Spacer(modifier = Modifier.height(18.dp))
    Text(
      text = if (showDone) {
        if (isBn) "সম্পন্ন অনুরোধ নেই" else "No completed requests"
      } else {
        if (isBn) "কোনো অনুরোধ অপেক্ষায় নেই" else "No pending requests"
      },
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
      color = InkSecondary,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = if (isBn) "অনুমোদন দিলে এন্ট্রিটি বাতিল দেখাবে ও হিসাব থেকে বাদ যাবে। মুছে যাবে না।"
      else "Approved requests mark entries cancelled and remove them from totals.",
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
      color = InkSecondary,
      modifier = Modifier.padding(horizontal = 16.dp),
    )
  }
}

// 6. সংযুক্ত দোকান (image_9cdb3107.png)
@Composable
fun ConnectedShopsScreen(
  language: AppLanguage,
  onBack: () -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val rev by SettingsStore.revision.collectAsState()
  val alertEnabled = remember(rev) { SettingsStore.isConnectedShopAlertEnabled(context) }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "সংযুক্ত দোকান" else "Connected shops", onBack = onBack)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MintContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Outlined.Link, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = if (isBn) "অন্য দোকানের এন্ট্রির খবর" else "Alerts for other shops' entries",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = InkDark,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = alertEnabled,
            onCheckedChange = { SettingsStore.setConnectedShopAlertEnabled(context, it) },
            colors = SwitchDefaults.colors(checkedThumbColor = SurfaceWhite, checkedTrackColor = EmeraldPrimary),
          )
        }
      }
      Spacer(modifier = Modifier.height(22.dp))
      Text(
        text = if (isBn) "এখনও কোনো দোকান আপনার নম্বরে এন্ট্রি দেয়নি" else "No shop has logged an entry on your number yet",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
        color = InkSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

// 7. আর্কাইভ করা ক্রেতা (image_5c3f9bd8.png)
@Composable
fun ArchivedCustomersScreen(
  parties: List<LedgerParty>,
  language: AppLanguage,
  onBack: () -> Unit,
  onDeletePartyPermanently: (String) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  val context = LocalContext.current
  val feedback = LocalSuccessFeedback.current
  val rev by SettingsStore.revision.collectAsState()
  val archivedRecords = remember(rev) { SettingsStore.getArchivedCustomers(context) }
  val archivedParties = remember(archivedRecords, parties) {
    val map = parties.associateBy { it.id }
    archivedRecords.mapNotNull { rec -> map[rec.partyId] }
  }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "আর্কাইভ করা ক্রেতা" else "Archived customers", onBack = onBack)
    Text(
      text = if (isBn) "শুধু বাকি ০ থাকা ক্রেতা আর্কাইভ করা যায়। ফিরিয়ে আনলে আবার হোমে আসবে ও লেনদেন যোগ করা যাবে। স্থায়ীভাবে মুছলে সব এন্ট্রি চলে যাবে।"
      else "Only customers with ৳0 balance can be archived. Restore to bring them back to Home.",
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
      color = InkSecondary,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )

    if (archivedParties.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isBn) "কোনো আর্কাইভ করা ক্রেতা নেই" else "No archived customers",
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
          color = InkSecondary,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(archivedParties, key = { it.id }) { party ->
          Surface(
            shape = RoundedCornerShape(14.dp),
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
              TxInitialAvatar(partyId = party.id, partyName = party.name, size = 40.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(party.name, fontWeight = FontWeight.Bold, color = InkDark, fontSize = 15.sp)
                Text(formatTaka(party.balance, language), color = InkSecondary, fontSize = 12.5.sp)
              }
              IconButton(
                onClick = {
                  SettingsStore.restoreArchived(context, party.id)
                  feedback.show(if (isBn) "ফিরিয়ে আনা হয়েছে" else "Restored", durationMillis = 560L)
                },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore", tint = EmeraldPrimary)
              }
              IconButton(
                onClick = {
                  SettingsStore.restoreArchived(context, party.id)
                  onDeletePartyPermanently(party.id)
                },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = DueRed)
              }
            }
          }
        }
      }
    }
  }
}

// 8. পরিশোধের প্রতিশ্রুতি (image_735a8ca5.png)
private enum class PromiseTab { TODAY, UPCOMING, OVERDUE }

@Composable
fun PaymentPromisesScreen(
  tasks: List<ShopTask>,
  language: AppLanguage,
  onBack: () -> Unit,
  onToggleTaskDone: (ShopTask) -> Unit,
) {
  val isBn = language == AppLanguage.BANGLA
  var activeTab by remember { mutableStateOf(PromiseTab.UPCOMING) }

  val todayStart = remember {
    Calendar.getInstance(DailyReportStore.bdTimeZone).apply {
      set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
  val tomorrowStart = todayStart + 86_400_000L

  val pendingPromises = remember(tasks) {
    tasks.filter { !it.completed && it.dueDateMillis > 0L }
  }
  val todayList = remember(pendingPromises, todayStart, tomorrowStart) {
    pendingPromises.filter { it.dueDateMillis in todayStart until tomorrowStart }
  }
  val upcomingList = remember(pendingPromises, tomorrowStart) {
    pendingPromises.filter { it.dueDateMillis >= tomorrowStart }
  }
  val overdueList = remember(pendingPromises, todayStart) {
    pendingPromises.filter { it.dueDateMillis < todayStart }
  }

  val displayed = when (activeTab) {
    PromiseTab.TODAY -> todayList
    PromiseTab.UPCOMING -> upcomingList
    PromiseTab.OVERDUE -> overdueList
  }

  BackHandler { onBack() }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    SettingsSubTopBar(title = if (isBn) "পরিশোধের প্রতিশ্রুতি" else "Payment promises", onBack = onBack)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SettingsFilterPill(
        label = "${if (isBn) "আজ" else "Today"} ${formatNumberFor(todayList.size, language)}",
        selected = activeTab == PromiseTab.TODAY,
        onClick = { activeTab = PromiseTab.TODAY },
      )
      SettingsFilterPill(
        label = "${if (isBn) "আসন্ন" else "Upcoming"} ${formatNumberFor(upcomingList.size, language)}",
        selected = activeTab == PromiseTab.UPCOMING,
        onClick = { activeTab = PromiseTab.UPCOMING },
      )
      SettingsFilterPill(
        label = "${if (isBn) "দেরি" else "Overdue"} ${formatNumberFor(overdueList.size, language)}",
        selected = activeTab == PromiseTab.OVERDUE,
        onClick = { activeTab = PromiseTab.OVERDUE },
      )
    }

    if (displayed.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isBn) "এখানে কোনো প্রতিশ্রুতি নেই" else "No promises here",
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
          color = InkSecondary,
        )
      }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(displayed, key = { it.id }) { task ->
          Surface(
            shape = RoundedCornerShape(14.dp),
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
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = task.customerName.ifBlank { task.title },
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                  color = InkDark,
                )
                Text(
                  text = "${task.title} · ${formatBdDayMonth(task.dueDateMillis, language)}",
                  fontSize = 12.5.sp,
                  color = InkSecondary,
                )
              }
              IconButton(
                onClick = { onToggleTaskDone(task) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = "Mark done", tint = EmeraldPrimary)
              }
            }
          }
        }
      }
    }
  }
}


@Composable
internal fun SettingsFilterPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (selected) EmeraldPrimary else SurfaceWhite,
    border = if (selected) null else BorderStroke(1.dp, MockupBezel),
    modifier = Modifier.height(48.dp),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 18.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
        ),
        color = if (selected) SurfaceWhite else InkDark,
        maxLines = 1,
      )
    }
  }
}
