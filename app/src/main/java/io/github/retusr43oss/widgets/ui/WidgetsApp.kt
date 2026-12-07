package io.github.retusr43oss.widgets.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.platform.LocalContext
import io.github.retusr43oss.widgets.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.retusr43oss.widgets.WidgetsViewModel
import io.github.retusr43oss.widgets.data.LessonEntity
import io.github.retusr43oss.widgets.profile.LocalProfile
import io.github.retusr43oss.widgets.profile.UserRole
import io.github.retusr43oss.widgets.settings.AppLanguage
import io.github.retusr43oss.widgets.settings.ThemeMode
import io.github.retusr43oss.widgets.ui.settings.SettingsScreen
import io.github.retusr43oss.widgets.ui.theme.WidgetsTheme
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

private enum class Page { HOME, SETTINGS }

@Composable
fun WidgetsApp(viewModel: WidgetsViewModel) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val profileReady by viewModel.profileReady.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lessons by viewModel.lessons.collectAsStateWithLifecycle()
    val day by viewModel.day.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(notice) { notice?.let { snackbarHostState.showSnackbar(context.getString(it)); viewModel.clearNotice() } }
    var language by remember { mutableStateOf(AppLanguage.fromTag(AppCompatDelegate.getApplicationLocales().toLanguageTags())) }
    var page by remember { mutableStateOf(Page.HOME) }
    WidgetsTheme(settings) {
        when {
            !profileReady -> LoadingScreen()
            profile == null -> RegistrationScreen(onSave = viewModel::saveProfile)
            page == Page.SETTINGS -> SettingsScreen(
                settings = settings, language = language, onBack = { page = Page.HOME },
                onThemeMode = viewModel::setThemeMode,
                onPalette = viewModel::setPalette,
                onLanguage = { language = it; AppCompatDelegate.setApplicationLocales(if (it == AppLanguage.SYSTEM) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(it.tag)) },
            )
            else -> HomeScreen(
                profile = profile!!, day = day, lessons = lessons,
                onDay = viewModel::setDay,
                onAdd = viewModel::addLesson,
                onDelete = viewModel::deleteLesson,
                onEdit = viewModel::updateLesson,
                onCopyDay = viewModel::copyDayToNext,
                snackbarHostState = snackbarHostState,
                onSettings = { page = Page.SETTINGS },
                onReset = viewModel::clearLocalProfile,
            )
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun RegistrationScreen(onSave: (LocalProfile) -> Unit) {
    var role by remember { mutableStateOf(UserRole.SCHOOL) }
    var name by remember { mutableStateOf("") }
    var schoolClass by remember { mutableStateOf("") }
    var letter by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.height(24.dp))
            Text("Widgets", style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.onboarding_local), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(role == UserRole.SCHOOL, { role = UserRole.SCHOOL }, SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.role_school)) }
                SegmentedButton(role == UserRole.STUDENT, { role = UserRole.STUDENT }, SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.role_student)) }
            }
            OutlinedTextField(name, { name = it; error = false }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_name)) }, singleLine = true)
            if (role == UserRole.SCHOOL) {
                OutlinedTextField(schoolClass, { schoolClass = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_class)) }, singleLine = true)
                OutlinedTextField(letter, { letter = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_letter)) }, singleLine = true)
            } else {
                OutlinedTextField(course, { course = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_course)) }, singleLine = true)
                OutlinedTextField(group, { group = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.field_group)) }, singleLine = true)
            }
            if (error) Text(stringResource(R.string.required_fields), color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                val result = LocalProfile(role, name, schoolClass, letter, course, group)
                if (result.isComplete) onSave(result) else error = true
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.continue_action)) }
            Text(stringResource(R.string.local_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun HomeScreen(profile: LocalProfile, day: Int, lessons: List<LessonEntity>, onDay: (Int) -> Unit, onAdd: (String, String, String, String, Int) -> Unit, onDelete: (LessonEntity) -> Unit, onEdit: (LessonEntity) -> Unit, onCopyDay: () -> Unit, snackbarHostState: SnackbarHostState, onSettings: () -> Unit, onReset: () -> Unit) {
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LessonEntity?>(null) }
    val days = stringArrayResource(R.array.week_days).toList()
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }, topBar = { TopAppBar(title = { Text("Widgets") }, actions = { TextButton(onClick = onSettings) { Text(stringResource(R.string.settings)) } }) }, floatingActionButton = { FloatingActionButton(onClick = { showAdd = true }) { Text("+") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)) {
            item {
                Text(stringResource(R.string.hello, profile.name), style = MaterialTheme.typography.headlineMedium)
                Text(if (profile.role == UserRole.SCHOOL) "${profile.schoolClass}${profile.classLetter}" else stringResource(R.string.course_display, profile.course, profile.group), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEachIndexed { index, label ->
                        FilterChip(selected = day == index + 1, onClick = { onDay(index + 1) }, label = { Text(label) })
                    }
                }
            }
            item { TextButton(onClick = onCopyDay, enabled = lessons.isNotEmpty()) { Text(stringResource(R.string.copy_next_day)) } }
            if (lessons.isEmpty()) item { Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.large) { Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(stringResource(R.string.empty_day), style = MaterialTheme.typography.titleMedium); Text(stringResource(R.string.empty_hint), color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
            items(lessons, key = { it.id }) { lesson ->
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${time(lesson.startMinute)}–${time(lesson.endMinute)}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                            Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                            if (lesson.room.isNotBlank()) Text(stringResource(R.string.room_label, lesson.room), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.break_label, lesson.breakAfterMinutes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column { TextButton(onClick = { editing = lesson }) { Text(stringResource(R.string.edit)) }; TextButton(onClick = { onDelete(lesson) }) { Text(stringResource(R.string.delete)) } }
                    }
                }
            }
            item { TextButton(onClick = onReset) { Text(stringResource(R.string.edit_profile)) } }
        }
    }
    if (showAdd) AddLessonDialog(onDismiss = { showAdd = false }, onSave = { title, room, start, end, br -> onAdd(title, room, start, end, br); showAdd = false })
    editing?.let { lesson ->
        AddLessonDialog(initial = lesson, onDismiss = { editing = null }, onSave = { title, room, start, end, br ->
            val startMin = parseClock(start); val endMin = parseClock(end)
            if (startMin != null && endMin != null && endMin > startMin && title.isNotBlank()) onEdit(lesson.copy(title = title.trim(), room = room.trim(), startMinute = startMin, endMinute = endMin, breakAfterMinutes = br))
            editing = null
        })
    }
}

@Composable
private fun AddLessonDialog(initial: LessonEntity? = null, onDismiss: () -> Unit, onSave: (String, String, String, String, Int) -> Unit) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }; var room by remember { mutableStateOf(initial?.room.orEmpty()) }
    var start by remember { mutableStateOf(initial?.let { time(it.startMinute) } ?: "08:00") }; var end by remember { mutableStateOf(initial?.let { time(it.endMinute) } ?: "08:45") }
    var breakMinutes by remember { mutableIntStateOf(initial?.breakAfterMinutes ?: 10) }; var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(if (initial == null) R.string.new_lesson else R.string.edit_lesson)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it; error = false }, label = { Text(stringResource(R.string.subject)) }, singleLine = true)
            OutlinedTextField(room, { room = it }, label = { Text(stringResource(R.string.room)) }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(start, { start = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.start)) }, singleLine = true)
                OutlinedTextField(end, { end = it }, Modifier.weight(1f), label = { Text(stringResource(R.string.end)) }, singleLine = true)
            }
            Text(stringResource(R.string.break_duration))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(5, 10, 15).forEach { v -> FilterChip(selected = breakMinutes == v, onClick = { breakMinutes = v }, label = { Text(stringResource(R.string.minutes, v)) }) } }
            if (error) Text(stringResource(R.string.invalid_lesson), color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = {
        val startMinute = parseClock(start)
        val endMinute = parseClock(end)
        val valid = title.isNotBlank() && startMinute != null && endMinute != null && endMinute > startMinute
        if (valid) onSave(title, room, start, end, breakMinutes) else error = true
    }) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

private fun parseClock(value: String): Int? = runCatching { val parts = value.split(":"); require(parts.size == 2); val h = parts[0].toInt(); val m = parts[1].toInt(); require(h in 0..23 && m in 0..59); h * 60 + m }.getOrNull()

private fun time(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
