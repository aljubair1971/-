package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.ui.screens.fromBdDigits
import com.example.ui.screens.toBdDigits
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.SurfaceWhite
import java.util.Locale

private val CalcOpTint = Color(0xFFF3F6FA)
private val CalcStripGreen = Color(0xFFEEF7F2)
private val CalcStripRed = Color(0xFFFDF2F1)

/**
 * Custom built-in Bengali calculator keypad matching user screenshots
 * (image_fda8fe01.png, image_e4897caf.png, image_3ce8afa7.png, image_08be5e42.png).
 */
@Composable
fun BengaliCalcKeypad(
  expression: String,
  language: AppLanguage,
  accentColor: Color = EmeraldPrimary,
  onExpressionChange: (String) -> Unit,
  onEvaluateResult: (Double) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isRedAccent = accentColor == DueRed
  val stripColor = if (isRedAccent) CalcStripRed else CalcStripGreen

  fun appendToken(token: String) {
    val clean = fromBdDigits(expression)
    val next = if (token in listOf("+", "-", "×", "÷")) {
      if (clean.isEmpty()) return
      if (clean.last() in listOf('+', '-', '×', '÷')) clean.dropLast(1) + token else clean + token
    } else if (token == ".") {
      val lastNum = clean.split('+', '-', '×', '÷').lastOrNull().orEmpty()
      if (lastNum.contains('.')) return
      if (clean.isEmpty() || clean.last() in listOf('+', '-', '×', '÷')) "${clean}0." else "$clean."
    } else if (token == "%") {
      val evaluated = evaluateCalcExpression(clean) ?: return
      val pct = evaluated / 100.0
      onEvaluateResult(pct)
      onExpressionChange(formatCalcNumber(pct))
      return
    } else {
      if (clean == "0" && (token == "0" || token == "00")) "0"
      else if (clean == "0") token
      else clean + token
    }
    onExpressionChange(next)
    evaluateCalcExpression(next)?.let { onEvaluateResult(it) }
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(SurfaceWhite),
  ) {
    // Active expression preview strip with colored cursor
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(38.dp)
        .background(stripColor)
        .padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val shown = toBdDigits(expression, language)
      Text(
        text = shown,
        style = MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Medium,
          fontSize = 15.5.sp,
        ),
        color = InkDark,
        maxLines = 1,
      )
      Box(
        modifier = Modifier
          .padding(start = 1.dp)
          .height(16.dp)
          .background(accentColor)
          .size(width = 1.8.dp, height = 16.dp),
      )
    }

    HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)

    // Row 1: AC  %  ÷  ⌫
    CalcRow(height = 48.dp) {
      CalcKey("AC", CalcOpTint, InkDark, 1f, "calc_ac") {
        onExpressionChange("")
        onEvaluateResult(0.0)
      }
      CalcDivider()
      CalcKey("%", CalcOpTint, InkDark, 1f, "calc_pct") { appendToken("%") }
      CalcDivider()
      CalcKey("÷", CalcOpTint, EmeraldPrimary, 1f, "calc_div", fontSize = 22) { appendToken("÷") }
      CalcDivider()
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .background(CalcOpTint)
          .clickable {
            val clean = fromBdDigits(expression)
            val next = if (clean.isNotEmpty()) clean.dropLast(1) else ""
            onExpressionChange(next)
            onEvaluateResult(evaluateCalcExpression(next) ?: 0.0)
          }
          .testTag("calc_backspace"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.Backspace,
          contentDescription = "Backspace",
          tint = InkDark,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)

    val digit = { d: String -> toBdDigits(d, language) }

    // Row 2: 7 8 9 ×
    CalcRow(height = 48.dp) {
      CalcKey(digit("7"), SurfaceWhite, InkDark, 1f, "calc_7", fontSize = 19) { appendToken("7") }
      CalcDivider()
      CalcKey(digit("8"), SurfaceWhite, InkDark, 1f, "calc_8", fontSize = 19) { appendToken("8") }
      CalcDivider()
      CalcKey(digit("9"), SurfaceWhite, InkDark, 1f, "calc_9", fontSize = 19) { appendToken("9") }
      CalcDivider()
      CalcKey("×", CalcOpTint, EmeraldPrimary, 1f, "calc_mul", fontSize = 22) { appendToken("×") }
    }
    HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)

    // Row 3: 4 5 6 -
    CalcRow(height = 48.dp) {
      CalcKey(digit("4"), SurfaceWhite, InkDark, 1f, "calc_4", fontSize = 19) { appendToken("4") }
      CalcDivider()
      CalcKey(digit("5"), SurfaceWhite, InkDark, 1f, "calc_5", fontSize = 19) { appendToken("5") }
      CalcDivider()
      CalcKey(digit("6"), SurfaceWhite, InkDark, 1f, "calc_6", fontSize = 19) { appendToken("6") }
      CalcDivider()
      CalcKey("−", CalcOpTint, EmeraldPrimary, 1f, "calc_sub", fontSize = 22) { appendToken("-") }
    }
    HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)

    // Row 4: 1 2 3 +
    CalcRow(height = 48.dp) {
      CalcKey(digit("1"), SurfaceWhite, InkDark, 1f, "calc_1", fontSize = 19) { appendToken("1") }
      CalcDivider()
      CalcKey(digit("2"), SurfaceWhite, InkDark, 1f, "calc_2", fontSize = 19) { appendToken("2") }
      CalcDivider()
      CalcKey(digit("3"), SurfaceWhite, InkDark, 1f, "calc_3", fontSize = 19) { appendToken("3") }
      CalcDivider()
      CalcKey("+", CalcOpTint, EmeraldPrimary, 1f, "calc_add", fontSize = 22) { appendToken("+") }
    }
    HorizontalDivider(color = MockupBezel, thickness = 0.8.dp)

    // Row 5: 00 0 . =
    CalcRow(height = 48.dp) {
      CalcKey(digit("00"), SurfaceWhite, InkDark, 1f, "calc_00", fontSize = 18) { appendToken("00") }
      CalcDivider()
      CalcKey(digit("0"), SurfaceWhite, InkDark, 1f, "calc_0", fontSize = 19) { appendToken("0") }
      CalcDivider()
      CalcKey(".", SurfaceWhite, InkDark, 1f, "calc_dot", fontSize = 22) { appendToken(".") }
      CalcDivider()
      CalcKey("=", accentColor, SurfaceWhite, 1f, "calc_eq", fontSize = 23) {
        val result = evaluateCalcExpression(fromBdDigits(expression)) ?: 0.0
        onEvaluateResult(result)
        onExpressionChange(if (result == 0.0) "" else formatCalcNumber(result))
      }
    }
  }
}

@Composable
private fun CalcRow(
  height: androidx.compose.ui.unit.Dp,
  content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(height),
    content = content,
  )
}

@Composable
private fun CalcDivider() {
  Box(
    modifier = Modifier
      .fillMaxHeight()
      .size(width = 0.8.dp, height = 48.dp)
      .background(MockupBezel),
  )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.CalcKey(
  label: String,
  bgColor: Color,
  textColor: Color,
  weight: Float,
  testTag: String,
  fontSize: Int = 16,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .weight(weight)
      .fillMaxHeight()
      .background(bgColor)
      .clickable(onClick = onClick)
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = fontSize.sp,
      ),
      color = textColor,
    )
  }
}

internal fun formatCalcNumber(value: Double): String {
  if (value <= 0.0) return ""
  return if (value % 1.0 == 0.0) {
    value.toLong().toString()
  } else {
    String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
  }
}

internal fun evaluateCalcExpression(raw: String): Double? {
  val expr = fromBdDigits(raw).replace(" ", "").trimEnd('+', '-', '×', '÷', '.')
  if (expr.isEmpty()) return 0.0
  // Parse tokens (numbers and operators)
  val numbers = mutableListOf<Double>()
  val ops = mutableListOf<Char>()
  var buf = StringBuilder()
  for (c in expr) {
    if (c.isDigit() || c == '.') {
      buf.append(c)
    } else if (c in listOf('+', '-', '×', '÷')) {
      if (buf.isEmpty()) continue
      numbers.add(buf.toString().toDoubleOrNull() ?: return null)
      buf = StringBuilder()
      ops.add(c)
    }
  }
  if (buf.isNotEmpty()) {
    numbers.add(buf.toString().toDoubleOrNull() ?: return null)
  }
  if (numbers.isEmpty()) return 0.0

  // First pass: × and ÷
  val reducedNums = mutableListOf(numbers[0])
  val reducedOps = mutableListOf<Char>()
  for (i in ops.indices) {
    if (i + 1 >= numbers.size) break
    val op = ops[i]
    val rhs = numbers[i + 1]
    if (op == '×' || op == '÷') {
      val lhs = reducedNums.removeAt(reducedNums.lastIndex)
      val r = if (op == '×') lhs * rhs else if (rhs != 0.0) lhs / rhs else 0.0
      reducedNums.add(r)
    } else {
      reducedOps.add(op)
      reducedNums.add(rhs)
    }
  }

  // Second pass: + and -
  var acc = reducedNums[0]
  for (i in reducedOps.indices) {
    if (i + 1 >= reducedNums.size) break
    acc = if (reducedOps[i] == '+') acc + reducedNums[i + 1] else acc - reducedNums[i + 1]
  }
  return acc.coerceAtLeast(0.0)
}
