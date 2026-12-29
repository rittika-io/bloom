package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BloomAiRepository
import com.example.data.BloomGoal
import com.example.data.BloomRepository
import com.example.data.BloomTask
import com.example.data.CalendarEvent
import com.example.data.FocusModePreset
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.JournalEntry
import com.example.data.MoodType
import com.example.data.OrganizedBrainDumpItem
import com.example.data.OverwhelmAiResult
import com.example.data.OverwhelmLog
import com.example.data.StudyRoom
import com.example.data.StudyRoomMessage
import com.example.data.StudyRoomParticipant
import com.example.data.TaskPriority
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.data.VisionItem
import com.example.data.WeeklyReset
import com.example.ui.components.BloomDateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiDataState<out T> {
    data object Loading : UiDataState<Nothing>
    data class Success<T>(val data: T) : UiDataState<T>
    data class Error(val message: String) : UiDataState<Nothing>
}

data class TimerState(
    val mode: FocusModePreset = FocusModePreset.POMODORO_25,
    val customMinutes: Int = 30,
    val environment: String = "Cozy Bedroom",
    val subject: String = "Deep Study",
    val activeTaskTitle: String = "",
    val running: Boolean = false,
    val isBreak: Boolean = false,
    val targetSeconds: Long = 25 * 60L,
    val elapsedBaseSeconds: Long = 0L,
    val segmentStartedAtMs: Long = 0L,
    val displayedSeconds: Long = 25 * 60L,
    val distractionNotes: String = "",
    val completedBanner: Boolean = false
)

data class FiveMinStartState(
    val visible: Boolean = false,
    val task: BloomTask? = null,
    val loading: Boolean = false,
    val suggestion: String = "",
    val error: String? = null
)

data class OverwhelmState(
    val visible: Boolean = false,
    val step: Int = 0, // 0 dump, 1 organize, 2 reduce, 3 timer, 4 reset
    val brainDump: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val items: List<OrganizedBrainDumpItem> = emptyList(),
    val immediatePriority: String = "",
    val tinyFirstAction: String = "",
    val estimatedMinutes: Int = 5,
    val whyItMatters: String = "",
    val savedTasks: Boolean = false,
    val reflectionStarted: String = "",
    val reflectionNeedsAttention: String = "",
    val reflectionCanWait: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class BloomViewModel(
    private val repository: BloomRepository,
    private val aiRepository: BloomAiRepository,
    val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiDataState<T>> =
        this.map<T, UiDataState<T>> { UiDataState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w("BloomVM", "Error observing $label", root)
                emit(UiDataState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiDataState.Loading)

    val profileState: StateFlow<UiDataState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")
    val habitsState: StateFlow<UiDataState<List<Habit>>> =
        repository.observeHabits(currentUserId).toUiState("habits")
    val tasksState: StateFlow<UiDataState<List<BloomTask>>> =
        repository.observeTasks(currentUserId).toUiState("tasks")
    val eventsState: StateFlow<UiDataState<List<CalendarEvent>>> =
        repository.observeEvents(currentUserId).toUiState("events")
    val goalsState: StateFlow<UiDataState<List<BloomGoal>>> =
        repository.observeGoals(currentUserId).toUiState("goals")
    val visionState: StateFlow<UiDataState<List<VisionItem>>> =
        repository.observeVisionItems(currentUserId).toUiState("vision board")
    val journalState: StateFlow<UiDataState<List<JournalEntry>>> =
        repository.observeJournalEntries(currentUserId).toUiState("journal")
    val sessionsState: StateFlow<UiDataState<List<FocusSession>>> =
        repository.observeFocusSessions(currentUserId).toUiState("focus sessions")
    val resetsState: StateFlow<UiDataState<List<WeeklyReset>>> =
        repository.observeWeeklyResets(currentUserId).toUiState("weekly resets")
    val myStudyRoomsState: StateFlow<UiDataState<List<StudyRoom>>> =
        repository.observeMyStudyRooms(currentUserId).toUiState("study rooms")

    private val _selectedRoomId = MutableStateFlow<String?>(null)
    val selectedRoomId: StateFlow<String?> = _selectedRoomId.asStateFlow()

    val activeRoomMessages: StateFlow<List<StudyRoomMessage>> = _selectedRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomMessages(currentUserId, id)
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeRoomParticipants: StateFlow<List<StudyRoomParticipant>> = _selectedRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList())
            else repository.observeRoomParticipants(currentUserId, id)
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val profile: UserProfile?
        get() = (profileState.value as? UiDataState.Success)?.data
    val habits: List<Habit>
        get() = (habitsState.value as? UiDataState.Success)?.data ?: emptyList()
    val tasks: List<BloomTask>
        get() = (tasksState.value as? UiDataState.Success)?.data ?: emptyList()
    val events: List<CalendarEvent>
        get() = (eventsState.value as? UiDataState.Success)?.data ?: emptyList()
    val goals: List<BloomGoal>
        get() = (goalsState.value as? UiDataState.Success)?.data ?: emptyList()
    val journal: List<JournalEntry>
        get() = (journalState.value as? UiDataState.Success)?.data ?: emptyList()
    val sessions: List<FocusSession>
        get() = (sessionsState.value as? UiDataState.Success)?.data ?: emptyList()

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()
    private var tickerJob: Job? = null

    private val _fiveMinStart = MutableStateFlow(FiveMinStartState())
    val fiveMinStart: StateFlow<FiveMinStartState> = _fiveMinStart.asStateFlow()

    private val _overwhelm = MutableStateFlow(OverwhelmState())
    val overwhelm: StateFlow<OverwhelmState> = _overwhelm.asStateFlow()

    private val _aiWeeklySummary = MutableStateFlow<String?>(null)
    val aiWeeklySummary: StateFlow<String?> = _aiWeeklySummary.asStateFlow()
    private val _aiWeeklyLoading = MutableStateFlow(false)
    val aiWeeklyLoading: StateFlow<Boolean> = _aiWeeklyLoading.asStateFlow()
    private val _aiWeeklyError = MutableStateFlow<String?>(null)
    val aiWeeklyError: StateFlow<String?> = _aiWeeklyError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, initialDisplayName)
                .onFailure { _toast.value = "Could not sync profile: ${it.localizedMessage}" }
        }
    }

    fun clearToast() {
        _toast.value = null
    }

    fun showToast(msg: String) {
        _toast.value = msg
    }

    // --- Profile & Theme Studio ---

    fun updateProfile(fields: Map<String, Any?>, toastText: String? = null) {
        viewModelScope.launch {
            repository.updateProfileFields(fields)
                .onSuccess { if (toastText != null) _toast.value = toastText }
                .onFailure { _toast.value = it.localizedMessage ?: "Update failed" }
        }
    }

    // --- Habits ---

    fun addHabit(title: String, category: String, colorHex: String, scheduleType: String, notes: String?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addHabit(
                Habit(
                    title = title.trim(),
                    category = category,
                    colorHex = colorHex,
                    scheduleType = scheduleType,
                    notes = notes?.takeIf { it.isNotBlank() }
                )
            ).onSuccess { _toast.value = "Habit planted in your garden" }
                .onFailure { _toast.value = it.localizedMessage ?: "Failed to add habit" }
        }
    }

    fun toggleHabitToday(habit: Habit) {
        val today = BloomDateUtils.todayIso()
        val already = today in habit.completedDates
        val nextCompleted = if (already) habit.completedDates - today else (habit.completedDates + today).distinct()
        val nextRest = habit.restDates - today
        val streak = BloomDateUtils.computeHabitStreak(nextCompleted, nextRest)
        val best = maxOf(habit.longestStreak, streak.toLong())
        viewModelScope.launch {
            repository.updateHabit(
                habit.id,
                mapOf(
                    "completedDates" to nextCompleted,
                    "restDates" to nextRest,
                    "longestStreak" to best
                )
            ).onSuccess {
                if (!already) {
                    val granted = repository.claimReward("habit_${habit.id}_$today", 15L, 20L).getOrDefault(false)
                    if (granted) _toast.value = "Bloom +15 pts! Your garden grew a little."
                }
            }.onFailure { _toast.value = it.localizedMessage ?: "Failed to update habit" }
        }
    }

    fun toggleHabitRestDay(habit: Habit) {
        val today = BloomDateUtils.todayIso()
        val isRest = today in habit.restDates
        val nextRest = if (isRest) habit.restDates - today else (habit.restDates + today).distinct()
        val nextCompleted = habit.completedDates - today
        viewModelScope.launch {
            repository.updateHabit(
                habit.id,
                mapOf("restDates" to nextRest, "completedDates" to nextCompleted)
            ).onSuccess {
                _toast.value = if (!isRest) "Rest day saved — streak gently protected." else "Rest day removed."
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
                .onSuccess { _toast.value = "Habit removed" }
        }
    }

    // --- Tasks ---

    fun addTask(
        title: String,
        category: String = "Academics",
        priority: TaskPriority = TaskPriority.MEDIUM,
        dueDate: String? = null,
        dueTime: String? = null,
        estimatedMinutes: Int = 25,
        description: String? = null,
        recurrence: String = "NONE",
        subtasks: List<String> = emptyList()
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                BloomTask(
                    title = title.trim(),
                    category = category,
                    priority = priority.name,
                    status = TaskStatus.TODO.name,
                    dueDate = dueDate?.takeIf { it.isNotBlank() },
                    dueTime = dueTime?.takeIf { it.isNotBlank() },
                    estimatedMinutes = estimatedMinutes.toLong(),
                    description = description?.takeIf { it.isNotBlank() },
                    recurrence = recurrence,
                    subtasks = subtasks.map { if (it.contains("|")) it else "0|$it" }
                )
            ).onSuccess { _toast.value = "Task added" }
                .onFailure { _toast.value = it.localizedMessage ?: "Failed to add task" }
        }
    }

    fun toggleTaskComplete(task: BloomTask) {
        val nextDone = !task.completed
        viewModelScope.launch {
            repository.updateTask(
                task.id,
                mapOf(
                    "completed" to nextDone,
                    "status" to if (nextDone) TaskStatus.DONE.name else TaskStatus.TODO.name,
                    "rewardClaimed" to (task.rewardClaimed || nextDone)
                )
            ).onSuccess {
                if (nextDone && !task.rewardClaimed) {
                    val granted = repository.claimReward("task_${task.id}", 20L, 25L).getOrDefault(false)
                    if (granted) _toast.value = "Completed! +20 Bloom pts"
                }
            }.onFailure { _toast.value = it.localizedMessage ?: "Failed to update task" }
        }
    }

    fun updateTaskStatus(task: BloomTask, status: TaskStatus) {
        val done = status == TaskStatus.DONE
        viewModelScope.launch {
            repository.updateTask(
                task.id,
                mapOf("status" to status.name, "completed" to done)
            ).onSuccess {
                if (done && !task.rewardClaimed) {
                    repository.claimReward("task_${task.id}", 20L, 25L)
                    repository.updateTask(task.id, mapOf("rewardClaimed" to true))
                }
            }
        }
    }

    fun toggleTaskSubtask(task: BloomTask, index: Int) {
        val list = task.subtasks.toMutableList()
        if (index !in list.indices) return
        val raw = list[index]
        val text = raw.substringAfter("|", raw)
        val checked = raw.startsWith("1|")
        list[index] = if (checked) "0|$text" else "1|$text"
        viewModelScope.launch {
            repository.updateTask(task.id, mapOf("subtasks" to list))
        }
    }

    fun rescheduleTaskTomorrow(task: BloomTask) {
        viewModelScope.launch {
            repository.updateTask(
                task.id,
                mapOf(
                    "dueDate" to BloomDateUtils.offsetDateIso(1),
                    "postponeCount" to (task.postponeCount + 1L)
                )
            ).onSuccess { _toast.value = "Moved gently to tomorrow." }
        }
    }

    fun duplicateTask(task: BloomTask) {
        addTask(
            title = "${task.title} (copy)",
            category = task.category,
            priority = TaskPriority.fromRaw(task.priority),
            dueDate = task.dueDate,
            estimatedMinutes = task.estimatedMinutes.toInt(),
            description = task.description,
            recurrence = task.recurrence,
            subtasks = task.subtasks.map { it.substringAfter("|", it) }
        )
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onSuccess { _toast.value = "Task deleted" }
        }
    }

    // --- 5-Minute Start (Gemini AI) ---

    fun openFiveMinStart(task: BloomTask) {
        _fiveMinStart.value = FiveMinStartState(
            visible = true,
            task = task,
            loading = task.tinyFirstStep.isNullOrBlank(),
            suggestion = task.tinyFirstStep.orEmpty()
        )
        if (task.tinyFirstStep.isNullOrBlank()) {
            requestTinyFirstStep(task)
        }
    }

    fun requestTinyFirstStep(task: BloomTask) {
        viewModelScope.launch {
            _fiveMinStart.value = _fiveMinStart.value.copy(loading = true, error = null)
            aiRepository.generateTinyFirstStep(task.title, task.category)
                .onSuccess { step ->
                    _fiveMinStart.value = _fiveMinStart.value.copy(loading = false, suggestion = step)
                    repository.updateTask(task.id, mapOf("tinyFirstStep" to step))
                }
                .onFailure { err ->
                    _fiveMinStart.value = _fiveMinStart.value.copy(
                        loading = false,
                        error = err.localizedMessage ?: "Couldn't reach Gemini right now."
                    )
                }
        }
    }

    fun dismissFiveMinStart() {
        _fiveMinStart.value = FiveMinStartState()
    }

    fun launchFiveMinuteTimer(taskTitle: String, subject: String = "Gentle Start") {
        configureTimer(FocusModePreset.STARTER_5, customMinutes = 5, taskTitle = taskTitle, subject = subject)
        startOrResumeTimer()
        dismissFiveMinStart()
    }

    // --- I'm Overwhelmed Flow ---

    fun openOverwhelm() {
        _overwhelm.value = OverwhelmState(visible = true)
    }

    fun dismissOverwhelm() {
        _overwhelm.value = OverwhelmState()
    }

    fun updateOverwhelmDump(text: String) {
        _overwhelm.value = _overwhelm.value.copy(brainDump = text, error = null)
    }

    fun analyzeBrainDumpWithAi() {
        val dump = _overwhelm.value.brainDump.trim()
        if (dump.isBlank()) return
        viewModelScope.launch {
            _overwhelm.value = _overwhelm.value.copy(loading = true, error = null)
            aiRepository.organizeBrainDump(dump)
                .onSuccess { res: OverwhelmAiResult ->
                    _overwhelm.value = _overwhelm.value.copy(
                        loading = false,
                        step = 1,
                        items = res.items,
                        immediatePriority = res.immediatePriority.ifBlank { res.items.firstOrNull()?.title.orEmpty() },
                        tinyFirstAction = res.tinyFirstAction.ifBlank { "Open your notes and write one line." },
                        estimatedMinutes = res.estimatedMinutes,
                        whyItMatters = res.whyItMatters.ifBlank { "Starting gently breaks the heaviest part of the resistance." }
                    )
                }
                .onFailure { err ->
                    _overwhelm.value = _overwhelm.value.copy(
                        loading = false,
                        error = err.localizedMessage ?: "Gemini couldn't organize right now. You can continue manually."
                    )
                }
        }
    }

    fun organizeBrainDumpManually() {
        val lines = _overwhelm.value.brainDump.lines().map { it.trim() }.filter { it.isNotBlank() }.take(12)
        val parsed = lines.mapIndexed { idx, line ->
            OrganizedBrainDumpItem(
                title = line.removePrefix("-").removePrefix("*").trim().take(120),
                bucket = if (idx == 0) "Urgent" else "Important",
                estimatedMinutes = 15
            )
        }
        _overwhelm.value = _overwhelm.value.copy(
            step = 1,
            items = parsed,
            immediatePriority = parsed.firstOrNull()?.title ?: "Breathe and pick one gentle step",
            tinyFirstAction = "Set a 5-minute timer and do just the easiest opening piece.",
            estimatedMinutes = 5,
            whyItMatters = "You don't need to finish everything tonight—just open the door."
        )
    }

    fun updateOverwhelmItemBucket(index: Int, bucket: String) {
        val list = _overwhelm.value.items.toMutableList()
        if (index !in list.indices) return
        list[index] = list[index].copy(bucket = bucket)
        _overwhelm.value = _overwhelm.value.copy(items = list)
    }

    fun setOverwhelmStep(step: Int) {
        _overwhelm.value = _overwhelm.value.copy(step = step)
    }

    fun saveOverwhelmTasksToManager() {
        val st = _overwhelm.value
        if (st.savedTasks || st.items.isEmpty()) return
        viewModelScope.launch {
            st.items.forEach { item ->
                val priority = when (item.bucket) {
                    "Urgent" -> TaskPriority.URGENT
                    "Important", "Academic" -> TaskPriority.HIGH
                    "Optional", "Can wait" -> TaskPriority.LOW
                    else -> TaskPriority.MEDIUM
                }
                repository.addTask(
                    BloomTask(
                        title = item.title,
                        category = if (item.bucket == "Academic") "Academics" else "Personal",
                        priority = priority.name,
                        status = TaskStatus.TODO.name,
                        dueDate = BloomDateUtils.todayIso(),
                        estimatedMinutes = item.estimatedMinutes.toLong(),
                        tinyFirstStep = if (item.title == st.immediatePriority) st.tinyFirstAction else null
                    )
                )
            }
            _overwhelm.value = _overwhelm.value.copy(savedTasks = true)
            _toast.value = "Saved ${st.items.size} organized items to Tasks"
        }
    }

    fun updateOverwhelmReflections(started: String, attention: String, canWait: String) {
        _overwhelm.value = _overwhelm.value.copy(
            reflectionStarted = started,
            reflectionNeedsAttention = attention,
            reflectionCanWait = canWait
        )
    }

    fun finishOverwhelmReset() {
        val st = _overwhelm.value
        viewModelScope.launch {
            repository.saveOverwhelmLog(
                OverwhelmLog(
                    brainDump = st.brainDump,
                    chosenPriority = st.immediatePriority.ifBlank { "Gentle start" },
                    tinyNextAction = st.tinyFirstAction.ifBlank { "Take one small step" },
                    estimatedMinutes = st.estimatedMinutes.toLong(),
                    whyItMatters = st.whyItMatters,
                    reflectionStarted = st.reflectionStarted,
                    reflectionNeedsAttention = st.reflectionNeedsAttention,
                    reflectionCanWait = st.reflectionCanWait
                )
            )
            repository.claimReward("overwhelm_${BloomDateUtils.todayIso()}_${System.currentTimeMillis() / 3600000L}", 15L, 20L)
            _toast.value = "Proud of you for resetting calmly. +15 pts"
            dismissOverwhelm()
        }
    }

    // --- Focus Timer (Timestamp-Based, Survives Background) ---

    fun configureTimer(
        mode: FocusModePreset,
        customMinutes: Int = _timer.value.customMinutes,
        environment: String = _timer.value.environment,
        subject: String = _timer.value.subject,
        taskTitle: String = _timer.value.activeTaskTitle
    ) {
        tickerJob?.cancel()
        val target = when (mode) {
            FocusModePreset.CUSTOM -> customMinutes.coerceIn(1, 180) * 60L
            FocusModePreset.STOPWATCH -> 0L
            else -> mode.minutes * 60L
        }
        _timer.value = TimerState(
            mode = mode,
            customMinutes = customMinutes,
            environment = environment,
            subject = subject,
            activeTaskTitle = taskTitle,
            running = false,
            isBreak = false,
            targetSeconds = target,
            elapsedBaseSeconds = 0L,
            segmentStartedAtMs = 0L,
            displayedSeconds = if (mode == FocusModePreset.STOPWATCH) 0L else target,
            distractionNotes = _timer.value.distractionNotes
        )
    }

    fun updateDistractionNotes(notes: String) {
        _timer.value = _timer.value.copy(distractionNotes = notes)
    }

    fun updateTimerMeta(subject: String, environment: String, taskTitle: String) {
        _timer.value = _timer.value.copy(subject = subject, environment = environment, activeTaskTitle = taskTitle)
    }

    fun startOrResumeTimer() {
        val cur = _timer.value
        if (cur.running) return
        _timer.value = cur.copy(
            running = true,
            segmentStartedAtMs = System.currentTimeMillis(),
            completedBanner = false
        )
        startTicker()
    }

    fun pauseTimer() {
        val cur = _timer.value
        if (!cur.running) return
        val delta = ((System.currentTimeMillis() - cur.segmentStartedAtMs) / 1000L).coerceAtLeast(0L)
        tickerJob?.cancel()
        val totalElapsed = cur.elapsedBaseSeconds + delta
        val displayed = if (cur.mode == FocusModePreset.STOPWATCH) totalElapsed else (cur.targetSeconds - totalElapsed).coerceAtLeast(0L)
        _timer.value = cur.copy(
            running = false,
            elapsedBaseSeconds = totalElapsed,
            segmentStartedAtMs = 0L,
            displayedSeconds = displayed
        )
    }

    fun resetTimer() {
        tickerJob?.cancel()
        val cur = _timer.value
        _timer.value = cur.copy(
            running = false,
            elapsedBaseSeconds = 0L,
            segmentStartedAtMs = 0L,
            displayedSeconds = if (cur.mode == FocusModePreset.STOPWATCH) 0L else cur.targetSeconds,
            completedBanner = false
        )
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val cur = _timer.value
                if (!cur.running) break
                val delta = ((System.currentTimeMillis() - cur.segmentStartedAtMs) / 1000L).coerceAtLeast(0L)
                val totalElapsed = cur.elapsedBaseSeconds + delta
                if (cur.mode == FocusModePreset.STOPWATCH) {
                    _timer.value = cur.copy(displayedSeconds = totalElapsed)
                } else {
                    val remaining = (cur.targetSeconds - totalElapsed).coerceAtLeast(0L)
                    _timer.value = cur.copy(displayedSeconds = remaining)
                    if (remaining == 0L) {
                        _timer.value = cur.copy(
                            running = false,
                            elapsedBaseSeconds = totalElapsed,
                            displayedSeconds = 0L,
                            completedBanner = true
                        )
                        recordCurrentSession(completed = true, reflection = null)
                        break
                    }
                }
            }
        }
    }

    fun recordCurrentSession(completed: Boolean, reflection: String?) {
        val cur = _timer.value
        val delta = if (cur.running) ((System.currentTimeMillis() - cur.segmentStartedAtMs) / 1000L).coerceAtLeast(0L) else 0L
        val elapsedSec = (cur.elapsedBaseSeconds + delta).coerceAtLeast(1L)
        val minutes = (elapsedSec / 60L).coerceAtLeast(1L)
        // Healthy cap: max 4 rewarded focus grants/day to avoid rewarding overworking
        val today = BloomDateUtils.todayIso()
        val todaySessions = sessions.count { it.date == today && it.completed }
        viewModelScope.launch {
            repository.recordFocusSession(
                FocusSession(
                    mode = cur.mode.name,
                    subject = cur.subject.ifBlank { "General Study" },
                    taskTitle = cur.activeTaskTitle.ifBlank { null },
                    environment = cur.environment,
                    durationMinutes = minutes,
                    elapsedSeconds = elapsedSec,
                    distractionNotes = cur.distractionNotes.ifBlank { null },
                    reflection = reflection?.ifBlank { null },
                    date = today,
                    completed = completed
                )
            ).onSuccess {
                if (completed && todaySessions < 4) {
                    val pts = (minutes.coerceAtMost(60L) / 2L).coerceIn(10L, 30L)
                    repository.claimReward("focus_${today}_${todaySessions}", pts, pts + 5L)
                    _toast.value = "Session saved! +$pts Bloom pts"
                } else {
                    _toast.value = "Session saved to your history."
                }
            }
        }
    }

    // --- Calendar Events ---

    fun addEvent(title: String, category: String, date: String, startTime: String?, location: String?, colorHex: String, recurring: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addEvent(
                CalendarEvent(
                    title = title.trim(),
                    category = category,
                    date = date.ifBlank { BloomDateUtils.todayIso() },
                    startTime = startTime?.takeIf { it.isNotBlank() },
                    location = location?.takeIf { it.isNotBlank() },
                    colorHex = colorHex,
                    recurring = recurring
                )
            ).onSuccess { _toast.value = "Event added to calendar" }
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch { repository.deleteEvent(eventId) }
    }

    // --- Goals & Vision Board ---

    fun addGoal(title: String, description: String?, goalType: String, targetDate: String?, milestones: List<String>) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addGoal(
                BloomGoal(
                    title = title.trim(),
                    description = description?.takeIf { it.isNotBlank() },
                    goalType = goalType,
                    targetDate = targetDate?.takeIf { it.isNotBlank() },
                    milestones = milestones.filter { it.isNotBlank() }.map { "0|${it.trim()}" },
                    progress = 0L
                )
            ).onSuccess { _toast.value = "Goal created" }
        }
    }

    fun toggleGoalMilestone(goal: BloomGoal, index: Int) {
        val list = goal.milestones.toMutableList()
        if (index !in list.indices) return
        val raw = list[index]
        val text = raw.substringAfter("|", raw)
        val checked = raw.startsWith("1|")
        list[index] = if (checked) "0|$text" else "1|$text"
        val doneCount = list.count { it.startsWith("1|") }
        val pct = if (list.isEmpty()) 0L else (doneCount * 100L / list.size)
        viewModelScope.launch {
            repository.updateGoal(goal.id, mapOf("milestones" to list, "progress" to pct))
            if (!checked) {
                repository.claimReward("milestone_${goal.id}_$index", 25L, 35L)
                _toast.value = "Milestone reached! +25 pts"
            }
        }
    }

    fun updateGoalProgress(goal: BloomGoal, progress: Int) {
        viewModelScope.launch {
            repository.updateGoal(goal.id, mapOf("progress" to progress.coerceIn(0, 100).toLong()))
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch { repository.deleteGoal(goalId) }
    }

    fun addVisionItem(boardName: String, caption: String, imageUri: String?, paletteHex: String) {
        viewModelScope.launch {
            repository.addVisionItem(
                VisionItem(
                    boardName = boardName.ifBlank { "Soft Life" },
                    caption = caption.takeIf { it.isNotBlank() },
                    imageUri = imageUri?.takeIf { it.isNotBlank() },
                    paletteHex = paletteHex
                )
            ).onSuccess { _toast.value = "Added to vision board" }
        }
    }

    fun deleteVisionItem(itemId: String) {
        viewModelScope.launch { repository.deleteVisionItem(itemId) }
    }

    // --- Journal & Mood ---

    fun saveJournalEntry(
        id: String = "",
        date: String,
        mood: MoodType,
        title: String,
        content: String,
        gratitude: String,
        highlight: String,
        promptUsed: String?
    ) {
        viewModelScope.launch {
            repository.saveJournalEntry(
                JournalEntry(
                    id = id,
                    date = date.ifBlank { BloomDateUtils.todayIso() },
                    mood = mood.name,
                    title = title.takeIf { it.isNotBlank() },
                    content = content.takeIf { it.isNotBlank() },
                    gratitude = gratitude.takeIf { it.isNotBlank() },
                    highlight = highlight.takeIf { it.isNotBlank() },
                    promptUsed = promptUsed?.takeIf { it.isNotBlank() }
                )
            ).onSuccess {
                val granted = repository.claimReward("journal_$date", 15L, 20L).getOrDefault(false)
                _toast.value = if (granted) "Entry saved! +15 Bloom pts" else "Journal updated"
            }
        }
    }

    fun logQuickMood(mood: MoodType, note: String = "") {
        val today = BloomDateUtils.todayIso()
        val existing = journal.firstOrNull { it.date == today }
        saveJournalEntry(
            id = existing?.id.orEmpty(),
            date = today,
            mood = mood,
            title = existing?.title ?: "Daily check-in",
            content = if (note.isNotBlank()) note else existing?.content.orEmpty(),
            gratitude = existing?.gratitude.orEmpty(),
            highlight = existing?.highlight.orEmpty(),
            promptUsed = existing?.promptUsed
        )
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch { repository.deleteJournalEntry(entryId) }
    }

    // --- Room Shop & Garden Unlocks ---

    fun buyOrToggleRoomItem(itemId: String, cost: Long) {
        val cur = profile ?: return
        if (itemId in cur.unlockedRoomItems) {
            viewModelScope.launch {
                repository.toggleEquipRoomItem(itemId, cur.equippedRoomItems)
            }
        } else {
            viewModelScope.launch {
                repository.purchaseRoomItem(itemId, cost)
                    .onSuccess { ok ->
                        _toast.value = if (ok) "Unlocked & placed in your room!" else "Keep blooming to earn more points."
                    }
            }
        }
    }

    fun buyGardenPlant(plantId: String, cost: Long) {
        val cur = profile ?: return
        if (plantId in cur.unlockedGardenPlants) return
        viewModelScope.launch {
            repository.purchaseGardenPlant(plantId, cost)
                .onSuccess { ok ->
                    _toast.value = if (ok) "New flora planted in your garden!" else "Not enough Bloom points yet."
                }
        }
    }

    // --- Sunday Reset ---

    fun generateAiWeeklySummary(wins: String) {
        viewModelScope.launch {
            _aiWeeklyLoading.value = true
            _aiWeeklyError.value = null
            val last7 = BloomDateUtils.lastNDates(7).toSet()
            val completedTasks = tasks.count { it.completed }
            val pending = tasks.count { !it.completed }
            val habitChecks = habits.sumOf { h -> h.completedDates.count { it in last7 } }
            val focusMins = sessions.filter { it.date in last7 }.sumOf { it.durationMinutes }.toInt()
            aiRepository.generateWeeklySummary(completedTasks, habitChecks, focusMins, pending, wins)
                .onSuccess { summary -> _aiWeeklySummary.value = summary }
                .onFailure { err -> _aiWeeklyError.value = err.localizedMessage ?: "Couldn't generate summary." }
            _aiWeeklyLoading.value = false
        }
    }

    fun saveWeeklyReset(wins: String, reflection: String, nextPriorities: List<String>) {
        viewModelScope.launch {
            repository.saveWeeklyReset(
                WeeklyReset(
                    weekKey = BloomDateUtils.weekKey(),
                    wins = wins,
                    reflection = reflection,
                    nextPriorities = nextPriorities.filter { it.isNotBlank() }.take(5),
                    aiSummary = _aiWeeklySummary.value
                )
            ).onSuccess {
                repository.claimReward("reset_${BloomDateUtils.weekKey()}", 30L, 40L)
                _toast.value = "Sunday Reset saved! Ready for a gentle new week."
            }
        }
    }

    // --- Real-Time Study Together Rooms ---

    fun selectStudyRoom(roomId: String?) {
        _selectedRoomId.value = roomId
    }

    fun createStudyRoom(roomName: String) {
        val name = profile?.displayName ?: "Student"
        val scene = profile?.studyScene ?: "RAINY_WINDOW"
        viewModelScope.launch {
            repository.createStudyRoom(roomName, name, scene)
                .onSuccess { code ->
                    _selectedRoomId.value = code
                    _toast.value = "Room created! Share code $code"
                }
                .onFailure { _toast.value = it.localizedMessage ?: "Could not create room" }
        }
    }

    fun joinStudyRoom(code: String) {
        val name = profile?.displayName ?: "Student"
        viewModelScope.launch {
            repository.joinStudyRoom(code, name)
                .onSuccess { cleanCode ->
                    _selectedRoomId.value = cleanCode
                    _toast.value = "Joined room $cleanCode"
                }
                .onFailure { _toast.value = it.localizedMessage ?: "Could not join room" }
        }
    }

    fun sendStudyMessage(room: StudyRoom, text: String) {
        if (text.isBlank()) return
        val name = profile?.displayName ?: "Friend"
        viewModelScope.launch {
            repository.sendRoomMessage(room, name, text)
        }
    }

    fun updateStudyPresence(room: StudyRoom, status: String, subject: String) {
        val name = profile?.displayName ?: "Friend"
        viewModelScope.launch {
            repository.updateParticipantStatus(room, name, status, subject)
        }
    }

    fun toggleStudyRoomTimer(room: StudyRoom, start: Boolean, durationMinutes: Long = 25L) {
        viewModelScope.launch {
            repository.toggleRoomTimer(room, start, durationMinutes)
        }
    }

    // --- Data Export ---

    fun buildExportJson(): String {
        val root = JSONObject()
        root.put("exportedAt", BloomDateUtils.todayIso())
        root.put("displayName", profile?.displayName ?: "")
        root.put("points", profile?.points ?: 0L)
        root.put("habits", JSONArray(habits.map { h ->
            JSONObject().apply {
                put("title", h.title)
                put("category", h.category)
                put("completedDates", JSONArray(h.completedDates))
            }
        }))
        root.put("tasks", JSONArray(tasks.map { t ->
            JSONObject().apply {
                put("title", t.title)
                put("priority", t.priority)
                put("completed", t.completed)
                put("dueDate", t.dueDate ?: "")
            }
        }))
        root.put("journalCount", journal.size)
        root.put("focusMinutesTotal", sessions.sumOf { it.durationMinutes })
        return root.toString(2)
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }
}
