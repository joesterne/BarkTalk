package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.DogAiTranslator
import com.example.ai.TranslationState
import com.example.audio.RecordedBarkSample
import com.example.data.PetProfile
import com.example.data.TranslationLog
import com.example.ui.BarkTalkViewModel
import com.example.ui.components.DogTagBadge
import com.example.ui.components.DogTagEditorDialog
import com.example.ui.components.ShareTranslationDialog
import com.example.util.SocialShareHelper
import java.io.File

@Composable
fun AudioAnalysisResultScreen(
    viewModel: BarkTalkViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToRecordStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val selectedPet by viewModel.selectedPet.collectAsStateWithLifecycle()
    val lastRecordedSample by viewModel.lastRecordedSample.collectAsStateWithLifecycle()
    val currentlyPlayingBarkPath by viewModel.currentlyPlayingBarkPath.collectAsStateWithLifecycle()
    val translationLogs by viewModel.translationLogs.collectAsStateWithLifecycle()
    val assignedDogTags by viewModel.assignedDogTags.collectAsStateWithLifecycle()
    val lastTranslatedLogId by viewModel.lastTranslatedLogId.collectAsStateWithLifecycle()

    val latestSavedLog = remember(lastTranslatedLogId, translationLogs) {
        if (lastTranslatedLogId != null) {
            translationLogs.find { it.id == lastTranslatedLogId }
        } else {
            translationLogs.firstOrNull()
        }
    }

    val audioFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.analyzeImportedAudioUri(uri)
        }
    }

    var shareLog by remember { mutableStateOf<TranslationLog?>(null) }
    var showDogTagDialog by remember { mutableStateOf(false) }

    BarkAnalysisResultView(
        translationState = translationState,
        petProfile = selectedPet,
        recordedSample = lastRecordedSample,
        currentlyPlayingBarkPath = currentlyPlayingBarkPath,
        isLatestFavorite = latestSavedLog?.isFavorite == true,
        currentDogTag = latestSavedLog?.dogTag ?: (translationState as? TranslationState.Success)?.dogTag,
        onNavigateBack = onNavigateBack,
        onNavigateToRecordStudio = onNavigateToRecordStudio,
        onPickAudioFile = {
            audioFilePickerLauncher.launch(arrayOf("audio/*"))
        },
        onPlayAudio = { path -> viewModel.playRecordedBark(path) },
        onStopAudio = { viewModel.stopPlayingRecordedBark() },
        onReanalyze = { viewModel.retryLastAudioAnalysis() },
        onRetryError = { viewModel.retryLastAudioAnalysis() },
        onDismissError = { viewModel.resetTranslationState() },
        onSpeakTranslation = { text -> viewModel.speakTranslation(text) },
        onToggleFavorite = { viewModel.toggleLatestTranslationFavorite() },
        onOpenDogTagEditor = { showDogTagDialog = true },
        onQuickShare = { successState ->
            val log = latestSavedLog ?: buildTransientTranslationLog(successState, selectedPet)
            SocialShareHelper.quickShareLatestTranslation(context, log)
        },
        onOpenShareDialog = { successState ->
            shareLog = latestSavedLog ?: buildTransientTranslationLog(successState, selectedPet)
        },
        modifier = modifier
    )

    if (showDogTagDialog) {
        val preview = (translationState as? TranslationState.Success)?.result?.englishTranslation
            ?: latestSavedLog?.englishTranslation
            ?: ""
        DogTagEditorDialog(
            initialTag = latestSavedLog?.dogTag,
            translatedTextPreview = preview,
            suggestedTags = assignedDogTags,
            onSaveTag = { updatedTag ->
                viewModel.updateLatestTranslationDogTag(updatedTag)
                showDogTagDialog = false
            },
            onDismiss = { showDogTagDialog = false }
        )
    }

    shareLog?.let { logToShare ->
        ShareTranslationDialog(
            log = logToShare,
            onDismissRequest = { shareLog = null }
        )
    }
}

private fun buildTransientTranslationLog(
    state: TranslationState.Success,
    pet: PetProfile?
): TranslationLog {
    return TranslationLog(
        petId = pet?.id ?: 1L,
        petName = pet?.name ?: "Barnaby",
        petBreed = pet?.breed ?: "Golden Retriever",
        vocalizationType = state.analysis.vocalizationType,
        dominantPitchHz = state.analysis.pitchHz,
        intensityDb = state.analysis.volumeDb,
        cadenceDescription = state.analysis.cadenceDescription,
        englishTranslation = state.result.englishTranslation,
        dogThought = state.result.dogThought,
        detectedEmotion = state.result.detectedEmotion,
        urgencyLevel = state.result.urgencyLevel,
        confidencePercent = state.result.confidencePercent,
        recommendedAction = state.result.recommendedAction,
        canineSubtext = state.result.canineSubtext,
        audioFilePath = state.audioFilePath,
        dogTag = state.dogTag
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarkAnalysisResultView(
    translationState: TranslationState,
    petProfile: PetProfile?,
    recordedSample: RecordedBarkSample? = null,
    currentlyPlayingBarkPath: String? = null,
    isLatestFavorite: Boolean = false,
    currentDogTag: String? = null,
    onNavigateBack: () -> Unit = {},
    onNavigateToRecordStudio: () -> Unit = {},
    onPickAudioFile: () -> Unit = {},
    onPlayAudio: (String) -> Unit = {},
    onStopAudio: () -> Unit = {},
    onReanalyze: () -> Unit = {},
    onRetryError: () -> Unit = {},
    onDismissError: () -> Unit = {},
    onSpeakTranslation: (String) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onOpenDogTagEditor: () -> Unit = {},
    onQuickShare: (TranslationState.Success) -> Unit = {},
    onOpenShareDialog: (TranslationState.Success) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeAudioPath = when (translationState) {
        is TranslationState.Success -> translationState.audioFilePath
        is TranslationState.Error -> translationState.audioFilePath
        else -> null
    } ?: recordedSample?.audioFile?.absolutePath

    val audioFileMeta = remember(activeAudioPath) {
        if (!activeAudioPath.isNullOrBlank()) DogAiTranslator.inspectAudioFile(activeAudioPath) else null
    }
    val hasPlayableFile = audioFileMeta != null && File(audioFileMeta.filePath).exists()
    val isPlayingAudio = hasPlayableFile && currentlyPlayingBarkPath == audioFileMeta?.filePath

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("audio_analysis_result_view"),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalPadding = if (maxWidth >= 700.dp) 24.dp else 16.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Back Navigation and Active Pet Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("result_view_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back from Result View"
                        )
                    }
                    Column {
                        Text(
                            text = "Gemini Audio Result View",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Multimodal canine vocalization translation",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (petProfile != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("result_view_pet_badge")
                    ) {
                        Text(
                            text = "${petProfile.avatarEmoji} ${petProfile.name}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Recorded Audio File Deck
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("result_view_audio_file_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AudioFile,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = audioFileMeta?.fileName ?: "No Recorded Audio File Loaded",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (audioFileMeta != null) {
                                        val durationText = recordedSample
                                            ?.takeIf { it.audioFile.absolutePath == audioFileMeta.filePath }
                                            ?.let { "${String.format("%.1f", it.durationSeconds)}s • " } ?: ""
                                        "${audioFileMeta.mimeType} • $durationText${audioFileMeta.fileSizeKb} KB"
                                    } else {
                                        "Pick an audio file or record a bark in Acoustic Studio"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (hasPlayableFile && audioFileMeta != null) {
                            FilledTonalButton(
                                onClick = {
                                    if (isPlayingAudio) onStopAudio() else onPlayAudio(audioFileMeta.filePath)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("result_view_play_audio_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingAudio) "Stop Audio" else "Play Audio",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isPlayingAudio) "Stop" else "Play")
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPickAudioFile,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("result_view_pick_audio_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Select Audio File")
                        }

                        OutlinedButton(
                            onClick = onNavigateToRecordStudio,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("result_view_open_studio_button")
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Record New Bark")
                        }

                        if (hasPlayableFile) {
                            FilledTonalButton(
                                onClick = onReanalyze,
                                enabled = translationState !is TranslationState.AnalyzingAudioFile &&
                                    translationState !is TranslationState.TranslatingWithAi,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("result_view_reanalyze_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Re-Analyze")
                            }
                        }
                    }
                }
            }

            // Main State Machine Section
            when (translationState) {
                is TranslationState.AnalyzingAudioFile -> {
                    AudioAnalyzingLoadingCard(
                        title = "Gemini Analyzing ${translationState.fileName}...",
                        subtitle = "Decoding ${translationState.petName}'s vocalization harmonics (${translationState.mimeType})",
                        streamedChars = translationState.streamedChars
                    )
                }

                TranslationState.TranslatingWithAi,
                TranslationState.AnalyzingAcoustics -> {
                    AudioAnalyzingLoadingCard(
                        title = "Gemini AI Interpreting Canine Acoustics...",
                        subtitle = "Evaluating pitch, cadence, and breed temperament...",
                        streamedChars = 0
                    )
                }

                is TranslationState.Success -> {
                    val result = translationState.result
                    val analysis = translationState.analysis
                    val urgencyColor = when (result.urgencyLevel.uppercase()) {
                        "CRITICAL" -> MaterialTheme.colorScheme.error
                        "HIGH" -> MaterialTheme.colorScheme.tertiary
                        "MEDIUM" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_view_success_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Top Status Row: Multimodal Source + Urgency + Favorite
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.testTag("result_view_source_badge")
                                ) {
                                    Text(
                                        text = if (result.analyzedAudioFile) {
                                            "🎙️ Gemini Audio File Analysis"
                                        } else {
                                            "🔊 Gemini Acoustic Analysis"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = urgencyColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, urgencyColor)
                                    ) {
                                        Text(
                                            text = "Urgency: ${result.urgencyLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = urgencyColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = onToggleFavorite,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("result_view_favorite_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isLatestFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = if (isLatestFavorite) "Remove favorite" else "Add to favorites",
                                            tint = if (isLatestFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Human-Readable Translation Hero Block
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Human-Readable Translation",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = analysis.vocalizationType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = "\"${result.englishTranslation}\"",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("result_view_translation_text")
                                    )
                                }
                            }

                            // Dog Inner Thought
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("result_view_dog_thought")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("💭", fontSize = 20.sp)
                                    Column {
                                        Text(
                                            text = "Canine Inner Thought",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = result.dogThought,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Emotion & Confidence Meter
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Emotion: ${result.detectedEmotion}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${result.confidencePercent}% Confidence",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.testTag("result_view_confidence_badge")
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (result.confidencePercent / 100f).coerceIn(0.1f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }

                            // Recommended Action
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Recommended Response",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = result.recommendedAction,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }

                            // Acoustic Telemetry & Reasoning
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${analysis.pitchHz} Hz • ${analysis.volumeDb} dB • Model: ${result.modelUsed}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = result.canineSubtext,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Dog Tag Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Dog Tag:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                DogTagBadge(
                                    dogTag = currentDogTag,
                                    onClick = onOpenDogTagEditor,
                                    testTagName = "result_view_dog_tag_badge"
                                )
                            }

                            // Bottom Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSpeakTranslation(result.englishTranslation) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("result_view_speak_button")
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Speak")
                                }

                                Button(
                                    onClick = { onQuickShare(translationState) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("result_view_share_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share")
                                }

                                OutlinedButton(
                                    onClick = { onOpenShareDialog(translationState) },
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("result_view_formats_button")
                                ) {
                                    Text("Formats")
                                }
                            }
                        }
                    }
                }

                is TranslationState.Error -> {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_view_error_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Gemini Audio Analysis Failed",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                text = translationState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRetryError,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("result_view_retry_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Retry Gemini Analysis")
                                }
                                TextButton(
                                    onClick = onDismissError,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("result_view_dismiss_error_button")
                                ) {
                                    Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                    }
                }

                TranslationState.Idle -> {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_view_idle_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Ready for Recorded Audio Analysis",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Record your dog's bark in the studio or select a saved audio file (.m4a, .wav, .mp3) for Gemini AI translation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioAnalyzingLoadingCard(
    title: String,
    subtitle: String,
    streamedChars: Int
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("result_view_loading_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(36.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            if (streamedChars > 0) {
                Text(
                    text = "Streaming Gemini translation response ($streamedChars chars received)...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}
