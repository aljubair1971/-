package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SurfaceWhite

/**
 * Renders the user-provided হিসাব খাতা app emblem inside a rounded emerald squircle.
 */
@Composable
fun HisabKhataLogoBadge(
  size: Dp,
  cornerRadius: Dp = size * 0.25f,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(cornerRadius))
      .background(EmeraldPrimary),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.ic_launcher_art),
      contentDescription = "হিসাব খাতা লোগো",
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(size * 0.80f),
    )
  }
}

/**
 * Top-right language selector pill matching screenshots 3–6 (বাংলা ▾ / English ▾).
 */
@Composable
fun LanguageDropdownChip(
  selectedLanguage: AppLanguage,
  onLanguageSelected: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    Surface(
      onClick = { expanded = true },
      shape = RoundedCornerShape(50),
      color = SurfaceWhite,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier
        .height(48.dp)
        .testTag("language_selector_chip"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = selectedLanguage.label,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
          imageVector = Icons.Filled.ArrowDropDown,
          contentDescription = "ভাষা নির্বাচন করুন",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      containerColor = SurfaceWhite,
    ) {
      AppLanguage.entries.forEach { lang ->
        DropdownMenuItem(
          text = {
            Text(
              text = lang.label,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (lang == selectedLanguage) FontWeight.Bold else FontWeight.Normal,
              ),
              color = if (lang == selectedLanguage) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
            )
          },
          onClick = {
            expanded = false
            onLanguageSelected(lang)
          },
          modifier = Modifier.testTag("language_option_${lang.name.lowercase()}"),
        )
      }
    }
  }
}

/**
 * Rounded phone frame preview card with open bottom edge matching onboarding screenshots 3–6.
 */
@Composable
fun PhoneMockupFrame(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  val outerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
  val innerShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .widthIn(max = 310.dp)
      .clip(outerShape)
      .background(MockupBezel)
      .padding(start = 10.dp, end = 10.dp, top = 10.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(innerShape)
        .background(SurfaceWhite)
        .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
      content = content,
    )
  }
}

/**
 * Clean multi-color Google "G" emblem drawn on Canvas for razor-sharp rendering at all densities.
 */
@Composable
fun GoogleGLogo(
  size: Dp = 22.dp,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val strokeWidth = w * 0.19f
    val arcInset = strokeWidth / 2f
    val arcSize = Size(w - strokeWidth, w - strokeWidth)
    val topLeft = Offset(arcInset, arcInset)

    // Red top arc
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = -140f,
      sweepAngle = 100f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Yellow left arc
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 140f,
      sweepAngle = 82f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Green bottom arc
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 35f,
      sweepAngle = 108f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Blue right arc
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -6f,
      sweepAngle = 52f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Blue horizontal bar extending into center
    val barTop = w * 0.415f
    val barBottom = w * 0.595f
    val path = Path().apply {
      moveTo(w * 0.50f, barTop)
      lineTo(w * 0.99f, barTop)
      lineTo(w * 0.99f, barBottom)
      lineTo(w * 0.50f, barBottom)
      close()
    }
    drawPath(path = path, color = Color(0xFF4285F4))
  }
}

/**
 * Clean circular tinted icon container used inside onboarding phone mockups.
 */
@Composable
fun TintedCircleBadge(
  backgroundColor: Color,
  size: Dp = 36.dp,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(androidx.compose.foundation.shape.CircleShape)
      .background(backgroundColor)
      .border(0.dp, Color.Transparent, androidx.compose.foundation.shape.CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}
