package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

data class StockHistoryEntry(
  val kind: String,
  val qtyText: String,
  val unit: String,
  val timestampMillis: Long,
  val note: String = "",
)

object StockHistoryStore {
  private const val PREFS_NAME = "hisab_khata_stock_history"
  private const val KEY_LAST_COUNT = "last_count_millis"
  private const val PREFIX_HISTORY = "history_"
  private const val MAX_ENTRIES_PER_ITEM = 50

  const val KIND_COUNT = "COUNT"
  const val KIND_RECEIVE = "RECEIVE"

  private val dhakaTz: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun addEntry(context: Context, itemId: String, entry: StockHistoryEntry) {
    if (itemId.isBlank()) return
    val current = getEntries(context, itemId).toMutableList()
    current.add(0, entry)
    val trimmed = current.take(MAX_ENTRIES_PER_ITEM)
    val arr = JSONArray()
    trimmed.forEach { e ->
      arr.put(
        JSONObject().apply {
          put("kind", e.kind)
          put("qtyText", e.qtyText)
          put("unit", e.unit)
          put("timestampMillis", e.timestampMillis)
          put("note", e.note)
        },
      )
    }
    val editor = prefs(context).edit().putString("$PREFIX_HISTORY$itemId", arr.toString())
    if (entry.kind == KIND_COUNT) {
      editor.putLong(KEY_LAST_COUNT, entry.timestampMillis)
    }
    editor.apply()
  }

  fun getEntries(context: Context, itemId: String): List<StockHistoryEntry> {
    if (itemId.isBlank()) return emptyList()
    val raw = prefs(context).getString("$PREFIX_HISTORY$itemId", null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            StockHistoryEntry(
              kind = obj.optString("kind", KIND_COUNT),
              qtyText = obj.optString("qtyText", ""),
              unit = obj.optString("unit", ""),
              timestampMillis = obj.optLong("timestampMillis", 0L),
              note = obj.optString("note", ""),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun removeItemHistory(context: Context, itemId: String) {
    if (itemId.isBlank()) return
    prefs(context).edit().remove("$PREFIX_HISTORY$itemId").apply()
  }

  fun getLastCountMillis(context: Context): Long =
    prefs(context).getLong(KEY_LAST_COUNT, 0L)

  fun setLastCountMillis(context: Context, millis: Long) {
    prefs(context).edit().putLong(KEY_LAST_COUNT, millis).apply()
  }

  fun isTodayInDhaka(millis: Long): Boolean {
    if (millis <= 0L) return false
    val now = Calendar.getInstance(dhakaTz)
    val target = Calendar.getInstance(dhakaTz).apply { timeInMillis = millis }
    return now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
      now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
  }

  fun formatLastCountLabel(millis: Long, language: AppLanguage): String {
    if (millis <= 0L) return ""
    val diffMillis = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
    val diffMinutes = (diffMillis / 60_000L).toInt()
    val diffHours = (diffMillis / 3_600_000L).toInt()
    return when {
      diffMinutes < 2 -> if (language == AppLanguage.BANGLA) "এইমাত্র" else "just now"
      diffMinutes < 60 -> {
        val n = formatNumberFor(diffMinutes, language)
        if (language == AppLanguage.BANGLA) "$n মিনিট আগে" else "$n min ago"
      }
      isTodayInDhaka(millis) -> {
        val h = formatNumberFor(diffHours.coerceAtLeast(1), language)
        if (language == AppLanguage.BANGLA) "$h ঘণ্টা আগে" else "$h hr ago"
      }
      else -> formatDateMillis(millis, language)
    }
  }

  fun formatPurchaseDateLabel(millis: Long, language: AppLanguage): String {
    return if (isTodayInDhaka(millis)) {
      if (language == AppLanguage.BANGLA) "আজ" else "Today"
    } else {
      formatDateMillis(millis, language)
    }
  }
}
