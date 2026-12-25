package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.AppLanguage
import com.example.data.copyFor
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.GoogleGLogo
import com.example.ui.components.HisabKhataLogoBadge
import com.example.ui.components.LanguageDropdownChip
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseUser

private enum class LegalSheetType {
  TERMS,
  PRIVACY,
}

/**
 * Screenshot 7 (image_b712b7ed.png): "চলুন শুরু করি" Google/Gmail Sign-In screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInScreen(
  selectedLanguage: AppLanguage,
  onLanguageSelected: (AppLanguage) -> Unit = {},
  onBackToOnboarding: () -> Unit,
  onAuthSuccess: (FirebaseUser) -> Unit,
) {
  val copy = copyFor(selectedLanguage)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) {
    runCatching { CredentialManager.create(context) }.getOrNull()
  }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var activeLegalSheet by remember { mutableStateOf<LegalSheetType?>(null) }

  BackHandler(enabled = !isLoading) {
    onBackToOnboarding()
  }

  Scaffold(
    containerColor = SurfaceWhite,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top bar with small Hisab Khata logo + close button on left and language switch on right
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onBackToOnboarding,
            enabled = !isLoading,
            modifier = Modifier.testTag("signin_close_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = copy.closeLabel,
              tint = InkDark,
              modifier = Modifier.size(26.dp),
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          HisabKhataLogoBadge(size = 36.dp, cornerRadius = 10.dp)
        }
        LanguageDropdownChip(
          selectedLanguage = selectedLanguage,
          onLanguageSelected = onLanguageSelected,
        )
      }

      // Main centered column matching screenshot 7 proportions
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .widthIn(max = 480.dp)
          .padding(horizontal = 24.dp),
      ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = copy.signInTitle,
          style = MaterialTheme.typography.displaySmall.copy(
            fontSize = 31.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = InkDark,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = copy.signInSubtitle,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 16.sp,
          ),
          color = InkSecondary,
        )

        Spacer(modifier = Modifier.height(34.dp))

        // Real Google / Gmail Sign-In button using Jetpack Credential Manager
        OutlinedButton(
          onClick = {
            errorMessage = null
            val cm = credentialManager
            if (cm == null) {
              errorMessage = copy.signInErrorFallback
              return@OutlinedButton
            }
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = cm,
              onAuthSuccess = { user ->
                isLoading = false
                onAuthSuccess(user)
              },
              onAuthError = { msg ->
                isLoading = false
                errorMessage = msg.ifBlank { copy.signInErrorFallback }
              },
              scope = scope,
              onAuthCancelled = {
                isLoading = false
                errorMessage = copy.signInCancelledMsg
              },
            )
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SurfaceWhite,
            contentColor = InkDark,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("google_sign_in_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = EmeraldPrimary,
              strokeWidth = 2.5.dp,
            )
          } else {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              GoogleGLogo(size = 22.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = copy.googleContinue,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 16.5.sp,
                ),
                color = InkDark,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = copy.googleHelperNote,
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
          color = InkSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )

        AnimatedVisibility(visible = errorMessage != null) {
          Column {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DueRedContainer)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("signin_error_banner"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = DueRed,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = DueRed,
              )
            }
          }
        }
      }

      // Pinned legal footer with tappable শর্তাবলী & গোপনীয়তা নীতিমালা links
      val legalAnnotated = remember(selectedLanguage) {
        buildAnnotatedString {
          withStyle(SpanStyle(color = InkSecondary)) {
            append(copy.legalPrefix)
          }
          pushStringAnnotation(tag = "TERMS", annotation = "terms")
          withStyle(SpanStyle(color = EmeraldPrimary, fontWeight = FontWeight.Bold)) {
            append(copy.termsLink)
          }
          pop()
          withStyle(SpanStyle(color = InkSecondary)) {
            append(copy.legalAnd)
          }
          pushStringAnnotation(tag = "PRIVACY", annotation = "privacy")
          withStyle(SpanStyle(color = EmeraldPrimary, fontWeight = FontWeight.Bold)) {
            append(copy.privacyLink)
          }
          pop()
          withStyle(SpanStyle(color = InkSecondary)) {
            append(copy.legalSuffix)
          }
        }
      }

      @Suppress("DEPRECATION")
      ClickableText(
        text = legalAnnotated,
        style = MaterialTheme.typography.bodySmall.copy(
          fontSize = 13.sp,
          lineHeight = 20.sp,
          textAlign = TextAlign.Center,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .padding(horizontal = 24.dp)
          .testTag("signin_legal_footer"),
        onClick = { offset ->
          legalAnnotated.getStringAnnotations(start = offset, end = offset)
            .firstOrNull()?.let { annotation ->
              activeLegalSheet = when (annotation.tag) {
                "TERMS" -> LegalSheetType.TERMS
                "PRIVACY" -> LegalSheetType.PRIVACY
                else -> null
              }
            }
        },
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "Developed by Al Jubair",
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Medium,
          letterSpacing = 0.2.sp,
        ),
        color = InkSecondary.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        modifier = Modifier
          .padding(bottom = 20.dp)
          .testTag("developed_by_credit"),
      )
    }
  }

  activeLegalSheet?.let { sheetType ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { activeLegalSheet = null },
      sheetState = sheetState,
      containerColor = SurfaceWhite,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 24.dp, vertical = 12.dp),
      ) {
        Text(
          text = if (sheetType == LegalSheetType.TERMS) copy.termsTitle else copy.privacyTitle,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = if (sheetType == LegalSheetType.TERMS) copy.termsBody else copy.privacyBody,
          style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
          color = InkSecondary,
        )
        Spacer(modifier = Modifier.height(24.dp))
      }
    }
  }
}
