package com.example.data

data class ChipOption(
  val key: String,
  val labelBn: String,
  val labelEn: String,
) {
  fun label(language: AppLanguage): String = when (language) {
    AppLanguage.BANGLA -> labelBn
    AppLanguage.ENGLISH -> labelEn
  }
}

object ShopOptions {
  val paymentMethods: List<ChipOption> = listOf(
    ChipOption(key = "bkash", labelBn = "বিকাশ", labelEn = "bKash"),
    ChipOption(key = "nagad", labelBn = "নগদ", labelEn = "Nagad"),
    ChipOption(key = "rocket", labelBn = "রকেট", labelEn = "Rocket"),
  )

  val shopTypes: List<ChipOption> = listOf(
    ChipOption(key = "grocery", labelBn = "মুদি", labelEn = "Grocery"),
    ChipOption(key = "pharmacy", labelBn = "ফার্মেসি", labelEn = "Pharmacy"),
    ChipOption(key = "clothing", labelBn = "পোশাক", labelEn = "Clothing"),
    ChipOption(key = "cosmetics", labelBn = "কসমেটিকস", labelEn = "Cosmetics"),
    ChipOption(key = "mobile", labelBn = "মোবাইল", labelEn = "Mobile"),
    ChipOption(key = "electronics", labelBn = "ইলেকট্রনিক্স", labelEn = "Electronics"),
    ChipOption(key = "hardware", labelBn = "হার্ডওয়্যার", labelEn = "Hardware"),
    ChipOption(key = "rod_cement", labelBn = "রড-সিমেন্ট", labelEn = "Rod & Cement"),
    ChipOption(key = "vegetable_fruit", labelBn = "সবজি-ফল", labelEn = "Veg & Fruit"),
    ChipOption(key = "fish_meat", labelBn = "মাছ-মাংস", labelEn = "Fish & Meat"),
    ChipOption(key = "hotel_tea", labelBn = "হোটেল-চা", labelEn = "Hotel & Tea"),
    ChipOption(key = "traders", labelBn = "ট্রেডার্স", labelEn = "Traders"),
    ChipOption(key = "other", labelBn = "অন্য", labelEn = "Other"),
  )

  fun shopTypeLabel(key: String, language: AppLanguage): String {
    return shopTypes.firstOrNull { it.key == key }?.label(language) ?: key
  }

  fun paymentMethodLabel(key: String, language: AppLanguage): String {
    return paymentMethods.firstOrNull { it.key == key }?.label(language) ?: key
  }
}

data class RegistrationCopy(
  val title: String,
  val subtitle: String,
  val ownerNameLabel: String,
  val shopNameLabel: String,
  val mobileNumberLabel: String,
  val paymentPromptLabel: String,
  val shopTypeLabel: String,
  val shopAddressLabel: String,
  val returningAccountNote: String,
  val continueButton: String,
  val validationMissingName: String,
  val validationMissingShopName: String,
  val validationMissingMobile: String,
  val saveErrorFallback: String,
  val shopInfoTitle: String,
  val editShopInfoButton: String,
  val shopNameRow: String,
  val shopTypeRow: String,
  val mobileRow: String,
  val paymentsRow: String,
  val addressRow: String,
  val notProvided: String,
)

fun registrationCopyFor(language: AppLanguage): RegistrationCopy = when (language) {
  AppLanguage.BANGLA -> RegistrationCopy(
    title = "একটি অ্যাকাউন্ট তৈরি করুন",
    subtitle = "শুরু করতে নিচের তথ্য দিন (Google থেকে নাম ভরা আছে)",
    ownerNameLabel = "আপনার নাম কী?",
    shopNameLabel = "আপনার দোকানের নাম কী?",
    mobileNumberLabel = "আপনার মোবাইল নাম্বার?",
    paymentPromptLabel = "এই নাম্বারে কাস্টমার টাকা পাঠাবে?",
    shopTypeLabel = "আপনার দোকানের ধরন কোনটি?",
    shopAddressLabel = "আপনার দোকানের ঠিকানা?",
    returningAccountNote = "আগে অ্যাকাউন্ট থাকলে এই ধাপ আসবে না, সরাসরি হিসাব ফিরে আসবে",
    continueButton = "চালিয়ে যান",
    validationMissingName = "অনুগ্রহ করে আপনার নাম লিখুন।",
    validationMissingShopName = "অনুগ্রহ করে আপনার দোকানের নাম লিখুন।",
    validationMissingMobile = "অনুগ্রহ করে সঠিক মোবাইল নাম্বার লিখুন।",
    saveErrorFallback = "তথ্য সংরক্ষণ করা যায়নি। ইন্টারনেট সংযোগ দেখে আবার চেষ্টা করুন।",
    shopInfoTitle = "দোকানের তথ্য",
    editShopInfoButton = "দোকানের তথ্য পরিবর্তন করুন",
    shopNameRow = "দোকানের নাম",
    shopTypeRow = "ধরন",
    mobileRow = "মোবাইল",
    paymentsRow = "টাকা পাঠানোর মাধ্যম",
    addressRow = "ঠিকানা",
    notProvided = "দেওয়া হয়নি",
  )

  AppLanguage.ENGLISH -> RegistrationCopy(
    title = "Create an Account",
    subtitle = "Enter the details below to get started (name prefilled from Google)",
    ownerNameLabel = "What is your name?",
    shopNameLabel = "What is your shop name?",
    mobileNumberLabel = "What is your mobile number?",
    paymentPromptLabel = "Will customers send money to this number?",
    shopTypeLabel = "What type of shop do you run?",
    shopAddressLabel = "What is your shop address?",
    returningAccountNote = "Returning accounts skip this step and restore all records directly",
    continueButton = "Continue",
    validationMissingName = "Please enter your name.",
    validationMissingShopName = "Please enter your shop name.",
    validationMissingMobile = "Please enter a valid mobile number.",
    saveErrorFallback = "Unable to save your shop details. Please check your connection and try again.",
    shopInfoTitle = "Shop Details",
    editShopInfoButton = "Edit Shop Details",
    shopNameRow = "Shop Name",
    shopTypeRow = "Category",
    mobileRow = "Mobile",
    paymentsRow = "Payment Methods",
    addressRow = "Address",
    notProvided = "Not provided",
  )
}
