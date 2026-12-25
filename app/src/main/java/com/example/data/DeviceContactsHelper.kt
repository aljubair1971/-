package com.example.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class DeviceContact(
  val id: String,
  val name: String,
  val phone: String,
)

data class BatchPartyEntry(
  val name: String,
  val mobile: String,
  val address: String,
  val openingDue: Double,
)

fun hasReadContactsPermission(context: Context): Boolean =
  ContextCompat.checkSelfPermission(
    context,
    Manifest.permission.READ_CONTACTS,
  ) == PackageManager.PERMISSION_GRANTED

fun openAppSettings(context: Context) {
  val intent = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.fromParts("package", context.packageName, null),
  ).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(intent)
}

suspend fun loadDeviceContacts(context: Context): List<DeviceContact> = withContext(Dispatchers.IO) {
  if (!hasReadContactsPermission(context)) return@withContext emptyList()
  val result = mutableListOf<DeviceContact>()
  val seen = HashSet<String>()
  val projection = arrayOf(
    ContactsContract.CommonDataKinds.Phone._ID,
    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
    ContactsContract.CommonDataKinds.Phone.NUMBER,
  )
  try {
    context.contentResolver.query(
      ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
      projection,
      null,
      null,
      "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC",
    )?.use { cursor ->
      val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
      val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
      val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
      while (cursor.moveToNext()) {
        val rawId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
        val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
        val phone = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty().trim() else ""
        if (phone.isBlank()) continue
        val displayName = name.ifBlank { phone }
        val dedupeKey = "$displayName|${phone.replace(Regex("\\s+"), "")}"
        if (seen.add(dedupeKey)) {
          result.add(
            DeviceContact(
              id = rawId.ifBlank { dedupeKey },
              name = displayName,
              phone = phone,
            ),
          )
        }
      }
    }
  } catch (_: SecurityException) {
    return@withContext emptyList()
  } catch (_: Exception) {
    return@withContext emptyList()
  }
  result
}

/**
 * Persists a customer/supplier photo locally inside app filesDir without requiring storage permissions.
 */
object PartyPhotoStore {
  private const val PREFS_NAME = "party_local_photos"

  fun saveBitmap(context: Context, bitmap: Bitmap): String? = try {
    val dir = File(context.filesDir, "party_photos").apply { mkdirs() }
    val file = File(dir, "party_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
    }
    file.absolutePath
  } catch (_: Exception) {
    null
  }

  fun saveFromUri(context: Context, uri: Uri): String? = try {
    val dir = File(context.filesDir, "party_photos").apply { mkdirs() }
    val file = File(dir, "party_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
      FileOutputStream(file).use { output -> input.copyTo(output) }
    } ?: return null
    file.absolutePath
  } catch (_: Exception) {
    null
  }

  fun attachPhoto(context: Context, partyId: String, localPath: String) {
    if (partyId.isBlank() || localPath.isBlank()) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(partyId, localPath)
      .apply()
  }

  fun getPhotoPath(context: Context, partyId: String): String? {
    if (partyId.isBlank()) return null
    val path = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(partyId, null) ?: return null
    return path.takeIf { File(it).exists() }
  }
}
