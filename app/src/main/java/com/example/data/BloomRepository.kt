package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

class BloomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing BLOOM.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureProfileExists(userId: String, initialName: String): Result<Unit> =
        runMutation(OperationType.CREATE, "users/$userId") {
            val uid = requireUid()
            check(uid == userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val safeName = initialName.trim().ifBlank { "Friend" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyIntention" to "Today doesn't need to be perfect. It just needs a beginning.",
                    "points" to 120L,
                    "xp" to 0L,
                    "level" to 1L,
                    "themePreset" to ThemePreset.VANILLA_CREAM.name,
                    "fontStyle" to FontStylePreset.EDITORIAL_SERIF.name,
                    "darkMode" to false,
                    "cardStyle" to CardStylePreset.SOFT_ELEVATED.name,
                    "buttonStyle" to ButtonStylePreset.PILL.name,
                    "density" to DensityPreset.AIRY.name,
                    "reducedMotion" to false,
                    "soundMuted" to true,
                    "notificationsEnabled" to false,
                    "unlockedRoomItems" to listOf("brass_lamp", "linen_bedding"),
                    "equippedRoomItems" to listOf("brass_lamp", "linen_bedding"),
                    "unlockedGardenPlants" to listOf("chamomile"),
                    "claimedRewardKeys" to emptyList<String>(),
                    "studyScene" to StudyScenePreset.COZY_BEDROOM.name,
                    "studyWeather" to "CLEAR",
                    "studyTimeOfDay" to "MORNING",
                    "studyLampOn" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
        }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "unauth"}") {
            val uid = requireUid()
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(cleaned).await()
        }

    suspend fun claimReward(rewardKey: String, pointsEarned: Long, xpEarned: Long = pointsEarned): Result<Boolean> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUid()
            val ref = userDoc(uid)
            val granted = db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction false
                val existingKeys = (snap.get("claimedRewardKeys") as? List<*>)
                    ?.filterIsInstance<String>() ?: emptyList()
                if (rewardKey in existingKeys) return@runTransaction false
                val currentPoints = snap.getLong("points") ?: 0L
                val currentXp = snap.getLong("xp") ?: 0L
                val newXp = (currentXp + xpEarned).coerceAtLeast(0L)
                val newLevel = (1L + newXp / 200L).coerceAtMost(500L)
                val trimmedKeys = (existingKeys + rewardKey).takeLast(490)
                tx.update(
                    ref,
                    mapOf(
                        "points" to (currentPoints + pointsEarned).coerceAtLeast(0L),
                        "xp" to newXp,
                        "level" to newLevel,
                        "claimedRewardKeys" to trimmedKeys,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
            Result.success(granted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseRoomItem(itemId: String, cost: Long): Result<Boolean> =
        purchaseUnlock("unlockedRoomItems", "equippedRoomItems", itemId, cost)

    suspend fun purchaseGardenPlant(plantId: String, cost: Long): Result<Boolean> =
        purchaseUnlock("unlockedGardenPlants", null, plantId, cost)

    private suspend fun purchaseUnlock(
        unlockField: String,
        equipField: String?,
        itemId: String,
        cost: Long
    ): Result<Boolean> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUid()
            val ref = userDoc(uid)
            val bought = db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction false
                val unlocked = (snap.get(unlockField) as? List<*>)
                    ?.filterIsInstance<String>() ?: emptyList()
                if (itemId in unlocked) return@runTransaction true
                val points = snap.getLong("points") ?: 0L
                if (points < cost) return@runTransaction false
                val updates = mutableMapOf<String, Any>(
                    "points" to (points - cost).coerceAtLeast(0L),
                    unlockField to (unlocked + itemId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (equipField != null) {
                    val equipped = (snap.get(equipField) as? List<*>)
                        ?.filterIsInstance<String>() ?: emptyList()
                    if (itemId !in equipped) {
                        updates[equipField] = equipped + itemId
                    }
                }
                tx.update(ref, updates)
                true
            }.await()
            Result.success(bought)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleEquipRoomItem(itemId: String, currentEquipped: List<String>): Result<Unit> {
        val next = if (itemId in currentEquipped) currentEquipped - itemId else currentEquipped + itemId
        return updateProfileFields(mapOf("equippedRoomItems" to next.take(50)))
    }

    // --- Subcollection Observers ---

    fun observeHabits(userId: String): Flow<List<Habit>> = flow {
        val path = "users/$userId/habits"
        emitAll(
            userDoc(userId).collection("habits").snapshots()
                .map { it.toObjects(Habit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeTasks(userId: String): Flow<List<BloomTask>> = flow {
        val path = "users/$userId/tasks"
        emitAll(
            userDoc(userId).collection("tasks").snapshots()
                .map { it.toObjects(BloomTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeEvents(userId: String): Flow<List<CalendarEvent>> = flow {
        val path = "users/$userId/events"
        emitAll(
            userDoc(userId).collection("events").snapshots()
                .map { it.toObjects(CalendarEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeGoals(userId: String): Flow<List<BloomGoal>> = flow {
        val path = "users/$userId/goals"
        emitAll(
            userDoc(userId).collection("goals").snapshots()
                .map { it.toObjects(BloomGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeVisionItems(userId: String): Flow<List<VisionItem>> = flow {
        val path = "users/$userId/vision"
        emitAll(
            userDoc(userId).collection("vision").snapshots()
                .map { it.toObjects(VisionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> = flow {
        val path = "users/$userId/journal"
        emitAll(
            userDoc(userId).collection("journal").snapshots()
                .map { it.toObjects(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeFocusSessions(userId: String): Flow<List<FocusSession>> = flow {
        val path = "users/$userId/focus_sessions"
        emitAll(
            userDoc(userId).collection("focus_sessions").snapshots()
                .map { it.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeWeeklyResets(userId: String): Flow<List<WeeklyReset>> = flow {
        val path = "users/$userId/weekly_resets"
        emitAll(
            userDoc(userId).collection("weekly_resets").snapshots()
                .map { it.toObjects(WeeklyReset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeOverwhelmLogs(userId: String): Flow<List<OverwhelmLog>> = flow {
        val path = "users/$userId/overwhelm_logs"
        emitAll(
            userDoc(userId).collection("overwhelm_logs").snapshots()
                .map { it.toObjects(OverwhelmLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    // --- Habits CRUD ---

    suspend fun addHabit(habit: Habit): Result<Unit> =
        runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unauth"}/habits") {
            val uid = requireUid()
            val payload = mapOf(
                "title" to habit.title.trim().take(120),
                "category" to habit.category.trim().ifBlank { "Self-care" }.take(40),
                "iconName" to habit.iconName.ifBlank { "spa" }.take(40),
                "colorHex" to habit.colorHex.ifBlank { "#B36D61" }.take(12),
                "scheduleType" to habit.scheduleType.ifBlank { "DAILY" },
                "targetDays" to habit.targetDays.take(7),
                "reminderTime" to habit.reminderTime?.take(20),
                "notes" to habit.notes?.take(500),
                "completedDates" to habit.completedDates.take(366),
                "restDates" to habit.restDates.take(366),
                "longestStreak" to habit.longestStreak.coerceAtLeast(0L),
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("habits").document().set(payload).await()
        }

    suspend fun updateHabit(habitId: String, fields: Map<String, Any?>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "unauth"}/habits/$habitId") {
            val uid = requireUid()
            require(habitId.isNotBlank())
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("habits").document(habitId).update(cleaned).await()
        }

    suspend fun deleteHabit(habitId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid ?: "unauth"}/habits/$habitId") {
            val uid = requireUid()
            userDoc(uid).collection("habits").document(habitId).delete().await()
        }

    // --- Tasks CRUD ---

    suspend fun addTask(task: BloomTask): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/tasks"
        return try {
            val uid = requireUid()
            val ref = userDoc(uid).collection("tasks").document()
            val payload = mapOf(
                "title" to task.title.trim().take(160),
                "description" to task.description?.take(1000),
                "category" to task.category.trim().ifBlank { "Academics" }.take(40),
                "priority" to task.priority,
                "status" to task.status,
                "dueDate" to task.dueDate?.take(20),
                "dueTime" to task.dueTime?.take(20),
                "estimatedMinutes" to task.estimatedMinutes.coerceIn(1L, 600L),
                "subtasks" to task.subtasks.take(30),
                "notes" to task.notes?.take(1000),
                "recurrence" to task.recurrence.ifBlank { "NONE" },
                "tinyFirstStep" to task.tinyFirstStep?.take(300),
                "postponeCount" to task.postponeCount.coerceAtLeast(0L),
                "rewardClaimed" to task.rewardClaimed,
                "completed" to task.completed,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(taskId: String, fields: Map<String, Any?>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "unauth"}/tasks/$taskId") {
            val uid = requireUid()
            require(taskId.isNotBlank())
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("tasks").document(taskId).update(cleaned).await()
        }

    suspend fun deleteTask(taskId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid ?: "unauth"}/tasks/$taskId") {
            val uid = requireUid()
            userDoc(uid).collection("tasks").document(taskId).delete().await()
        }

    // --- Calendar Events CRUD ---

    suspend fun addEvent(event: CalendarEvent): Result<Unit> =
        runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unauth"}/events") {
            val uid = requireUid()
            val payload = mapOf(
                "title" to event.title.trim().take(140),
                "category" to event.category.ifBlank { "PERSONAL" }.take(40),
                "date" to event.date.take(20),
                "startTime" to event.startTime?.take(20),
                "endTime" to event.endTime?.take(20),
                "colorHex" to event.colorHex.ifBlank { "#7E8B6E" }.take(12),
                "location" to event.location?.take(120),
                "notes" to event.notes?.take(500),
                "recurring" to event.recurring,
                "recurrenceRule" to event.recurrenceRule?.take(40),
                "linkedTaskId" to event.linkedTaskId?.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("events").document().set(payload).await()
        }

    suspend fun deleteEvent(eventId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid ?: "unauth"}/events/$eventId") {
            val uid = requireUid()
            userDoc(uid).collection("events").document(eventId).delete().await()
        }

    // --- Goals & Vision CRUD ---

    suspend fun addGoal(goal: BloomGoal): Result<Unit> =
        runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unauth"}/goals") {
            val uid = requireUid()
            val payload = mapOf(
                "title" to goal.title.trim().take(140),
                "description" to goal.description?.take(1000),
                "goalType" to goal.goalType.ifBlank { "MONTHLY" }.take(30),
                "targetDate" to goal.targetDate?.take(20),
                "milestones" to goal.milestones.take(30),
                "progress" to goal.progress.coerceIn(0L, 100L),
                "linkedHabitIds" to goal.linkedHabitIds.take(20),
                "linkedTaskIds" to goal.linkedTaskIds.take(30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("goals").document().set(payload).await()
        }

    suspend fun updateGoal(goalId: String, fields: Map<String, Any?>): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "unauth"}/goals/$goalId") {
            val uid = requireUid()
            val cleaned = fields.filterValues { it != null }.toMutableMap()
            cleaned["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("goals").document(goalId).update(cleaned).await()
        }

    suspend fun deleteGoal(goalId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid ?: "unauth"}/goals/$goalId") {
            val uid = requireUid()
            userDoc(uid).collection("goals").document(goalId).delete().await()
        }

    suspend fun addVisionItem(item: VisionItem): Result<Unit> =
        runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unauth"}/vision") {
            val uid = requireUid()
            val payload = mapOf(
                "boardName" to item.boardName.trim().ifBlank { "Soft Life" }.take(60),
                "caption" to item.caption?.take(200),
                "imageUri" to item.imageUri?.take(600),
                "paletteHex" to item.paletteHex.ifBlank { "#E9D6D0" }.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("vision").document().set(payload).await()
        }

    suspend fun deleteVisionItem(itemId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid ?: "unauth"}/vision/$itemId") {
            val uid = requireUid()
            userDoc(uid).collection("vision").document(itemId).delete().await()
        }

    // --- Journal CRUD ---

    suspend fun saveJournalEntry(entry: JournalEntry): Result<Unit> =
        runMutation(
            if (entry.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
            "users/${auth.currentUser?.uid ?: "unauth"}/journal/${entry.id}"
        ) {
            val uid = requireUid()
            if (entry.id.isBlank()) {
                val payload = mapOf(
                    "date" to entry.date.take(20),
                    "mood" to entry.mood.take(30),
                    "title" to entry.title?.take(140),
                    "content" to entry.content?.take(4000),
                    "gratitude" to entry.gratitude?.take(600),
                    "highlight" to entry.highlight?.take(400),
                    "promptUsed" to entry.promptUsed?.take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDoc(uid).collection("journal").document().set(payload).await()
            } else {
                val updates = mapOf(
                    "date" to entry.date.take(20),
                    "mood" to entry.mood.take(30),
                    "title" to entry.title?.take(140),
                    "content" to entry.content?.take(4000),
                    "gratitude" to entry.gratitude?.take(600),
                    "highlight" to entry.highlight?.take(400),
                    "promptUsed" to entry.promptUsed?.take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDoc(uid).collection("journal").document(entry.id).update(updates).await()
            }
        }

    suspend fun deleteJournalEntry(entryId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "users/${auth.currentUser?.uid ?: "unauth"}/journal/$entryId") {
            val uid = requireUid()
            userDoc(uid).collection("journal").document(entryId).delete().await()
        }

    // --- Focus Sessions, Weekly Reset, Overwhelm Logs ---

    suspend fun recordFocusSession(session: FocusSession): Result<Unit> =
        runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unauth"}/focus_sessions") {
            val uid = requireUid()
            val payload = mapOf(
                "mode" to session.mode.take(30),
                "subject" to session.subject?.take(80),
                "taskTitle" to session.taskTitle?.take(160),
                "environment" to session.environment?.take(40),
                "durationMinutes" to session.durationMinutes.coerceIn(0L, 480L),
                "elapsedSeconds" to session.elapsedSeconds.coerceIn(0L, 86400L),
                "distractionNotes" to session.distractionNotes?.take(1000),
                "reflection" to session.reflection?.take(600),
                "date" to session.date.take(20),
                "completed" to session.completed,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("focus_sessions").document().set(payload).await()
        }

    suspend fun saveWeeklyReset(reset: WeeklyReset): Result<Unit> =
        runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unauth"}/weekly_resets") {
            val uid = requireUid()
            val payload = mapOf(
                "weekKey" to reset.weekKey.take(20),
                "wins" to reset.wins?.take(1000),
                "reflection" to reset.reflection?.take(2000),
                "nextPriorities" to reset.nextPriorities.take(10),
                "aiSummary" to reset.aiSummary?.take(1500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            userDoc(uid).collection("weekly_resets").document().set(payload).await()
        }

    suspend fun saveOverwhelmLog(log: OverwhelmLog): Result<String> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/overwhelm_logs"
        return try {
            val uid = requireUid()
            val ref = userDoc(uid).collection("overwhelm_logs").document()
            val payload = mapOf(
                "brainDump" to log.brainDump.take(4000),
                "chosenPriority" to log.chosenPriority.take(200),
                "tinyNextAction" to log.tinyNextAction.take(300),
                "estimatedMinutes" to log.estimatedMinutes.coerceIn(1L, 180L),
                "whyItMatters" to log.whyItMatters?.take(400),
                "reflectionStarted" to log.reflectionStarted?.take(500),
                "reflectionNeedsAttention" to log.reflectionNeedsAttention?.take(500),
                "reflectionCanWait" to log.reflectionCanWait?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Real-Time Study Together Multiplayer Rooms ---

    fun observeMyStudyRooms(userId: String): Flow<List<StudyRoom>> = flow {
        val path = "study_rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { it.toObjects(StudyRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeRoomMessages(userId: String, roomId: String): Flow<List<StudyRoomMessage>> = flow {
        val path = "study_rooms/$roomId/messages"
        emitAll(
            db.collection("study_rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyRoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeRoomParticipants(userId: String, roomId: String): Flow<List<StudyRoomParticipant>> = flow {
        val path = "study_rooms/$roomId/participants"
        emitAll(
            db.collection("study_rooms").document(roomId).collection("participants")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { it.toObjects(StudyRoomParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun createStudyRoom(roomName: String, displayName: String, scene: String): Result<String> {
        val code = buildString {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            repeat(6) { append(chars[Random.nextInt(chars.length)]) }
        }
        val path = "study_rooms/$code"
        return try {
            val uid = requireUid()
            val payload = mapOf(
                "hostId" to uid,
                "roomName" to roomName.trim().ifBlank { "Bloom Study Room" }.take(80),
                "inviteCode" to code,
                "scene" to scene.take(40),
                "memberUids" to listOf(uid),
                "active" to true,
                "timerRunning" to false,
                "timerDurationMinutes" to 25L,
                "timerStartedAtMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val roomRef = db.collection("study_rooms").document(code)
            roomRef.set(payload).await()
            roomRef.collection("participants").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Student" }.take(60),
                    "status" to "FOCUSING",
                    "subject" to "Quiet Study",
                    "deskColorHex" to "#B36D61",
                    "memberUids" to listOf(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinStudyRoom(rawCode: String, displayName: String): Result<String> {
        val code = rawCode.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(12)
        val path = "study_rooms/$code"
        return try {
            require(code.length >= 4) { "Please enter a valid room code." }
            val uid = requireUid()
            val roomRef = db.collection("study_rooms").document(code)
            val snap = roomRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalArgumentException("No room found with code $code"))
            val members = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val updatedMembers = if (uid in members) members else members + uid
            if (uid !in members) {
                roomRef.update(
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            roomRef.collection("participants").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Student" }.take(60),
                    "status" to "FOCUSING",
                    "subject" to "Studying together",
                    "deskColorHex" to "#7E8B6E",
                    "memberUids" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(room: StudyRoom, senderName: String, text: String): Result<Unit> =
        runMutation(OperationType.CREATE, "study_rooms/${room.id}/messages") {
            val uid = requireUid()
            val cleanText = text.trim().take(500)
            require(cleanText.isNotEmpty())
            val members = room.memberUids.ifEmpty { listOf(uid) }.let { if (uid in it) it else it + uid }
            db.collection("study_rooms").document(room.id).collection("messages").document().set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Friend" }.take(60),
                    "text" to cleanText,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateParticipantStatus(room: StudyRoom, displayName: String, status: String, subject: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "study_rooms/${room.id}/participants") {
            val uid = requireUid()
            val members = room.memberUids.ifEmpty { listOf(uid) }.let { if (uid in it) it else it + uid }
            db.collection("study_rooms").document(room.id).collection("participants").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifBlank { "Friend" }.take(60),
                    "status" to status,
                    "subject" to subject.take(80),
                    "deskColorHex" to "#B36D61",
                    "memberUids" to members,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun toggleRoomTimer(room: StudyRoom, start: Boolean, durationMinutes: Long): Result<Unit> =
        runMutation(OperationType.UPDATE, "study_rooms/${room.id}") {
            db.collection("study_rooms").document(room.id).update(
                mapOf(
                    "timerRunning" to start,
                    "timerDurationMinutes" to durationMinutes.coerceIn(1L, 180L),
                    "timerStartedAtMs" to if (start) System.currentTimeMillis() else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    private suspend fun runMutation(op: OperationType, path: String, block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
}
