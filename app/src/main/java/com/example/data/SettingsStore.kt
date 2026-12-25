package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.UUID

enum class AppFontScale(val scaleFactor: Float, val labelBn: String, val labelEn: String) {
  SMALL(0.90f, "ছোট", "Small"),
  NORMAL(1.00f, "স্বাভাবিক", "Normal"),
  LARGE(1.12f, "বড়", "Large"),
}

enum class SmsAfterEntryMode(val titleBn: String, val subtitleBn: String, val shortBn: String, val titleEn: String, val subtitleEn: String, val shortEn: String) {
  SHOW_SHEET(
    titleBn = "মেসেজের পাতা দেখাও",
    subtitleBn = "WhatsApp/imo ফ্রি, SMS ব্যালেন্স থেকে",
    shortBn = "মেসেজের পাতা",
    titleEn = "Show message sheet",
    subtitleEn = "WhatsApp/imo free, SMS uses balance",
    shortEn = "Message sheet",
  ),
  AUTO_SMS(
    titleBn = "অটো SMS",
    subtitleBn = "নিজে যাবে, পাতা আসবে না",
    shortBn = "অটো SMS",
    titleEn = "Auto SMS",
    subtitleEn = "Sends automatically without sheet",
    shortEn = "Auto SMS",
  ),
  NONE(
    titleBn = "কিছু না",
    subtitleBn = "এন্ট্রির পর সোজা ফিরে যাবে",
    shortBn = "কিছু না",
    titleEn = "Nothing",
    subtitleEn = "Returns immediately after entry",
    shortEn = "Nothing",
  ),
}

data class StaffMemberRecord(
  val id: String,
  val email: String,
  val mobile: String,
  val monthlySalary: Double,
  val address: String,
  val weeklyOffDays: List<String>,
  val canEditCustomer: Boolean,
  val canViewReports: Boolean,
  val canDirectDelete: Boolean,
  val canManageStock: Boolean,
  val canManagePurchases: Boolean,
  val canWriteDailyReport: Boolean,
  val canSendReminder: Boolean,
  val active: Boolean = true,
  val addedAtMillis: Long = System.currentTimeMillis(),
)

data class BadDebtRecord(
  val partyId: String,
  val reason: String,
  val markedAtMillis: Long = System.currentTimeMillis(),
)

data class ArchivedCustomerRecord(
  val partyId: String,
  val archivedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Device-local settings store for app preferences, PIN hash, staff list,
 * bad-debt markers, archived customers, SMS options, and sync/backup timestamps.
 */
object SettingsStore {
  private const val PREFS_NAME = "hisab_khata_settings"
  private const val KEY_FONT_SCALE = "app_font_scale"
  private const val KEY_REMINDER_HOUR = "reminder_hour_12"
  private const val KEY_REMINDER_MINUTE = "reminder_minute"
  private const val KEY_REMINDER_MORNING = "reminder_is_morning"
  private const val KEY_PIN_HASH = "security_pin_hash"
  private const val KEY_CONNECTED_SHOP_ALERT = "connected_shop_alert"
  private const val KEY_SMS_AFTER_MODE = "sms_after_entry_mode"
  private const val KEY_SMS_PROMISE_AUTO = "sms_promise_auto"
  private const val KEY_SMS_BALANCE = "sms_balance"
  private const val KEY_SMS_SELECTED_PACK = "sms_selected_pack"
  private const val KEY_LAST_SYNC_MS = "last_sync_millis"
  private const val KEY_LAST_BACKUP_MS = "last_backup_millis"
  private const val KEY_STAFF_JSON = "staff_members_json"
  private const val KEY_BAD_DEBTS_JSON = "bad_debts_json"
  private const val KEY_ARCHIVED_JSON = "archived_customers_json"
  private const val KEY_EXTRA_SHOPS_JSON = "extra_shops_json"

  private val _revision = MutableStateFlow(0)
  val revision: StateFlow<Int> = _revision.asStateFlow()

  private val _fontScale = MutableStateFlow(AppFontScale.NORMAL)
  val fontScale: StateFlow<AppFontScale> = _fontScale.asStateFlow()

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun notifyChanged() {
    _revision.value = _revision.value + 1
  }

  fun init(context: Context) {
    val savedScale = prefs(context).getString(KEY_FONT_SCALE, AppFontScale.NORMAL.name)
    _fontScale.value = AppFontScale.entries.firstOrNull { it.name == savedScale } ?: AppFontScale.NORMAL
  }

  fun getFontScale(context: Context): AppFontScale {
    val saved = prefs(context).getString(KEY_FONT_SCALE, AppFontScale.NORMAL.name)
    return AppFontScale.entries.firstOrNull { it.name == saved } ?: AppFontScale.NORMAL
  }

  fun setFontScale(context: Context, scale: AppFontScale) {
    prefs(context).edit().putString(KEY_FONT_SCALE, scale.name).apply()
    _fontScale.value = scale
    notifyChanged()
  }

  // Deterministic 6-char shop code from Firebase UID (e.g., 2MLPNM style)
  fun shopCodeFor(uid: String): String {
    if (uid.isBlank()) return "HK0000"
    val alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
    return buildString {
      for (i in 0 until 6) {
        val idx = (digest[i].toInt() and 0xFF) % alphabet.length
        append(alphabet[idx])
      }
    }
  }

  // --- Reminder Time ---
  data class ReminderTime(val hour12: Int, val minute: Int, val isMorning: Boolean) {
    fun formatted(language: AppLanguage): String {
      val minStr = String.format(Locale.US, "%02d", minute)
      return if (language == AppLanguage.BANGLA) {
        val hBn = formatNumberFor(hour12, language)
        val mBn = toBnTwoDigits(minute)
        if (isMorning) "সকাল $hBn:$mBn" else "দুপুর-রাত $hBn:$mBn"
      } else {
        val period = if (isMorning) "AM" else "PM"
        "$hour12:$minStr $period"
      }
    }

    private fun toBnTwoDigits(n: Int): String {
      val s = String.format(Locale.US, "%02d", n)
      return buildString {
        s.forEach { ch -> append(if (ch in '0'..'9') ('০' + (ch - '0')) else ch) }
      }
    }
  }

  fun getReminderTime(context: Context): ReminderTime {
    val p = prefs(context)
    return ReminderTime(
      hour12 = p.getInt(KEY_REMINDER_HOUR, 9).coerceIn(1, 12),
      minute = p.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 55),
      isMorning = p.getBoolean(KEY_REMINDER_MORNING, true),
    )
  }

  fun setReminderTime(context: Context, hour12: Int, minute: Int, isMorning: Boolean) {
    prefs(context).edit()
      .putInt(KEY_REMINDER_HOUR, hour12.coerceIn(1, 12))
      .putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 55))
      .putBoolean(KEY_REMINDER_MORNING, isMorning)
      .apply()
    notifyChanged()
  }

  // --- Security PIN (SHA-256 hashed) ---
  private fun hashPin(pin: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest("hisab_pin_v1:$pin".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun hasPin(context: Context): Boolean = !prefs(context).getString(KEY_PIN_HASH, null).isNullOrBlank()

  fun setPin(context: Context, pin: String) {
    prefs(context).edit().putString(KEY_PIN_HASH, hashPin(pin)).apply()
    notifyChanged()
  }

  fun verifyPin(context: Context, pin: String): Boolean {
    val stored = prefs(context).getString(KEY_PIN_HASH, null) ?: return false
    return stored == hashPin(pin)
  }

  fun clearPin(context: Context) {
    prefs(context).edit().remove(KEY_PIN_HASH).apply()
    notifyChanged()
  }

  // --- Connected Shop Alert ---
  fun isConnectedShopAlertEnabled(context: Context): Boolean =
    prefs(context).getBoolean(KEY_CONNECTED_SHOP_ALERT, true)

  fun setConnectedShopAlertEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_CONNECTED_SHOP_ALERT, enabled).apply()
    notifyChanged()
  }

  // --- SMS Preferences ---
  fun getSmsAfterMode(context: Context): SmsAfterEntryMode {
    val raw = prefs(context).getString(KEY_SMS_AFTER_MODE, SmsAfterEntryMode.SHOW_SHEET.name)
    return SmsAfterEntryMode.entries.firstOrNull { it.name == raw } ?: SmsAfterEntryMode.SHOW_SHEET
  }

  fun setSmsAfterMode(context: Context, mode: SmsAfterEntryMode) {
    prefs(context).edit().putString(KEY_SMS_AFTER_MODE, mode.name).apply()
    notifyChanged()
  }

  fun isSmsPromiseAutoEnabled(context: Context): Boolean =
    prefs(context).getBoolean(KEY_SMS_PROMISE_AUTO, true)

  fun setSmsPromiseAutoEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_SMS_PROMISE_AUTO, enabled).apply()
    notifyChanged()
  }

  fun getSmsBalance(context: Context): Int = prefs(context).getInt(KEY_SMS_BALANCE, 5)

  fun getSelectedSmsPack(context: Context): Int = prefs(context).getInt(KEY_SMS_SELECTED_PACK, 100)

  fun setSelectedSmsPack(context: Context, count: Int) {
    prefs(context).edit().putInt(KEY_SMS_SELECTED_PACK, count).apply()
    notifyChanged()
  }

  // --- Sync & Backup Timestamps ---
  fun getLastSyncMillis(context: Context): Long =
    prefs(context).getLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())

  fun markSyncedNow(context: Context) {
    prefs(context).edit().putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis()).apply()
    notifyChanged()
  }

  fun getLastBackupMillis(context: Context): Long =
    prefs(context).getLong(KEY_LAST_BACKUP_MS, 0L)

  fun markBackedUpNow(context: Context) {
    prefs(context).edit().putLong(KEY_LAST_BACKUP_MS, System.currentTimeMillis()).apply()
    notifyChanged()
  }

  fun formatClock24(millis: Long, language: AppLanguage): String {
    val cal = Calendar.getInstance(DailyReportStore.bdTimeZone).apply { timeInMillis = millis }
    val raw = String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    return if (language == AppLanguage.BANGLA) {
      buildString {
        raw.forEach { ch -> append(if (ch in '0'..'9') ('০' + (ch - '0')) else ch) }
      }
    } else raw
  }

  // --- Staff Members ---
  fun getStaffMembers(context: Context): List<StaffMemberRecord> {
    val raw = prefs(context).getString(KEY_STAFF_JSON, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          val daysArr = o.optJSONArray("weeklyOffDays") ?: JSONArray()
          val days = buildList {
            for (d in 0 until daysArr.length()) add(daysArr.getString(d))
          }
          add(
            StaffMemberRecord(
              id = o.getString("id"),
              email = o.getString("email"),
              mobile = o.optString("mobile", ""),
              monthlySalary = o.optDouble("monthlySalary", 0.0),
              address = o.optString("address", ""),
              weeklyOffDays = days,
              canEditCustomer = o.optBoolean("canEditCustomer", false),
              canViewReports = o.optBoolean("canViewReports", false),
              canDirectDelete = o.optBoolean("canDirectDelete", false),
              canManageStock = o.optBoolean("canManageStock", true),
              canManagePurchases = o.optBoolean("canManagePurchases", true),
              canWriteDailyReport = o.optBoolean("canWriteDailyReport", true),
              canSendReminder = o.optBoolean("canSendReminder", true),
              active = o.optBoolean("active", true),
              addedAtMillis = o.optLong("addedAtMillis", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveStaffMembers(context: Context, list: List<StaffMemberRecord>) {
    val arr = JSONArray()
    list.forEach { s ->
      arr.put(
        JSONObject().apply {
          put("id", s.id)
          put("email", s.email)
          put("mobile", s.mobile)
          put("monthlySalary", s.monthlySalary)
          put("address", s.address)
          put("weeklyOffDays", JSONArray(s.weeklyOffDays))
          put("canEditCustomer", s.canEditCustomer)
          put("canViewReports", s.canViewReports)
          put("canDirectDelete", s.canDirectDelete)
          put("canManageStock", s.canManageStock)
          put("canManagePurchases", s.canManagePurchases)
          put("canWriteDailyReport", s.canWriteDailyReport)
          put("canSendReminder", s.canSendReminder)
          put("active", s.active)
          put("addedAtMillis", s.addedAtMillis)
        },
      )
    }
    prefs(context).edit().putString(KEY_STAFF_JSON, arr.toString()).apply()
    notifyChanged()
  }

  fun addStaffMember(context: Context, member: StaffMemberRecord) {
    val current = getStaffMembers(context).toMutableList()
    current.add(0, member.copy(id = member.id.ifBlank { UUID.randomUUID().toString() }))
    saveStaffMembers(context, current)
  }

  fun toggleStaffActive(context: Context, id: String) {
    val updated = getStaffMembers(context).map { if (it.id == id) it.copy(active = !it.active) else it }
    saveStaffMembers(context, updated)
  }

  fun removeStaffMember(context: Context, id: String) {
    saveStaffMembers(context, getStaffMembers(context).filterNot { it.id == id })
  }

  // --- Bad Debt Customers ---
  fun getBadDebts(context: Context): List<BadDebtRecord> {
    val raw = prefs(context).getString(KEY_BAD_DEBTS_JSON, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            BadDebtRecord(
              partyId = o.getString("partyId"),
              reason = o.optString("reason", ""),
              markedAtMillis = o.optLong("markedAtMillis", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveBadDebts(context: Context, list: List<BadDebtRecord>) {
    val arr = JSONArray()
    list.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("partyId", r.partyId)
          put("reason", r.reason)
          put("markedAtMillis", r.markedAtMillis)
        },
      )
    }
    prefs(context).edit().putString(KEY_BAD_DEBTS_JSON, arr.toString()).apply()
    notifyChanged()
  }

  fun markBadDebts(context: Context, partyIds: Set<String>, reason: String) {
    val current = getBadDebts(context).filterNot { it.partyId in partyIds }.toMutableList()
    val now = System.currentTimeMillis()
    partyIds.forEach { id -> current.add(BadDebtRecord(id, reason, now)) }
    saveBadDebts(context, current)
  }

  fun restoreBadDebt(context: Context, partyId: String) {
    saveBadDebts(context, getBadDebts(context).filterNot { it.partyId == partyId })
  }

  // --- Archived Customers ---
  fun getArchivedCustomers(context: Context): List<ArchivedCustomerRecord> {
    val raw = prefs(context).getString(KEY_ARCHIVED_JSON, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            ArchivedCustomerRecord(
              partyId = o.getString("partyId"),
              archivedAtMillis = o.optLong("archivedAtMillis", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveArchived(context: Context, list: List<ArchivedCustomerRecord>) {
    val arr = JSONArray()
    list.forEach { r ->
      arr.put(
        JSONObject().apply {
          put("partyId", r.partyId)
          put("archivedAtMillis", r.archivedAtMillis)
        },
      )
    }
    prefs(context).edit().putString(KEY_ARCHIVED_JSON, arr.toString()).apply()
    notifyChanged()
  }

  fun restoreArchived(context: Context, partyId: String) {
    saveArchived(context, getArchivedCustomers(context).filterNot { it.partyId == partyId })
  }
}
