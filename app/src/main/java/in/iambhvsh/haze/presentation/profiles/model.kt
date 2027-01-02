package `in`.iambhvsh.haze.presentation.profiles

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import `in`.iambhvsh.haze.R
import `in`.iambhvsh.haze.data.images.ProfilePhotos
import `in`.iambhvsh.haze.data.repository.ProfileRepository
import `in`.iambhvsh.haze.data.settings.AppSettingsStore
import `in`.iambhvsh.haze.domain.model.Profile
import `in`.iambhvsh.haze.presentation.player.session.PlaybackSession
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val repository: ProfileRepository,
    private val playbackSession: PlaybackSession,
    private val settings: AppSettingsStore,
    private val photos: ProfilePhotos,
    @ApplicationContext private val context: Context
) : ViewModel() {

    val profiles: StateFlow<List<Profile>> = repository.profiles
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeProfile: StateFlow<Profile?> = repository.activeProfile

    private val launchChoiceMade = MutableStateFlow(false)

    val showLaunchPicker: StateFlow<Boolean> = combine(repository.profiles, launchChoiceMade) { list, chosen ->
        !chosen && (list?.size ?: 0) >= 2
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    enum class Access { LOADING, LOCKED, OPEN }

    private val unlocked = MutableStateFlow(emptySet<Long>())

    /** A PIN-protected profile stays locked until unlocked on launch or after switching to it. */
    val access: StateFlow<Access> = combine(repository.activeProfile, unlocked) { active, open ->
        when {
            active == null -> Access.LOADING
            active.hasPin && active.id !in open -> Access.LOCKED
            else -> Access.OPEN
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Access.LOADING)

    init {
        viewModelScope.launch {
            repository.activeProfile.filterNotNull().collect { active ->
                // One without a PIN counts as unlocked, so giving it one doesn't lock out who just did.
                unlocked.update { open -> if (!active.hasPin || active.id in open) setOf(active.id) else emptySet() }
            }
        }
    }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** Switches to [id] (PIN assumed verified) and stops playback owned by the previous profile. */
    fun select(id: Long) {
        launchChoiceMade.value = true
        unlocked.update { it + id }
        if (repository.activeProfileId.value == id) return
        playbackSession.stop()
        repository.switchTo(id)
    }

    fun dismissLaunchPicker() {
        launchChoiceMade.value = true
    }

    suspend fun addPhoto(source: Uri): String? = photos.add(source)

    fun create(name: String, avatar: String, isKids: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.create(name, avatar, isKids) }
    }

    fun create(name: String, avatar: String, isKids: Boolean, onCreated: (Profile) -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.create(name, avatar, isKids)
            onCreated(repository.profiles.filterNotNull().first { list -> list.any { it.id == id } }.first { it.id == id })
        }
    }

    fun update(id: Long, name: String, avatar: String, isKids: Boolean) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.update(id, name, avatar, isKids) }
    }

    fun delete(profile: Profile) {
        viewModelScope.launch {
            if (profile.id == repository.activeProfileId.value) playbackSession.stop()
            if (!repository.delete(profile.id)) _messages.tryEmit(context.getString(R.string.pf_keep_one))
            else _messages.tryEmit(context.getString(R.string.pf_deleted, profile.name))
        }
    }

    fun setPin(id: Long, pin: String) {
        viewModelScope.launch {
            if (repository.setPin(id, pin)) _messages.tryEmit(context.getString(R.string.pin_saved))
            else _messages.tryEmit(context.getString(R.string.pin_mismatch))
        }
    }

    fun clearPin(id: Long) {
        viewModelScope.launch {
            repository.clearPin(id)
            _messages.tryEmit(context.getString(R.string.pin_removed))
        }
    }

    /** Checks a PIN without emitting messages; the caller formats Locked/Wrong itself. */
    suspend fun checkPin(profile: Profile, pin: String): PinCheck {
        if (repository.verifyPin(profile, pin)) return PinCheck.Ok
        val secondsLeft = (settings.pinLockoutUntil(profile.id) - System.currentTimeMillis() + 999) / 1000
        return if (secondsLeft > 0) PinCheck.Locked(secondsLeft) else PinCheck.Wrong
    }

    val hasKidsLock: StateFlow<Boolean> = settings.hasKidsLock

    /** Uses the same persistent 5-try lockout as profile PINs. */
    fun checkKidsLock(pin: String): PinCheck {
        val now = System.currentTimeMillis()
        val lockedUntil = settings.pinLockoutUntil(KIDS_LOCK_ID)
        if (lockedUntil > now) return PinCheck.Locked((lockedUntil - now + 999) / 1000)
        if (settings.verifyKidsLock(pin)) {
            settings.clearPinLockout(KIDS_LOCK_ID)
            return PinCheck.Ok
        }
        val attempts = settings.pinAttempts(KIDS_LOCK_ID) + 1
        return if (attempts >= KIDS_LOCK_MAX_ATTEMPTS) {
            settings.setPinAttempts(KIDS_LOCK_ID, 0)
            settings.setPinLockout(KIDS_LOCK_ID, now + KIDS_LOCK_LOCKOUT_MS)
            PinCheck.Locked(KIDS_LOCK_LOCKOUT_MS / 1000)
        } else {
            settings.setPinAttempts(KIDS_LOCK_ID, attempts)
            PinCheck.Wrong
        }
    }

    sealed interface PinCheck {
        data object Ok : PinCheck
        data object Wrong : PinCheck
        data class Locked(val secondsLeft: Long) : PinCheck
    }
}

/** Separate lockout key from real profile ids. */
private const val KIDS_LOCK_ID = -1L
private const val KIDS_LOCK_MAX_ATTEMPTS = 5
private const val KIDS_LOCK_LOCKOUT_MS = 60_000L
