package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val language: String = AppLanguage.BANGLA.name,
  val registrationCompleted: Boolean = false,
  val shopName: String = "",
  val mobileNumber: String = "",
  val paymentMethods: List<String> = emptyList(),
  val shopType: String = "",
  val shopAddress: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
    ?: causes.firstOrNull { it !is CancellationException }
    ?: exception

  val currentUser = FirebaseAuth.getInstance().currentUser
  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("email", provider.email)
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("userId", currentUser?.uid)
    put("email", currentUser?.email)
    put("emailVerified", currentUser?.isEmailVerified)
    put("tenantId", currentUser?.tenantId)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorInfoJson = JSONObject().apply {
    put("error", rootError.message ?: rootError.toString())
    put("operationType", operationType.value)
    put("path", path)
    put("authInfo", authInfoJson)
  }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

class UserProfileRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private val auth: FirebaseAuth = FirebaseAuth.getInstance()

  suspend fun fetchUserProfile(uid: String): Result<UserProfile?> {
    val path = "users/$uid"
    return try {
      val currentUid = auth.currentUser?.uid
        ?: throw IllegalStateException("User must be signed in with Google before reading profile.")
      check(currentUid == uid) { "Signed-in user mismatch." }

      val snapshot = db.collection("users").document(currentUid).get().await()
      val profile = if (snapshot.exists()) {
        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      } else {
        null
      }
      Result.success(profile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun syncSignedInProfile(
    user: FirebaseUser,
    language: AppLanguage,
  ): Result<UserProfile> {
    val path = "users/${user.uid}"
    return try {
      val currentUid = auth.currentUser?.uid
        ?: throw IllegalStateException("User must be signed in with Google before writing profile.")
      check(currentUid == user.uid) { "Signed-in user mismatch." }

      val docRef = db.collection("users").document(currentUid)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val createPayload = mapOf(
          "uid" to currentUid,
          "email" to (user.email ?: "").take(254),
          "displayName" to (user.displayName ?: "").take(120),
          "language" to language.name,
          "registrationCompleted" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createPayload).await()
      } else {
        val updatePayload = mapOf(
          "email" to (user.email ?: "").take(254),
          "displayName" to (existing.getString("displayName")?.takeIf { it.isNotBlank() } ?: (user.displayName ?: "")).take(120),
          "language" to language.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(updatePayload, SetOptions.merge()).await()
      }
      val fresh = docRef.get().await()
      val profile = fresh.toObject(
        UserProfile::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
      ) ?: UserProfile(
        uid = currentUid,
        email = user.email.orEmpty(),
        displayName = user.displayName.orEmpty(),
        language = language.name,
      )
      Result.success(profile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun saveShopRegistration(
    user: FirebaseUser,
    ownerName: String,
    shopName: String,
    mobileNumber: String,
    paymentMethods: List<String>,
    shopType: String,
    shopAddress: String,
    language: AppLanguage,
  ): Result<UserProfile> {
    val path = "users/${user.uid}"
    return try {
      val currentUid = auth.currentUser?.uid
        ?: throw IllegalStateException("User must be signed in with Google before saving shop registration.")
      check(currentUid == user.uid) { "Signed-in user mismatch." }

      val cleanName = ownerName.trim().take(120)
      val cleanShopName = shopName.trim().take(120)
      val cleanMobile = mobileNumber.trim().take(30)
      val cleanPayments = paymentMethods.distinct().take(3)
      val cleanShopType = shopType.trim().take(60)
      val cleanAddress = shopAddress.trim().take(240)
      val cleanEmail = (user.email ?: "").take(254)

      val docRef = db.collection("users").document(currentUid)
      val existing = docRef.get().await()

      if (!existing.exists()) {
        val createPayload = mapOf(
          "uid" to currentUid,
          "email" to cleanEmail,
          "displayName" to cleanName,
          "language" to language.name,
          "registrationCompleted" to true,
          "shopName" to cleanShopName,
          "mobileNumber" to cleanMobile,
          "paymentMethods" to cleanPayments,
          "shopType" to cleanShopType,
          "shopAddress" to cleanAddress,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createPayload).await()
      } else {
        val updatePayload = mapOf(
          "email" to cleanEmail,
          "displayName" to cleanName,
          "language" to language.name,
          "registrationCompleted" to true,
          "shopName" to cleanShopName,
          "mobileNumber" to cleanMobile,
          "paymentMethods" to cleanPayments,
          "shopType" to cleanShopType,
          "shopAddress" to cleanAddress,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(updatePayload, SetOptions.merge()).await()
      }

      val savedProfile = UserProfile(
        id = currentUid,
        uid = currentUid,
        email = cleanEmail,
        displayName = cleanName,
        language = language.name,
        registrationCompleted = true,
        shopName = cleanShopName,
        mobileNumber = cleanMobile,
        paymentMethods = cleanPayments,
        shopType = cleanShopType,
        shopAddress = cleanAddress,
      )
      Result.success(savedProfile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
