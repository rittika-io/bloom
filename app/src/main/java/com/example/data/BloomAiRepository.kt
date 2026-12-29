package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BloomAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class OrganizedBrainDumpItem(
    val title: String,
    val bucket: String,
    val estimatedMinutes: Int
)

data class OverwhelmAiResult(
    val items: List<OrganizedBrainDumpItem>,
    val immediatePriority: String,
    val tinyFirstAction: String,
    val estimatedMinutes: Int,
    val whyItMatters: String
)

class BloomAiRepository {

    private val overwhelmSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short actionable task or note without fabricating deadlines"),
                        "bucket" to Schema.enumeration(
                            values = listOf("Urgent", "Important", "Can wait", "Personal", "Academic", "Optional")
                        ),
                        "estimatedMinutes" to Schema.integer(description = "Realistic minutes to start or complete")
                    )
                ),
                description = "Organized brain dump items"
            ),
            "immediatePriority" to Schema.string(description = "The single most helpful priority right now"),
            "tinyFirstAction" to Schema.string(description = "One tiny gentle 5-minute action to begin"),
            "estimatedMinutes" to Schema.integer(description = "Minutes for the tiny first action, usually 5"),
            "whyItMatters" to Schema.string(description = "Kind, reassuring one-sentence explanation without guilt")
        )
    )

    private fun overwhelmConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = overwhelmSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryOverwhelmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = overwhelmConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackOverwhelmModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = overwhelmConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun organizeBrainDump(rawDump: String): Result<OverwhelmAiResult> = try {
        val prompt = """
            You are a gentle, warm anti-procrastination companion inside BLOOM.
            Read this user's messy brain dump and organize it into calm, manageable items.
            Rules:
            - Do NOT invent deadlines or facts not mentioned by the user.
            - Use warm, guilt-free, grounding language.
            - Pick ONE immediate priority and ONE tiny 5-minute first action so the user feels relief.

            Brain dump:
            $rawDump
        """.trimIndent()

        val jsonText = runWithFallback(primaryOverwhelmModel, fallbackOverwhelmModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonText.isBlank()) {
            return Result.failure(IllegalStateException("AI returned an empty response. Please try again."))
        }

        val json = JSONObject(jsonText)
        val arr = json.optJSONArray("items")
        val items = mutableListOf<OrganizedBrainDumpItem>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                items.add(
                    OrganizedBrainDumpItem(
                        title = obj.optString("title").trim().take(140),
                        bucket = obj.optString("bucket", "Important"),
                        estimatedMinutes = obj.optInt("estimatedMinutes", 15).coerceIn(1, 180)
                    )
                )
            }
        }
        Result.success(
            OverwhelmAiResult(
                items = items.filter { it.title.isNotBlank() },
                immediatePriority = json.optString("immediatePriority").trim(),
                tinyFirstAction = json.optString("tinyFirstAction").trim(),
                estimatedMinutes = json.optInt("estimatedMinutes", 5).coerceIn(1, 60),
                whyItMatters = json.optString("whyItMatters").trim()
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "organizeBrainDump timed out", e)
        Result.failure(Exception("AI took too long to respond. Please try again or organize manually."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "organizeBrainDump failed", e)
        Result.failure(e)
    }

    suspend fun generateTinyFirstStep(taskTitle: String, category: String): Result<String> = try {
        val prompt = """
            A user is struggling to start the task: "$taskTitle" (category: $category).
            Give EXACTLY ONE gentle, super tiny, concrete first action they can do in 5 minutes or less.
            One short sentence only. No preamble, no bullet list, no guilt.
        """.trimIndent()

        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
        if (text.isBlank()) Result.failure(IllegalStateException("AI returned an empty suggestion."))
        else Result.success(text.take(280))
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "generateTinyFirstStep timed out", e)
        Result.failure(Exception("Suggestion timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateTinyFirstStep failed", e)
        Result.failure(e)
    }

    suspend fun generateWeeklySummary(
        tasksCompleted: Int,
        habitsChecked: Int,
        focusMinutes: Int,
        pendingCount: Int,
        userWins: String
    ): Result<String> = try {
        val prompt = """
            Write a warm, reassuring 3-sentence Sunday Reset reflection based ONLY on these real stats:
            - Tasks completed this week: $tasksCompleted
            - Habit check-ins this week: $habitsChecked
            - Focus minutes recorded: $focusMinutes
            - Pending tasks carried forward: $pendingCount
            - User's noted wins: ${userWins.ifBlank { "none written yet" }}

            Celebrate showing up, never guilt about pending tasks, and invite a gentle new week.
        """.trimIndent()

        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
        if (text.isBlank()) Result.failure(IllegalStateException("AI returned an empty reflection."))
        else Result.success(text.take(1400))
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "generateWeeklySummary timed out", e)
        Result.failure(Exception("Weekly summary timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "generateWeeklySummary failed", e)
        Result.failure(e)
    }
}
