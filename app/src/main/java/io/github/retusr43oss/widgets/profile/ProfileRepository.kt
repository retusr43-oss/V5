package io.github.retusr43oss.widgets.profile

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.profileStore by preferencesDataStore(name = "local_profile")

enum class UserRole { SCHOOL, STUDENT }

data class LocalProfile(
    val role: UserRole,
    val name: String,
    val schoolClass: String = "",
    val classLetter: String = "",
    val course: String = "",
    val group: String = "",
) {
    val isComplete: Boolean get() = name.isNotBlank() && if (role == UserRole.SCHOOL) {
        schoolClass.toIntOrNull()?.let { it in 1..11 } == true && classLetter.isNotBlank()
    } else {
        (course.toIntOrNull() ?: 0) > 0 && group.isNotBlank()
    }
}

class ProfileRepository(private val context: Context) {
    val profile: Flow<LocalProfile?> = context.profileStore.data.map { prefs ->
        val name = prefs[NAME].orEmpty()
        val role = prefs[ROLE]?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
        if (name.isBlank() || role == null) null else LocalProfile(
            role = role,
            name = name,
            schoolClass = prefs[SCHOOL_CLASS].orEmpty(),
            classLetter = prefs[CLASS_LETTER].orEmpty(),
            course = prefs[COURSE].orEmpty(),
            group = prefs[GROUP].orEmpty(),
        ).takeIf { it.isComplete }
    }

    suspend fun save(profile: LocalProfile) {
        require(profile.isComplete) { "Заполни обязательные поля профиля" }
        context.profileStore.edit { prefs ->
            prefs[ROLE] = profile.role.name
            prefs[NAME] = profile.name.trim()
            prefs[SCHOOL_CLASS] = profile.schoolClass.trim()
            prefs[CLASS_LETTER] = profile.classLetter.trim()
            prefs[COURSE] = profile.course.trim()
            prefs[GROUP] = profile.group.trim()
        }
    }

    suspend fun clear() { context.profileStore.edit { it.clear() } }

    private companion object {
        val ROLE = stringPreferencesKey("role")
        val NAME = stringPreferencesKey("name")
        val SCHOOL_CLASS = stringPreferencesKey("school_class")
        val CLASS_LETTER = stringPreferencesKey("class_letter")
        val COURSE = stringPreferencesKey("course")
        val GROUP = stringPreferencesKey("group")
    }
}
