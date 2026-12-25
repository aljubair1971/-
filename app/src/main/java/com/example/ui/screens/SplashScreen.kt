package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HisabKhataLogoBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
  onSplashFinished: () -> Unit,
) {
  val logoScale = remember { Animatable(0.84f) }
  val logoAlpha = remember { Animatable(0f) }
  val haloScale = remember { Animatable(0.75f) }
  val haloAlpha = remember { Animatable(0f) }
  val titleAlpha = remember { Animatable(0f) }
  val titleOffsetY = remember { Animatable(18f) }

  LaunchedEffect(Unit) {
    // Wait for first frame so SurfaceSyncGroup finishes cleanly before animating
    withFrameNanos { }
    launch {
      logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }
    launch {
      logoScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
    launch {
      haloAlpha.animateTo(0.85f, animationSpec = tween(durationMillis = 160))
      haloScale.animateTo(1.55f, animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing))
      haloAlpha.animateTo(0f, animationSpec = tween(durationMillis = 260))
    }
    delay(160L)
    launch {
      titleAlpha.animateTo(1f, animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing))
    }
    launch {
      titleOffsetY.animateTo(0f, animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing))
    }
    delay(820L)
    onSplashFinished()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .safeDrawingPadding()
      .testTag("splash_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(132.dp)
            .scale(haloScale.value)
            .alpha(haloAlpha.value)
            .background(MintContainer, CircleShape),
        )
        HisabKhataLogoBadge(
          size = 132.dp,
          cornerRadius = 34.dp,
          modifier = Modifier
            .scale(logoScale.value)
            .alpha(logoAlpha.value),
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "হিসাব খাতা",
        style = MaterialTheme.typography.headlineSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 24.sp,
        ),
        color = EmeraldPrimary,
        modifier = Modifier
          .alpha(titleAlpha.value)
          .graphicsLayer { translationY = titleOffsetY.value },
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "সহজ ও নিরাপদ ডিজিটাল হিসাব",
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        color = InkSecondary,
        modifier = Modifier
          .alpha(titleAlpha.value)
          .graphicsLayer { translationY = titleOffsetY.value },
      )
    }
  }
}
