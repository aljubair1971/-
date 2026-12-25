package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OnboardingCopy
import com.example.ui.components.PhoneMockupFrame
import com.example.ui.components.TintedCircleBadge
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupPill
import com.example.ui.theme.SurfaceWhite

/**
 * Screenshot 3 (image_f10cad2e.png): Auto SMS & Reminders phone mockup.
 */
@Composable
fun AutoSmsMockup(copy: OnboardingCopy) {
  PhoneMockupFrame {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(MintContainer)
        .padding(horizontal = 14.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Outlined.NotificationsNone,
        contentDescription = null,
        tint = EmeraldPrimary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = copy.smsAlertBanner,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          lineHeight = 20.sp,
        ),
        color = EmeraldPrimary,
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    SmsBubbleBlock(
      label = copy.smsAfterDueLabel,
      message = copy.smsAfterDueMessage,
    )

    Spacer(modifier = Modifier.height(14.dp))

    SmsBubbleBlock(
      label = copy.smsPaymentDayLabel,
      message = copy.smsPaymentDayMessage,
    )

    Spacer(modifier = Modifier.height(22.dp))
  }
}

@Composable
private fun SmsBubbleBlock(label: String, message: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = Icons.Outlined.ChatBubbleOutline,
      contentDescription = null,
      tint = EmeraldPrimary,
      modifier = Modifier.size(16.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
      ),
      color = EmeraldPrimary,
    )
  }
  Spacer(modifier = Modifier.height(8.dp))
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MockupPill)
      .padding(horizontal = 12.dp, vertical = 11.dp),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall.copy(
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
      ),
      color = InkDark,
    )
  }
}

/**
 * Screenshot 4 (image_a5c09eec.png): Customer Self-Service Ledger Link mockup.
 */
@Composable
fun CustomerPortalMockup(
  copy: OnboardingCopy,
  onCopyBkash: () -> Unit,
) {
  PhoneMockupFrame {
    Text(
      text = copy.customerDueHeader,
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
      color = InkSecondary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = copy.customerDueAmount,
      style = MaterialTheme.typography.headlineMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
      ),
      color = DueRed,
    )
    Spacer(modifier = Modifier.height(14.dp))

    LedgerPreviewRow(
      label = copy.customerRow1Label,
      amount = copy.customerRow1Amount,
      amountColor = DueRed,
    )
    Spacer(modifier = Modifier.height(8.dp))

    LedgerPreviewRow(
      label = copy.customerRow2Label,
      amount = copy.customerRow2Amount,
      amountColor = EmeraldPrimary,
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(MockupPill)
        .clickable(onClick = onCopyBkash)
        .padding(horizontal = 12.dp, vertical = 11.dp)
        .testTag("mockup_copy_bkash"),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = copy.customerBkash,
        style = MaterialTheme.typography.bodySmall.copy(
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
        ),
        color = InkDark,
      )
      Icon(
        imageVector = Icons.Outlined.ContentCopy,
        contentDescription = copy.copiedMessage,
        tint = EmeraldPrimary,
        modifier = Modifier.size(18.dp),
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Surface(
      shape = RoundedCornerShape(12.dp),
      color = EmeraldPrimary,
      modifier = Modifier
        .fillMaxWidth()
        .height(44.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = copy.customerSentButton,
          style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          ),
          color = SurfaceWhite,
        )
      }
    }
    Spacer(modifier = Modifier.height(14.dp))
  }
}

@Composable
private fun LedgerPreviewRow(
  label: String,
  amount: String,
  amountColor: androidx.compose.ui.graphics.Color,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(MockupPill)
      .padding(horizontal = 12.dp, vertical = 11.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
      ),
      color = InkDark,
    )
    Text(
      text = amount,
      style = MaterialTheme.typography.bodySmall.copy(
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = amountColor,
    )
  }
}

/**
 * Screenshot 5 (image_efc1b2dc.png): Income, Expense & Cashbook mockup.
 */
@Composable
fun CashflowMockup(copy: OnboardingCopy) {
  PhoneMockupFrame {
    Text(
      text = copy.cashInHandLabel,
      style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
      color = InkSecondary,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = copy.cashInHandAmount,
      style = MaterialTheme.typography.headlineMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
      ),
      color = EmeraldPrimary,
    )
    Spacer(modifier = Modifier.height(16.dp))

    CashflowRow(
      icon = Icons.Outlined.CreditCard,
      iconBg = MintContainer,
      iconTint = EmeraldPrimary,
      label = copy.todaySalesLabel,
      amount = copy.todaySalesAmount,
      amountColor = EmeraldPrimary,
    )
    Spacer(modifier = Modifier.height(10.dp))

    CashflowRow(
      icon = Icons.Outlined.ArrowDownward,
      iconBg = MintContainer,
      iconTint = EmeraldPrimary,
      label = copy.otherIncomeLabel,
      amount = copy.otherIncomeAmount,
      amountColor = EmeraldPrimary,
    )
    Spacer(modifier = Modifier.height(10.dp))

    CashflowRow(
      icon = Icons.Outlined.ArrowUpward,
      iconBg = DueRedContainer,
      iconTint = DueRed,
      label = copy.expenseLabel,
      amount = copy.expenseAmount,
      amountColor = DueRed,
    )
    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun CashflowRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  iconBg: androidx.compose.ui.graphics.Color,
  iconTint: androidx.compose.ui.graphics.Color,
  label: String,
  amount: String,
  amountColor: androidx.compose.ui.graphics.Color,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(MockupPill)
      .padding(horizontal = 10.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    TintedCircleBadge(
      backgroundColor = iconBg,
      size = 34.dp,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall.copy(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
      ),
      color = InkDark,
      modifier = Modifier.weight(1f),
    )
    Text(
      text = amount,
      style = MaterialTheme.typography.bodySmall.copy(
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = amountColor,
    )
  }
}

/**
 * Screenshot 6 (image_8a0ffbf5.png): Offline-first & Backup mockup.
 */
@Composable
fun OfflineBackupMockup(copy: OnboardingCopy) {
  PhoneMockupFrame {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(MockupPill)
          .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.WifiOff,
          contentDescription = null,
          tint = InkSecondary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = copy.offlineChip,
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
          ),
          color = InkSecondary,
        )
      }

      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .background(MockupPill)
          .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.CloudUpload,
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = copy.backupChip,
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
          ),
          color = EmeraldPrimary,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    repeat(3) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(MockupPill)
          .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MintContainer),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = copy.entrySaved,
          style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
          ),
          color = InkDark,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.Outlined.Check,
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(18.dp),
        )
      }
      if (it < 2) Spacer(modifier = Modifier.height(10.dp))
    }

    Spacer(modifier = Modifier.height(14.dp))
  }
}
