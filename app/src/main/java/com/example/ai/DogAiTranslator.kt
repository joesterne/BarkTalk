package com.example.ai

import android.util.Log
import com.example.audio.AcousticAnalysis
import com.example.data.PetProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

data class AudioFileMetadata(
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val filePath: String
) {
    val fileSizeKb: Long
        get() = (fileSizeBytes / 1024L).coerceAtLeast(1L)
}

data class DogTranslationResult(
    val englishTranslation: String,
    val dogThought: String,
    val detectedEmotion: String,
    val urgencyLevel: String,
    val confidencePercent: Int,
    val recommendedAction: String,
    val canineSubtext: String,
    val analyzedAudioFile: Boolean = false,
    val audioFileName: String? = null,
    val audioMimeType: String? = null,
    val audioFileSizeKb: Long? = null,
    val modelUsed: String = DogAiTranslator.PRIMARY_MODEL_NAME
)

sealed interface TranslationState {
    data object Idle : TranslationState
    data object AnalyzingAcoustics : TranslationState
    data object TranslatingWithAi : TranslationState
    data class AnalyzingAudioFile(
        val fileName: String,
        val mimeType: String,
        val petName: String,
        val streamedChars: Int = 0
    ) : TranslationState
    data class Success(
        val result: DogTranslationResult,
        val analysis: AcousticAnalysis,
        val audioFilePath: String? = null,
        val durationSeconds: Float = 0f,
        val dogTag: String? = null
    ) : TranslationState
    data class Error(
        val message: String,
        val audioFilePath: String? = null,
        val analysis: AcousticAnalysis? = null
    ) : TranslationState
}

class DogAiTranslator {
    private val translationSchema = Schema.obj(
        properties = mapOf(
            "englishTranslation" to Schema.string(
                description = "The dog's vocalization translated directly into vivid, natural, human-readable English from the dog's perspective."
            ),
            "dogThought" to Schema.string(
                description = "The inner monologue or expressive stream of consciousness of the dog."
            ),
            "detectedEmotion" to Schema.string(
                description = "The primary canine emotion (e.g., Alert & Protective, Pure Joy & Play, Food Anticipation, Separation Anxiety, Affectionate Love, Frustrated Want)."
            ),
            "urgency" to Schema.string(
                description = "Urgency category: LOW, MEDIUM, HIGH, or CRITICAL."
            ),
            "confidence" to Schema.integer(
                description = "Confidence percentage between 75 and 99."
            ),
            "recommendedAction" to Schema.string(
                description = "Actionable, helpful advice for the human owner on how to respond."
            ),
            "canineSubtext" to Schema.string(
                description = "Ethological and acoustic reasoning connecting the recorded vocalization audio, pitch, cadence, and breed traits to this translation."
            )
        )
    )

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        maxOutputTokens = MAX_OUTPUT_TOKENS
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH thinking and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, modelName: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primaryModel, PRIMARY_MODEL_NAME)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL_NAME", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) hit transient error; failing over to $FALLBACK_MODEL_NAME", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, FALLBACK_MODEL_NAME)
        }
    }

    suspend fun translateCanineVocalization(
        pet: PetProfile,
        acousticData: AcousticAnalysis,
        audioFilePath: String? = null,
        onStreamProgress: ((charsReceived: Int) -> Unit)? = null
    ): DogTranslationResult {
        val audioMetadata = if (!audioFilePath.isNullOrBlank()) {
            inspectAudioFile(audioFilePath)
        } else {
            null
        }

        val audioBytes: ByteArray? = if (audioMetadata != null) {
            if (audioMetadata.fileSizeBytes > MAX_INLINE_AUDIO_BYTES) {
                throw IllegalArgumentException(
                    "Recorded audio file (${audioMetadata.fileSizeKb} KB) exceeds the 20 MB inline limit for Gemini analysis."
                )
            }
            withContext(Dispatchers.IO) {
                File(audioMetadata.filePath).readBytes()
            }
        } else {
            null
        }

        val prompt = buildTranslationPrompt(
            pet = pet,
            acousticData = acousticData,
            audioMetadata = audioMetadata
        )

        val multimodalContent: Content = content {
            if (audioBytes != null && audioMetadata != null) {
                inlineData(audioBytes, audioMetadata.mimeType)
            }
            text(prompt)
        }

        return try {
            val (jsonText, modelUsed) = runWithFallback { model, modelName ->
                val buffer = StringBuilder()
                model.generateContentStream(multimodalContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamProgress?.invoke(buffer.length)
                    }
                }
                buffer.toString() to modelName
            }

            if (jsonText.isBlank()) {
                throw IllegalStateException("Gemini returned an empty response while analyzing the vocalization.")
            }

            parseTranslationResultJson(
                jsonText = jsonText,
                pet = pet,
                audioMetadata = audioMetadata,
                modelUsed = modelUsed
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini audio translation timed out after fallback attempt", e)
            throw IllegalStateException("Gemini analysis timed out. Please check your network connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini translation failed", e)
            throw e
        }
    }

    companion object {
        private const val TAG = "DogAiTranslator"
        const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
        const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        const val MAX_OUTPUT_TOKENS = 4096
        const val MAX_INLINE_AUDIO_BYTES = 20L * 1024L * 1024L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun detectAudioMimeType(fileNameOrPath: String): String {
            val ext = fileNameOrPath.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "m4a", "mp4" -> "audio/mp4"
                "aac" -> "audio/aac"
                "wav" -> "audio/wav"
                "mp3" -> "audio/mpeg"
                "ogg", "oga" -> "audio/ogg"
                "flac" -> "audio/flac"
                "webm" -> "audio/webm"
                "3gp", "3gpp" -> "audio/3gpp"
                else -> "audio/mp4"
            }
        }

        fun inspectAudioFile(audioFilePath: String): AudioFileMetadata? {
            val file = File(audioFilePath)
            if (!file.exists() || !file.isFile || file.length() <= 0L) {
                return null
            }
            return AudioFileMetadata(
                fileName = file.name,
                mimeType = detectAudioMimeType(file.name),
                fileSizeBytes = file.length(),
                filePath = file.absolutePath
            )
        }

        fun buildTranslationPrompt(
            pet: PetProfile,
            acousticData: AcousticAnalysis,
            audioMetadata: AudioFileMetadata?
        ): String {
            val effectiveAge = if (pet.age != 3 || pet.ageYears == 3) pet.age else pet.ageYears
            return buildString {
                appendLine("You are an expert canine ethologist and dog vocalization translator.")
                if (audioMetadata != null) {
                    appendLine("Listen carefully to the attached recorded dog vocalization audio file (${audioMetadata.fileName}, ${audioMetadata.mimeType}, ${audioMetadata.fileSizeKb} KB) AND evaluate the acoustic telemetry and dog profile below.")
                } else {
                    appendLine("Translate what this specific dog is communicating based on the acoustic telemetry and personality profile below:")
                }
                appendLine()
                appendLine("DOG PROFILE:")
                appendLine("- Name: ${pet.name}")
                appendLine("- Breed: ${pet.breed}")
                appendLine("- Age: $effectiveAge years, ${pet.ageMonths} months")
                appendLine("- Personality: ${pet.personality}")
                appendLine("- Typical Pitch Category: ${pet.pitchProfile}")
                appendLine("- Favorite Treat: ${pet.favoriteTreat}")
                appendLine()
                appendLine("ACOUSTIC TELEMETRY:")
                appendLine("- Classified Vocalization: ${acousticData.vocalizationType}")
                appendLine("- Dominant Pitch: ${acousticData.pitchHz} Hz")
                appendLine("- Sound Intensity: ${acousticData.volumeDb} dB")
                appendLine("- Cadence & Rhythm: ${acousticData.cadenceDescription}")
                appendLine()
                appendLine("INSTRUCTIONS:")
                appendLine("1. Generate a vivid, human-readable English translation capturing what ${pet.name} is communicating in the vocalization.")
                appendLine("2. Reflect ${pet.name}'s specific breed instincts and personality (${pet.personality}).")
                if (audioMetadata != null) {
                    appendLine("3. Ground your canineSubtext reasoning directly in the audible bark cadence, tonal shifts, and harmonic texture from the recorded audio file alongside the measured ${acousticData.pitchHz} Hz pitch and ${acousticData.volumeDb} dB intensity.")
                } else {
                    appendLine("3. Provide an insightful inner thought and clear owner recommendation.")
                }
                appendLine("4. Urgency must be one of: LOW, MEDIUM, HIGH, or CRITICAL.")
            }
        }

        fun parseTranslationResultJson(
            jsonText: String,
            pet: PetProfile,
            audioMetadata: AudioFileMetadata? = null,
            modelUsed: String = PRIMARY_MODEL_NAME
        ): DogTranslationResult {
            val jsonObj = JSONObject(jsonText)
            val rawUrgency = jsonObj.optString("urgency", "MEDIUM").uppercase()
            val normalizedUrgency = if (rawUrgency in setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")) {
                rawUrgency
            } else {
                "MEDIUM"
            }

            return DogTranslationResult(
                englishTranslation = jsonObj.getString("englishTranslation").trim()
                    .ifBlank { "Woof! (Pay attention to me right now!)" },
                dogThought = jsonObj.optString("dogThought", "Focused intently on communicating with my favorite human."),
                detectedEmotion = jsonObj.optString("detectedEmotion", "Alert & Expressive"),
                urgencyLevel = normalizedUrgency,
                confidencePercent = jsonObj.optInt("confidence", 92).coerceIn(70, 99),
                recommendedAction = jsonObj.optString("recommendedAction", "Check in with ${pet.name} and observe body language."),
                canineSubtext = jsonObj.optString("canineSubtext", "Tonal cadence aligns with ${pet.breed} vocal traits."),
                analyzedAudioFile = audioMetadata != null,
                audioFileName = audioMetadata?.fileName,
                audioMimeType = audioMetadata?.mimeType,
                audioFileSizeKb = audioMetadata?.fileSizeKb,
                modelUsed = modelUsed
            )
        }
    }
}
