package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AddPartyCopy(
  // Screen 1: নতুন যোগ
  val addNewTitle: String,
  val pickFromPhonebook: String,
  val nameAndPhotoLabel: String,
  val mobileLabel: String,
  val addressLabel: String,
  val saveButton: String,
  val orDivider: String,
  val batchCardTitle: String,
  val batchCardSubtitle: String,
  // Sheet 2: ক্রেতার ছবি
  val customerPhotoTitle: String,
  val supplierPhotoTitle: String,
  val takePhotoCamera: String,
  val chooseFromGallery: String,
  // Dialog 3: কন্টাক্টের অনুমতি দরকার
  val contactsPermTitle: String,
  val contactsPermBody: String,
  val cancelButton: String,
  val openSettingsButton: String,
  // Screen 4 & 5: পুরোনো খাতা তুলুন
  val oldLedgerTitle: String,
  val tabCustomer: String,
  val tabSupplier: String,
  val selectedCountLabel: (Int) -> String,
  val enterAmountButton: String,
  val allowContactsPrompt: String,
  val allowContactsButton: String,
  val noContactsFound: String,
  // Screen 6: পুরোনো দেনা লিখুন
  val writeOldDueTitle: String,
  val totalOldDueLabel: (Int) -> String,
  val todayLabel: String,
  val saveShortButton: String,
  val addManualPersonButton: String,
  val oldDueHelperHint: String,
  val oldDueNotePrefix: String,
  // Sheet 7: পুরোনো দেনা-এর তারিখ
  val oldDueDateTitle: String,
  val noFutureDateHint: String,
  val weekdays: List<String>,
  // Sheet 8: ফোনবুকে নেই এমন কেউ
  val manualPersonTitle: String,
  val nameLabel: String,
  val mobileOptionalLabel: String,
  val oldDueLabel: String,
  val addAnotherButton: String,
  val addPersonButton: String,
  // Screen 9: ফোনবুক থেকে নিন
  val phonebookPickerTitle: String,
)

fun addPartyCopyFor(language: AppLanguage): AddPartyCopy = when (language) {
  AppLanguage.BANGLA -> AddPartyCopy(
    addNewTitle = "নতুন যোগ",
    pickFromPhonebook = "ফোনবুক থেকে নিন",
    nameAndPhotoLabel = "নাম ও ছবি",
    mobileLabel = "মোবাইল নাম্বার (যোগাযোগের জন্য)",
    addressLabel = "পরিচয় বা ঠিকানা (ঐচ্ছিক)",
    saveButton = "সংরক্ষণ করুন",
    orDivider = "অথবা",
    batchCardTitle = "পুরোনো খাতা একসাথে তুলুন",
    batchCardSubtitle = "অনেকজনের আগের বাকি এক পাতায়",
    customerPhotoTitle = "ক্রেতার ছবি",
    supplierPhotoTitle = "সরবরাহকারীর ছবি",
    takePhotoCamera = "ক্যামেরায় ছবি তুলুন",
    chooseFromGallery = "গ্যালারি থেকে নিন",
    contactsPermTitle = "কন্টাক্টের অনুমতি দরকার",
    contactsPermBody = "ফোনের সেটিংস → অনুমতি → কন্টাক্ট চালু করুন।",
    cancelButton = "বাতিল",
    openSettingsButton = "সেটিংস খুলুন",
    oldLedgerTitle = "পুরোনো খাতা তুলুন",
    tabCustomer = "ক্রেতা",
    tabSupplier = "সরবরাহকারী",
    selectedCountLabel = { n -> "${formatNumberFor(n, AppLanguage.BANGLA)} জন বাছা" },
    enterAmountButton = "টাকা লিখুন",
    allowContactsPrompt = "ফোনবুক থেকে নাম নিতে কন্টাক্টের অনুমতি দিন, অথবা + চেপে নিজে যোগ করুন।",
    allowContactsButton = "অনুমতি দিন",
    noContactsFound = "কোনো কন্টাক্ট পাওয়া যায়নি",
    writeOldDueTitle = "পুরোনো দেনা লিখুন",
    totalOldDueLabel = { n -> "মোট পুরোনো দেনা · ${formatNumberFor(n, AppLanguage.BANGLA)} জন" },
    todayLabel = "আজ",
    saveShortButton = "সংরক্ষণ",
    addManualPersonButton = "ফোনবুকে নেই এমন কাউকে যোগ",
    oldDueHelperHint = "× চাপলে তালিকা থেকে বাদ · ফাঁকা ঘর বাদ পড়বে",
    oldDueNotePrefix = "পুরোনো দেনা",
    oldDueDateTitle = "পুরোনো দেনা-এর তারিখ",
    noFutureDateHint = "ভবিষ্যতের তারিখ বাছা যাবে না",
    weekdays = listOf("শ", "র", "সো", "ম", "বু", "বৃ", "শু"),
    manualPersonTitle = "ফোনবুকে নেই এমন কেউ",
    nameLabel = "নাম",
    mobileOptionalLabel = "মোবাইল (না থাকলে ফাঁকা)",
    oldDueLabel = "পুরোনো দেনা",
    addAnotherButton = "+ আরেকজন",
    addPersonButton = "যোগ করুন",
    phonebookPickerTitle = "ফোনবুক থেকে নিন",
  )

  AppLanguage.ENGLISH -> AddPartyCopy(
    addNewTitle = "Add new",
    pickFromPhonebook = "Pick from phonebook",
    nameAndPhotoLabel = "Name & photo",
    mobileLabel = "Mobile number (for contact)",
    addressLabel = "Identity or address (optional)",
    saveButton = "Save",
    orDivider = "OR",
    batchCardTitle = "Import old ledger together",
    batchCardSubtitle = "Add everyone's previous dues on one page",
    customerPhotoTitle = "Customer photo",
    supplierPhotoTitle = "Supplier photo",
    takePhotoCamera = "Take photo with camera",
    chooseFromGallery = "Choose from gallery",
    contactsPermTitle = "Contacts permission needed",
    contactsPermBody = "Open phone Settings → Permissions → turn on Contacts.",
    cancelButton = "Cancel",
    openSettingsButton = "Open Settings",
    oldLedgerTitle = "Import old ledger",
    tabCustomer = "Customer",
    tabSupplier = "Supplier",
    selectedCountLabel = { n -> "$n selected" },
    enterAmountButton = "Enter amount",
    allowContactsPrompt = "Allow Contacts to pick from your phonebook, or tap + to add manually.",
    allowContactsButton = "Allow",
    noContactsFound = "No contacts found",
    writeOldDueTitle = "Write old dues",
    totalOldDueLabel = { n -> "Total old dues · $n" },
    todayLabel = "Today",
    saveShortButton = "Save",
    addManualPersonButton = "Add someone not in phonebook",
    oldDueHelperHint = "Tap × to remove · empty amounts are skipped",
    oldDueNotePrefix = "Old due",
    oldDueDateTitle = "Old due date",
    noFutureDateHint = "Future dates cannot be selected",
    weekdays = listOf("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr"),
    manualPersonTitle = "Someone not in phonebook",
    nameLabel = "Name",
    mobileOptionalLabel = "Mobile (leave blank if none)",
    oldDueLabel = "Old due",
    addAnotherButton = "+ Another",
    addPersonButton = "Add",
    phonebookPickerTitle = "Pick from phonebook",
  )
}

fun formatMonthYear(year: Int, monthZeroBased: Int, language: AppLanguage): String {
  val cal = Calendar.getInstance().apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, monthZeroBased)
    set(Calendar.DAY_OF_MONTH, 1)
  }
  return if (language == AppLanguage.BANGLA) {
    val bnMonths = listOf(
      "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
      "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
    )
    "${bnMonths.getOrElse(monthZeroBased) { "" }} ${year.toString().toBanglaDigits()}"
  } else {
    SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(Date(cal.timeInMillis))
  }
}

fun isSameDay(millisA: Long, millisB: Long): Boolean {
  val a = Calendar.getInstance().apply { timeInMillis = millisA }
  val b = Calendar.getInstance().apply { timeInMillis = millisB }
  return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
    a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

private val BangladeshTimeZone: java.util.TimeZone = java.util.TimeZone.getTimeZone("Asia/Dhaka")

fun formatTransactionDateTimeAndAge(timestampMillis: Long?, language: AppLanguage): String {
  val safeMillis = if (timestampMillis != null && timestampMillis > 0L) {
    timestampMillis
  } else {
    System.currentTimeMillis()
  }
  val cal = Calendar.getInstance(BangladeshTimeZone).apply { timeInMillis = safeMillis }
  val nowCal = Calendar.getInstance(BangladeshTimeZone)

  val datePart = formatDateMillis(safeMillis, language)
  val sameYear = cal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
  val yearPart = if (sameYear) {
    ""
  } else {
    val yr = cal.get(Calendar.YEAR).toString()
    if (language == AppLanguage.BANGLA) " ${yr.toBanglaDigits()}" else " $yr"
  }

  val hour24 = cal.get(Calendar.HOUR_OF_DAY)
  val hour12 = when {
    hour24 == 0 -> 12
    hour24 > 12 -> hour24 - 12
    else -> hour24
  }
  val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
  val timePart = if (language == AppLanguage.BANGLA) {
    val period = when (hour24) {
      in 4..11 -> "সকাল"
      in 12..14 -> "দুপুর"
      in 15..17 -> "বিকাল"
      in 18..19 -> "সন্ধ্যা"
      else -> "রাত"
    }
    "$period ${hour12.toString().toBanglaDigits()}:${minute.toBanglaDigits()}"
  } else {
    val amPm = if (hour24 < 12) "AM" else "PM"
    "$hour12:$minute $amPm"
  }

  // Calculate calendar day difference in Bangladesh time (Asia/Dhaka)
  val txMidnight = Calendar.getInstance(BangladeshTimeZone).apply {
    timeInMillis = safeMillis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  val todayMidnight = Calendar.getInstance(BangladeshTimeZone).apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }
  val diffDays = ((todayMidnight.timeInMillis - txMidnight.timeInMillis) / 86_400_000L)
    .toInt()
    .coerceAtLeast(0)

  val agePart = when {
    diffDays == 0 -> if (language == AppLanguage.BANGLA) "আজ" else "Today"
    diffDays == 1 -> if (language == AppLanguage.BANGLA) "১ দিন আগে" else "1 day ago"
    language == AppLanguage.BANGLA -> "${formatNumberFor(diffDays, language)} দিন আগে"
    else -> "$diffDays days ago"
  }

  return "$datePart$yearPart · $timePart ($agePart)"
}

fun formatPhoneForLanguage(phone: String, language: AppLanguage): String =
  if (language == AppLanguage.BANGLA) phone.toBanglaDigits() else phone

/**
 * Evaluates a basic arithmetic expression entered with Bengali/English digits and + − × ÷ % operators.
 */
fun evaluateCalculatorExpression(raw: String): Double {
  val normalized = raw
    .map { ch ->
      when (ch) {
        '০' -> '0'; '১' -> '1'; '২' -> '2'; '৩' -> '3'; '৪' -> '4'
        '৫' -> '5'; '৬' -> '6'; '৭' -> '7'; '৮' -> '8'; '৯' -> '9'
        '×', 'x', 'X' -> '*'
        '÷' -> '/'
        '−', '–' -> '-'
        else -> ch
      }
    }
    .joinToString("")
    .replace(Regex("\\s+"), "")
    .trimEnd('+', '-', '*', '/', '.')

  if (normalized.isBlank()) return 0.0
  // Handle percentage shorthand cleanly: "200%" -> 2, "100+10%" -> 100+10
  return try {
    val tokens = mutableListOf<String>()
    var i = 0
    while (i < normalized.length) {
      val c = normalized[i]
      if (c.isDigit() || c == '.') {
        val start = i
        while (i < normalized.length && (normalized[i].isDigit() || normalized[i] == '.')) i++
        tokens.add(normalized.substring(start, i))
      } else if (c == '%') {
        val prev = tokens.removeLastOrNull()?.toDoubleOrNull() ?: 0.0
        tokens.add((prev / 100.0).toString())
        i++
      } else if (c in listOf('+', '-', '*', '/')) {
        tokens.add(c.toString())
        i++
      } else {
        i++
      }
    }
    if (tokens.isEmpty()) return 0.0

    // Pass 1: * and /
    val pass1 = mutableListOf<String>()
    var idx = 0
    while (idx < tokens.size) {
      val t = tokens[idx]
      if ((t == "*" || t == "/") && pass1.isNotEmpty() && idx + 1 < tokens.size) {
        val lhs = pass1.removeLast().toDoubleOrNull() ?: 0.0
        val rhs = tokens[idx + 1].toDoubleOrNull() ?: 0.0
        val res = if (t == "*") lhs * rhs else if (rhs != 0.0) lhs / rhs else 0.0
        pass1.add(res.toString())
        idx += 2
      } else {
        pass1.add(t)
        idx++
      }
    }

    // Pass 2: + and -
    var total = pass1.firstOrNull()?.toDoubleOrNull() ?: 0.0
    var p = 1
    while (p + 1 < pass1.size) {
      val op = pass1[p]
      val rhs = pass1[p + 1].toDoubleOrNull() ?: 0.0
      total = when (op) {
        "+" -> total + rhs
        "-" -> total - rhs
        else -> total
      }
      p += 2
    }
    total.coerceAtLeast(0.0)
  } catch (_: Exception) {
    0.0
  }
}

fun formatCalcNumber(value: Double): String {
  if (value <= 0.0) return ""
  return if (value % 1.0 == 0.0) {
    value.toLong().toString()
  } else {
    String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
  }
}
