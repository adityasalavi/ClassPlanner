package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlanStatus
import com.example.data.PlanType
import com.example.data.PlannerItem
import com.example.data.TaskCategory
import com.example.notifications.NotificationHelper
import com.example.ui.theme.StatusPresentGreen
import com.example.util.CalendarDayCell
import com.example.util.DateUtils

@Composable
fun MonthlyPlannerScreen(
  year: Int,
  monthZeroBased: Int,
  selectedDateKey: String,
  plans: List<PlannerItem>,
  categories: List<TaskCategory>,
  isSaving: Boolean,
  showNewPlanSheetOnStart: Boolean,
  onClearNewPlanTrigger: () -> Unit,
  onSelectDate: (String) -> Unit,
  onChangeMonth: (Int) -> Unit,
  onSavePlan: (
    existingId: String?,
    title: String,
    notes: String,
    dateKey: String,
    startTime: String,
    durationMinutes: Long,
    category: TaskCategory,
    classSection: String,
    planType: PlanType,
    status: PlanStatus,
    reminderEnabled: Boolean,
    reminderMinutesBefore: Long,
    onDone: (String) -> Unit,
  ) -> Unit,
  onCycleStatus: (PlannerItem) -> Unit,
  onDeletePlan: (String) -> Unit,
  onAddCategory: (name: String, colorHex: String, iconKey: String, onDone: () -> Unit) -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedCategoryFilterId by remember { mutableStateOf<String?>(null) }
  var editingPlan by remember { mutableStateOf<PlannerItem?>(null) }
  var isPlanDialogOpen by remember(showNewPlanSheetOnStart) { mutableStateOf(showNewPlanSheetOnStart) }
  var isCategoryDialogOpen by remember { mutableStateOf(false) }

  if (isPlanDialogOpen) {
    BackHandler {
      isPlanDialogOpen = false
      editingPlan = null
      onClearNewPlanTrigger()
    }
  }
  if (isCategoryDialogOpen) {
    BackHandler { isCategoryDialogOpen = false }
  }

  val monthCells = remember(year, monthZeroBased) { DateUtils.buildMonthGrid(year, monthZeroBased) }
  val filteredPlans =
    remember(plans, selectedCategoryFilterId) {
      if (selectedCategoryFilterId == null) plans
      else plans.filter { it.categoryId == selectedCategoryFilterId }
    }
  val plansByDate = remember(filteredPlans) { filteredPlans.groupBy { it.dateKey } }
  val dayPlans =
    remember(plansByDate, selectedDateKey) {
      plansByDate[selectedDateKey].orEmpty().sortedBy { it.startTime }
    }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 820.dp

    if (isWide) {
      Row(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Column(
          modifier = Modifier.weight(1.1f).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          PlannerHeaderAndCategories(
            year = year,
            monthZeroBased = monthZeroBased,
            categories = categories,
            selectedCategoryId = selectedCategoryFilterId,
            onChangeMonth = onChangeMonth,
            onSelectCategory = { selectedCategoryFilterId = it },
            onAddCategoryClick = { isCategoryDialogOpen = true },
            onAddPlanClick = {
              editingPlan = null
              isPlanDialogOpen = true
            },
          )
          MonthlyCalendarGrid(
            cells = monthCells,
            selectedDateKey = selectedDateKey,
            plansByDate = plansByDate,
            onSelectDate = onSelectDate,
          )
        }
        Column(modifier = Modifier.weight(0.9f)) {
          DayAgendaPanel(
            selectedDateKey = selectedDateKey,
            dayPlans = dayPlans,
            onCycleStatus = onCycleStatus,
            onEditPlan = {
              editingPlan = it
              isPlanDialogOpen = true
            },
            onDeletePlan = onDeletePlan,
            onExportCalendar = { plan ->
              val millis = DateUtils.parsePlanDateTimeMillis(plan.dateKey, plan.startTime)
              val opened = NotificationHelper.openCalendarInsert(context, plan, millis)
              if (!opened) onShowMessage("No calendar app found on this device.")
            },
            onScheduleReminder = { plan ->
              val millis = DateUtils.parsePlanDateTimeMillis(plan.dateKey, plan.startTime)
              val trigger = millis - (plan.reminderMinutesBefore * 60_000L)
              NotificationHelper.scheduleReminder(
                context = context,
                requestCode = plan.id.hashCode(),
                triggerAtMillis = trigger,
                title = "Upcoming ${plan.categoryName}: ${plan.title}",
                body = "${plan.startTime} • ${plan.classSection.ifBlank { "ClassPlan" }}",
              )
              onShowMessage("Push reminder scheduled for ${plan.title}.")
            },
            onAddPlanClick = {
              editingPlan = null
              isPlanDialogOpen = true
            },
          )
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        item {
          Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
            PlannerHeaderAndCategories(
              year = year,
              monthZeroBased = monthZeroBased,
              categories = categories,
              selectedCategoryId = selectedCategoryFilterId,
              onChangeMonth = onChangeMonth,
              onSelectCategory = { selectedCategoryFilterId = it },
              onAddCategoryClick = { isCategoryDialogOpen = true },
              onAddPlanClick = {
                editingPlan = null
                isPlanDialogOpen = true
              },
            )
          }
        }
        item {
          Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
            MonthlyCalendarGrid(
              cells = monthCells,
              selectedDateKey = selectedDateKey,
              plansByDate = plansByDate,
              onSelectDate = onSelectDate,
            )
          }
        }
        item {
          Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Agenda • ${DateUtils.formatReadableDate(selectedDateKey)}",
                style = MaterialTheme.typography.titleLarge,
              )
              Button(
                onClick = {
                  editingPlan = null
                  isPlanDialogOpen = true
                },
                modifier = Modifier.height(42.dp).testTag("planner_add_plan_button"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
              }
            }
          }
        }
        if (dayPlans.isEmpty()) {
          item {
            Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
              EmptySectionCard(
                icon = Icons.Default.CalendarMonth,
                title = "No lectures or tasks on this day",
                subtitle = "Tap Add to schedule a lecture, exam prep, or custom task with reminders.",
              )
            }
          }
        } else {
          items(dayPlans, key = { it.id }) { plan ->
            Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
              PlannerItemCard(
                plan = plan,
                onCycleStatus = { onCycleStatus(plan) },
                onEdit = {
                  editingPlan = plan
                  isPlanDialogOpen = true
                },
                onDelete = { onDeletePlan(plan.id) },
                onExportCalendar = {
                  val millis = DateUtils.parsePlanDateTimeMillis(plan.dateKey, plan.startTime)
                  val opened = NotificationHelper.openCalendarInsert(context, plan, millis)
                  if (!opened) onShowMessage("No calendar app found on this device.")
                },
                onScheduleReminder = {
                  val millis = DateUtils.parsePlanDateTimeMillis(plan.dateKey, plan.startTime)
                  val trigger = millis - (plan.reminderMinutesBefore * 60_000L)
                  NotificationHelper.scheduleReminder(
                    context = context,
                    requestCode = plan.id.hashCode(),
                    triggerAtMillis = trigger,
                    title = "Upcoming ${plan.categoryName}: ${plan.title}",
                    body = "${plan.startTime} • ${plan.classSection.ifBlank { "ClassPlan" }}",
                  )
                  onShowMessage("Push reminder scheduled for ${plan.title}.")
                },
              )
            }
          }
        }
      }
    }
  }

  if (isPlanDialogOpen) {
    PlanEditorDialog(
      initialPlan = editingPlan,
      defaultDateKey = selectedDateKey,
      categories = categories,
      isSaving = isSaving,
      onDismiss = {
        isPlanDialogOpen = false
        editingPlan = null
        onClearNewPlanTrigger()
      },
      onSave = { title, notes, dateKey, startTime, duration, category, section, type, status, reminderOn, reminderMins ->
        onSavePlan(
          editingPlan?.id,
          title,
          notes,
          dateKey,
          startTime,
          duration,
          category,
          section,
          type,
          status,
          reminderOn,
          reminderMins,
        ) { savedId ->
          if (reminderOn) {
            val millis = DateUtils.parsePlanDateTimeMillis(dateKey, startTime)
            NotificationHelper.scheduleReminder(
              context = context,
              requestCode = savedId.hashCode(),
              triggerAtMillis = millis - (reminderMins * 60_000L),
              title = "Upcoming ${category.name}: $title",
              body = "$startTime • ${section.ifBlank { "ClassPlan" }}",
            )
          }
          isPlanDialogOpen = false
          editingPlan = null
          onClearNewPlanTrigger()
        }
      },
    )
  }

  if (isCategoryDialogOpen) {
    CreateCategoryDialog(
      isSaving = isSaving,
      onDismiss = { isCategoryDialogOpen = false },
      onCreate = { name, colorHex, iconKey ->
        onAddCategory(name, colorHex, iconKey) { isCategoryDialogOpen = false }
      },
    )
  }
}

@Composable
private fun PlannerHeaderAndCategories(
  year: Int,
  monthZeroBased: Int,
  categories: List<TaskCategory>,
  selectedCategoryId: String?,
  onChangeMonth: (Int) -> Unit,
  onSelectCategory: (String?) -> Unit,
  onAddCategoryClick: () -> Unit,
  onAddPlanClick: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = { onChangeMonth(-1) },
          modifier = Modifier.size(48.dp).testTag("prev_month_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
          text = DateUtils.formatMonthTitle(year, monthZeroBased),
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(
          onClick = { onChangeMonth(1) },
          modifier = Modifier.size(48.dp).testTag("next_month_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
        }
      }
      OutlinedButton(onClick = onAddCategoryClick, modifier = Modifier.testTag("add_category_button")) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Category")
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = selectedCategoryId == null,
        onClick = { onSelectCategory(null) },
        label = { Text("All Categories") },
      )
      categories.forEach { cat ->
        val dotColor = parseHexColor(cat.colorHex)
        FilterChip(
          selected = selectedCategoryId == cat.id,
          onClick = { onSelectCategory(if (selectedCategoryId == cat.id) null else cat.id) },
          leadingIcon = {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
          },
          label = { Text(cat.name) },
        )
      }
    }
  }
}

@Composable
private fun MonthlyCalendarGrid(
  cells: List<CalendarDayCell>,
  selectedDateKey: String,
  plansByDate: Map<String, List<PlannerItem>>,
  onSelectDate: (String) -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      val weekdays = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
      Row(modifier = Modifier.fillMaxWidth()) {
        weekdays.forEach { dayName ->
          Text(
            text = dayName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
          )
        }
      }

      val weeks = cells.chunked(7)
      weeks.forEach { week ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          week.forEach { cell ->
            val dayPlans = plansByDate[cell.dateKey].orEmpty()
            val isSelected = cell.dateKey == selectedDateKey
            Box(
              modifier =
                Modifier.weight(1f)
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    when {
                      isSelected -> MaterialTheme.colorScheme.primary
                      cell.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                      else -> Color.Transparent
                    }
                  )
                  .border(
                    width = if (cell.isToday && !isSelected) 1.dp else 0.dp,
                    color = if (cell.isToday && !isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                  )
                  .clickable { onSelectDate(cell.dateKey) }
                  .padding(4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(
                  text = cell.dayOfMonth.toString(),
                  style = MaterialTheme.typography.labelLarge,
                  color =
                    when {
                      isSelected -> MaterialTheme.colorScheme.onPrimary
                      !cell.isCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                if (dayPlans.isNotEmpty()) {
                  Spacer(Modifier.height(2.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    dayPlans.take(3).forEach { p ->
                      Box(
                        modifier =
                          Modifier.size(5.dp)
                            .clip(CircleShape)
                            .background(
                              if (isSelected) MaterialTheme.colorScheme.onPrimary
                              else parseHexColor(p.categoryColorHex)
                            )
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DayAgendaPanel(
  selectedDateKey: String,
  dayPlans: List<PlannerItem>,
  onCycleStatus: (PlannerItem) -> Unit,
  onEditPlan: (PlannerItem) -> Unit,
  onDeletePlan: (String) -> Unit,
  onExportCalendar: (PlannerItem) -> Unit,
  onScheduleReminder: (PlannerItem) -> Unit,
  onAddPlanClick: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = DateUtils.formatReadableDate(selectedDateKey),
        style = MaterialTheme.typography.titleLarge,
      )
      Button(onClick = onAddPlanClick) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add Plan")
      }
    }
    if (dayPlans.isEmpty()) {
      EmptySectionCard(
        icon = Icons.Default.CalendarMonth,
        title = "Clear schedule",
        subtitle = "No lectures or tasks scheduled for this date.",
      )
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(dayPlans, key = { it.id }) { plan ->
          PlannerItemCard(
            plan = plan,
            onCycleStatus = { onCycleStatus(plan) },
            onEdit = { onEditPlan(plan) },
            onDelete = { onDeletePlan(plan.id) },
            onExportCalendar = { onExportCalendar(plan) },
            onScheduleReminder = { onScheduleReminder(plan) },
          )
        }
      }
    }
  }
}

@Composable
private fun PlannerItemCard(
  plan: PlannerItem,
  onCycleStatus: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onExportCalendar: () -> Unit,
  onScheduleReminder: () -> Unit,
) {
  val catColor = parseHexColor(plan.categoryColorHex)
  val status = PlanStatus.safeValueOf(plan.status)
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Box(
        modifier =
          Modifier.width(4.dp)
            .height(64.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(catColor)
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${plan.startTime} • ${plan.durationMinutes}m • ${plan.categoryName}",
            style = MaterialTheme.typography.labelSmall,
            color = catColor,
          )
          Surface(
            color =
              when (status) {
                PlanStatus.COMPLETED -> StatusPresentGreen.copy(alpha = 0.16f)
                PlanStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiaryContainer
                PlanStatus.PLANNED -> MaterialTheme.colorScheme.surfaceVariant
              },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.clickable { onCycleStatus() },
          ) {
            Text(
              text = status.label,
              style = MaterialTheme.typography.labelSmall,
              color =
                if (status == PlanStatus.COMPLETED) StatusPresentGreen
                else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        Text(
          text = plan.title,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (plan.classSection.isNotBlank() || plan.notes.isNotBlank()) {
          Text(
            text = listOf(plan.classSection, plan.notes).filter { it.isNotBlank() }.joinToString(" — "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onExportCalendar, modifier = Modifier.size(42.dp)) {
            Icon(
              Icons.Default.EventAvailable,
              contentDescription = "Add to device Calendar",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(onClick = onScheduleReminder, modifier = Modifier.size(42.dp)) {
            Icon(
              Icons.Default.NotificationsActive,
              contentDescription = "Schedule push reminder",
              tint = MaterialTheme.colorScheme.tertiary,
            )
          }
          IconButton(onClick = onEdit, modifier = Modifier.size(42.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Edit plan")
          }
          IconButton(onClick = onDelete, modifier = Modifier.size(42.dp)) {
            Icon(
              Icons.Default.Delete,
              contentDescription = "Delete plan",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PlanEditorDialog(
  initialPlan: PlannerItem?,
  defaultDateKey: String,
  categories: List<TaskCategory>,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    notes: String,
    dateKey: String,
    startTime: String,
    durationMinutes: Long,
    category: TaskCategory,
    classSection: String,
    planType: PlanType,
    status: PlanStatus,
    reminderEnabled: Boolean,
    reminderMinutesBefore: Long,
  ) -> Unit,
) {
  val defaultCat = categories.firstOrNull() ?: TaskCategory(id = "cat_lecture", name = "Lecture", colorHex = "#14534B")
  var title by remember(initialPlan) { mutableStateOf(initialPlan?.title ?: "") }
  var notes by remember(initialPlan) { mutableStateOf(initialPlan?.notes ?: "") }
  var dateKey by remember(initialPlan) { mutableStateOf(initialPlan?.dateKey ?: defaultDateKey) }
  var startTime by remember(initialPlan) { mutableStateOf(initialPlan?.startTime ?: "09:00") }
  var durationText by remember(initialPlan) { mutableStateOf((initialPlan?.durationMinutes ?: 60L).toString()) }
  var classSection by remember(initialPlan) { mutableStateOf(initialPlan?.classSection ?: "") }
  var selectedCategory by remember(initialPlan, categories) {
    mutableStateOf(categories.firstOrNull { it.id == initialPlan?.categoryId } ?: defaultCat)
  }
  var planType by remember(initialPlan) { mutableStateOf(PlanType.safeValueOf(initialPlan?.planType)) }
  var status by remember(initialPlan) { mutableStateOf(PlanStatus.safeValueOf(initialPlan?.status)) }
  var reminderEnabled by remember(initialPlan) { mutableStateOf(initialPlan?.reminderEnabled ?: true) }
  var errorText by remember { mutableStateOf<String?>(null) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = 0.48f))
        .clickable(
          interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        )
        .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 480.dp)
          .clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (initialPlan == null) "Schedule Lecture / Plan" else "Edit Plan",
          style = MaterialTheme.typography.headlineSmall,
        )
        Column(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Lecture / Task Title *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("plan_title_input"),
          )
          OutlinedTextField(
            value = classSection,
            onValueChange = { classSection = it },
            label = { Text("Class / Section (e.g. Grade 10-A)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = dateKey,
              onValueChange = { dateKey = it },
              label = { Text("Date (YYYY-MM-DD)") },
              singleLine = true,
              modifier = Modifier.weight(1.2f),
            )
            OutlinedTextField(
              value = startTime,
              onValueChange = { startTime = it },
              label = { Text("Time (HH:mm)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          OutlinedTextField(
            value = durationText,
            onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Duration (minutes)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Text("Category", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            categories.forEach { cat ->
              FilterChip(
                selected = selectedCategory.id == cat.id,
                onClick = { selectedCategory = cat },
                label = { Text(cat.name) },
              )
            }
          }
          Text("Type", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PlanType.entries.forEach { t ->
              FilterChip(
                selected = planType == t,
                onClick = { planType = t },
                label = { Text(t.label) },
              )
            }
          }
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Lesson Notes / Syllabus Topics") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Schedule push reminder (15m prior)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
          }
          if (errorText != null) {
            Text(errorText ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
          TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
          Button(
            onClick = {
              if (title.isBlank()) {
                errorText = "Title is required."
                return@Button
              }
              if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim())) {
                errorText = "Use YYYY-MM-DD format for date."
                return@Button
              }
              if (!Regex("^\\d{2}:\\d{2}$").matches(startTime.trim())) {
                errorText = "Use HH:mm format for time (e.g. 09:30)."
                return@Button
              }
              val mins = durationText.toLongOrNull()?.coerceIn(5L, 480L) ?: 60L
              onSave(
                title.trim(),
                notes.trim(),
                dateKey.trim(),
                startTime.trim(),
                mins,
                selectedCategory,
                classSection.trim(),
                planType,
                status,
                reminderEnabled,
                15L,
              )
            },
            enabled = !isSaving,
            modifier = Modifier.testTag("save_plan_button"),
          ) {
            Text("Save")
          }
        }
      }
    }
  }
}

@Composable
private fun CreateCategoryDialog(
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onCreate: (name: String, colorHex: String, iconKey: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  val palette = listOf("#14534B", "#C85A32", "#B57C14", "#0E7490", "#6D28D9", "#1B7A4B")
  var selectedColor by remember { mutableStateOf(palette.first()) }
  val icons = listOf("lecture", "lab", "grading", "exam", "meeting", "custom")
  var selectedIcon by remember { mutableStateOf("custom") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New Task Category") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Category Name *") },
          placeholder = { Text("e.g. Science Lab") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("category_name_input"),
        )
        Text("Color Tag", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          palette.forEach { hex ->
            val selected = selectedColor == hex
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(CircleShape)
                  .background(parseHexColor(hex))
                  .border(
                    width = if (selected) 3.dp else 0.dp,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                    shape = CircleShape,
                  )
                  .clickable { selectedColor = hex }
            )
          }
        }
        Text("Category Style", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          icons.forEach { key ->
            FilterChip(
              selected = selectedIcon == key,
              onClick = { selectedIcon = key },
              label = { Text(key.replaceFirstChar { it.uppercase() }) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { if (name.isNotBlank()) onCreate(name.trim(), selectedColor, selectedIcon) },
        enabled = !isSaving && name.isNotBlank(),
        modifier = Modifier.testTag("save_category_button"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
    },
  )
}

fun parseHexColor(hex: String): Color {
  return try {
    Color(android.graphics.Color.parseColor(hex))
  } catch (_: Exception) {
    Color(0xFF14534B)
  }
}
