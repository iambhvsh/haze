package `in`.iambhvsh.haze.presentation.welcome

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.iambhvsh.haze.data.images.ProfilePhotos
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.data.settings.AppSettings
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.data.settings.ThemeMode
import `in`.iambhvsh.haze.domain.model.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WelcomeViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val profiles: ProfileRepository,
    private val photos: ProfilePhotos,
    private val settings: AppSettingsStore
) : ViewModel() {
    /**
     * A file of its own, left out of the phone's backups: a restored "seen" would hide the welcome
     * from someone who has only just installed the app.
     */
    private val preferences = context.getSharedPreferences("welcome", Context.MODE_PRIVATE)
    private val _show = MutableStateFlow(!preferences.getBoolean(KEY_SEEN, false))
    val show: StateFlow<Boolean> = _show.asStateFlow()

    val profile: StateFlow<Profile?> = profiles.activeProfile
    val appSettings: StateFlow<AppSettings> = settings.settings
    val hasKidsLock: StateFlow<Boolean> = settings.hasKidsLock

    fun setTheme(mode: ThemeMode) = settings.update { it.copy(themeMode = mode) }

    suspend fun addPhoto(source: Uri): String? = photos.add(source)

    fun save(name: String, avatar: String) {
        preferences.edit().putBoolean(KEY_SEEN, true).apply()
        val current = profile.value ?: return
        val newName = name.trim().ifEmpty { current.name }
        if (newName == current.name && avatar == current.avatar) return
        viewModelScope.launch { profiles.update(current.id, newName, avatar, current.isKids) }
    }

    fun dismiss() {
        _show.value = false
        preferences.edit().putBoolean(KEY_SEEN, true).apply()
    }

    private companion object {
        const val KEY_SEEN = "seen"
    }
}
