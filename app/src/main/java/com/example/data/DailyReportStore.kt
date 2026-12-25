package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class CashEntryRecord(
  val id: String,
  val dateKey: String,
  val kind: String, // EXPENSE, INCOME, PURCHASE
  val amount: Double,
  val category: String = "",
  val source: String = "CASH", // CASH, OTHER, BKASH_BANK, DUE
  val note: String = "",
  val supplierId: String = "",
  val supplierName: String = "",
  val timestampMillis: Long = System.currentTimeMillis(),
)

data class CustomBoxLine(
  val id: String,
  val label: String,
  val amount: Double,
  val isAddition: Boolean,
)

data class DailyClosingRecord(
  val dateKey: String,
  val countedCash: Double? = null,
  val includeBkash: Boolean = false,
  val bkashAmount: Double = 0.0,
  val openingCash: Double = 0.0,
  val ownerWithdraw: Double = 0.0,
  val ownerDeposit: Double = 0.0,
  val customLines: List<CustomBoxLine> = emptyList(),
  val savedAtMillis: Long = 0L,
)

/**
 * Device-local store for daily cash box closing, categorized expenses/incomes,
 * stock purchase logs, and profit margin settings, keyed by Asia/Dhaka date.
 */
object DailyReportStore {
  private const val PREFS_NAME = "hisab_khata_daily_reports"
  private const val KEY_ENTRIES = "cash_entries_json"
  private const val KEY_CLOSINGS = "daily_closings_json"
  private const val KEY_PROFIT_MARGIN = "profit_margin_percent"

  const val KIND_EXPENSE = "EXPENSE"
  const val KIND_INCOME = "INCOME"
  const val KIND_PURCHASE = "PURCHASE"

  const val SOURCE_CASH = "CASH"
  const val SOURCE_OTHER = "OTHER"
  const val SOURCE_BKASH_BANK = "BKASH_BANK"
  const val SOURCE_DUE = "DUE"

  val bdTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

  private val _revision = MutableStateFlow(0)
  val revision: StateFlow<Int> = _revision.asStateFlow()

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun notifyChanged() {
    _revision.value = _revision.value + 1
  }

  fun refresh() {
    notifyChanged()
  }

  fun dateKeyOf(millis: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance(bdTimeZone).apply { timeInMillis = millis }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
  }

  fun dayMillisFromKey(dateKey: String): Long {
    val parts = dateKey.split("-")
    val cal = Calendar.getInstance(bdTimeZone)
    if (parts.size == 3) {
      cal.set(
        parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR),
        (parts[1].toIntOrNull() ?: 1) - 1,
        parts[2].toIntOrNull() ?: 1,
        12,
        0,
        0,
      )
      cal.set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun getAllEntries(context: Context): List<CashEntryRecord> {
    val raw = prefs(context).getString(KEY_ENTRIES, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          add(
            CashEntryRecord(
              id = obj.optString("id"),
              dateKey = obj.optString("dateKey"),
              kind = obj.optString("kind", KIND_EXPENSE),
              amount = obj.optDouble("amount", 0.0),
              category = obj.optString("category", ""),
              source = obj.optString("source", SOURCE_CASH),
              note = obj.optString("note", ""),
              supplierId = obj.optString("supplierId", ""),
              supplierName = obj.optString("supplierName", ""),
              timestampMillis = obj.optLong("timestampMillis", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveAllEntries(context: Context, entries: List<CashEntryRecord>) {
    val arr = JSONArray()
    entries.take(1500).forEach { e ->
      arr.put(
        JSONObject().apply {
          put("id", e.id)
          put("dateKey", e.dateKey)
          put("kind", e.kind)
          put("amount", e.amount)
          put("category", e.category)
          put("source", e.source)
          put("note", e.note)
          put("supplierId", e.supplierId)
          put("supplierName", e.supplierName)
          put("timestampMillis", e.timestampMillis)
        },
      )
    }
    prefs(context).edit().putString(KEY_ENTRIES, arr.toString()).apply()
    notifyChanged()
  }

  fun addEntry(
    context: Context,
    dateKey: String,
    kind: String,
    amount: Double,
    category: String = "",
    source: String = SOURCE_CASH,
    note: String = "",
    supplierId: String = "",
    supplierName: String = "",
  ): CashEntryRecord {
    val record = CashEntryRecord(
      id = UUID.randomUUID().toString(),
      dateKey = dateKey,
      kind = kind,
      amount = amount,
      category = category.trim(),
      source = source,
      note = note.trim(),
      supplierId = supplierId,
      supplierName = supplierName,
      timestampMillis = System.currentTimeMillis(),
    )
    val current = getAllEntries(context).toMutableList()
    current.add(0, record)
    saveAllEntries(context, current)
    return record
  }

  fun deleteEntry(context: Context, entryId: String) {
    val remaining = getAllEntries(context).filterNot { it.id == entryId }
    saveAllEntries(context, remaining)
  }

  fun getAllClosings(context: Context): Map<String, DailyClosingRecord> {
    val raw = prefs(context).getString(KEY_CLOSINGS, null) ?: return emptyMap()
    return runCatching {
      val obj = JSONObject(raw)
      buildMap {
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val c = obj.optJSONObject(k) ?: continue
          val linesArr = c.optJSONArray("customLines") ?: JSONArray()
          val lines = buildList {
            for (i in 0 until linesArr.length()) {
              val lo = linesArr.optJSONObject(i) ?: continue
              add(
                CustomBoxLine(
                  id = lo.optString("id"),
                  label = lo.optString("label"),
                  amount = lo.optDouble("amount", 0.0),
                  isAddition = lo.optBoolean("isAddition", false),
                ),
              )
            }
          }
          val hasCounted = c.has("countedCash") && !c.isNull("countedCash")
          put(
            k,
            DailyClosingRecord(
              dateKey = k,
              countedCash = if (hasCounted) c.optDouble("countedCash", 0.0) else null,
              includeBkash = c.optBoolean("includeBkash", false),
              bkashAmount = c.optDouble("bkashAmount", 0.0),
              openingCash = c.optDouble("openingCash", 0.0),
              ownerWithdraw = c.optDouble("ownerWithdraw", 0.0),
              ownerDeposit = c.optDouble("ownerDeposit", 0.0),
              customLines = lines,
              savedAtMillis = c.optLong("savedAtMillis", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyMap())
  }

  fun saveClosing(context: Context, record: DailyClosingRecord) {
    val map = getAllClosings(context).toMutableMap()
    map[record.dateKey] = record.copy(savedAtMillis = System.currentTimeMillis())
    val root = JSONObject()
    map.forEach { (k, r) ->
      val linesArr = JSONArray()
      r.customLines.forEach { line ->
        linesArr.put(
          JSONObject().apply {
            put("id", line.id)
            put("label", line.label)
            put("amount", line.amount)
            put("isAddition", line.isAddition)
          },
        )
      }
      root.put(
        k,
        JSONObject().apply {
          if (r.countedCash != null) put("countedCash", r.countedCash) else put("countedCash", JSONObject.NULL)
          put("includeBkash", r.includeBkash)
          put("bkashAmount", r.bkashAmount)
          put("openingCash", r.openingCash)
          put("ownerWithdraw", r.ownerWithdraw)
          put("ownerDeposit", r.ownerDeposit)
          put("customLines", linesArr)
          put("savedAtMillis", r.savedAtMillis)
        },
      )
    }
    prefs(context).edit().putString(KEY_CLOSINGS, root.toString()).apply()
    notifyChanged()
  }

  fun getLatestCountedClosing(context: Context): DailyClosingRecord? {
    return getAllClosings(context).values
      .filter { it.countedCash != null }
      .maxByOrNull { it.dateKey }
  }

  fun getProfitMarginPercent(context: Context): Double {
    val raw = prefs(context).getFloat(KEY_PROFIT_MARGIN, -1f)
    return if (raw < 0f) -1.0 else raw.toDouble()
  }

  fun setProfitMarginPercent(context: Context, percent: Double) {
    prefs(context).edit().putFloat(KEY_PROFIT_MARGIN, percent.coerceIn(0.0, 100.0).toFloat()).apply()
    notifyChanged()
  }
}
