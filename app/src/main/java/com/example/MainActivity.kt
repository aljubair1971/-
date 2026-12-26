package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppLanguage
import com.example.data.SettingsStore
import com.example.data.ShopRepository
import com.example.data.UserProfile
import com.example.data.UserProfileRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.isFirebaseInitialized
import com.example.data.signOutUser
import com.example.ui.components.LocalSuccessFeedback
import com.example.ui.components.SuccessFeedbackHost
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ShopRegistrationScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HisabKhataTheme
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.ShopDashboardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class EntryRoute {
  SPLASH,
  ONBOARDING,
  SIGN_IN,
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val appFontScale by SettingsStore.fontScale.collectAsState()
      val baseDensity = LocalDensity.current
      val scaledDensity = remember(baseDensity, appFontScale) {
        Density(
          density = baseDensity.density,
          fontScale = baseDensity.fontScale * appFontScale.scaleFactor,
        )
      }
      CompositionLocalProvider(LocalDensity provides scaledDensity) {
        HisabKhataTheme {
          SuccessFeedbackHost {
            HisabKhataRoot()
          }
        }
      }
    }
  }
}

@Composable
private fun HisabKhataRoot() {
  val context = LocalContext.current
  val appContext = remember(context) { context.applicationContext }
  val scope = rememberCoroutineScope()
  val feedback = LocalSuccessFeedback.current

  var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
  var credentialManager by remember { mutableStateOf<CredentialManager?>(null) }
  var userProfileRepository by remember { mutableStateOf<UserProfileRepository?>(null) }
  var langPrefs by remember { mutableStateOf<android.content.SharedPreferences?>(null) }
  var servicesReady by remember { mutableStateOf(false) }

  var selectedLanguage by rememberSaveable { mutableStateOf(AppLanguage.BANGLA) }
  val updateLanguage: (AppLanguage) -> Unit = { lang ->
    selectedLanguage = lang
    val existingPrefs = langPrefs
    if (existingPrefs != null) {
      existingPrefs.edit().putString("selected_language", lang.name).apply()
    } else {
      scope.launch(Dispatchers.IO) {
        appContext
          .getSharedPreferences("hisab_khata_prefs", android.content.Context.MODE_PRIVATE)
          .edit()
          .putString("selected_language", lang.name)
          .apply()
      }
    }
  }
  var entryRoute by rememberSaveable { mutableStateOf(EntryRoute.SPLASH) }
  var showOnboardingPreview by rememberSaveable { mutableStateOf(false) }

  var loadedProfile by remember { mutableStateOf<UserProfile?>(null) }
  var isProfileLoaded by remember { mutableStateOf(false) }
  var profileLoadError by remember { mutableStateOf<String?>(null) }
  var profileRetryTick by remember { mutableIntStateOf(0) }
  var isEditingRegistration by rememberSaveable { mutableStateOf(false) }

  // Warm up SharedPreferences, Firebase Auth, Firestore, and CredentialManager strictly
  // AFTER the first frame is drawn & synced so SurfaceSyncGroup never times out.
  LaunchedEffect(Unit) {
    withFrameNanos { }
    withFrameNanos { }

    val (prefs, savedLangName, authInstance, repo) = withContext(Dispatchers.IO) {
      SettingsStore.init(appContext)
      val sp = appContext.getSharedPreferences("hisab_khata_prefs", android.content.Context.MODE_PRIVATE)
      val saved = sp.getString("selected_language", AppLanguage.BANGLA.name)
      val firebaseReady = isFirebaseInitialized(appContext)
      val auth = if (firebaseReady) runCatching { Firebase.auth }.getOrNull() else null
      val profileRepo = if (firebaseReady && auth != null) {
        runCatching { UserProfileRepository(appContext) }.getOrNull()
      } else {
        null
      }
      StartupDeps(sp, saved, auth, profileRepo)
    }

    langPrefs = prefs
    AppLanguage.entries.firstOrNull { it.name == savedLangName }?.let {
      selectedLanguage = it
    }
    userProfileRepository = repo
    currentUser = authInstance?.currentUser

    val cm = runCatching { CredentialManager.create(context) }.getOrNull()
    credentialManager = cm
    servicesReady = true

    if (authInstance != null) {
      // Begin observing auth state after services are initialized
      launch {
        authInstance.authStateFlow().collect { user ->
          currentUser = user
        }
      }

      // Attempt silent Google sign-in in the background while splash plays
      if (cm != null && repo != null) {
        attemptAutoSignIn(
          context = context,
          credentialManager = cm,
          onAuthSuccess = { user ->
            currentUser = user
          },
          onUnauthenticated = {},
          scope = scope,
        )
      }
    }
  }

  // Whenever signed-in user changes, fetch their shop registration status from Firestore
  LaunchedEffect(currentUser?.uid, servicesReady, profileRetryTick) {
    val repo = userProfileRepository ?: return@LaunchedEffect
    val activeUser = currentUser
    if (activeUser == null) {
      loadedProfile = null
      isProfileLoaded = false
      profileLoadError = null
      isEditingRegistration = false
    } else {
      isProfileLoaded = false
      profileLoadError = null
      val fetchResult = repo.fetchUserProfile(activeUser.uid)
      if (fetchResult.isSuccess) {
        val existingProfile = fetchResult.getOrNull()
        if (existingProfile != null) {
          loadedProfile = existingProfile
        } else {
          val syncResult = repo.syncSignedInProfile(activeUser, selectedLanguage)
          if (syncResult.isSuccess) {
            loadedProfile = syncResult.getOrNull()
          } else {
            profileLoadError = if (selectedLanguage == AppLanguage.BANGLA) {
              "ডাটাবেসের সাথে সংযোগ করা যায়নি। ইন্টারনেট ও Firebase ডাটাবেস কনফিগারেশন যাচাই করে আবার চেষ্টা করুন।"
            } else {
              "Could not connect to the database. Please check your internet connection and Firebase database configuration, then retry."
            }
          }
        }
      } else {
        profileLoadError = if (selectedLanguage == AppLanguage.BANGLA) {
          "ডাটাবেসের সাথে সংযোগ করা যায়নি (অফলাইন)। ইন্টারনেট ও Firebase ডাটাবেস কনফিগারেশন যাচাই করে আবার চেষ্টা করুন।"
        } else {
          "Could not connect to the database (offline). Please check your internet connection and Firebase database configuration, then retry."
        }
      }
      isProfileLoaded = true
    }
  }

  val user = currentUser
  val repo = userProfileRepository
  if (user != null && repo != null && !showOnboardingPreview && entryRoute != EntryRoute.SPLASH) {
    key(user.uid) {
      when {
        !isProfileLoaded -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(SurfaceWhite),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator(
              color = EmeraldPrimary,
              strokeWidth = 3.dp,
              modifier = Modifier.size(36.dp),
            )
          }
        }

        profileLoadError != null -> {
          val errorMsg = profileLoadError.orEmpty()
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(SurfaceWhite)
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = if (selectedLanguage == AppLanguage.BANGLA) "ডাটাবেস অফলাইন" else "Database offline",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp),
              )
              Spacer(modifier = Modifier.height(16.dp))
              Text(
                text = if (selectedLanguage == AppLanguage.BANGLA) "ডাটাবেসে সংযোগ হয়নি" else "Database unavailable",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = errorMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(24.dp))
              Button(
                onClick = { profileRetryTick += 1 },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("profile_retry_button"),
              ) {
                Text(
                  text = if (selectedLanguage == AppLanguage.BANGLA) "আবার চেষ্টা করুন" else "Retry",
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              TextButton(
                onClick = {
                  val cm = credentialManager
                  if (cm != null) {
                    signOutUser(
                      credentialManager = cm,
                      scope = scope,
                      onSignOutComplete = {
                        loadedProfile = null
                        isProfileLoaded = false
                        profileLoadError = null
                        isEditingRegistration = false
                        showOnboardingPreview = false
                        entryRoute = EntryRoute.SIGN_IN
                      },
                    )
                  }
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("profile_signout_button"),
              ) {
                Text(
                  text = if (selectedLanguage == AppLanguage.BANGLA) "সাইন আউট" else "Sign Out",
                )
              }
            }
          }
        }

        isEditingRegistration || loadedProfile?.registrationCompleted != true -> {
          ShopRegistrationScreen(
            user = user,
            initialProfile = loadedProfile,
            selectedLanguage = selectedLanguage,
            userProfileRepository = repo,
            isEditingExisting = isEditingRegistration,
            onCancelEdit = if (isEditingRegistration) {
              { isEditingRegistration = false }
            } else {
              null
            },
            onRegistrationSaved = { savedProfile ->
              val msg = if (selectedLanguage == AppLanguage.BANGLA) "সংরক্ষণ হয়েছে" else "Saved"
              feedback.show(msg) {
                loadedProfile = savedProfile
                isEditingRegistration = false
              }
            },
          )
        }

        else -> {
          val dashboardViewModel: ShopDashboardViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
              initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                  "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ShopDashboardViewModel(ShopRepository(db), user.uid)
              }
            },
          )

          MainDashboardScreen(
            user = user,
            profile = loadedProfile,
            viewModel = dashboardViewModel,
            selectedLanguage = selectedLanguage,
            onLanguageSelected = updateLanguage,
            onEditShopInfo = { isEditingRegistration = true },
            onReplayOnboarding = {
              entryRoute = EntryRoute.ONBOARDING
              showOnboardingPreview = true
            },
            onSignedOut = {
              loadedProfile = null
              isProfileLoaded = false
              isEditingRegistration = false
              showOnboardingPreview = false
              entryRoute = EntryRoute.SIGN_IN
            },
          )
        }
      }
    }
  } else {
    Crossfade(
      targetState = entryRoute,
      animationSpec = tween(durationMillis = 280),
      label = "entry_route_transition",
    ) { route ->
      when (route) {
        EntryRoute.SPLASH -> {
          SplashScreen(
            onSplashFinished = {
              entryRoute = EntryRoute.ONBOARDING
            },
          )
        }

        EntryRoute.ONBOARDING -> {
          OnboardingScreen(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = updateLanguage,
            onProceedToSignIn = {
              if (currentUser != null && showOnboardingPreview) {
                showOnboardingPreview = false
              }
              entryRoute = EntryRoute.SIGN_IN
            },
          )
        }

        EntryRoute.SIGN_IN -> {
          SignInScreen(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = updateLanguage,
            onBackToOnboarding = {
              entryRoute = EntryRoute.ONBOARDING
            },
            onAuthSuccess = {
              showOnboardingPreview = false
            },
          )
        }
      }
    }
  }
}

private data class StartupDeps(
  val prefs: android.content.SharedPreferences,
  val savedLangName: String?,
  val auth: com.google.firebase.auth.FirebaseAuth?,
  val profileRepository: UserProfileRepository?,
)
