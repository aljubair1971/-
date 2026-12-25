package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.LedgerParty
import com.example.data.PartyType
import com.example.data.ShopTask
import com.example.data.TaskBookCopy
import com.example.data.TaskRepeatRule
import com.example.data.formatDateMillis
import com.example.data.formatNumberString
import com.example.data.labelFor
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MockupBezel
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SurfaceWhite
import java.util.Calendar
import java.util.Locale

enum class TaskBookTab {
  TODAY,
  UPCOMING,
  DONE,
}

enum class AddEntrySegment {
  TASK,
  PURCHASE_LIST,
}

private val SegmentedTrackBg = Color(0xFFF3F5F8)

private fun startOfDayMillis(timeMillis: Long): Long {
  val cal = Calendar.getInstance()
  cal.timeInMillis = timeMillis
  cal.set(Calendar.HOUR_OF_DAY, 0)
  cal.set(Calendar.MINUTE, 0)
  cal.set(Calendar.SECOND, 0)
  cal.set(Calendar.MILLISECOND, 0)
  return cal.timeInMillis
}

@Composable
fun TaskBookScreen(
  language: AppLanguage,
  copy: TaskBookCopy,
  tasks: List<ShopTask>,
  onBack: () -> Unit,
  onOpenAddNew: (AddEntrySegment) -> Unit,
  onEditTask: (ShopTask) -> Unit,
  onToggleTask: (ShopTask) -> Unit,
  onDeleteTask: (String) -> Unit,
) {
  BackHandler(onBack = onBack)
  var selectedTab by remember { mutableStateOf(TaskBookTab.TODAY) }

  val todayStart = remember { startOfDayMillis(System.currentTimeMillis()) }
  val tomorrowStart = remember(todayStart) { todayStart + 86_400_000L }

  val todayTasks = remember(tasks, tomorrowStart) {
    tasks.filter { !it.completed && (it.dueDateMillis == 0L || it.dueDateMillis < tomorrowStart) }
  }
  val upcomingTasks = remember(tasks, tomorrowStart) {
    tasks.filter { !it.completed && it.dueDateMillis >= tomorrowStart }
  }
  val doneTasks = remember(tasks) {
    tasks.filter { it.completed }
  }

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Top Bar matching image_a722aeee.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("task_book_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = copy.title,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
        )
      }

      // 3-tab segmented switcher (আজ • ০ | সামনে • ০ | শেষ হয়েছে)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = SegmentedTrackBg,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        ) {
          TaskSegmentedTab(
            label = copy.tabToday(todayTasks.size),
            selected = selectedTab == TaskBookTab.TODAY,
            onClick = { selectedTab = TaskBookTab.TODAY },
            modifier = Modifier.weight(1f),
            testTag = "task_tab_today",
          )
          TaskSegmentedTab(
            label = copy.tabUpcoming(upcomingTasks.size),
            selected = selectedTab == TaskBookTab.UPCOMING,
            onClick = { selectedTab = TaskBookTab.UPCOMING },
            modifier = Modifier.weight(1f),
            testTag = "task_tab_upcoming",
          )
          TaskSegmentedTab(
            label = copy.tabDone,
            selected = selectedTab == TaskBookTab.DONE,
            onClick = { selectedTab = TaskBookTab.DONE },
            modifier = Modifier.weight(1f),
            testTag = "task_tab_done",
          )
        }
      }

      val activeList = when (selectedTab) {
        TaskBookTab.TODAY -> todayTasks
        TaskBookTab.UPCOMING -> upcomingTasks
        TaskBookTab.DONE -> doneTasks
      }

      when {
        // Exact Today Empty State Card matching image_a722aeee.png
        selectedTab == TaskBookTab.TODAY && activeList.isEmpty() -> {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, MockupBezel),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 30.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier = Modifier
                  .size(72.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .background(MintContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.AssignmentTurnedIn,
                  contentDescription = null,
                  tint = EmeraldPrimary,
                  modifier = Modifier.size(34.dp),
                )
              }
              Spacer(modifier = Modifier.height(18.dp))
              Text(
                text = copy.noTasksToday,
                style = MaterialTheme.typography.titleLarge.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 20.sp,
                ),
                color = InkDark,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(20.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Button(
                  onClick = { onOpenAddNew(AddEntrySegment.TASK) },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = SurfaceWhite,
                  ),
                  elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("task_empty_new_task_button"),
                ) {
                  Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = copy.newTaskButton,
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 14.5.sp,
                    ),
                    maxLines = 1,
                  )
                }
                Surface(
                  onClick = { onOpenAddNew(AddEntrySegment.PURCHASE_LIST) },
                  shape = RoundedCornerShape(14.dp),
                  color = SoftBlueTint,
                  modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("task_empty_purchase_list_button"),
                ) {
                  Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.ShoppingCart,
                      contentDescription = null,
                      tint = EmeraldPrimary,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = copy.purchaseListButton,
                      style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                      ),
                      color = EmeraldPrimary,
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }

        // Exact Upcoming / Done / Non-empty layout matching image_c11b5d28.png & image_970338e4.png
        else -> {
          Button(
            onClick = { onOpenAddNew(AddEntrySegment.TASK) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp)
              .height(52.dp)
              .testTag("task_new_combined_button"),
          ) {
            Icon(imageVector = Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = copy.newTaskOrPurchaseListButton,
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
              ),
            )
          }

          if (activeList.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = when (selectedTab) {
                  TaskBookTab.UPCOMING -> copy.noTasksUpcoming
                  TaskBookTab.DONE -> copy.noTasksDone
                  TaskBookTab.TODAY -> copy.noTasksToday
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = InkSecondary,
                textAlign = TextAlign.Center,
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(activeList, key = { it.id }) { task ->
                TaskRowCard(
                  task = task,
                  language = language,
                  copy = copy,
                  onClick = { onEditTask(task) },
                  onToggle = { onToggleTask(task) },
                  onDelete = { onDeleteTask(task.id) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TaskSegmentedTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  Box(
    modifier = modifier
      .height(44.dp)
      .clip(RoundedCornerShape(11.dp))
      .background(if (selected) MintContainer else Color.Transparent)
      .clickable(onClick = onClick)
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
      ),
      color = if (selected) EmeraldPrimary else InkSecondary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun TaskRowCard(
  task: ShopTask,
  language: AppLanguage,
  copy: TaskBookCopy,
  onClick: () -> Unit,
  onToggle: () -> Unit,
  onDelete: () -> Unit,
) {
  val repeatEnum = remember(task.repeatRule) {
    TaskRepeatRule.entries.find { it.name == task.repeatRule } ?: TaskRepeatRule.ONCE
  }
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
    border = BorderStroke(1.dp, MockupBezel),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Checkbox(
        checked = task.completed,
        onCheckedChange = { onToggle() },
        colors = CheckboxDefaults.colors(checkedColor = EmeraldPrimary),
      )
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(top = 8.dp),
      ) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
          ),
          color = if (task.completed) InkSecondary else InkDark,
        )
        if (task.note.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = task.note,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        val metaItems = buildList {
          if (task.dueDateMillis > 0L) add(formatDateMillis(task.dueDateMillis, language))
          if (task.reminderTime.isNotBlank()) add(formatNumberString(task.reminderTime, language))
          if (repeatEnum != TaskRepeatRule.ONCE) add(repeatEnum.labelFor(copy))
          if (task.customerName.isNotBlank()) add(task.customerName)
          if (task.assigneeName.isNotBlank()) add(task.assigneeName)
        }
        if (metaItems.isNotEmpty()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = metaItems.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = EmeraldPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = copy.deleteButton,
          tint = InkSecondary,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddTaskOrPurchaseListScreen(
  language: AppLanguage,
  copy: TaskBookCopy,
  initialSegment: AddEntrySegment,
  editingTask: ShopTask?,
  parties: List<LedgerParty>,
  onBack: () -> Unit,
  onSaveTask: (
    title: String,
    note: String,
    dueDateMillis: Long,
    reminderTime: String,
    repeatRule: String,
    customerId: String,
    customerName: String,
    assigneeName: String,
  ) -> Unit,
  onCreatePurchaseList: (listName: String) -> Unit,
) {
  BackHandler(onBack = onBack)

  var segment by remember(initialSegment, editingTask) {
    mutableStateOf(if (editingTask != null) AddEntrySegment.TASK else initialSegment)
  }

  // Task form state
  var title by remember(editingTask) { mutableStateOf(editingTask?.title.orEmpty()) }
  var note by remember(editingTask) { mutableStateOf(editingTask?.note.orEmpty()) }
  var dueDateMillis by remember(editingTask) {
    mutableLongStateOf(
      if (editingTask != null && editingTask.dueDateMillis > 0L) editingTask.dueDateMillis
      else startOfDayMillis(System.currentTimeMillis()),
    )
  }
  var reminderTime by remember(editingTask) { mutableStateOf(editingTask?.reminderTime.orEmpty()) }
  var repeatRule by remember(editingTask) {
    mutableStateOf(
      TaskRepeatRule.entries.find { it.name == editingTask?.repeatRule } ?: TaskRepeatRule.ONCE,
    )
  }
  var customerId by remember(editingTask) { mutableStateOf(editingTask?.customerId.orEmpty()) }
  var customerName by remember(editingTask) { mutableStateOf(editingTask?.customerName.orEmpty()) }
  var assigneeName by remember(editingTask) { mutableStateOf(editingTask?.assigneeName.orEmpty()) }

  // Purchase list form state (matching image_81a1f642.png & image_b1eb959b.png)
  var listNameField by remember(copy.defaultListName) {
    mutableStateOf(
      TextFieldValue(
        text = copy.defaultListName,
        selection = TextRange(0, copy.defaultListName.length),
      ),
    )
  }

  // Dialog / sheet flags
  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }
  var showRepeatMenu by remember { mutableStateOf(false) }
  var showCustomerSheet by remember { mutableStateOf(false) }
  var showAssigneeDialog by remember { mutableStateOf(false) }

  val customers = remember(parties) {
    parties.filter { it.partyType == PartyType.CUSTOMER.name }
  }

  Scaffold(containerColor = SurfaceWhite) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      // Top Bar matching image_368a22ed.png & image_81a1f642.png
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("add_entry_back_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = InkDark,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (editingTask != null) copy.editTaskTitle else copy.addNewTitle,
          style = MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
          ),
          color = InkDark,
        )
      }

      // 2-tab segmented switcher (কাজ | কেনার তালিকা)
      if (editingTask == null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = SegmentedTrackBg,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
          ) {
            TaskSegmentedTab(
              label = copy.segmentTask,
              selected = segment == AddEntrySegment.TASK,
              onClick = { segment = AddEntrySegment.TASK },
              modifier = Modifier.weight(1f),
              testTag = "add_segment_task",
            )
            TaskSegmentedTab(
              label = copy.segmentPurchaseList,
              selected = segment == AddEntrySegment.PURCHASE_LIST,
              onClick = { segment = AddEntrySegment.PURCHASE_LIST },
              modifier = Modifier.weight(1f),
              testTag = "add_segment_purchase_list",
            )
          }
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        if (segment == AddEntrySegment.TASK) {
          // Exact Task form matching image_368a22ed.png & image_c366da4c.png
          Text(
            text = copy.whatToDoLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
            color = InkDark,
            modifier = Modifier.padding(bottom = 8.dp),
          )
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = taskFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("task_title_input"),
          )

          Spacer(modifier = Modifier.height(16.dp))

          Text(
            text = copy.noteOptionalLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
            color = InkDark,
            modifier = Modifier.padding(bottom = 8.dp),
          )
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            colors = taskFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("task_note_input"),
          )

          Spacer(modifier = Modifier.height(18.dp))

          // Action pill chips Row 1 & Row 2 matching image_368a22ed.png
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TaskActionPill(
              icon = Icons.Outlined.CalendarToday,
              label = formatDateMillis(dueDateMillis, language),
              highlighted = true,
              onClick = { showDatePicker = true },
              testTag = "task_date_chip",
            )
            TaskActionPill(
              icon = Icons.Outlined.Alarm,
              label = if (reminderTime.isNotBlank()) formatNumberString(reminderTime, language) else copy.reminderLabel,
              highlighted = reminderTime.isNotBlank(),
              onClick = { showTimePicker = true },
              testTag = "task_reminder_chip",
            )
            Box {
              TaskActionPill(
                icon = Icons.Outlined.Loop,
                label = repeatRule.labelFor(copy),
                highlighted = repeatRule != TaskRepeatRule.ONCE,
                onClick = { showRepeatMenu = true },
                testTag = "task_repeat_chip",
              )
              DropdownMenu(
                expanded = showRepeatMenu,
                onDismissRequest = { showRepeatMenu = false },
                containerColor = SurfaceWhite,
              ) {
                TaskRepeatRule.entries.forEach { rule ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = rule.labelFor(copy),
                        fontWeight = if (rule == repeatRule) FontWeight.Bold else FontWeight.Normal,
                        color = if (rule == repeatRule) EmeraldPrimary else InkDark,
                      )
                    },
                    onClick = {
                      repeatRule = rule
                      showRepeatMenu = false
                    },
                  )
                }
              }
            }
            TaskActionPill(
              icon = Icons.Outlined.Group,
              label = customerName.ifBlank { copy.customerChip },
              highlighted = customerName.isNotBlank(),
              onClick = { showCustomerSheet = true },
              testTag = "task_customer_chip",
            )
            TaskActionPill(
              icon = Icons.Outlined.Group,
              label = assigneeName.ifBlank { copy.assigneeChip },
              highlighted = assigneeName.isNotBlank(),
              onClick = { showAssigneeDialog = true },
              testTag = "task_assignee_chip",
            )
          }

          Spacer(modifier = Modifier.height(22.dp))

          Button(
            onClick = {
              val cleanTitle = title.trim()
              if (cleanTitle.isNotEmpty()) {
                onSaveTask(
                  cleanTitle,
                  note.trim(),
                  dueDateMillis,
                  reminderTime,
                  repeatRule.name,
                  customerId,
                  customerName,
                  assigneeName.trim(),
                )
              }
            },
            enabled = title.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
              disabledContainerColor = EmeraldPrimary.copy(alpha = 0.45f),
              disabledContentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("task_save_button"),
          ) {
            Text(
              text = copy.saveButton,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.5.sp),
            )
          }
        } else {
          // Exact Purchase List tab inside নতুন যোগ করুন matching image_81a1f642.png & image_b1eb959b.png
          Text(
            text = copy.listNameLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.5.sp),
            color = InkDark,
            modifier = Modifier.padding(bottom = 8.dp),
          )
          OutlinedTextField(
            value = listNameField,
            onValueChange = { listNameField = it },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = taskFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("task_purchase_list_name_input"),
          )

          Spacer(modifier = Modifier.height(14.dp))

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            copy.listPresets.forEach { preset ->
              Surface(
                onClick = {
                  listNameField = TextFieldValue(
                    text = preset,
                    selection = TextRange(preset.length),
                  )
                },
                shape = RoundedCornerShape(50),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, OutlineLight),
                modifier = Modifier.height(48.dp),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 18.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = preset,
                    style = MaterialTheme.typography.titleSmall.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 14.sp,
                    ),
                    color = InkDark,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(20.dp))

          Button(
            onClick = {
              val clean = listNameField.text.trim()
              if (clean.isNotEmpty()) onCreatePurchaseList(clean)
            },
            enabled = listNameField.text.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = SurfaceWhite,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("task_create_purchase_list_button"),
          ) {
            Icon(imageVector = Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = copy.createListButton,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.5.sp),
            )
          }
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { dueDateMillis = it }
            showDatePicker = false
          },
        ) {
          Text(copy.okButton, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(copy.cancelButton, color = InkSecondary)
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showTimePicker) {
    val timePickerState = rememberTimePickerState()
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      containerColor = SurfaceWhite,
      title = { Text(copy.reminderLabel, fontWeight = FontWeight.Bold, color = InkDark) },
      text = { TimePicker(state = timePickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            reminderTime = String.format(Locale.US, "%02d:%02d", timePickerState.hour, timePickerState.minute)
            showTimePicker = false
          },
        ) {
          Text(copy.okButton, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        Row {
          if (reminderTime.isNotBlank()) {
            TextButton(
              onClick = {
                reminderTime = ""
                showTimePicker = false
              },
            ) {
              Text(copy.clearReminder, color = InkSecondary)
            }
          }
          TextButton(onClick = { showTimePicker = false }) {
            Text(copy.cancelButton, color = InkSecondary)
          }
        }
      },
    )
  }

  if (showCustomerSheet) {
    ChooseCustomerBottomSheet(
      copy = copy,
      customers = customers,
      selectedCustomerId = customerId,
      onDismiss = { showCustomerSheet = false },
      onSelect = { party ->
        if (party == null) {
          customerId = ""
          customerName = ""
        } else {
          customerId = party.id
          customerName = party.name
        }
        showCustomerSheet = false
      },
    )
  }

  if (showAssigneeDialog) {
    var tempName by remember { mutableStateOf(assigneeName) }
    AlertDialog(
      onDismissRequest = { showAssigneeDialog = false },
      containerColor = SurfaceWhite,
      title = { Text(copy.assigneeDialogTitle, fontWeight = FontWeight.Bold, color = InkDark) },
      text = {
        OutlinedTextField(
          value = tempName,
          onValueChange = { tempName = it },
          placeholder = { Text(copy.assigneeInputHint) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          colors = taskFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            assigneeName = tempName.trim()
            showAssigneeDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(copy.okButton, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAssigneeDialog = false }) {
          Text(copy.cancelButton, color = InkSecondary)
        }
      },
    )
  }
}

@Composable
private fun taskFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedContainerColor = SurfaceWhite,
  unfocusedContainerColor = SurfaceWhite,
  focusedBorderColor = EmeraldPrimary,
  unfocusedBorderColor = OutlineLight,
  cursorColor = EmeraldPrimary,
)

@Composable
private fun TaskActionPill(
  icon: ImageVector,
  label: String,
  highlighted: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (highlighted) MintContainer else SurfaceWhite,
    border = BorderStroke(1.dp, if (highlighted) EmeraldPrimary else OutlineLight),
    modifier = Modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (highlighted) EmeraldPrimary else InkDark,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.titleSmall.copy(
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
        ),
        color = if (highlighted) EmeraldPrimary else InkDark,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseCustomerBottomSheet(
  copy: TaskBookCopy,
  customers: List<LedgerParty>,
  selectedCustomerId: String,
  onDismiss: () -> Unit,
  onSelect: (LedgerParty?) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }

  val filtered = remember(customers, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) customers else customers.filter {
      it.name.lowercase().contains(q) || it.mobile.lowercase().contains(q)
    }
  }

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
        .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
      Text(
        text = copy.chooseCustomerTitle,
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        color = InkDark,
      )
      Spacer(modifier = Modifier.height(14.dp))
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = InkSecondary) },
        placeholder = { Text(copy.searchNameHint, color = InkSecondary) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = taskFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .clickable { onSelect(null) }
          .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = copy.noneOption, style = MaterialTheme.typography.bodyLarge, color = InkDark, modifier = Modifier.weight(1f))
        if (selectedCustomerId.isBlank()) {
          Icon(Icons.Outlined.Check, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
        }
      }
      if (filtered.isEmpty()) {
        Text(
          text = copy.noCustomersHint,
          style = MaterialTheme.typography.bodyMedium,
          color = InkSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
        )
      } else {
        HorizontalDivider(color = MockupBezel)
        filtered.forEach { customer ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelect(customer) }
              .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(text = customer.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = InkDark)
              if (customer.mobile.isNotBlank()) {
                Text(text = customer.mobile, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
              }
            }
            if (selectedCustomerId == customer.id) {
              Icon(Icons.Outlined.Check, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
