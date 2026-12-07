package io.github.retusr43oss.widgets

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.data.LessonEntity
import io.github.retusr43oss.widgets.data.ScheduleDatabase
import io.github.retusr43oss.widgets.profile.LocalProfile
import io.github.retusr43oss.widgets.profile.ProfileRepository
import io.github.retusr43oss.widgets.settings.SettingsRepository
import io.github.retusr43oss.widgets.ui.theme.Palette
import io.github.retusr43oss.widgets.widget.WidgetRefresh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WidgetsViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = SettingsRepository(application)
    private val profileRepo = ProfileRepository(application)
    private val dao = ScheduleDatabase.get(application).lessonDao()
    val settings = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, io.github.retusr43oss.widgets.settings.AppSettings())
    val profile = profileRepo.profile.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val profileReady = profileRepo.profile.map { true }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val selectedDay = MutableStateFlow(java.time.LocalDate.now().dayOfWeek.value)
    val day = selectedDay
    val notice = MutableStateFlow<Int?>(null)
    fun clearNotice() { notice.value = null }
    val lessons = selectedDay.flatMapLatest { dao.observeDay(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setDay(day: Int) { selectedDay.value = day }
    fun saveProfile(profile: LocalProfile) { viewModelScope.launch { profileRepo.save(profile) } }
    fun setThemeMode(mode: io.github.retusr43oss.widgets.settings.ThemeMode) { viewModelScope.launch { settingsRepo.setThemeMode(mode) } }
    fun setPalette(palette: Palette) { viewModelScope.launch { settingsRepo.setPalette(palette) } }
    fun addLesson(title: String, room: String, start: String, end: String, breakMinutes: Int) {
        val startMin = parseTime(start) ?: return
        val endMin = parseTime(end) ?: return
        if (title.isBlank() || endMin <= startMin) return
        viewModelScope.launch {
            val dayLessons = dao.getDay(selectedDay.value)
            if (dayLessons.size >= 10) { notice.value = R.string.limit_lessons; return@launch }
            if (dayLessons.any { startMin < it.endMinute && endMin > it.startMinute }) { notice.value = R.string.time_conflict; return@launch }
            dao.insert(LessonEntity(dayOfWeek = selectedDay.value, title = title.trim(), room = room.trim(), startMinute = startMin, endMinute = endMin, breakAfterMinutes = breakMinutes))
            WidgetRefresh.refresh(getApplication())
        }
    }
    fun deleteLesson(lesson: LessonEntity) { viewModelScope.launch { dao.delete(lesson); WidgetRefresh.refresh(getApplication()) } }
    fun updateLesson(lesson: LessonEntity) {
        viewModelScope.launch {
            val conflict = dao.getDay(lesson.dayOfWeek).any { it.id != lesson.id && lesson.startMinute < it.endMinute && lesson.endMinute > it.startMinute }
            if (conflict) { notice.value = R.string.time_conflict; return@launch }
            dao.update(lesson)
            WidgetRefresh.refresh(getApplication())
        }
    }
    fun copyDayToNext() {
        viewModelScope.launch {
            val sourceDay = selectedDay.value
            val targetDay = if (sourceDay == 7) 1 else sourceDay + 1
            val source = dao.getDay(sourceDay)
            if (source.isEmpty()) return@launch
            if (dao.getDay(targetDay).isNotEmpty()) { notice.value = R.string.copy_target_not_empty; return@launch }
            source.forEach { lesson -> dao.insert(lesson.copy(id = 0, dayOfWeek = targetDay)) }
            WidgetRefresh.refresh(getApplication())
        }
    }
    fun clearLocalProfile() { viewModelScope.launch { profileRepo.clear() } }
    private fun parseTime(value: String): Int? = runCatching {
        val parts = value.trim().split(":")
        require(parts.size == 2)
        val h = parts[0].toInt(); val m = parts[1].toInt()
        require(h in 0..23 && m in 0..59)
        h * 60 + m
    }.getOrNull()
}
