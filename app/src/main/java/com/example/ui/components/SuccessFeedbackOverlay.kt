package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.MintContainer
import com.example.ui.theme.SurfaceWhite
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class FeedbackTone {
  SUCCESS,
  DESTRUCTIVE,
}

data class FeedbackEvent(
  val id: Long,
  val message: String,
  val tone: FeedbackTone,
)

class SuccessFeedbackController(
  private val scope: CoroutineScope,
) {
  var currentEvent by mutableStateOf<FeedbackEvent?>(null)
    private set

  private var activeJob: Job? = null
  private var nextId = 0L

  fun show(
    message: String,
    tone: FeedbackTone = FeedbackTone.SUCCESS,
    durationMillis: Long = 720L,
    onFinished: () -> Unit = {},
  ) {
    activeJob?.cancel()
    val event = FeedbackEvent(id = ++nextId, message = message, tone = tone)
    currentEvent = event
    activeJob = scope.launch {
      try {
        delay(durationMillis)
        if (currentEvent?.id == event.id) {
          currentEvent = null
        }
        // Small gap so fade-out feels fluid while screen transitions back
        delay(90L)
        onFinished()
      } finally {
        if (currentEvent?.id == event.id) {
          currentEvent = null
        }
      }
    }
  }
}

val LocalSuccessFeedback = staticCompositionLocalOf<SuccessFeedbackController> {
  error("LocalSuccessFeedback not provided")
}

@Composable
fun SuccessFeedbackHost(
  content: @Composable () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val controller = remember(scope) { SuccessFeedbackController(scope) }

  CompositionLocalProvider(LocalSuccessFeedback provides controller) {
    Box(modifier = Modifier.fillMaxSize()) {
      content()

      val event = controller.currentEvent
      AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(180)),
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.24f)),
          contentAlignment = Alignment.Center,
        ) {
          if (event != null) {
            AnimatedSuccessCard(
              event = event,
              modifier = Modifier
                .animateEnterExit(
                  enter = scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                      dampingRatio = Spring.DampingRatioMediumBouncy,
                      stiffness = Spring.StiffnessMediumLow,
                    ),
                  ),
                  exit = scaleOut(targetScale = 0.88f, animationSpec = tween(160)),
                ),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AnimatedSuccessCard(
  event: FeedbackEvent,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val isDestructive = event.tone == FeedbackTone.DESTRUCTIVE
  val primaryColor = if (isDestructive) DueRed else EmeraldPrimary
  val ringTint = if (isDestructive) DueRedContainer else MintContainer

  val checkProgress = remember(event.id) { Animatable(0f) }
  val circleScale = remember(event.id) { Animatable(0.45f) }
  val pulseScale = remember(event.id) { Animatable(0.8f) }
  val pulseAlpha = remember(event.id) { Animatable(0.75f) }

  LaunchedEffect(event.id) {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    launch {
      circleScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      )
    }
    launch {
      pulseScale.animateTo(
        targetValue = 1.48f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
      )
    }
    launch {
      pulseAlpha.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
      )
    }
    delay(90L)
    checkProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
    )
  }

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = SurfaceWhite,
    shadowElevation = 14.dp,
    modifier = modifier.widthIn(min = 196.dp, max = 260.dp),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier.size(88.dp),
        contentAlignment = Alignment.Center,
      ) {
        // Expanding soft ring pulse
        Box(
          modifier = Modifier
            .size(72.dp)
            .scale(pulseScale.value)
            .alpha(pulseAlpha.value)
            .background(ringTint, CircleShape),
        )
        // Main animated filled circle + traced vector checkmark
        Box(
          modifier = Modifier
            .size(72.dp)
            .scale(circleScale.value)
            .background(primaryColor, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val fullPath = Path().apply {
              moveTo(w * 0.16f, h * 0.52f)
              lineTo(w * 0.41f, h * 0.77f)
              lineTo(w * 0.85f, h * 0.26f)
            }
            val partialPath = Path()
            val measure = PathMeasure()
            measure.setPath(fullPath, false)
            measure.getSegment(0f, measure.length * checkProgress.value, partialPath, true)
            drawPath(
              path = partialPath,
              color = Color.White,
              style = Stroke(
                width = 4.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
              ),
            )
          }
        }
      }
      if (event.message.isNotBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = event.message,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.5.sp,
          ),
          color = InkDark,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}
