package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DashboardCopy
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.TransactionKind
import com.example.data.formatTaka
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SurfaceWhite

@Composable
fun AddPartyDialog(
  partyType: PartyType,
  copy: DashboardCopy,
  onDismiss: () -> Unit,
  onSave: (name: String, mobile: String, address: String, openingDue: Double) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var openingDue by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceWhite,
    title = {
      Text(
        text = if (partyType == PartyType.CUSTOMER) copy.addNewCustomer else copy.addNewSupplier,
        fontWeight = FontWeight.Bold,
        color = InkDark,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(copy.nameLabel) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = mobile,
          onValueChange = { mobile = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
          label = { Text(copy.mobileLabel) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text(copy.addressLabel) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = openingDue,
          onValueChange = { openingDue = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text(copy.openingDueLabel) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isNotBlank()) {
            onSave(name, mobile, address, openingDue.toDoubleOrNull() ?: 0.0)
            onDismiss()
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(copy.saveButton, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(copy.cancelButton, color = InkSecondary)
      }
    },
  )
}

@Composable
fun BatchAddPartiesDialog(
  partyType: PartyType,
  copy: DashboardCopy,
  onDismiss: () -> Unit,
  onSaveBatch: (List<Triple<String, String, Double>>) -> Unit,
) {
  var rawText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceWhite,
    title = {
      Text(text = copy.batchTitle, fontWeight = FontWeight.Bold, color = InkDark)
    },
    text = {
      Column {
        Text(
          text = copy.batchHint,
          color = InkSecondary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = rawText,
          onValueChange = { rawText = it },
          minLines = 4,
          maxLines = 8,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsed = rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
              val parts = line.split(",").map { it.trim() }
              val name = parts.getOrNull(0).orEmpty()
              if (name.isBlank()) return@mapNotNull null
              val mobile = parts.getOrNull(1).orEmpty()
              val due = parts.getOrNull(2)?.toDoubleOrNull() ?: 0.0
              Triple(name, mobile, due)
            }
          if (parsed.isNotEmpty()) {
            onSaveBatch(parsed)
          }
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(copy.saveButton, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(copy.cancelButton, color = InkSecondary)
      }
    },
  )
}

@Composable
fun PartyActionDialog(
  party: LedgerParty,
  copy: DashboardCopy,
  onDismiss: () -> Unit,
  onRecord: (TransactionKind, Double, String) -> Unit,
  onDelete: () -> Unit,
) {
  var amountText by remember { mutableStateOf("") }
  var noteText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceWhite,
    title = {
      Column {
        Text(text = party.name, fontWeight = FontWeight.Bold, color = InkDark)
        Text(
          text = if (party.balance > 0) formatTaka(party.balance) else copy.noDueBalance,
          color = if (party.balance > 0) DueRed else EmeraldPrimary,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
          label = { Text(copy.amountLabel) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text(copy.noteLabel) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = {
              val amt = amountText.toDoubleOrNull() ?: 0.0
              if (amt > 0) {
                onRecord(TransactionKind.DUE, amt, noteText)
                onDismiss()
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = DueRed),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text(copy.addDueButton, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = {
              val amt = amountText.toDoubleOrNull() ?: 0.0
              if (amt > 0) {
                onRecord(TransactionKind.PAYMENT, amt, noteText)
                onDismiss()
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Text(copy.addPaymentButton, fontWeight = FontWeight.Bold)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(copy.closeButton, color = InkDark)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = {
          onDelete()
          onDismiss()
        },
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(copy.deleteButton, color = DueRed)
      }
    },
  )
}

@Composable
fun SimpleInfoDialog(
  title: String,
  body: String,
  closeText: String,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = SurfaceWhite,
    title = { Text(text = title, fontWeight = FontWeight.Bold, color = InkDark) },
    text = { Text(text = body, color = InkSecondary) },
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(closeText, fontWeight = FontWeight.Bold)
      }
    },
  )
}
