package com.ekagra.focus

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ekagra.focus.data.AppCatalog
import com.ekagra.focus.data.EkagraState
import com.ekagra.focus.data.FocusRepository
import com.ekagra.focus.data.InstalledAppInfo
import com.ekagra.focus.data.TaskTag
import com.ekagra.focus.data.TimerMode
import com.ekagra.focus.data.UpdateInfo
import com.ekagra.focus.data.UpdateManager
import com.ekagra.focus.service.FocusMonitorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EkagraUiState(
    val data: EkagraState = EkagraState(),
    val timerMode: TimerMode = TimerMode.FOCUS,
    val focusDurationMinutes: Int = TimerMode.FOCUS.defaultMinutes,
    val totalSeconds: Int = TimerMode.FOCUS.defaultMinutes * 60,
    val remainingSeconds: Int = TimerMode.FOCUS.defaultMinutes * 60,
    val isRunning: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val availableUpdate: UpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateProgress: Float = 0f,
    val updateStatusText: String? = null
)

class EkagraViewModel(application: Application) : AndroidViewModel(application) {

    val repository: FocusRepository = FocusRepository.getInstance(application)

    private val _uiState = MutableStateFlow(
        EkagraUiState(
            data = repository.state.value,
            totalSeconds = TimerMode.FOCUS.defaultMinutes * 60,
            remainingSeconds = TimerMode.FOCUS.defaultMinutes * 60
        )
    )
    val uiState: StateFlow<EkagraUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.state.collect { latest ->
                _uiState.update { it.copy(data = latest) }
            }
        }
        repository.updateRemainingSeconds(_uiState.value.remainingSeconds)
        if (repository.state.value.shieldActive) {
            FocusMonitorService.start(getApplication())
        }
        refreshInstalledApps()
        checkForUpdates(manual = false)
    }

    fun setMode(mode: TimerMode) {
        stopTimerLoop()
        val minutes = if (mode == TimerMode.FOCUS) _uiState.value.focusDurationMinutes else mode.defaultMinutes
        val seconds = (minutes * 60).coerceAtLeast(60)
        _uiState.update {
            it.copy(
                timerMode = mode,
                totalSeconds = seconds,
                remainingSeconds = seconds,
                isRunning = false
            )
        }
        repository.updateRemainingSeconds(seconds)
    }

    fun setFocusDuration(minutes: Int) {
        val clamped = minutes.coerceIn(5, 180)
        val isFocusMode = _uiState.value.timerMode == TimerMode.FOCUS
        if (isFocusMode) {
            stopTimerLoop()
            val seconds = clamped * 60
            _uiState.update {
                it.copy(
                    focusDurationMinutes = clamped,
                    totalSeconds = seconds,
                    remainingSeconds = seconds,
                    isRunning = false
                )
            }
            repository.updateRemainingSeconds(seconds)
        } else {
            _uiState.update { it.copy(focusDurationMinutes = clamped) }
        }
    }

    fun toggleTimer() {
        if (_uiState.value.isRunning) {
            stopTimerLoop()
            _uiState.update { it.copy(isRunning = false) }
        } else {
            val current = _uiState.value
            if (current.timerMode == TimerMode.FOCUS && current.data.autoShield && !current.data.shieldActive) {
                repository.setShieldActive(true)
                FocusMonitorService.start(getApplication())
            }
            _uiState.update { it.copy(isRunning = true) }
            startTimerLoop()
        }
    }

    fun resetTimer() {
        stopTimerLoop()
        val total = _uiState.value.totalSeconds
        _uiState.update {
            it.copy(
                remainingSeconds = total,
                isRunning = false
            )
        }
        repository.updateRemainingSeconds(total)
    }

    fun completeSession() {
        stopTimerLoop()
        val snapshot = _uiState.value
        val activeTask = snapshot.data.tasks.firstOrNull { it.id == snapshot.data.activeTaskId }
        val minutesCompleted = (snapshot.totalSeconds / 60).coerceAtLeast(1)

        if (snapshot.timerMode == TimerMode.FOCUS) {
            val label = activeTask?.title ?: "Deep Focus"
            repository.recordFocusSession(label = label, minutes = minutesCompleted)
            if (snapshot.data.autoShield && snapshot.data.shieldActive) {
                repository.setShieldActive(false)
                FocusMonitorService.stop(getApplication())
            }
        }

        val nextSeconds = snapshot.totalSeconds
        _uiState.update {
            it.copy(
                remainingSeconds = nextSeconds,
                isRunning = false
            )
        }
        repository.updateRemainingSeconds(nextSeconds)
    }

    fun addTask(title: String, tag: TaskTag) {
        val trimmed = title.trim()
        if (trimmed.isNotEmpty()) {
            repository.addTask(trimmed, tag)
        }
    }

    fun toggleTask(id: Long) {
        repository.toggleTask(id)
    }

    fun deleteTask(id: Long) {
        repository.deleteTask(id)
    }

    fun selectActiveTask(id: Long?) {
        repository.selectActiveTask(id)
    }

    fun setDailyGoal(minutes: Int) {
        repository.setDailyGoal(minutes.coerceIn(15, 480))
    }

    fun toggleShield() {
        val next = !_uiState.value.data.shieldActive
        repository.setShieldActive(next)
        if (next) {
            FocusMonitorService.start(getApplication())
        } else {
            FocusMonitorService.stop(getApplication())
        }
    }

    fun setAutoShield(enabled: Boolean) {
        repository.setAutoShield(enabled)
    }

    fun setAllowModeOnly(enabled: Boolean) {
        repository.setAllowModeOnly(enabled)
    }

    fun addAllowedPackage(packageName: String) {
        val trimmed = packageName.trim()
        if (trimmed.isNotEmpty()) {
            repository.addAllowedPackage(trimmed)
        }
    }

    fun removeAllowedPackage(packageName: String) {
        repository.removeAllowedPackage(packageName)
    }

    fun addBlockedPackage(packageName: String) {
        val trimmed = packageName.trim()
        if (trimmed.isNotEmpty()) {
            repository.addBlockedPackage(trimmed)
        }
    }

    fun removeBlockedPackage(packageName: String) {
        repository.removeBlockedPackage(packageName)
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                AppCatalog.getInstalledApps(getApplication())
            }
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        if (_uiState.value.isCheckingUpdate || _uiState.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingUpdate = true,
                    updateStatusText = if (manual) "Checking for updates..." else it.updateStatusText
                )
            }
            val update = UpdateManager.checkForUpdate(
                currentVersionCode = BuildConfig.VERSION_CODE
            )
            _uiState.update {
                when {
                    update != null -> it.copy(
                        isCheckingUpdate = false,
                        availableUpdate = update,
                        updateStatusText = "Update v${update.versionName} is ready!"
                    )
                    manual -> it.copy(
                        isCheckingUpdate = false,
                        updateStatusText = "You're up to date (v${BuildConfig.VERSION_NAME})"
                    )
                    else -> it.copy(
                        isCheckingUpdate = false,
                        updateStatusText = it.updateStatusText ?: "Up to date (v${BuildConfig.VERSION_NAME})"
                    )
                }
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context) {
        val update = _uiState.value.availableUpdate ?: return
        if (_uiState.value.isDownloadingUpdate) return

        if (!UpdateManager.canRequestInstallPackages(context)) {
            _uiState.update {
                it.copy(updateStatusText = "Allow 'Install unknown apps' to finish updating.")
            }
            UpdateManager.openUnknownSourcesSettings(context)
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateProgress = 0f,
                    updateStatusText = "Downloading v${update.versionName}..."
                )
            }
            val apkFile = UpdateManager.downloadApk(
                context = context.applicationContext,
                apkUrl = update.apkUrl,
                onProgress = { progress ->
                    _uiState.update { it.copy(updateProgress = progress.coerceIn(0f, 1f)) }
                }
            )
            if (apkFile != null) {
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateProgress = 1f,
                        updateStatusText = "Opening installer..."
                    )
                }
                val started = UpdateManager.installApk(context, apkFile)
                if (!started) {
                    _uiState.update {
                        it.copy(updateStatusText = "Could not launch installer. Check permissions.")
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateStatusText = "Download failed. Try again when online."
                    )
                }
            }
        }
    }

    fun dismissUpdateBanner() {
        _uiState.update {
            it.copy(
                availableUpdate = null,
                updateProgress = 0f,
                isDownloadingUpdate = false
            )
        }
    }

    private fun startTimerLoop() {
        stopTimerLoop()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val next = (_uiState.value.remainingSeconds - 1).coerceAtLeast(0)
                _uiState.update { it.copy(remainingSeconds = next) }
                repository.updateRemainingSeconds(next)
                if (next <= 0) {
                    completeSession()
                    break
                }
            }
        }
    }

    private fun stopTimerLoop() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimerLoop()
    }
}
