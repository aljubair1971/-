package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class TxAttachment(
  val pathOrUri: String,
  val name: String,
  val isImage: Boolean,
)

/**
 * Local per-transaction attachment storage using zero-permission photo picker
 * copies (internal filesDir) and persistable OpenDocument URIs.
 */
object TransactionAttachmentStore {
  private const val PREFS_NAME = "hisab_khata_tx_attachments"
  private const val MAX_COPY_BYTES = 15L * 1024L * 1024L

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun getAttachments(context: Context, txId: String): List<TxAttachment> {
    if (txId.isBlank()) return emptyList()
    val raw = prefs(context).getString(txId, null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val path = obj.optString("pathOrUri")
          val name = obj.optString("name")
          val isImage = obj.optBoolean("isImage", false)
          if (path.isNotBlank()) {
            add(TxAttachment(pathOrUri = path, name = name.ifBlank { "File" }, isImage = isImage))
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveAttachments(context: Context, txId: String, list: List<TxAttachment>) {
    if (txId.isBlank()) return
    val arr = JSONArray()
    list.forEach { item ->
      arr.put(
        JSONObject().apply {
          put("pathOrUri", item.pathOrUri)
          put("name", item.name)
          put("isImage", item.isImage)
        },
      )
    }
    prefs(context).edit().putString(txId, arr.toString()).apply()
  }

  fun copyPickedImage(context: Context, txId: String, uri: Uri): TxAttachment? {
    if (txId.isBlank()) return null
    val appCtx = context.applicationContext
    val dir = File(appCtx.filesDir, "tx_attachments").apply { mkdirs() }
    val fileName = "${txId}_${System.currentTimeMillis()}.jpg"
    val target = File(dir, fileName)
    return runCatching {
      val input = appCtx.contentResolver.openInputStream(uri) ?: return null
      var total = 0L
      input.use { inStream ->
        FileOutputStream(target).use { outStream ->
          val buffer = ByteArray(8192)
          while (true) {
            val read = inStream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_COPY_BYTES) {
              target.delete()
              return null
            }
            outStream.write(buffer, 0, read)
          }
        }
      }
      val displayName = queryDisplayName(appCtx, uri) ?: "Photo"
      val attachment = TxAttachment(
        pathOrUri = target.absolutePath,
        name = displayName,
        isImage = true,
      )
      val current = getAttachments(appCtx, txId)
      saveAttachments(appCtx, txId, current + attachment)
      attachment
    }.getOrNull()
  }

  fun addDocumentUri(context: Context, txId: String, uri: Uri): TxAttachment? {
    if (txId.isBlank()) return null
    val appCtx = context.applicationContext
    runCatching {
      appCtx.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    }
    val displayName = queryDisplayName(appCtx, uri) ?: "Document"
    val mime = runCatching { appCtx.contentResolver.getType(uri) }.getOrNull().orEmpty()
    val attachment = TxAttachment(
      pathOrUri = uri.toString(),
      name = displayName,
      isImage = mime.startsWith("image/"),
    )
    val current = getAttachments(appCtx, txId)
    saveAttachments(appCtx, txId, current + attachment)
    return attachment
  }

  fun removeAttachment(context: Context, txId: String, attachment: TxAttachment) {
    val appCtx = context.applicationContext
    val remaining = getAttachments(appCtx, txId).filterNot { it.pathOrUri == attachment.pathOrUri }
    saveAttachments(appCtx, txId, remaining)
    if (!attachment.pathOrUri.startsWith("content://")) {
      runCatching { File(attachment.pathOrUri).delete() }
    }
  }

  fun clearForTransaction(context: Context, txId: String) {
    if (txId.isBlank()) return
    val appCtx = context.applicationContext
    getAttachments(appCtx, txId).forEach { att ->
      if (!att.pathOrUri.startsWith("content://")) {
        runCatching { File(att.pathOrUri).delete() }
      }
    }
    prefs(appCtx).edit().remove(txId).apply()
  }

  private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
          } else null
        }
    }.getOrNull()
  }
}
