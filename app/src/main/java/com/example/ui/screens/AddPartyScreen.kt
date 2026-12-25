package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AddPartyCopy
import com.example.data.AppLanguage
import com.example.data.DeviceContact
import com.example.data.PartyPhotoStore
import com.example.data.PartyType
import com.example.data.addPartyCopyFor
import com.example.data.formatPhoneForLanguage
import com.example.data.hasReadContactsPermission
import com.example.data.loadDeviceContacts
import com.example.data.openAppSettings
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.io.File

/**
 * Full-screen Add Customer/Supplier flow matching screenshot image_43012452.png,
 * including photo picker sheet (image_76656a3b.png), contacts permission dialog (image_919f359e.png),
 * and single contact picker screen (image_609c5548.png).
 */
@Composable
fun AddPartyScreen(
  partyType: PartyType,
  language: AppLanguage,
  onBack: () -> Unit,
  onOpenBatchImport: () -> Unit,
  onSaveParty: (name: String, mobile: String, address: String, localPhotoPath: String?) -> Unit,
) {
  val copy = remember(language) { addPartyCopyFor(language) }
  val context = LocalContext.current

  var name by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var localPhotoPath by remember { mutableStateOf<String?>(null) }
  var showPhotoSheet by remember { mutableStateOf(false) }
  var showContactsPermissionDialog by remember { mutableStateOf(false) }
  var showPhonebookPicker by remember { mutableStateOf(false) }
  var saving by remember { mutableStateOf(false) }

  val contactsPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      showPhonebookPicker = true
    } else {
      showContactsPermissionDialog = true
    }
  }

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicturePreview(),
  ) { bitmap ->
    if (bitmap != null) {
      PartyPhotoStore.saveBitmap(context, bitmap)?.let { saved ->
        localPhotoPath = saved
      }
    }
  }

  val galleryLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      PartyPhotoStore.saveFromUri(context, uri)?.let { saved ->
        localPhotoPath = saved
      }
    }
  }

  if (showPhonebookPicker) {
    SingleContactPickerScreen(
      copy = copy,
      language = language,
      onBack = { showPhonebookPicker = false },
      onContactSelected = { contact ->
        name = contact.name
        mobile = contact.phone
        showPhonebookPicker = false
      },
    )
    return
  }

  BackHandler(onBack = onBack)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("add_party_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = copy.cancelButton,
          tint = InkDark,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = copy.addNewTitle,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 21.sp,
        ),
        color = InkDark,
      )
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
      // Phonebook shortcut button (SoftBlueTint matching image_43012452.png)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftBlueTint,
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .clip(RoundedCornerShape(16.dp))
          .clickable {
            if (hasReadContactsPermission(context)) {
              showPhonebookPicker = true
            } else {
              contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
          }
          .testTag("pick_from_phonebook_button"),
      ) {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.AccountBox,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = copy.pickFromPhonebook,
            style = MaterialTheme.typography.titleMedium.copy(
              fontWeight = FontWeight.Bold,
              fontSize = 16.5.sp,
            ),
            color = EmeraldPrimary,
          )
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Name & Photo section
      Text(
        text = copy.nameAndPhotoLabel,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        ),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clickable { showPhotoSheet = true }
            .testTag("party_photo_picker_button"),
        ) {
          Box(
            modifier = Modifier
              .size(58.dp)
              .align(Alignment.CenterStart)
              .clip(CircleShape)
              .background(SoftBlueTint)
              .border(1.dp, OutlineLight, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            if (localPhotoPath != null) {
              AsyncImage(
                model = File(localPhotoPath!!),
                contentDescription = copy.nameAndPhotoLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                style = MaterialTheme.typography.headlineSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 23.sp,
                ),
                color = InkDark,
              )
            }
          }
          Box(
            modifier = Modifier
              .size(24.dp)
              .align(Alignment.BottomEnd)
              .clip(CircleShape)
              .background(SurfaceWhite)
              .padding(2.dp)
              .clip(CircleShape)
              .background(EmeraldPrimary),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.PhotoCamera,
              contentDescription = copy.takePhotoCamera,
              tint = SurfaceWhite,
              modifier = Modifier.size(13.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = addPartyFieldColors(),
          modifier = Modifier
            .weight(1f)
            .height(58.dp)
            .testTag("add_party_name_input"),
        )
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Mobile number section
      Text(
        text = copy.mobileLabel,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        ),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = mobile,
        onValueChange = { mobile = it },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(14.dp),
        colors = addPartyFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .testTag("add_party_mobile_input"),
      )

      Spacer(modifier = Modifier.height(20.dp))

      // Identity or address section
      Text(
        text = copy.addressLabel,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        ),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = addPartyFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .testTag("add_party_address_input"),
      )

      Spacer(modifier = Modifier.height(24.dp))

      // Primary save button
      Button(
        onClick = {
          if (name.isNotBlank() && !saving) {
            saving = true
            onSaveParty(name.trim(), mobile.trim(), address.trim(), localPhotoPath)
          }
        },
        enabled = name.isNotBlank() && !saving,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = EmeraldPrimary,
          contentColor = SurfaceWhite,
          disabledContainerColor = EmeraldPrimary.copy(alpha = 0.85f),
          disabledContentColor = SurfaceWhite,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("add_party_save_button"),
      ) {
        Text(
          text = copy.saveButton,
          style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 16.5.sp,
          ),
        )
      }

      Spacer(modifier = Modifier.height(26.dp))

      // Divider with "অথবা"
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MockupBezel, thickness = 1.dp)
        Text(
          text = copy.orDivider,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
          color = InkSecondary,
          modifier = Modifier.padding(horizontal = 14.dp),
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = MockupBezel, thickness = 1.dp)
      }

      Spacer(modifier = Modifier.height(20.dp))

      // Emerald-outlined batch import card matching screenshot image_43012452.png
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.4.dp, EmeraldPrimary),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .clickable(onClick = onOpenBatchImport)
          .testTag("open_old_ledger_batch_card"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MintContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_ledger_note),
              contentDescription = null,
              tint = EmeraldPrimary,
              modifier = Modifier.size(22.dp),
            )
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = copy.batchCardTitle,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
              color = EmeraldPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = copy.batchCardSubtitle,
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
              color = InkSecondary,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }

  if (showPhotoSheet) {
    PhotoPickerSheet(
      title = if (partyType == PartyType.CUSTOMER) copy.customerPhotoTitle else copy.supplierPhotoTitle,
      copy = copy,
      onDismiss = { showPhotoSheet = false },
      onCameraClick = {
        showPhotoSheet = false
        cameraLauncher.launch(null)
      },
      onGalleryClick = {
        showPhotoSheet = false
        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
    )
  }

  if (showContactsPermissionDialog) {
    ContactsPermissionDialog(
      copy = copy,
      onDismiss = { showContactsPermissionDialog = false },
      onOpenSettings = {
        showContactsPermissionDialog = false
        openAppSettings(context)
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoPickerSheet(
  title: String,
  copy: AddPartyCopy,
  onDismiss: () -> Unit,
  onCameraClick: () -> Unit,
  onGalleryClick: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SurfaceWhite,
    dragHandle = null,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(top = 22.dp, bottom = 14.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 20.sp,
        ),
        color = InkDark,
        modifier = Modifier.padding(horizontal = 20.dp),
      )
      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MockupBezel, thickness = 1.dp)

      PhotoSheetRow(
        icon = {
          Icon(
            imageVector = Icons.Outlined.PhotoCamera,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(22.dp),
          )
        },
        label = copy.takePhotoCamera,
        onClick = onCameraClick,
        testTag = "photo_sheet_camera",
      )
      HorizontalDivider(color = MockupBezel, thickness = 1.dp)

      PhotoSheetRow(
        icon = {
          Icon(
            imageVector = Icons.Outlined.PhotoLibrary,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(22.dp),
          )
        },
        label = copy.chooseFromGallery,
        onClick = onGalleryClick,
        testTag = "photo_sheet_gallery",
      )
    }
  }
}

@Composable
private fun PhotoSheetRow(
  icon: @Composable () -> Unit,
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 20.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(46.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(MintContainer),
      contentAlignment = Alignment.Center,
    ) {
      icon()
    }
    Spacer(modifier = Modifier.width(16.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 16.5.sp,
      ),
      color = InkDark,
    )
  }
}

@Composable
fun ContactsPermissionDialog(
  copy: AddPartyCopy,
  onDismiss: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = SurfaceWhite,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 22.dp, vertical = 24.dp),
      ) {
        Text(
          text = copy.contactsPermTitle,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
          ),
          color = InkDark,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = copy.contactsPermBody,
          style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
          ),
          color = InkSecondary,
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, OutlineLight),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkDark),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("contacts_perm_cancel"),
          ) {
            Text(
              text = copy.cancelButton,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
            )
          }
          Button(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .weight(1f)
              .height(52.dp)
              .testTag("contacts_perm_settings"),
          ) {
            Text(
              text = copy.openSettingsButton,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              ),
            )
          }
        }
      }
    }
  }
}

/**
 * Full-screen single contact picker matching screenshot image_609c5548.png.
 */
@Composable
fun SingleContactPickerScreen(
  copy: AddPartyCopy,
  language: AppLanguage,
  onBack: () -> Unit,
  onContactSelected: (DeviceContact) -> Unit,
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var loading by remember { mutableStateOf(true) }
  var contacts by remember { mutableStateOf<List<DeviceContact>>(emptyList()) }

  LaunchedEffect(Unit) {
    contacts = loadDeviceContacts(context)
    loading = false
  }

  val filtered = remember(contacts, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) contacts else contacts.filter {
      it.name.lowercase().contains(q) || it.phone.lowercase().contains(q)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(48.dp)
          .testTag("phonebook_picker_back"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = copy.cancelButton,
          tint = InkDark,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = copy.phonebookPickerTitle,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 21.sp,
        ),
        color = InkDark,
      )
    }

    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      leadingIcon = {
        Icon(
          imageVector = Icons.Outlined.Search,
          contentDescription = null,
          tint = InkSecondary,
          modifier = Modifier.size(22.dp),
        )
      },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = SurfaceWhite,
        unfocusedContainerColor = SurfaceWhite,
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = EmeraldPrimary,
        cursorColor = EmeraldPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
        .height(54.dp)
        .testTag("phonebook_picker_search"),
    )

    if (loading) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = EmeraldPrimary)
      }
    } else if (filtered.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = copy.noContactsFound,
          style = MaterialTheme.typography.bodyLarge,
          color = InkSecondary,
        )
      }
    } else {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, MockupBezel),
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 16.dp, vertical = 6.dp),
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(vertical = 2.dp),
        ) {
          itemsIndexed(filtered, key = { idx, item -> "${item.id}_$idx" }) { index, contact ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onContactSelected(contact) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(SoftBlueTint),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = contact.name.trim().take(1).uppercase().ifBlank { "?" },
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                  ),
                  color = InkDark,
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = contact.name,
                  style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                  ),
                  color = InkDark,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatPhoneForLanguage(contact.phone, language),
                  style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                  ),
                  color = EmeraldPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (index < filtered.lastIndex) {
              HorizontalDivider(color = MockupBezel, thickness = 1.dp)
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun addPartyFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedContainerColor = SurfaceWhite,
  unfocusedContainerColor = SurfaceWhite,
  focusedBorderColor = EmeraldPrimary,
  unfocusedBorderColor = OutlineLight,
  cursorColor = EmeraldPrimary,
  focusedTextColor = InkDark,
  unfocusedTextColor = InkDark,
)
