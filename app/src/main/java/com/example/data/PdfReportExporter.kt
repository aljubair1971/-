package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.screens.formatBdDateSlash
import com.example.ui.screens.formatBdTime12h
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MonthlyPdfDayRow(
  val dateLabel: String,
  val cashSale: Double,
  val dueSale: Double,
  val expense: Double,
  val purchase: Double,
  val cashCounted: Boolean,
)

data class MonthlyPdfData(
  val shopName: String,
  val monthTitle: String,
  val language: AppLanguage,
  val customerTotalDue: Double,
  val dueCustomerCount: Int,
  val cashIncome: Double,
  val cashSales: Double,
  val collected: Double,
  val otherIncome: Double,
  val creditSales: Double,
  val totalSales: Double,
  val totalExpense: Double,
  val totalPurchase: Double,
  val purchaseCash: Double,
  val purchaseDue: Double,
  val ownerWithdraw: Double,
  val currentCash: Double?,
  val currentCashDateLabel: String,
  val profitMarginPercent: Double,
  val dayRows: List<MonthlyPdfDayRow>,
)

/**
 * Generates a styled A4 PDF monthly report using bundled Hind Siliguri fonts
 * and StaticLayout (for proper Bengali conjunct shaping), and writes it directly
 * to a user-selected SAF URI with zero broad storage permissions.
 */
object PdfReportExporter {
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_H = 32f
  private const val CONTENT_W = PAGE_WIDTH - (MARGIN_H * 2)

  private val EMERALD = Color.parseColor("#08694D")
  private val EMERALD_LIGHT = Color.parseColor("#E3F5ED")
  private val DUE_RED = Color.parseColor("#D94136")
  private val INK_DARK = Color.parseColor("#141824")
  private val INK_MUTED = Color.parseColor("#565E70")
  private val BORDER = Color.parseColor("#CFD7E5")
  private val ROW_ALT = Color.parseColor("#F4F7FB")
  private val AMBER_BG = Color.parseColor("#FFF4DC")
  private val AMBER_INK = Color.parseColor("#9E6B00")

  suspend fun exportMonthlyPdfToUri(
    context: Context,
    targetUri: Uri,
    data: MonthlyPdfData,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      val appCtx = context.applicationContext
      val regularTypeface = ResourcesCompat.getFont(appCtx, R.font.hind_siliguri_regular) ?: Typeface.DEFAULT
      val boldTypeface = ResourcesCompat.getFont(appCtx, R.font.hind_siliguri_bold) ?: Typeface.DEFAULT_BOLD

      val isBn = data.language == AppLanguage.BANGLA
      val pdf = PdfDocument()

      try {
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = 0f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = 0.8f
          color = BORDER
        }

        // --- Header Banner ---
        bgPaint.color = EMERALD
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, bgPaint)

        drawText(
          canvas = canvas,
          text = if (isBn) "হিসাব খাতা · মাসিক প্রতিবেদন" else "Hisab Khata · Monthly Report",
          x = MARGIN_H,
          y = 22f,
          width = CONTENT_W * 0.72f,
          size = 11f,
          color = Color.parseColor("#D5F2E6"),
          typeface = boldTypeface,
        )
        drawText(
          canvas = canvas,
          text = data.shopName.ifBlank { if (isBn) "আমার দোকান" else "My Shop" },
          x = MARGIN_H,
          y = 40f,
          width = CONTENT_W * 0.72f,
          size = 20f,
          color = Color.WHITE,
          typeface = boldTypeface,
        )
        val nowMs = System.currentTimeMillis()
        val generatedTxt = "${formatBdDateSlash(nowMs, data.language)} · ${formatBdTime12h(nowMs, data.language)}"
        drawText(
          canvas = canvas,
          text = generatedTxt,
          x = MARGIN_H,
          y = 68f,
          width = CONTENT_W * 0.72f,
          size = 9.5f,
          color = Color.parseColor("#D5F2E6"),
          typeface = regularTypeface,
        )

        // Month badge on right of header
        val badgeRect = RectF(PAGE_WIDTH - MARGIN_H - 128f, 30f, PAGE_WIDTH - MARGIN_H, 66f)
        bgPaint.color = Color.parseColor("#0D7A59")
        canvas.drawRoundRect(badgeRect, 10f, 10f, bgPaint)
        drawText(
          canvas = canvas,
          text = data.monthTitle,
          x = badgeRect.left + 8f,
          y = badgeRect.top + 9f,
          width = badgeRect.width() - 16f,
          size = 12.5f,
          color = Color.WHITE,
          typeface = boldTypeface,
          align = Layout.Alignment.ALIGN_CENTER,
        )

        y = 114f

        // --- Full-width Total Due Card ---
        val dueRect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 58f)
        bgPaint.color = Color.parseColor("#FFF6F5")
        canvas.drawRoundRect(dueRect, 10f, 10f, bgPaint)
        borderPaint.color = Color.parseColor("#F0C5C2")
        canvas.drawRoundRect(dueRect, 10f, 10f, borderPaint)
        borderPaint.color = BORDER

        val dueSubtitle = if (isBn) {
          "মোট বকেয়া · ${formatNumberFor(data.dueCustomerCount, data.language)} জন ক্রেতার কাছে"
        } else {
          "Total receivable · ${data.dueCustomerCount} customers"
        }
        drawText(canvas, dueSubtitle, MARGIN_H + 14f, y + 10f, CONTENT_W - 28f, 10f, INK_MUTED, regularTypeface)
        drawText(
          canvas,
          formatTaka(data.customerTotalDue, data.language),
          MARGIN_H + 14f,
          y + 27f,
          CONTENT_W - 28f,
          19f,
          DUE_RED,
          boldTypeface,
        )
        y += 72f

        // --- 2-column Summary Cards ---
        val colGap = 12f
        val colW = (CONTENT_W - colGap) / 2f
        val cardH = 62f

        fun drawSummaryPair(
          leftTitle: String, leftValue: String, leftColor: Int, leftSub: String,
          rightTitle: String, rightValue: String, rightColor: Int, rightSub: String,
        ) {
          drawMetricBox(canvas, bgPaint, borderPaint, MARGIN_H, y, colW, cardH, leftTitle, leftValue, leftColor, leftSub, regularTypeface, boldTypeface)
          drawMetricBox(canvas, bgPaint, borderPaint, MARGIN_H + colW + colGap, y, colW, cardH, rightTitle, rightValue, rightColor, rightSub, regularTypeface, boldTypeface)
          y += cardH + 10f
        }

        drawSummaryPair(
          if (isBn) "মাসের নগদ আয়" else "Monthly cash income",
          formatTaka(data.cashIncome, data.language),
          EMERALD,
          if (isBn) "বিক্রি ${formatTaka(data.cashSales, data.language)} + আদায় ${formatTaka(data.collected, data.language)} + অন্য ${formatTaka(data.otherIncome, data.language)}"
          else "Sales ${formatTaka(data.cashSales, data.language)} + Paid ${formatTaka(data.collected, data.language)}",
          if (isBn) "বাকিতে বিক্রয়" else "Credit sales",
          formatTaka(data.creditSales, data.language),
          DUE_RED,
          if (isBn) "মাসে আদায় ${formatTaka(data.collected, data.language)}" else "Collected ${formatTaka(data.collected, data.language)}",
        )

        drawSummaryPair(
          if (isBn) "মোট বিক্রয়" else "Total sales",
          formatTaka(data.totalSales, data.language),
          EMERALD,
          if (isBn) "নগদ ${formatTaka(data.cashSales, data.language)} + বাকিতে ${formatTaka(data.creditSales, data.language)}"
          else "Cash ${formatTaka(data.cashSales, data.language)} + Due ${formatTaka(data.creditSales, data.language)}",
          if (isBn) "মোট খরচ" else "Total expenses",
          formatTaka(data.totalExpense, data.language),
          INK_DARK,
          "",
        )

        drawSummaryPair(
          if (isBn) "মাল কেনা" else "Purchases",
          formatTaka(data.totalPurchase, data.language),
          INK_DARK,
          if (isBn) "নগদ ${formatTaka(data.purchaseCash, data.language)} + বাকিতে ${formatTaka(data.purchaseDue, data.language)}"
          else "Cash ${formatTaka(data.purchaseCash, data.language)} + Due ${formatTaka(data.purchaseDue, data.language)}",
          if (isBn) "মালিক নিলেন" else "Owner withdrew",
          formatTaka(data.ownerWithdraw, data.language),
          INK_DARK,
          "",
        )

        val estProfit = if (data.profitMarginPercent >= 0.0) {
          (data.totalSales * (data.profitMarginPercent / 100.0)) - data.totalExpense
        } else null
        drawSummaryPair(
          if (isBn) "বর্তমান ক্যাশ" else "Current cash",
          data.currentCash?.let { formatTaka(it, data.language) } ?: "—",
          INK_DARK,
          data.currentCashDateLabel.ifBlank { if (isBn) "এখনো গোনা হয়নি" else "Not counted yet" },
          if (isBn) "আনুমানিক লাভ" else "Estimated profit",
          estProfit?.let { formatTaka(it, data.language) } ?: "—",
          if ((estProfit ?: 0.0) >= 0.0) EMERALD else DUE_RED,
          if (data.profitMarginPercent >= 0.0) {
            if (isBn) "লাভের হার ${formatNumberFor(data.profitMarginPercent.toInt(), data.language)}%"
            else "Margin ${data.profitMarginPercent.toInt()}%"
          } else {
            if (isBn) "লাভের হার দেওয়া হয়নি" else "Margin not set"
          },
        )

        y += 10f

        // --- Daily Breakdown Table ---
        drawText(
          canvas,
          if (isBn) "দিনের হিসাব" else "Daily breakdown",
          MARGIN_H,
          y,
          CONTENT_W,
          13f,
          INK_DARK,
          boldTypeface,
        )
        y += 22f

        fun drawTableHeader() {
          val hRect = RectF(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 26f)
          bgPaint.color = EMERALD_LIGHT
          canvas.drawRect(hRect, bgPaint)
          val cols = tableCols(MARGIN_H, CONTENT_W)
          drawText(canvas, if (isBn) "তারিখ" else "Date", cols[0].first, y + 6f, cols[0].second, 9.5f, EMERALD, boldTypeface)
          drawText(canvas, if (isBn) "নগদ বিক্রি" else "Cash sale", cols[1].first, y + 6f, cols[1].second, 9.5f, EMERALD, boldTypeface, Layout.Alignment.ALIGN_OPPOSITE)
          drawText(canvas, if (isBn) "বাকি বিক্রি" else "Due sale", cols[2].first, y + 6f, cols[2].second, 9.5f, EMERALD, boldTypeface, Layout.Alignment.ALIGN_OPPOSITE)
          drawText(canvas, if (isBn) "খরচ" else "Expense", cols[3].first, y + 6f, cols[3].second, 9.5f, EMERALD, boldTypeface, Layout.Alignment.ALIGN_OPPOSITE)
          drawText(canvas, if (isBn) "মাল কেনা" else "Purchase", cols[4].first, y + 6f, cols[4].second, 9.5f, EMERALD, boldTypeface, Layout.Alignment.ALIGN_OPPOSITE)
          drawText(canvas, if (isBn) "অবস্থা" else "Status", cols[5].first, y + 6f, cols[5].second, 9.5f, EMERALD, boldTypeface, Layout.Alignment.ALIGN_CENTER)
          y += 26f
        }

        drawTableHeader()

        if (data.dayRows.isEmpty()) {
          drawText(
            canvas,
            if (isBn) "এই মাসে কোনো লেনদেন বা দিনের হিসাব পাওয়া যায়নি।" else "No transactions or daily records for this month.",
            MARGIN_H + 8f,
            y + 12f,
            CONTENT_W - 16f,
            10f,
            INK_MUTED,
            regularTypeface,
          )
        } else {
          val cols = tableCols(MARGIN_H, CONTENT_W)
          data.dayRows.forEachIndexed { idx, row ->
            if (y + 30f > PAGE_HEIGHT - 56f) {
              drawFooter(canvas, pageNum, isBn, regularTypeface)
              pdf.finishPage(page)
              pageNum += 1
              page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
              canvas = page.canvas
              y = 36f
              drawTableHeader()
            }

            if (idx % 2 == 1) {
              bgPaint.color = ROW_ALT
              canvas.drawRect(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y + 25f, bgPaint)
            }
            drawText(canvas, row.dateLabel, cols[0].first, y + 5f, cols[0].second, 9.5f, INK_DARK, boldTypeface)
            drawText(canvas, formatTaka(row.cashSale, data.language), cols[1].first, y + 5f, cols[1].second, 9.2f, EMERALD, regularTypeface, Layout.Alignment.ALIGN_OPPOSITE)
            drawText(canvas, formatTaka(row.dueSale, data.language), cols[2].first, y + 5f, cols[2].second, 9.2f, DUE_RED, regularTypeface, Layout.Alignment.ALIGN_OPPOSITE)
            drawText(canvas, formatTaka(row.expense, data.language), cols[3].first, y + 5f, cols[3].second, 9.2f, INK_DARK, regularTypeface, Layout.Alignment.ALIGN_OPPOSITE)
            drawText(canvas, formatTaka(row.purchase, data.language), cols[4].first, y + 5f, cols[4].second, 9.2f, INK_DARK, regularTypeface, Layout.Alignment.ALIGN_OPPOSITE)

            val pillBg = if (row.cashCounted) EMERALD_LIGHT else AMBER_BG
            val pillInk = if (row.cashCounted) EMERALD else AMBER_INK
            val statusTxt = if (row.cashCounted) {
              if (isBn) "লেখা হয়েছে" else "Logged"
            } else {
              if (isBn) "লেখা হয়নি" else "Pending"
            }
            val pillRect = RectF(cols[5].first + 4f, y + 4f, cols[5].first + cols[5].second - 4f, y + 21f)
            bgPaint.color = pillBg
            canvas.drawRoundRect(pillRect, 8f, 8f, bgPaint)
            drawText(canvas, statusTxt, pillRect.left, pillRect.top + 2.5f, pillRect.width(), 8.2f, pillInk, boldTypeface, Layout.Alignment.ALIGN_CENTER)

            y += 25f
            canvas.drawLine(MARGIN_H, y, PAGE_WIDTH - MARGIN_H, y, borderPaint)
          }
        }

        drawFooter(canvas, pageNum, isBn, regularTypeface)
        pdf.finishPage(page)

        appCtx.contentResolver.openOutputStream(targetUri)?.use { out ->
          pdf.writeTo(out)
        } ?: error("Could not open output stream for PDF")
      } finally {
        pdf.close()
      }
    }
  }

  private fun tableCols(startX: Float, totalW: Float): List<Pair<Float, Float>> {
    val weights = listOf(0.16f, 0.16f, 0.16f, 0.14f, 0.16f, 0.22f)
    var x = startX + 4f
    val usable = totalW - 8f
    return weights.map { w ->
      val colW = usable * w
      val pair = x to colW
      x += colW
      pair
    }
  }

  private fun drawMetricBox(
    canvas: Canvas,
    bgPaint: Paint,
    borderPaint: Paint,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    title: String,
    value: String,
    valueColor: Int,
    subtitle: String,
    regular: Typeface,
    bold: Typeface,
  ) {
    val rect = RectF(x, y, x + w, y + h)
    bgPaint.color = Color.WHITE
    canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
    canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
    drawText(canvas, title, x + 12f, y + 8f, w - 24f, 9f, INK_MUTED, regular)
    drawText(canvas, value, x + 12f, y + 22f, w - 24f, 15.5f, valueColor, bold)
    if (subtitle.isNotBlank()) {
      drawText(canvas, subtitle, x + 12f, y + 43f, w - 24f, 8f, INK_MUTED, regular)
    }
  }

  private fun drawFooter(canvas: Canvas, pageNum: Int, isBn: Boolean, regular: Typeface) {
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      strokeWidth = 0.6f
      color = BORDER
    }
    canvas.drawLine(MARGIN_H, PAGE_HEIGHT - 38f, PAGE_WIDTH - MARGIN_H, PAGE_HEIGHT - 38f, linePaint)
    val leftTxt = if (isBn) "হিসাব খাতা · স্বয়ংক্রিয় মাসিক প্রতিবেদন" else "Hisab Khata · Monthly Report"
    val rightTxt = if (isBn) "পৃষ্ঠা ${formatNumberFor(pageNum, AppLanguage.BANGLA)}" else "Page $pageNum"
    drawText(canvas, leftTxt, MARGIN_H, PAGE_HEIGHT - 30f, CONTENT_W * 0.7f, 8.5f, INK_MUTED, regular)
    drawText(canvas, rightTxt, PAGE_WIDTH - MARGIN_H - 90f, PAGE_HEIGHT - 30f, 90f, 8.5f, INK_MUTED, regular, Layout.Alignment.ALIGN_OPPOSITE)
  }

  private fun drawText(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    width: Float,
    size: Float,
    color: Int,
    typeface: Typeface,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
  ) {
    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      this.textSize = size
      this.typeface = typeface
    }
    val safeW = width.toInt().coerceAtLeast(16)
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, safeW)
      .setAlignment(align)
      .setLineSpacing(0f, 1.05f)
      .setIncludePad(false)
      .setMaxLines(2)
      .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }
}
