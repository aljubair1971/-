# হিসাব খাতা (Hisab Khata)

দোকানের বাকি, নগদ লেনদেন, আয়-খরচ, স্টকের হিসাব, কেনার তালিকা, কাজের খাতা ও প্রতিবেদন রাখার আধুনিক Android অ্যাপ (Kotlin + Jetpack Compose + Material 3 + Firebase)।

## APK ডাউনলোড (GitHub Releases)

প্রতিবার `main` বা `master` ব্রাঞ্চে কোড পুশ হলে GitHub Actions স্বয়ংক্রিয়ভাবে **APK** তৈরি করে **Releases** পাতায় আপলোড করে:

1. এই রিপোজিটরির ডানপাশে **Releases** সেকশনে যান।
2. **হিসাব খাতা (Latest APK)**-এর নিচে **Assets** থেকে `HisabKhata-debug.apk` ডাউনলোড করুন।
3. ফোনে ইনস্টল করুন।

## Firebase ও Google Sign-In চালু করতে (ঐচ্ছিক কিন্তু সুপারিশকৃত)

GitHub-এ তৈরি হওয়া APK-তে Google Sign-In ও ক্লাউড সিঙ্ক চালু রাখতে রিপোজিটরির **Settings → Secrets and variables → Actions** এ নিচের দুটি সিক্রেট যোগ করুন:

- `GOOGLE_SERVICES_JSON`: আপনার Firebase প্রোজেক্টের `app/google-services.json` ফাইলের পুরো কনটেন্ট।
- `DEBUG_KEYSTORE_BASE64`: আপনার `debug.keystore.base64` ফাইলের কনটেন্ট (যাতে SHA-1 সিগনেচার মিলে থাকে)।

সিক্রেটগুলো না দিলেও অ্যাপটি ক্র্যাশ ছাড়া বিল্ড ও ওপেন হবে, তবে Google Sign-In ব্যবহারের জন্য `GOOGLE_SERVICES_JSON` প্রয়োজন।

## লোকাল বিল্ড

```bash
./gradlew assembleDebug
```
