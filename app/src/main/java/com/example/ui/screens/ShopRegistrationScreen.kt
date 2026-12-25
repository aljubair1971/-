package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.ShopOptions
import com.example.data.UserProfile
import com.example.data.UserProfileRepository
import com.example.data.registrationCopyFor
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SurfaceWhite
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

/**
 * Matches screenshots image_03961119.png, image_ce8b3c94.png, and image_6e6ff581.png:
 * "একটি অ্যাকাউন্ট তৈরি করুন" shop registration form shown after Google Sign-In.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShopRegistrationScreen(
  user: FirebaseUser,
  initialProfile: UserProfile?,
  selectedLanguage: AppLanguage,
  userProfileRepository: UserProfileRepository,
  isEditingExisting: Boolean = false,
  onCancelEdit: (() -> Unit)? = null,
  onRegistrationSaved: (UserProfile) -> Unit,
) {
  val copy = registrationCopyFor(selectedLanguage)
  val scope = rememberCoroutineScope()
  val scrollState = rememberScrollState()

  var ownerName by rememberSaveable(user.uid) {
    mutableStateOf(
      initialProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: user.displayName.orEmpty(),
    )
  }
  var shopName by rememberSaveable(user.uid) {
    mutableStateOf(initialProfile?.shopName.orEmpty())
  }
  var mobileNumber by rememberSaveable(user.uid) {
    mutableStateOf(initialProfile?.mobileNumber.orEmpty())
  }
  var selectedPayments by rememberSaveable(user.uid) {
    mutableStateOf(initialProfile?.paymentMethods?.toList().orEmpty())
  }
  var selectedShopType by rememberSaveable(user.uid) {
    mutableStateOf(initialProfile?.shopType.orEmpty())
  }
  var shopAddress by rememberSaveable(user.uid) {
    mutableStateOf(initialProfile?.shopAddress.orEmpty())
  }

  var isSaving by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  if (isEditingExisting && onCancelEdit != null) {
    BackHandler(enabled = !isSaving) {
      onCancelEdit()
    }
  }

  Scaffold(
    containerColor = SurfaceWhite,
    bottomBar = {
      Surface(
        color = SurfaceWhite,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          HorizontalDivider(color = MockupBezel.copy(alpha = 0.7f), thickness = 1.dp)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 560.dp)
              .padding(horizontal = 20.dp, vertical = 14.dp),
          ) {
            Button(
              onClick = {
                errorMessage = null
                val cleanName = ownerName.trim()
                val cleanShop = shopName.trim()
                val cleanMobile = mobileNumber.trim()

                when {
                  cleanName.isBlank() -> {
                    errorMessage = copy.validationMissingName
                    return@Button
                  }
                  cleanShop.isBlank() -> {
                    errorMessage = copy.validationMissingShopName
                    return@Button
                  }
                  cleanMobile.length < 7 -> {
                    errorMessage = copy.validationMissingMobile
                    return@Button
                  }
                }

                isSaving = true
                scope.launch {
                  val result = userProfileRepository.saveShopRegistration(
                    user = user,
                    ownerName = cleanName,
                    shopName = cleanShop,
                    mobileNumber = cleanMobile,
                    paymentMethods = if (cleanMobile.isNotBlank()) selectedPayments else emptyList(),
                    shopType = selectedShopType,
                    shopAddress = shopAddress,
                    language = selectedLanguage,
                  )
                  isSaving = false
                  result.onSuccess { saved ->
                    onRegistrationSaved(saved)
                  }.onFailure {
                    errorMessage = copy.saveErrorFallback
                  }
                }
              },
              enabled = !isSaving,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = SurfaceWhite,
              ),
              elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("registration_continue_button"),
            ) {
              if (isSaving) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  color = SurfaceWhite,
                  strokeWidth = 2.5.dp,
                )
              } else {
                Text(
                  text = copy.continueButton,
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                  ),
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
      ) {
        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = copy.title,
          style = MaterialTheme.typography.headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
          ),
          color = InkDark,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = copy.subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontSize = 15.sp,
            lineHeight = 22.sp,
          ),
          color = InkSecondary,
        )

        Spacer(modifier = Modifier.height(22.dp))

        // 1. আপনার নাম কী?
        RegistrationFieldLabel(text = copy.ownerNameLabel)
        Spacer(modifier = Modifier.height(8.dp))
        RegistrationTextField(
          value = ownerName,
          onValueChange = {
            ownerName = it
            errorMessage = null
          },
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
          ),
          testTag = "reg_owner_name_input",
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2. আপনার দোকানের নাম কী?
        RegistrationFieldLabel(text = copy.shopNameLabel)
        Spacer(modifier = Modifier.height(8.dp))
        RegistrationTextField(
          value = shopName,
          onValueChange = {
            shopName = it
            errorMessage = null
          },
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
          ),
          testTag = "reg_shop_name_input",
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 3. আপনার মোবাইল নাম্বার?
        RegistrationFieldLabel(text = copy.mobileNumberLabel)
        Spacer(modifier = Modifier.height(8.dp))
        RegistrationTextField(
          value = mobileNumber,
          onValueChange = { input ->
            mobileNumber = input.filter { it.isDigit() || it == '+' }.take(15)
            errorMessage = null
          },
          keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next,
          ),
          testTag = "reg_mobile_input",
        )

        // 4. Conditional section revealed once mobile number has digits (matching screenshot 3!)
        AnimatedVisibility(
          visible = mobileNumber.trim().isNotEmpty(),
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column {
            Spacer(modifier = Modifier.height(20.dp))
            RegistrationFieldLabel(text = copy.paymentPromptLabel)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ShopOptions.paymentMethods.forEach { option ->
                val isSelected = selectedPayments.contains(option.key)
                SelectablePillChip(
                  label = option.label(selectedLanguage),
                  selected = isSelected,
                  onClick = {
                    selectedPayments = if (isSelected) {
                      selectedPayments - option.key
                    } else {
                      selectedPayments + option.key
                    }
                  },
                  testTag = "reg_payment_${option.key}",
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 5. আপনার দোকানের ধরন কোনটি?
        RegistrationFieldLabel(text = copy.shopTypeLabel)
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ShopOptions.shopTypes.forEach { option ->
            val isSelected = selectedShopType == option.key
            SelectablePillChip(
              label = option.label(selectedLanguage),
              selected = isSelected,
              onClick = {
                selectedShopType = if (isSelected) "" else option.key
              },
              testTag = "reg_shop_type_${option.key}",
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 6. আপনার দোকানের ঠিকানা?
        RegistrationFieldLabel(text = copy.shopAddressLabel)
        Spacer(modifier = Modifier.height(8.dp))
        RegistrationTextField(
          value = shopAddress,
          onValueChange = { shopAddress = it },
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
          ),
          testTag = "reg_shop_address_input",
        )

        AnimatedVisibility(visible = errorMessage != null) {
          Column {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DueRedContainer)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("reg_error_banner"),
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

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = copy.returningAccountNote,
          style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
          ),
          color = InkSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))
      }
    }
  }
}

@Composable
private fun RegistrationFieldLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleMedium.copy(
      fontWeight = FontWeight.Bold,
      fontSize = 15.5.sp,
    ),
    color = InkDark,
  )
}

@Composable
private fun RegistrationTextField(
  value: String,
  onValueChange: (String) -> Unit,
  keyboardOptions: KeyboardOptions,
  testTag: String,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = true,
    shape = RoundedCornerShape(14.dp),
    textStyle = MaterialTheme.typography.bodyLarge.copy(
      fontSize = 16.sp,
      color = InkDark,
    ),
    colors = OutlinedTextFieldDefaults.colors(
      focusedContainerColor = SurfaceWhite,
      unfocusedContainerColor = SurfaceWhite,
      focusedBorderColor = EmeraldPrimary,
      unfocusedBorderColor = OutlineLight,
      cursorColor = EmeraldPrimary,
    ),
    keyboardOptions = keyboardOptions,
    modifier = Modifier
      .fillMaxWidth()
      .height(56.dp)
      .testTag(testTag),
  )
}

/**
 * Rounded pill chip matching screenshots (48.dp touch target, emerald fill + white check when selected).
 */
@Composable
private fun SelectablePillChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = if (selected) EmeraldPrimary else SurfaceWhite,
    border = if (selected) null else BorderStroke(1.dp, OutlineLight),
    modifier = Modifier
      .height(48.dp)
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Outlined.Check,
          contentDescription = null,
          tint = SurfaceWhite,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
        ),
        color = if (selected) SurfaceWhite else InkDark,
      )
    }
  }
}
