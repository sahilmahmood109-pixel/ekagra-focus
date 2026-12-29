package com.ekagra.focus.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FocusRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    @Volatile
    private var cachedRulesState: EkagraState? = loadStateFromPrefs()
    private val _state = MutableStateFlow(cachedRulesState ?: EkagraState())
    val state: StateFlow<EkagraState> = _state.asStateFlow()

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_STATE_JSON) {
            synchronized(lock) {
                cachedRulesState = null
            }
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(prefsListener)
    }

    fun addTask(title: String, tag: TaskTag) {
        val cleaned = title.trim()
        if (cleaned.isEmpty()) return
        updateState { current ->
            val nextId = (current.tasks.maxOfOrNull { it.id } ?: 0L) + 1L
            val newTask = TaskItem(id = nextId, title = cleaned, tag = tag, done = false)
            val updatedTasks = listOf(newTask) + current.tasks
            current.copy(
                tasks = updatedTasks,
                activeTaskId = current.activeTaskId ?: nextId
            )
        }
    }

    fun toggleTask(id: Long) {
        updateState { current ->
            var earnedXp = 0
            val updatedTasks = current.tasks.map { task ->
                if (task.id == id) {
                    val nowDone = !task.done
                    if (nowDone) {
                        earnedXp = TASK_COMPLETE_XP
                    }
                    task.copy(done = nowDone)
                } else {
                    task
                }
            }
            val nextActiveId = if (current.activeTaskId == id) {
                val toggled = updatedTasks.firstOrNull { it.id == id }
                if (toggled?.done == true) {
                    updatedTasks.firstOrNull { !it.done }?.id
                } else {
                    id
                }
            } else {
                current.activeTaskId
            }
            current.copy(
                tasks = updatedTasks,
                activeTaskId = nextActiveId,
                xpPoints = current.xpPoints + earnedXp
            )
        }
    }

    fun deleteTask(id: Long) {
        updateState { current ->
            val updatedTasks = current.tasks.filterNot { it.id == id }
            val nextActiveId = if (current.activeTaskId == id) {
                updatedTasks.firstOrNull { !it.done }?.id
            } else {
                current.activeTaskId
            }
            current.copy(tasks = updatedTasks, activeTaskId = nextActiveId)
        }
    }

    fun selectActiveTask(id: Long?) {
        updateState { current ->
            current.copy(activeTaskId = id)
        }
    }

    fun recordFocusSession(label: String, minutes: Int) {
        val safeMinutes = minutes.coerceAtLeast(1)
        val sessionLabel = label.trim().ifEmpty { "Deep Focus" }
        val timeLabel = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val earnedXp = safeMinutes * XP_PER_FOCUS_MINUTE
        updateState { current ->
            val updatedWeekly = current.weeklyMinutes.toMutableList()
            if (updatedWeekly.isNotEmpty()) {
                updatedWeekly[updatedWeekly.lastIndex] = updatedWeekly.last() + safeMinutes
            } else {
                updatedWeekly.add(safeMinutes)
            }
            val newSession = FocusSession(
                label = sessionLabel,
                minutes = safeMinutes,
                timeLabel = timeLabel
            )
            current.copy(
                focusMinutesToday = current.focusMinutesToday + safeMinutes,
                sessionsToday = current.sessionsToday + 1,
                xpPoints = current.xpPoints + earnedXp,
                weeklyMinutes = updatedWeekly,
                recentSessions = (listOf(newSession) + current.recentSessions).take(MAX_RECENT_SESSIONS)
            )
        }
    }

    fun addXp(points: Int) {
        if (points <= 0) return
        updateState { current ->
            current.copy(xpPoints = current.xpPoints + points)
        }
    }

    fun setDailyGoal(minutes: Int) {
        val safeGoal = minutes.coerceIn(15, 600)
        updateState { current ->
            current.copy(dailyGoalMinutes = safeGoal)
        }
    }

    fun setShieldActive(active: Boolean) {
        updateState { current ->
            current.copy(shieldActive = active)
        }
    }

    fun setAutoShield(enabled: Boolean) {
        updateState { current ->
            current.copy(autoShield = enabled)
        }
    }

    fun setAllowModeOnly(enabled: Boolean) {
        updateState { current ->
            current.copy(allowModeOnly = enabled)
        }
    }

    fun addAllowedPackage(pkg: String) {
        val cleaned = pkg.trim()
        if (cleaned.isEmpty()) return
        updateState { current ->
            current.copy(allowedPackages = current.allowedPackages + cleaned)
        }
    }

    fun removeAllowedPackage(pkg: String) {
        val cleaned = pkg.trim()
        updateState { current ->
            current.copy(allowedPackages = current.allowedPackages - cleaned)
        }
    }

    fun addBlockedPackage(pkg: String) {
        val cleaned = pkg.trim()
        if (cleaned.isEmpty() || cleaned == AppCatalog.SELF_PACKAGE) return
        updateState { current ->
            current.copy(blockedPackages = current.blockedPackages + cleaned)
        }
    }

    fun removeBlockedPackage(pkg: String) {
        val cleaned = pkg.trim()
        updateState { current ->
            current.copy(blockedPackages = current.blockedPackages - cleaned)
        }
    }

    fun incrementDistractions() {
        updateState { current ->
            current.copy(distractionsCaught = current.distractionsCaught + 1)
        }
    }

    fun updateRemainingSeconds(seconds: Int) {
        val safeSeconds = seconds.coerceAtLeast(0)
        synchronized(lock) {
            val current = _state.value
            if (current.remainingSecondsSnapshot == safeSeconds) return
            val updated = current.copy(remainingSecondsSnapshot = safeSeconds)
            _state.value = updated
            if (safeSeconds % 10 == 0 || safeSeconds == 0) {
                persistState(updated)
                cachedRulesState = updated
            }
        }
    }

    /**
     * Checks whether [packageName] is currently blocked using the fast in-memory
     * cache, falling back to SharedPreferences if invalidated or in a fresh process.
     */
    fun isPackageBlocked(packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || pkg == AppCatalog.SELF_PACKAGE) return false
        val latest = synchronized(lock) {
            cachedRulesState ?: loadStateFromPrefs().also { cachedRulesState = it }
        }
        if (!latest.shieldActive) return false
        return if (latest.allowModeOnly) {
            pkg !in latest.allowedPackages
        } else {
            pkg in latest.blockedPackages
        }
    }

    private fun updateState(transform: (EkagraState) -> EkagraState) {
        synchronized(lock) {
            val loaded = cachedRulesState ?: loadStateFromPrefs()
            val base = loaded.copy(remainingSecondsSnapshot = _state.value.remainingSecondsSnapshot)
            val updated = transform(base)
            if (updated != loaded) {
                persistState(updated)
            }
            cachedRulesState = updated
            _state.value = updated
        }
    }

    private fun loadStateFromPrefs(): EkagraState {
        val raw = prefs.getString(KEY_STATE_JSON, null) ?: return EkagraState()
        return runCatching {
            val json = JSONObject(raw)
            val defaults = EkagraState()

            val weeklyList = json.optJSONArray("weeklyMinutes")?.let { arr ->
                List(arr.length()) { index -> arr.optInt(index, 0) }
            }?.takeIf { it.size == 7 } ?: defaults.weeklyMinutes

            val tasks = json.optJSONArray("tasks")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val tagName = obj.optString("tag", TaskTag.STUDY.name)
                        val tag = runCatching { TaskTag.valueOf(tagName) }.getOrDefault(TaskTag.STUDY)
                        add(
                            TaskItem(
                                id = obj.optLong("id", (i + 1).toLong()),
                                title = obj.optString("title", ""),
                                tag = tag,
                                done = obj.optBoolean("done", false)
                            )
                        )
                    }
                }
            } ?: defaults.tasks

            val activeTaskId = if (json.has("activeTaskId") && !json.isNull("activeTaskId")) {
                json.optLong("activeTaskId")
            } else {
                null
            }

            val allowedPackages = json.optJSONArray("allowedPackages")?.toStringSet()
                ?: defaults.allowedPackages
            val blockedPackages = json.optJSONArray("blockedPackages")?.toStringSet()
                ?: defaults.blockedPackages

            val recentSessions = json.optJSONArray("recentSessions")?.let { arr ->
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            FocusSession(
                                label = obj.optString("label", "Deep Focus"),
                                minutes = obj.optInt("minutes", 25),
                                timeLabel = obj.optString("timeLabel", "")
                            )
                        )
                    }
                }
            } ?: defaults.recentSessions

            EkagraState(
                dailyGoalMinutes = json.optInt("dailyGoalMinutes", defaults.dailyGoalMinutes),
                focusMinutesToday = json.optInt("focusMinutesToday", defaults.focusMinutesToday),
                sessionsToday = json.optInt("sessionsToday", defaults.sessionsToday),
                distractionsCaught = json.optInt("distractionsCaught", defaults.distractionsCaught),
                streakDays = json.optInt("streakDays", defaults.streakDays),
                xpPoints = json.optInt("xpPoints", defaults.xpPoints),
                shieldActive = json.optBoolean("shieldActive", defaults.shieldActive),
                autoShield = json.optBoolean("autoShield", defaults.autoShield),
                allowModeOnly = json.optBoolean("allowModeOnly", defaults.allowModeOnly),
                weeklyMinutes = weeklyList,
                tasks = tasks,
                activeTaskId = activeTaskId,
                allowedPackages = allowedPackages,
                blockedPackages = blockedPackages,
                recentSessions = recentSessions,
                remainingSecondsSnapshot = json.optInt(
                    "remainingSecondsSnapshot",
                    defaults.remainingSecondsSnapshot
                )
            )
        }.getOrElse { EkagraState() }
    }

    private fun persistState(state: EkagraState) {
        val json = JSONObject().apply {
            put("dailyGoalMinutes", state.dailyGoalMinutes)
            put("focusMinutesToday", state.focusMinutesToday)
            put("sessionsToday", state.sessionsToday)
            put("distractionsCaught", state.distractionsCaught)
            put("streakDays", state.streakDays)
            put("xpPoints", state.xpPoints)
            put("shieldActive", state.shieldActive)
            put("autoShield", state.autoShield)
            put("allowModeOnly", state.allowModeOnly)
            put("weeklyMinutes", JSONArray(state.weeklyMinutes))
            put(
                "tasks",
                JSONArray().apply {
                    state.tasks.forEach { task ->
                        put(
                            JSONObject().apply {
                                put("id", task.id)
                                put("title", task.title)
                                put("tag", task.tag.name)
                                put("done", task.done)
                            }
                        )
                    }
                }
            )
            if (state.activeTaskId != null) {
                put("activeTaskId", state.activeTaskId)
            } else {
                put("activeTaskId", JSONObject.NULL)
            }
            put("allowedPackages", JSONArray(state.allowedPackages.toList()))
            put("blockedPackages", JSONArray(state.blockedPackages.toList()))
            put(
                "recentSessions",
                JSONArray().apply {
                    state.recentSessions.forEach { session ->
                        put(
                            JSONObject().apply {
                                put("label", session.label)
                                put("minutes", session.minutes)
                                put("timeLabel", session.timeLabel)
                            }
                        )
                    }
                }
            )
            put("remainingSecondsSnapshot", state.remainingSecondsSnapshot)
        }
        prefs.edit().putString(KEY_STATE_JSON, json.toString()).apply()
    }

    private fun JSONArray.toStringSet(): Set<String> = buildSet {
        for (i in 0 until length()) {
            val value = optString(i, "").trim()
            if (value.isNotEmpty()) add(value)
        }
    }

    companion object {
        private const val PREFS_NAME = "ekagra_prefs"
        private const val KEY_STATE_JSON = "ekagra_state_json"
        private const val MAX_RECENT_SESSIONS = 15
        private const val TASK_COMPLETE_XP = 15
        private const val XP_PER_FOCUS_MINUTE = 2

        @Volatile
        private var instance: FocusRepository? = null

        fun getInstance(context: Context): FocusRepository {
            return instance ?: synchronized(this) {
                instance ?: FocusRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
