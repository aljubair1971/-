package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.OnboardingCopy
import com.example.data.copyFor
import com.example.ui.components.HisabKhataLogoBadge
import com.example.ui.components.LanguageDropdownChip
import com.example.ui.theme.DotInactive
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.launch

private const val TOTAL_ONBOARDING_PAGES = 5

@Composable
fun OnboardingScreen(
  selectedLanguage: AppLanguage,
  onLanguageSelected: (AppLanguage) -> Unit,
  onProceedToSignIn: () -> Unit,
) {
  val copy = copyFor(selectedLanguage)
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { TOTAL_ONBOARDING_PAGES })
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  Scaffold(
    containerColor = SurfaceWhite,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top bar shown immediately on the first screen and across all onboarding pages
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HisabKhataLogoBadge(
          size = 40.dp,
          cornerRadius = 11.dp,
          modifier = Modifier.testTag("onboarding_corner_logo"),
        )
        LanguageDropdownChip(
          selectedLanguage = selectedLanguage,
          onLanguageSelected = onLanguageSelected,
        )
      }

      // Main swipeable onboarding pager
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .testTag("onboarding_pager"),
      ) { page ->
        when (page) {
          0 -> WelcomeHeroPage(copy = copy)
          1 -> FeatureMockupPage(
            title = copy.smsTitle,
            description = copy.smsDescription,
            mockup = { AutoSmsMockup(copy = copy) },
          )
          2 -> FeatureMockupPage(
            title = copy.customerTitle,
            description = copy.customerDescription,
            mockup = {
              CustomerPortalMockup(
                copy = copy,
                onCopyBkash = {
                  clipboardManager.setText(AnnotatedString("01711234567"))
                  scope.launch {
                    snackbarHostState.showSnackbar(copy.copiedMessage)
                  }
                },
              )
            },
          )
          3 -> FeatureMockupPage(
            title = copy.cashTitle,
            description = copy.cashDescription,
            mockup = { CashflowMockup(copy = copy) },
          )
          else -> FeatureMockupPage(
            title = copy.offlineTitle,
            description = copy.offlineDescription,
            mockup = { OfflineBackupMockup(copy = copy) },
          )
        }
      }

      // Bottom persistent dot indicator + Skip / Next (or Get Started) buttons
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp)
          .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OnboardingDotsIndicator(
          pageCount = TOTAL_ONBOARDING_PAGES,
          currentPage = pagerState.currentPage,
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onProceedToSignIn,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = SurfaceWhite,
              contentColor = InkDark,
            ),
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag("onboarding_skip_button"),
          ) {
            Text(
              text = copy.skip,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
              color = InkDark,
            )
          }

          val isLastPage = pagerState.currentPage == TOTAL_ONBOARDING_PAGES - 1
          Button(
            onClick = {
              if (isLastPage) {
                onProceedToSignIn()
              } else {
                scope.launch {
                  pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
              }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(54.dp)
              .testTag(if (isLastPage) "onboarding_get_started_button" else "onboarding_next_button"),
          ) {
            Text(
              text = if (isLastPage) copy.getStarted else copy.next,
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}

/**
 * Screenshot 2 (image_1691bddb.png): Welcome hero illustration with হিসাব খাতা brand lockup.
 */
@Composable
private fun WelcomeHeroPage(copy: OnboardingCopy) {
  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_onboarding_shop_hero_1798101734043)
  } else {
    null
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    AsyncImage(
      model = R.drawable.img_onboarding_shop_hero_1798101734043,
      contentDescription = copy.appName,
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 310.dp)
        .aspectRatio(4f / 3f),
    )

    Spacer(modifier = Modifier.height(28.dp))

    HisabKhataLogoBadge(
      size = 76.dp,
      cornerRadius = 38.dp,
    )

    Spacer(modifier = Modifier.height(20.dp))

    Text(
      text = copy.appName,
      style = MaterialTheme.typography.displaySmall.copy(
        fontSize = 31.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = EmeraldPrimary,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = copy.heroSubtitle,
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
      ),
      color = InkDark,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = copy.heroCaption,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
      color = InkSecondary,
      textAlign = TextAlign.Center,
    )
  }
}

/**
 * Shared layout for screenshots 3–6: phone mockup card above bold title & centered description.
 */
@Composable
private fun FeatureMockupPage(
  title: String,
  description: String,
  mockup: @Composable () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    mockup()

    Spacer(modifier = Modifier.height(34.dp))

    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
      ),
      color = InkDark,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium.copy(
        fontSize = 15.sp,
        lineHeight = 23.sp,
      ),
      color = InkSecondary,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 360.dp),
    )
  }
}

@Composable
private fun OnboardingDotsIndicator(
  pageCount: Int,
  currentPage: Int,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(pageCount) { index ->
      val isActive = index == currentPage
      val dotWidth by animateDpAsState(
        targetValue = if (isActive) 28.dp else 8.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dot_width",
      )
      val dotColor by animateColorAsState(
        targetValue = if (isActive) EmeraldPrimary else DotInactive,
        label = "dot_color",
      )
      Box(
        modifier = Modifier
          .height(8.dp)
          .width(dotWidth)
          .clip(CircleShape)
          .background(dotColor),
      )
    }
  }
}
