package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemePreset(val label: String, val subtitle: String) {
    VANILLA_CREAM("Vanilla Cream", "Warm linen & terracotta"),
    COQUETTE_PINK("Coquette Pink", "Soft blush & rosewood"),
    LAVENDER_DREAMS("Lavender Dreams", "Misty lilac & twilight"),
    SAGE_GARDEN("Sage Garden", "Botanical calm & moss"),
    MIDNIGHT_ACADEMIA("Midnight Academia", "Candlelit library tones"),
    CHERRY_BLOSSOM("Cherry Blossom", "Spring petal & cedar"),
    MINIMALIST_MONOCHROME("Monochrome", "Crisp ink & alabaster"),
    OCEAN_BLUE("Ocean Blue", "Sea glass & slate");

    companion object {
        fun fromRaw(raw: String?): ThemePreset =
            entries.firstOrNull { it.name == raw } ?: VANILLA_CREAM
    }
}

enum class FontStylePreset(val label: String, val sample: String) {
    EDITORIAL_SERIF("Editorial Serif", "Cormorant & Jakarta"),
    CLASSIC_PLAYFAIR("Classic Editorial", "Playfair & DM Sans"),
    MODERN_SANS("Modern Warm", "Plus Jakarta Sans"),
    MINIMAL_DM("Minimal Clean", "DM Sans"),
    MONO_STUDIO("Study Mono", "Space Mono & DM Sans");

    companion object {
        fun fromRaw(raw: String?): FontStylePreset =
            entries.firstOrNull { it.name == raw } ?: EDITORIAL_SERIF
    }
}

enum class CardStylePreset(val label: String) {
    SOFT_ELEVATED("Soft Elevated"),
    GLASS_OUTLINE("Glass Outline"),
    FLAT_EDITORIAL("Flat Editorial");

    companion object {
        fun fromRaw(raw: String?): CardStylePreset =
            entries.firstOrNull { it.name == raw } ?: SOFT_ELEVATED
    }
}

enum class ButtonStylePreset(val label: String) {
    PILL("Pill"),
    SOFT_ROUNDED("Soft Rounded"),
    SHARP_EDITORIAL("Editorial");

    companion object {
        fun fromRaw(raw: String?): ButtonStylePreset =
            entries.firstOrNull { it.name == raw } ?: PILL
    }
}

enum class DensityPreset(val label: String) {
    AIRY("Airy"),
    BALANCED("Balanced"),
    COMPACT("Compact");

    companion object {
        fun fromRaw(raw: String?): DensityPreset =
            entries.firstOrNull { it.name == raw } ?: AIRY
    }
}

enum class TaskPriority(val label: String, val rank: Int) {
    LOW("Low", 0),
    MEDIUM("Medium", 1),
    HIGH("High", 2),
    URGENT("Urgent", 3);

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskStatus(val label: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    DONE("Done");

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: TODO
    }
}

enum class MoodType(val label: String, val emoji: String, val colorHex: String) {
    RADIANT("Radiant", "✨", "#E9B464"),
    CALM("Calm", "🌿", "#7E9E82"),
    STEADY("Steady", "☁️", "#8FA3B0"),
    GRATEFUL("Grateful", "🌸", "#D48A9E"),
    TIRED("Tired", "🌙", "#9B8FB5"),
    OVERWHELMED("Overwhelmed", "🫧", "#C97C7C");

    companion object {
        fun fromRaw(raw: String?): MoodType =
            entries.firstOrNull { it.name == raw } ?: CALM
    }
}

enum class StudyScenePreset(val label: String, val subtitle: String, val usesRainyArt: Boolean) {
    COZY_BEDROOM("Cozy Bedroom Study", "Sunlit desk & linen curtains", false),
    RAINY_WINDOW("Rainy Window Room", "Warm lamp & twilight rain", true),
    DARK_ACADEMIA("Dark Academia Library", "Mahogany shelves & candlelight", true),
    MINIMAL_MODERN("Minimalist Modern Desk", "Clean wood & soft daylight", false),
    JAPANESE_PEACE("Japanese Peaceful Room", "Tatami calm & morning tea", false),
    SUNSET_CORNER("Sunset Study Corner", "Amber glow & golden hour", false),
    BOTANICAL_GREENHOUSE("Botanical Greenhouse", "Glasshouse ferns & mist", false),
    NIGHT_CITY("Night City Workspace", "Soft skyline & quiet focus", true);

    companion object {
        fun fromRaw(raw: String?): StudyScenePreset =
            entries.firstOrNull { it.name == raw } ?: COZY_BEDROOM
    }
}

enum class FocusModePreset(val label: String, val minutes: Int, val breakMinutes: Int) {
    POMODORO_25("25 / 5 Pomodoro", 25, 5),
    DEEP_50("50 / 10 Deep Focus", 50, 10),
    STARTER_5("5-Min Gentle Start", 5, 1),
    CUSTOM("Custom Timer", 30, 5),
    STOPWATCH("Open Stopwatch", 0, 0);

    companion object {
        fun fromRaw(raw: String?): FocusModePreset =
            entries.firstOrNull { it.name == raw } ?: POMODORO_25
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Friend",
    val dailyIntention: String = "Today doesn't need to be perfect. It just needs a beginning.",
    val points: Long = 100L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val themePreset: String = ThemePreset.VANILLA_CREAM.name,
    val customPrimaryHex: String? = null,
    val customSecondaryHex: String? = null,
    val customAccentHex: String? = null,
    val customBgHex: String? = null,
    val fontStyle: String = FontStylePreset.EDITORIAL_SERIF.name,
    val darkMode: Boolean = false,
    val cardStyle: String = CardStylePreset.SOFT_ELEVATED.name,
    val buttonStyle: String = ButtonStylePreset.PILL.name,
    val density: String = DensityPreset.AIRY.name,
    val reducedMotion: Boolean = false,
    val soundMuted: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val unlockedRoomItems: List<String> = listOf("brass_lamp", "linen_bedding"),
    val equippedRoomItems: List<String> = listOf("brass_lamp", "linen_bedding"),
    val unlockedGardenPlants: List<String> = listOf("chamomile"),
    val claimedRewardKeys: List<String> = emptyList(),
    val studyScene: String = StudyScenePreset.COZY_BEDROOM.name,
    val studyWeather: String = "CLEAR",
    val studyTimeOfDay: String = "MORNING",
    val studyLampOn: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Self-care",
    val iconName: String = "spa",
    val colorHex: String = "#B36D61",
    val scheduleType: String = "DAILY",
    val targetDays: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
    val reminderTime: String? = null,
    val notes: String? = null,
    val completedDates: List<String> = emptyList(),
    val restDates: List<String> = emptyList(),
    val longestStreak: Long = 0L,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloomTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val category: String = "Academics",
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val dueDate: String? = null,
    val dueTime: String? = null,
    val estimatedMinutes: Long = 25L,
    val subtasks: List<String> = emptyList(),
    val notes: String? = null,
    val recurrence: String = "NONE",
    val tinyFirstStep: String? = null,
    val postponeCount: Long = 0L,
    val rewardClaimed: Boolean = false,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "CLASS",
    val date: String = "",
    val startTime: String? = null,
    val endTime: String? = null,
    val colorHex: String = "#7E8B6E",
    val location: String? = null,
    val notes: String? = null,
    val recurring: Boolean = false,
    val recurrenceRule: String? = null,
    val linkedTaskId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloomGoal(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String? = null,
    val goalType: String = "MONTHLY",
    val targetDate: String? = null,
    val milestones: List<String> = emptyList(),
    val progress: Long = 0L,
    val linkedHabitIds: List<String> = emptyList(),
    val linkedTaskIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisionItem(
    @DocumentId val id: String = "",
    val boardName: String = "Soft Life",
    val caption: String? = null,
    val imageUri: String? = null,
    val paletteHex: String = "#E9D6D0",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val date: String = "",
    val mood: String = MoodType.CALM.name,
    val title: String? = null,
    val content: String? = null,
    val gratitude: String? = null,
    val highlight: String? = null,
    val promptUsed: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val mode: String = FocusModePreset.POMODORO_25.name,
    val subject: String? = null,
    val taskTitle: String? = null,
    val environment: String? = null,
    val durationMinutes: Long = 25L,
    val elapsedSeconds: Long = 0L,
    val distractionNotes: String? = null,
    val reflection: String? = null,
    val date: String = "",
    val completed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyReset(
    @DocumentId val id: String = "",
    val weekKey: String = "",
    val wins: String? = null,
    val reflection: String? = null,
    val nextPriorities: List<String> = emptyList(),
    val aiSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OverwhelmLog(
    @DocumentId val id: String = "",
    val brainDump: String = "",
    val chosenPriority: String = "",
    val tinyNextAction: String = "",
    val estimatedMinutes: Long = 5L,
    val whyItMatters: String? = null,
    val reflectionStarted: String? = null,
    val reflectionNeedsAttention: String? = null,
    val reflectionCanWait: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val roomName: String = "",
    val inviteCode: String = "",
    val scene: String? = StudyScenePreset.RAINY_WINDOW.name,
    val memberUids: List<String> = emptyList(),
    val active: Boolean = true,
    val timerRunning: Boolean = false,
    val timerDurationMinutes: Long = 25L,
    val timerStartedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyRoomMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyRoomParticipant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val status: String = "FOCUSING",
    val subject: String? = null,
    val deskColorHex: String? = "#B36D61",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RoomCatalogItem(
    val id: String,
    val name: String,
    val category: String,
    val costPoints: Long,
    val emoji: String,
    val description: String
)

data class GardenPlantItem(
    val id: String,
    val name: String,
    val costPoints: Long,
    val unlockHabitsCount: Int,
    val emoji: String,
    val description: String
)

object BloomCatalogs {
    val habitCategories = listOf("Academics", "Coding", "Health", "Self-care", "Reading", "Personal growth", "Lifestyle")
    val eventCategories = listOf("CLASS", "EXAM", "ASSIGNMENT", "LAB", "VIVA", "PROJECT", "PERSONAL")
    val goalTypes = listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY", "ACADEMIC", "PERSONAL", "CAREER", "SKILL")

    val motivations = listOf(
        "Today doesn't need to be perfect. It just needs a beginning.",
        "Consistency is not doing everything perfectly. It's learning to come back.",
        "Tiny steps gently compound into quiet transformation.",
        "Pause, unclench your shoulders, and pick just one soft beginning.",
        "A little less overthinking. A little more becoming.",
        "You are allowed to rest and still be moving forward."
    )

    val journalPrompts = listOf(
        "What did I accomplish today, even if it felt small?",
        "What challenged me, and how can I meet it gently?",
        "What am I genuinely proud of right now?",
        "What is one tiny thing I can make easier for tomorrow?",
        "What brought me a moment of calm or joy today?"
    )

    val roomItems = listOf(
        RoomCatalogItem("brass_lamp", "Warm Brass Lamp", "Lighting", 0, "🪔", "Soft golden desk glow"),
        RoomCatalogItem("linen_bedding", "Cloud Linen Bedding", "Bedding", 0, "🛏️", "Blush & ivory linen sheets"),
        RoomCatalogItem("monstera_corner", "Potted Monstera", "Plants", 60, "🪴", "A thriving leafy companion"),
        RoomCatalogItem("fairy_lights", "Starlight Fairy Lights", "Lighting", 80, "✨", "Twinkling window garland"),
        RoomCatalogItem("jute_rug", "Woven Jute Rug", "Rugs", 90, "🧶", "Warm textured floor rug"),
        RoomCatalogItem("botanical_prints", "Pressed Flora Prints", "Wall Art", 100, "🖼️", "Framed botanical studies"),
        RoomCatalogItem("vintage_bookshelf", "Oak Bookshelf", "Furniture", 140, "📚", "Stacked poetry & textbooks"),
        RoomCatalogItem("tea_set", "Ceramic Matcha Set", "Accessories", 75, "🍵", "Peaceful study break ritual"),
        RoomCatalogItem("peony_vase", "Peony Glass Vase", "Flowers", 110, "🌷", "Fresh pastel stems"),
        RoomCatalogItem("velvet_chair", "Velvet Reading Chair", "Furniture", 180, "🪑", "Cozy nook for long reads")
    )

    val gardenPlants = listOf(
        GardenPlantItem("chamomile", "Chamomile Tuft", 0, 0, "🌼", "Your very first gentle bloom"),
        GardenPlantItem("lavender", "Lavender Sprig", 40, 2, "🪻", "Brings calm & purple scent"),
        GardenPlantItem("peony", "Blush Peony", 75, 5, "🌸", "Opens wider with steady habits"),
        GardenPlantItem("tulip", "Buttercup Tulip", 90, 8, "🌷", "Bright morning energy"),
        GardenPlantItem("olive_bough", "Olive Branch", 130, 14, "🌿", "A symbol of quiet resilience"),
        GardenPlantItem("cherry_tree", "Sakura Sapling", 200, 25, "🌺", "Petals drift gently in the breeze"),
        GardenPlantItem("butterfly_friend", "Golden Butterfly", 120, 10, "🦋", "Visits flourishing gardens")
    )

    val ambientEnvironments = listOf(
        "Cozy Bedroom", "Rainy Café", "University Library",
        "Sunset Study Desk", "Dreamy Garden", "Minimalist Workspace", "Night City Apartment"
    )
}
