package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.data.AppFontScale
import com.example.data.AppLanguage
import com.example.data.PurchaseList
import com.example.data.SettingsStore
import com.example.data.StockItem
import com.example.data.UserProfile
import com.example.data.formatNumberFor
import com.example.ui.components.HisabPullToRefreshBox
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseUser

private val SettingsSoftMintBg = Color(0xFFEFF9F3)
private val SettingsDividerColor = Color(0xFFEAF0F6)
private val SettingsTrackBg = Color(0xFFEDF1F8)

/**
 * Full Settings tab matching user screenshots image_136dbdbf.png,
 * image_92ed9a62.png, and image_ea50ad16.png.
 */
@Composable
fun SettingsTab(
  user: FirebaseUser,
  profile: UserProfile?,
  selectedLanguage: AppLanguage,
  shopName: String,
  stockItems: List<StockItem>,
  purchaseLists: List<PurchaseList>,
  notificationCount: Int,
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  onShopEditClick: () -> Unit,
  onCloudClick: () -> Unit,
  onSupportClick: () -> Unit,
  onNotificationsClick: () -> Unit,
  onLanguageSelected: (AppLanguage) -> Unit,
  onOpenShops: () -> Unit,
  onOpenStaff: () -> Unit,
  onOpenBackup: () -> Unit,
  onOpenCancelRequests: () -> Unit,
  onOpenConnectedShops: () -> Unit,
  onOpenBadDebts: () -> Unit,
  onOpenArchived: () -> Unit,
  onOpenPromises: () -> Unit,
  onOpenTaskBook: () -> Unit,
  onOpenStock: () -> Unit,
  onOpenPurchaseList: () -> Unit,
  onOpenMonthlyReport: () -> Unit,
  onOpenCollectionMessages: () -> Unit,
  onOpenSms: () -> Unit,
  onOpenReminderTimePicker: () -> Unit,
  onOpenPinSheet: () -> Unit,
  onSignOut: () -> Unit,
) {
  val isBn = selectedLanguage == AppLanguage.BANGLA
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val feedback = LocalSuccessFeedback.current
  val settingsRevision by SettingsStore.revision.collectAsState()

  var showDeleteAccountDialog by remember { mutableStateOf(false) }

  val displayName = remember(profile, user) {
    profile?.displayName?.takeIf { it.isNotBlank() }
      ?: user.displayName?.takeIf { it.isNotBlank() }
      ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
      ?: if (isBn) "মালিক" else "Owner"
  }
  val ownerInitial = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
  val shopCode = remember(user.uid) { SettingsStore.shopCodeFor(user.uid) }
  val mobileDisplay = profile?.mobileNumber?.takeIf { it.isNotBlank() }?.let { toBdDigits(it, selectedLanguage) }
    ?: "—"

  val staffCount = remember(settingsRevision) { SettingsStore.getStaffMembers(context).size }
  val activePurchaseListCount = remember(purchaseLists) { purchaseLists.count { !it.finished } }
  val smsBalance = remember(settingsRevision) { SettingsStore.getSmsBalance(context) }
  val smsAfterMode = remember(settingsRevision) { SettingsStore.getSmsAfterMode(context) }
  val reminderTime = remember(settingsRevision) { SettingsStore.getReminderTime(context) }
  val hasPin = remember(settingsRevision) { SettingsStore.hasPin(context) }
  val fontScale = remember(settingsRevision) { SettingsStore.getFontScale(context) }
  val lastSyncMs = remember(settingsRevision) { SettingsStore.getLastSyncMillis(context) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite),
  ) {
    DashboardTopBar(
      appTitle = if (isBn) "লেনদেন হিসাব" else "Settings",
      shopName = shopName,
      selectedLanguage = selectedLanguage,
      notificationCount = notificationCount,
      onShopClick = onShopEditClick,
      onCloudClick = onCloudClick,
      onSupportClick = onSupportClick,
      onNotificationsClick = onNotificationsClick,
    )

    HisabPullToRefreshBox(
      isRefreshing = isRefreshing,
      onRefresh = {
        SettingsStore.markSyncedNow(context)
        onRefresh()
      },
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Profile + Shop Info Card
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              // Top header
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(SoftBlueTint),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = ownerInitial,
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 22.sp,
                    ),
                    color = InkDark,
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 18.sp,
                    ),
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(4.dp))
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MintContainer,
                  ) {
                    Text(
                      text = if (isBn) "মালিক" else "Owner",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                      ),
                      color = EmeraldPrimary,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                  }
                }
                Surface(
                  onClick = onShopEditClick,
                  shape = RoundedCornerShape(50),
                  color = SoftBlueTint,
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_edit_profile_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Edit,
                      contentDescription = null,
                      tint = EmeraldPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = if (isBn) "সম্পাদনা" else "Edit",
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                      ),
                      color = EmeraldPrimary,
                    )
                  }
                }
              }

              HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)

              ProfileInfoRow(
                icon = Icons.Outlined.Email,
                label = if (isBn) "ইমেইল" else "Email",
                value = user.email.orEmpty().ifBlank { "—" },
              )
              HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
              ProfileInfoRow(
                icon = Icons.Outlined.PhoneAndroid,
                label = if (isBn) "মোবাইল" else "Mobile",
                value = mobileDisplay,
              )
              HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
              ProfileInfoRow(
                icon = Icons.Outlined.Storefront,
                label = if (isBn) "দোকান" else "Shop",
                value = shopName,
              )

              // Shop code mint strip
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(SettingsSoftMintBg)
                  .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isBn) "দোকানের কোড" else "Shop code",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = InkSecondary,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = shopCode,
                    style = MaterialTheme.typography.titleLarge.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 22.sp,
                      letterSpacing = 2.sp,
                    ),
                    color = EmeraldPrimary,
                  )
                }
                Surface(
                  onClick = {
                    clipboard.setText(AnnotatedString(shopCode))
                    feedback.show(if (isBn) "কোড কপি হয়েছে" else "Code copied", durationMillis = 560L)
                  },
                  shape = RoundedCornerShape(12.dp),
                  color = SoftBlueTint,
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_copy_shop_code"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.ContentCopy,
                      contentDescription = null,
                      tint = EmeraldPrimary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = if (isBn) "কপি" else "Copy",
                      style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                      ),
                      color = EmeraldPrimary,
                    )
                  }
                }
              }

              HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)

              SettingsNavRow(
                icon = Icons.Outlined.Storefront,
                iconBg = MintContainer,
                title = if (isBn) "দোকান বদলান বা নতুন দোকান যোগ" else "Switch shop or add new shop",
                subtitle = null,
                onClick = onOpenShops,
                testTag = "settings_row_shops",
              )
            }
          }
        }

        // 2. দোকান পরিচালনা
        item {
          SettingsSectionLabel(if (isBn) "দোকান পরিচালনা" else "Shop management")
          Spacer(modifier = Modifier.height(6.dp))
          SettingsGroupCard {
            SettingsNavRow(
              icon = Icons.Outlined.Group,
              title = if (isBn) "কর্মচারী" else "Staff",
              subtitle = if (isBn) "${formatNumberFor(staffCount, selectedLanguage)} জন · আমন্ত্রণ, অনুমতি, বন্ধ"
              else "$staffCount · Invite, permissions, pause",
              onClick = onOpenStaff,
              testTag = "settings_row_staff",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Download,
              title = if (isBn) "দোকানের ব্যাকআপ" else "Shop backup",
              subtitle = if (isBn) "নতুন ব্যাকআপ ও আগের ফাইলগুলো, সব ফোনে" else "Export & keep backup files safely",
              onClick = onOpenBackup,
              testTag = "settings_row_backup",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Shield,
              title = if (isBn) "বাতিলের অনুরোধ" else "Delete requests",
              subtitle = if (isBn) "মালিকের অনুমোদন লাগবে" else "Requires owner approval",
              onClick = onOpenCancelRequests,
              testTag = "settings_row_cancel_requests",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Link,
              title = if (isBn) "সংযুক্ত দোকান" else "Connected shops",
              subtitle = if (isBn) "অন্য দোকানের এন্ট্রির খবর" else "Alerts for entries from other shops",
              onClick = onOpenConnectedShops,
              testTag = "settings_row_connected_shops",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.RemoveCircleOutline,
              title = if (isBn) "অনাদায়ী বাকি" else "Bad debts",
              subtitle = if (isBn) "যে বাকি আর পাওয়ার আশা নেই" else "Dues unlikely to be recovered",
              onClick = onOpenBadDebts,
              testTag = "settings_row_bad_debts",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Archive,
              title = if (isBn) "আর্কাইভ করা ক্রেতা" else "Archived customers",
              subtitle = if (isBn) "ফিরিয়ে আনা বা স্থায়ীভাবে মোছা" else "Restore or delete permanently",
              onClick = onOpenArchived,
              testTag = "settings_row_archived",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Alarm,
              title = if (isBn) "পরিশোধের প্রতিশ্রুতি" else "Payment promises",
              subtitle = if (isBn) "আজ, দেরি ও আসন্ন" else "Today, overdue & upcoming",
              onClick = onOpenPromises,
              testTag = "settings_row_promises",
            )
          }
        }

        // 3. ব্যবসার টুলস (wired directly to existing app screens!)
        item {
          SettingsSectionLabel(if (isBn) "ব্যবসার টুলস" else "Business tools")
          Spacer(modifier = Modifier.height(6.dp))
          SettingsGroupCard {
            SettingsNavRow(
              icon = Icons.Outlined.AssignmentTurnedIn,
              title = if (isBn) "কাজের খাতা" else "Task book",
              subtitle = if (isBn) "কাজ ও রিমাইন্ডার" else "Tasks & reminders",
              onClick = onOpenTaskBook,
              testTag = "settings_row_task_book",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Inventory2,
              title = if (isBn) "স্টকের হিসাব" else "Stock inventory",
              subtitle = if (isBn) "${formatNumberFor(stockItems.size, selectedLanguage)}টা পণ্য"
              else "${stockItems.size} items",
              onClick = onOpenStock,
              testTag = "settings_row_stock",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.ShoppingCart,
              title = if (isBn) "কেনার তালিকা" else "Purchase lists",
              subtitle = if (isBn) "${formatNumberFor(activePurchaseListCount, selectedLanguage)}টা চলছে"
              else "$activePurchaseListCount active",
              onClick = onOpenPurchaseList,
              testTag = "settings_row_purchase_lists",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.CreditCard,
              title = if (isBn) "মাসের হিসাব" else "Monthly report",
              subtitle = if (isBn) "বিক্রয়, খরচ আর দিনের হিসাব" else "Sales, expenses & daily closings",
              onClick = onOpenMonthlyReport,
              testTag = "settings_row_monthly_report",
            )
          }
        }

        // 4. বার্তা ও রিমাইন্ডার
        item {
          SettingsSectionLabel(if (isBn) "বার্তা ও রিমাইন্ডার" else "Messages & reminders")
          Spacer(modifier = Modifier.height(6.dp))
          SettingsGroupCard {
            SettingsNavRow(
              icon = Icons.Outlined.ChatBubbleOutline,
              title = if (isBn) "আদায় বার্তা" else "Collection messages",
              subtitle = if (isBn) "বাকিদের একসাথে মেসেজ পাঠান" else "Send reminders to multiple debtors",
              onClick = onOpenCollectionMessages,
              testTag = "settings_row_collection_messages",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            val smsSub = if (isBn) {
              "ব্যালান্স ${formatNumberFor(smsBalance, selectedLanguage)} · এন্ট্রির পর: ${smsAfterMode.shortBn}"
            } else {
              "Balance $smsBalance · After entry: ${smsAfterMode.shortEn}"
            }
            SettingsNavRow(
              icon = Icons.Outlined.ChatBubbleOutline,
              title = "SMS",
              subtitle = smsSub,
              onClick = onOpenSms,
              testTag = "settings_row_sms",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.NotificationsNone,
              title = if (isBn) "রিমাইন্ডারের সময়" else "Reminder time",
              subtitle = null,
              trailingValue = reminderTime.formatted(selectedLanguage),
              onClick = onOpenReminderTimePicker,
              testTag = "settings_row_reminder_time",
            )
          }
        }

        // 5. অ্যাপ
        item {
          SettingsSectionLabel(if (isBn) "অ্যাপ" else "App")
          Spacer(modifier = Modifier.height(6.dp))
          SettingsGroupCard {
            SettingsNavRow(
              icon = Icons.Outlined.Lock,
              title = if (isBn) "লেনদেন সুরক্ষা পিন" else "Transaction security PIN",
              subtitle = if (isBn) "এন্ট্রি বাতিল, সংশোধন বা ছবি/ফাইল বদলের আগে পিন চাইবে"
              else "Required before deleting or editing entries",
              trailingValue = if (hasPin) (if (isBn) "চালু" else "On") else (if (isBn) "বন্ধ" else "Off"),
              onClick = onOpenPinSheet,
              testTag = "settings_row_security_pin",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)

            // ভাষা inline pill segmented toggle
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SettingsIconBox(Icons.Outlined.Language, SoftBlueTint)
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = if (isBn) "ভাষা" else "Language",
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.5.sp,
                ),
                color = InkDark,
                modifier = Modifier.weight(1f),
              )
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SettingsTrackBg,
              ) {
                Row(modifier = Modifier.padding(3.dp)) {
                  AppLanguage.entries.forEach { lang ->
                    val selected = selectedLanguage == lang
                    Surface(
                      onClick = { onLanguageSelected(lang) },
                      shape = RoundedCornerShape(9.dp),
                      color = if (selected) EmeraldPrimary else Color.Transparent,
                      modifier = Modifier.height(42.dp),
                    ) {
                      Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = lang.label,
                          style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                          ),
                          color = if (selected) SurfaceWhite else InkDark,
                        )
                      }
                    }
                  }
                }
              }
            }

            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)

            // লেখার মাপ inline 3-way segmented toggle
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SettingsIconBox(Icons.Outlined.Description, SoftBlueTint)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isBn) "লেখার মাপ" else "Text size",
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                  ),
                  color = InkDark,
                )
                Text(
                  text = if (isBn) "নমুনা: কার কাছে কত বাকি" else "Preview: total due text",
                  style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                  color = InkSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SettingsTrackBg,
              ) {
                Row(modifier = Modifier.padding(3.dp)) {
                  AppFontScale.entries.forEach { scaleOpt ->
                    val selected = fontScale == scaleOpt
                    Surface(
                      onClick = { SettingsStore.setFontScale(context, scaleOpt) },
                      shape = RoundedCornerShape(9.dp),
                      color = if (selected) EmeraldPrimary else Color.Transparent,
                      modifier = Modifier.height(42.dp),
                    ) {
                      Box(
                        modifier = Modifier.padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center,
                      ) {
                        Text(
                          text = if (isBn) scaleOpt.labelBn else scaleOpt.labelEn,
                          style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                          ),
                          color = if (selected) SurfaceWhite else InkDark,
                        )
                      }
                    }
                  }
                }
              }
            }

            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)

            val syncTimeLabel = SettingsStore.formatClock24(lastSyncMs, selectedLanguage)
            SettingsNavRow(
              icon = Icons.Outlined.Sync,
              title = if (isBn) "সিংক" else "Sync",
              subtitle = if (isBn) "সব হিসাব সিংক করা আছে · সর্বশেষ $syncTimeLabel"
              else "All data synced · last $syncTimeLabel",
              trailingValue = if (isBn) "এখন সিংক" else "Sync now",
              onClick = {
                SettingsStore.markSyncedNow(context)
                onRefresh()
                feedback.show(if (isBn) "সিংক সম্পন্ন" else "Synced", durationMillis = 560L)
              },
              testTag = "settings_row_sync",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.AutoMirrored.Outlined.HelpOutline,
              title = if (isBn) "সাহায্য ও সাধারণ প্রশ্ন" else "Help & FAQ",
              subtitle = if (isBn) "উত্তর, ভিডিও, WhatsApp ও ইমেইল" else "Answers, WhatsApp & email",
              onClick = onSupportClick,
              testTag = "settings_row_help",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.Share,
              title = if (isBn) "অ্যাপ শেয়ার করুন" else "Share app",
              subtitle = if (isBn) "অন্য দোকানদারকে পাঠান" else "Send to fellow shopkeepers",
              onClick = {
                val msg = if (isBn) {
                  "দোকানের বাকি, স্টক ও দৈনিক হিসাবের জন্য হিসাব খাতা অ্যাপ ব্যবহার করুন।"
                } else {
                  "Use Hisab Khata to manage shop dues, stock, and daily reports."
                }
                val share = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, msg)
                }
                context.startActivity(Intent.createChooser(share, null).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
              },
              testTag = "settings_row_share",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.StarOutline,
              title = if (isBn) "অ্যাপকে রেটিং দিন" else "Rate the app",
              subtitle = if (isBn) "Play Store এ আপনার মতামত দিন" else "Leave your review on Play Store",
              onClick = {
                runCatching {
                  val pkg = context.packageName
                  val intent = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$pkg".toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                  context.startActivity(intent)
                }
              },
              testTag = "settings_row_rate",
            )
            HorizontalDivider(color = SettingsDividerColor, thickness = 1.dp)
            SettingsNavRow(
              icon = Icons.Outlined.DeleteOutline,
              title = if (isBn) "অ্যাকাউন্ট ও তথ্য মুছুন" else "Delete account & data",
              subtitle = if (isBn) "মোছার অনুরোধ করার নিয়ম" else "How to request deletion",
              onClick = { showDeleteAccountDialog = true },
              testTag = "settings_row_delete_account",
            )
          }
        }

        // 6. Red Outlined Logout Button + Version Footer
        item {
          Spacer(modifier = Modifier.height(2.dp))
          OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, DueRed),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("settings_logout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Outlined.Logout,
              contentDescription = null,
              tint = DueRed,
              modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isBn) "প্রস্থান করুন" else "Sign out",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              ),
              color = DueRed,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (isBn) "সংস্করণ ১.২.০" else "Version 1.2.0",
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
              color = InkSecondary,
            )
          }
        }
      }
    }
  }

  if (showDeleteAccountDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteAccountDialog = false },
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = if (isBn) "অ্যাকাউন্ট ও তথ্য মুছুন" else "Delete account & data",
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
      },
      text = {
        Text(
          text = if (isBn) {
            "স্থায়ীভাবে অ্যাকাউন্ট ও সব তথ্য মুছতে চাইলে আগে 'দোকানের ব্যাকআপ' থেকে একটি ব্যাকআপ ফাইল সংরক্ষণ করুন। এরপর সাপোর্ট অপশন থেকে আপনার রেজিস্টার্ড ইমেইল (${user.email.orEmpty()}) জানিয়ে অনুরোধ করুন।"
          } else {
            "Please export a backup from 'Shop backup' first. Then contact support from your registered email (${user.email.orEmpty()}) to permanently delete your account and cloud records."
          },
          color = InkSecondary,
        )
      },
      confirmButton = {
        TextButton(onClick = { showDeleteAccountDialog = false }) {
          Text(if (isBn) "বুঝেছি" else "Got it", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionLabel(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleSmall.copy(
      fontWeight = FontWeight.Bold,
      fontSize = 14.5.sp,
    ),
    color = InkSecondary,
    modifier = Modifier.padding(start = 2.dp, top = 4.dp),
  )
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = SurfaceWhite,
    shadowElevation = 1.5.dp,
    border = BorderStroke(1.dp, MockupBezel),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      content()
    }
  }
}

@Composable
private fun SettingsIconBox(icon: ImageVector, bgColor: Color = SoftBlueTint) {
  Box(
    modifier = Modifier
      .size(40.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(bgColor),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = EmeraldPrimary,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun ProfileInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = InkSecondary,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
      color = InkSecondary,
      modifier = Modifier.width(72.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
      ),
      color = InkDark,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
      textAlign = androidx.compose.ui.text.style.TextAlign.End,
    )
  }
}

@Composable
private fun SettingsNavRow(
  icon: ImageVector,
  title: String,
  subtitle: String?,
  trailingValue: String? = null,
  iconBg: Color = SoftBlueTint,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SettingsIconBox(icon = icon, bgColor = iconBg)
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.5.sp,
        ),
        color = InkDark,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(1.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
          color = InkSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    if (!trailingValue.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = trailingValue,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
        ),
        color = EmeraldPrimary,
      )
    }
    Spacer(modifier = Modifier.width(4.dp))
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = EmeraldPrimary,
      modifier = Modifier.size(20.dp),
    )
  }
}
