package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Widgets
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ai.TranslationState
import com.example.audio.AudioProcessor
import com.example.audio.CanineSoundboardPlayer
import com.example.data.TranslationLog
import com.example.ui.BarkTalkViewModel
import com.example.ui.components.DailyBarkGoalCard
import com.example.ui.components.DogTagBadge
import com.example.ui.components.DogTagEditorDialog
import com.example.ui.components.DogSoundboardGridCard
import com.example.ui.components.LatestBarkQuickShareCard
import com.example.ui.components.ShareTranslationDialog
import com.example.ui.components.WeeklyBarkFrequencyCalculator
import com.example.ui.components.WeeklyBarkFrequencyChart
import com.example.util.SocialShareHelper
import com.example.util.BarkHistoryPdfExporter.toTranslationLog

@Composable
fun TranslateScreen(
    viewModel: BarkTalkViewModel,
    onNavigateToProfiles: () -> Unit,
    onNavigateToRecord: () -> Unit = {},
    onNavigateToSoundboard: () -> Unit = {},
    onOpenAudioResultView: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedPet by viewModel.selectedPet.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeakTranslations.collectAsStateWithLifecycle()
    val notifyUrgent by viewModel.notifyHighUrgency.collectAsStateWithLifecycle()

    val lastRecordedSample by viewModel.lastRecordedSample.collectAsStateWithLifecycle()
    val currentlyPlayingBarkPath by viewModel.currentlyPlayingBarkPath.collectAsStateWithLifecycle()
    val currentlyPlayingSoundId by viewModel.currentlyPlayingSoundId.collectAsStateWithLifecycle()
    val lastPlayedSound by viewModel.lastPlayedSound.collectAsStateWithLifecycle()
    val translationLogs by viewModel.translationLogs.collectAsStateWithLifecycle()
    val recordedBarks by viewModel.recordedBarks.collectAsStateWithLifecycle()
    val assignedDogTags by viewModel.assignedDogTags.collectAsStateWithLifecycle()
    val lastTranslatedLogId by viewModel.lastTranslatedLogId.collectAsStateWithLifecycle()
    val dailyBarkGoal by viewModel.dailyBarkGoal.collectAsStateWithLifecycle()

    val weeklyBuckets = remember(translationLogs, recordedBarks) {
        WeeklyBarkFrequencyCalculator.computeLast7DaysCombined(
            logs = translationLogs,
            recordings = recordedBarks
        )
    }

    val todayAnalyzedCount = remember(weeklyBuckets) {
        weeklyBuckets.lastOrNull()?.totalCount ?: 0
    }

    val latestSavedRoomLog = remember(lastTranslatedLogId, translationLogs) {
        if (lastTranslatedLogId != null) {
            translationLogs.find { it.id == lastTranslatedLogId }
        } else {
            translationLogs.firstOrNull()
        }
    }

    val latestBarkLog = remember(translationState, translationLogs, recordedBarks, selectedPet, latestSavedRoomLog) {
        val state = translationState
        if (state is TranslationState.Success) {
            TranslationLog(
                id = latestSavedRoomLog?.id ?: 0L,
                petId = selectedPet?.id ?: 1L,
                petName = selectedPet?.name ?: "Barnaby",
                petBreed = selectedPet?.breed ?: "Golden Retriever",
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
                isFavorite = latestSavedRoomLog?.isFavorite ?: false,
                dogTag = latestSavedRoomLog?.dogTag
            )
        } else {
            translationLogs.firstOrNull() ?: recordedBarks.firstOrNull()?.toTranslationLog()
        }
    }

    var shareDialogLog by remember { mutableStateOf<TranslationLog?>(null) }
    var showLatestTagDialog by remember { mutableStateOf(false) }
    var heroAvatarSecretTaps by remember { mutableStateOf(0) }

    // Permission launcher for notifications on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.sendTestNotification()
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideTablet = maxWidth >= 700.dp
        val horizontalPad = if (isWideTablet) 24.dp else 16.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp)
                .fillMaxSize()
                .testTag("translate_screen"),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // 1. Hero Card with Pet Info
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_pet_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val nextTaps = heroAvatarSecretTaps + 1
                                        if (nextTaps >= 5) {
                                            heroAvatarSecretTaps = 0
                                            viewModel.onSquirrelDefconTriggered(selectedPet?.name ?: "Barnaby")
                                        } else {
                                            heroAvatarSecretTaps = nextTaps
                                        }
                                    }
                                    .testTag("hero_pet_avatar_secret_trigger")
                            ) {
                                if (!selectedPet?.photoUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = selectedPet?.photoUri,
                                        contentDescription = "${selectedPet?.name}'s photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.clip(CircleShape)
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (heroAvatarSecretTaps >= 3) "🐿️" else (selectedPet?.avatarEmoji ?: "🐶"),
                                            fontSize = 28.sp
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = selectedPet?.name ?: "Barnaby",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${selectedPet?.breed ?: "Golden Retriever"} • ${selectedPet?.personality ?: "Gentle Goofball"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = onNavigateToProfiles,
                            modifier = Modifier.testTag("switch_pet_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Pets, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Switch", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // 2. Microphone & Audio Capture Visualizer (Isolated to prevent full-screen recomposition on audio ticks)
        item {
            LiveBarkCaptureDeck(
                viewModel = viewModel,
                onNavigateToRecord = onNavigateToRecord,
                onOpenAudioResultView = onOpenAudioResultView
            )
        }

        // 3. Quick Bark Simulator Chips (Test without real barking dog)
        item {
            Column {
                Text(
                    text = "Instant Bark Simulator (Try Different Vocalizations):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("simulator_chips_row")
                ) {
                    items(AudioProcessor.SAMPLE_SCENARIOS) { scenario ->
                        SuggestionChip(
                            onClick = {
                                viewModel.simulateBarkScenario(scenario)
                            },
                            label = {
                                Text(
                                    text = when (scenario.vocalizationType) {
                                        "Rapid Alarm Bark" -> "🚨 Doorbell Bark"
                                        "High Whine & Whimper" -> "🥺 Storm Whine"
                                        "Playful Yip & Chuff" -> "🎾 Play Yip"
                                        "Low Rumble Play Growl" -> "🦁 Tug Growl"
                                        "Midnight Melodic Howl" -> "🐺 Midnight Howl"
                                        else -> "🍖 Dinner Whimper"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("chip_${scenario.vocalizationType}")
                        )
                    }
                }
            }
        }

        // 4. Translation State (Translating / Success / Error)
        item {
            when (val state = translationState) {
                is TranslationState.TranslatingWithAi,
                is TranslationState.AnalyzingAudioFile -> {
                    val audioFileName = (state as? TranslationState.AnalyzingAudioFile)?.fileName
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("translating_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Column {
                                Text(
                                    text = if (audioFileName != null) {
                                        "Gemini Analyzing $audioFileName..."
                                    } else {
                                        "Gemini AI Interpreting Acoustics..."
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Analyzing pitch harmonics, vocal timbre & breed temperament...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                is TranslationState.Success -> {
                    val result = state.result
                    val analysis = state.analysis
                    val urgencyColor = when (result.urgencyLevel) {
                        "CRITICAL" -> MaterialTheme.colorScheme.error
                        "HIGH" -> MaterialTheme.colorScheme.tertiary
                        "MEDIUM" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("translation_result_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Top badge: Vocalization type + Urgency pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = analysis.vocalizationType,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = urgencyColor.copy(alpha = 0.2f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, urgencyColor)
                                    ) {
                                        Text(
                                            text = "🚨 Urgency: ${result.urgencyLevel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = urgencyColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    val isCurrentFav = translationLogs.firstOrNull()?.isFavorite == true
                                    IconButton(
                                        onClick = { viewModel.toggleLatestTranslationFavorite() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("favorite_latest_translation_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrentFav) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = if (isCurrentFav) "Remove from favorites" else "Mark translation as favorite",
                                            tint = if (isCurrentFav) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // The Big English Translation
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "🗣️ English Translation:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "\"${result.englishTranslation}\"",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Dog's Inner Monologue Thought
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text("💭", fontSize = 20.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Canine Inner Thought:",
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

                            // Emotion Pill & Confidence
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "❤️ Emotion: ${result.detectedEmotion}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "🎯 Confidence: ${result.confidencePercent}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            // Recommended Action Box
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "💡 Advice for Human:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = result.recommendedAction,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }

                            // Scientific Acoustic Reasoning Subtext
                            Text(
                                text = "🔬 Acoustic Analysis: ${result.canineSubtext} (${analysis.pitchHz}Hz • ${analysis.volumeDb}dB)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )

                            // Optional User-Assigned Dog Tag persisted in Room
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Optional Dog Tag:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                DogTagBadge(
                                    dogTag = latestSavedRoomLog?.dogTag,
                                    onClick = { showLatestTagDialog = true },
                                    testTagName = "latest_translation_dog_tag_badge"
                                )
                            }

                            // Replay recorded dog bark audio if captured via MediaRecorder
                            val recordedSample = lastRecordedSample
                            if (recordedSample != null && recordedSample.audioFile.exists()) {
                                val isPlayingBark = currentlyPlayingBarkPath == recordedSample.audioFile.absolutePath
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text("🎙️", fontSize = 18.sp)
                                                }
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(
                                                    text = "Captured Bark Audio (${String.format("%.1f", recordedSample.durationSeconds)}s)",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                Text(
                                                    text = "MediaRecorder AAC • ${recordedSample.peakDb} dB Peak",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                if (isPlayingBark) {
                                                    viewModel.stopPlayingRecordedBark()
                                                } else {
                                                    viewModel.playRecordedBark(recordedSample.audioFile.absolutePath)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isPlayingBark) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("play_recorded_bark_button")
                                        ) {
                                            Icon(
                                                if (isPlayingBark) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isPlayingBark) "Stop" else "Play Bark")
                                        }
                                    }
                                }
                            }

                            // Action Buttons: Speak (TTS), Quick Share Intent, & Format Share
                            val currentResultLog = TranslationLog(
                                petId = selectedPet?.id ?: 1,
                                petName = selectedPet?.name ?: "Barnaby",
                                petBreed = selectedPet?.breed ?: "Dog",
                                vocalizationType = analysis.vocalizationType,
                                dominantPitchHz = analysis.pitchHz,
                                intensityDb = analysis.volumeDb,
                                cadenceDescription = analysis.cadenceDescription,
                                englishTranslation = result.englishTranslation,
                                dogThought = result.dogThought,
                                detectedEmotion = result.detectedEmotion,
                                urgencyLevel = result.urgencyLevel,
                                confidencePercent = result.confidencePercent,
                                recommendedAction = result.recommendedAction,
                                canineSubtext = result.canineSubtext
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.speakTranslation(result.englishTranslation)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("speak_translation_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    )
                                ) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Speak")
                                }

                                Button(
                                    onClick = {
                                        SocialShareHelper.quickShareLatestTranslation(context, currentResultLog)
                                    },
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("quick_share_latest_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Quick Share")
                                }

                                OutlinedButton(
                                    onClick = {
                                        shareDialogLog = currentResultLog
                                    },
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("share_translation_button")
                                ) {
                                    Text("Formats")
                                }
                            }

                            FilledTonalButton(
                                onClick = onOpenAudioResultView,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("expand_audio_result_view_button")
                            ) {
                                Text("Open Full Audio Result View & File Analyzer")
                            }
                        }
                    }
                }

                is TranslationState.Error -> {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("translation_error_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Translation Notice",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.retryLastAudioAnalysis() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("retry_translation_button")
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resetTranslationState() },
                                    modifier = Modifier.testTag("dismiss_error_button")
                                ) {
                                    Text("Dismiss")
                                }
                            }
                        }
                    }
                }

                else -> {}
            }
        }

        // 4.2 & 4.3 Daily Bark Analysis Goal & Quick Share Latest Bark Translation (Side-by-side on tablets)
        if (isWideTablet && latestBarkLog != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tablet_goal_and_share_row"),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        DailyBarkGoalCard(
                            todayAnalyzedCount = todayAnalyzedCount,
                            dailyGoal = dailyBarkGoal,
                            onUpdateDailyGoal = { newGoal -> viewModel.setDailyBarkGoal(newGoal) }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        LatestBarkQuickShareCard(
                            latestLog = latestBarkLog,
                            onOpenFormatDialog = { log -> shareDialogLog = log },
                            onToggleFavorite = { log ->
                                if (log.id > 0L) {
                                    viewModel.toggleFavorite(log)
                                } else {
                                    viewModel.toggleLatestTranslationFavorite()
                                }
                            }
                        )
                    }
                }
            }
        } else {
            item {
                DailyBarkGoalCard(
                    todayAnalyzedCount = todayAnalyzedCount,
                    dailyGoal = dailyBarkGoal,
                    onUpdateDailyGoal = { newGoal -> viewModel.setDailyBarkGoal(newGoal) }
                )
            }

            if (latestBarkLog != null) {
                item {
                    LatestBarkQuickShareCard(
                        latestLog = latestBarkLog,
                        onOpenFormatDialog = { log -> shareDialogLog = log },
                        onToggleFavorite = { log ->
                            if (log.id > 0L) {
                                viewModel.toggleFavorite(log)
                            } else {
                                viewModel.toggleLatestTranslationFavorite()
                            }
                        }
                    )
                }
            }
        }

        // 4.4 7-Day Bark Translation Frequency Data Visualization (Recharts/D3-style Bar Chart)
        item {
            WeeklyBarkFrequencyChart(
                buckets = weeklyBuckets
            )
        }

        // 4.5 Grid-Based Canine Soundboard UI in the Main Compose Layout
        item {
            DogSoundboardGridCard(
                items = CanineSoundboardPlayer.SOUNDBOARD_ITEMS,
                currentlyPlayingId = currentlyPlayingSoundId,
                lastPlayedSound = lastPlayedSound,
                onPlaySound = { item -> viewModel.playSoundboard(item) },
                onStopSound = { viewModel.stopSoundboard() },
                onOpenFullSoundboard = onNavigateToSoundboard
            )
        }

        // 5. App Controls & Notification Settings Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Translation & Alert Preferences",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Speak Translations", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Reads translated canine speech aloud in English", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = autoSpeak,
                            onCheckedChange = { viewModel.toggleAutoSpeak() },
                            modifier = Modifier.testTag("auto_speak_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Push Alerts for Urgent Barks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Sends notification when high urgency vocalization detected", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = notifyUrgent,
                            onCheckedChange = { viewModel.toggleNotifyHighUrgency() },
                            modifier = Modifier.testTag("urgent_alerts_switch")
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.sendTestNotification()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_notification_button")
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send Test Urgent Alert Notification")
                    }
                }
            }
        }

        // 6. Home Screen Widget Info Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("widget_info_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Home Screen Dog Mood Widget",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    Text(
                        text = "Add the BarkTalk widget to your Android home screen to see ${selectedPet?.name ?: "your dog"}'s real-time mood indicator and recent translation snippet at a glance! Touch and hold your home screen > Widgets > BarkTalk.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                        OutlinedButton(
                            onClick = {
                                com.example.widget.BarkTalkWidgetProvider.updateAllWidgets(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_widget_button")
                        ) {
                            Text("🔄 Force Sync Home Screen Widget")
                        }
                    }
                }
            }
        }
    }

    if (showLatestTagDialog) {
        val currentPreview = latestBarkLog?.englishTranslation
            ?: (translationState as? TranslationState.Success)?.result?.englishTranslation
            ?: ""
        DogTagEditorDialog(
            initialTag = latestSavedRoomLog?.dogTag,
            translatedTextPreview = currentPreview,
            suggestedTags = assignedDogTags,
            onSaveTag = { updatedTag ->
                viewModel.updateLatestTranslationDogTag(updatedTag)
                showLatestTagDialog = false
            },
            onDismiss = { showLatestTagDialog = false }
        )
    }

    shareDialogLog?.let { logToShare ->
        ShareTranslationDialog(
            log = logToShare,
            onDismissRequest = { shareDialogLog = null }
        )
    }
}

@Composable
private fun LiveBarkCaptureDeck(
    viewModel: BarkTalkViewModel,
    onNavigateToRecord: () -> Unit,
    onOpenAudioResultView: () -> Unit
) {
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isMediaRecording by viewModel.isMediaRecording.collectAsStateWithLifecycle()
    var captureMode by remember { mutableStateOf("MediaRecorder") } // "MediaRecorder" or "ContinuousRadar"

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startListening()
        }
    }

    val mediaRecorderPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startMediaRecording()
        }
    }

    val isActivelyCapturing = isMediaRecording || isListening

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_visualizer_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mode Selector Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (captureMode == "MediaRecorder") MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .clickable {
                                    if (isListening) viewModel.stopListening()
                                    captureMode = "MediaRecorder"
                                }
                                .testTag("mode_media_recorder")
                        ) {
                            Text(
                                text = "🎙️ MediaRecorder Sample",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (captureMode == "MediaRecorder") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (captureMode == "ContinuousRadar") MaterialTheme.colorScheme.secondary else Color.Transparent,
                            modifier = Modifier
                                .clickable {
                                    if (isMediaRecording) viewModel.stopMediaRecording()
                                    captureMode = "ContinuousRadar"
                                }
                                .testTag("mode_continuous_radar")
                        ) {
                            Text(
                                text = "📡 Ambient Radar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (captureMode == "ContinuousRadar") MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (captureMode == "MediaRecorder") {
                        if (isMediaRecording) "🔴 Recording Dog Bark..." else "Capture Dog Bark"
                    } else {
                        if (isListening) "Listening for Barks..." else "Real-Time Dog Audio Radar"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActivelyCapturing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onOpenAudioResultView,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("open_audio_result_view_button")
                    ) {
                        Text("Result View", style = MaterialTheme.typography.labelSmall)
                    }
                    FilledTonalButton(
                        onClick = onNavigateToRecord,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("open_acoustic_studio_button")
                    ) {
                        Text("Studio 🎙️", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Draw-phase deferred waveform canvas (no parent recomposition during ticks)
            LiveWaveformCanvas(
                viewModel = viewModel,
                captureMode = captureMode,
                isActivelyCapturing = isActivelyCapturing
            )

            Spacer(Modifier.height(12.dp))

            // Live Acoustic Metrics Badges (isolated scope for numeric ticks)
            LiveAcousticMetricsRow(
                viewModel = viewModel,
                captureMode = captureMode,
                isMediaRecording = isMediaRecording,
                isListening = isListening
            )

            Spacer(Modifier.height(18.dp))

            // Pulsing Microphone Button
            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
            val pulseScale by infiniteTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = if (isActivelyCapturing) 1.15f else 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(800, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "mic_scale"
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(92.dp)
                    .scale(pulseScale)
            ) {
                if (isActivelyCapturing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (isActivelyCapturing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (captureMode == "MediaRecorder") {
                                if (isMediaRecording) {
                                    viewModel.stopMediaRecording()
                                } else {
                                    mediaRecorderPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            } else {
                                if (isListening) {
                                    viewModel.stopListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag(if (captureMode == "MediaRecorder") "media_recorder_mic_button" else "record_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isActivelyCapturing) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isActivelyCapturing) "Stop Recording" else "Record Bark",
                            tint = if (isActivelyCapturing) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = if (captureMode == "MediaRecorder") {
                    if (isMediaRecording) "Tap to stop & translate dog bark audio sample" else "Tap to record dog bark sample with MediaRecorder"
                } else {
                    if (isListening) "Tap to pause ambient audio capture" else "Tap microphone for continuous ambient listening"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LiveWaveformCanvas(
    viewModel: BarkTalkViewModel,
    captureMode: String,
    isActivelyCapturing: Boolean
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val waveformState = if (captureMode == "MediaRecorder") {
        viewModel.mediaRecorderWaveform.collectAsStateWithLifecycle()
    } else {
        viewModel.liveWaveform.collectAsStateWithLifecycle()
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(8.dp)
            .testTag("waveform_canvas")
    ) {
        val activeWaveform = waveformState.value
        val barCount = activeWaveform.size
        if (barCount <= 1) return@Canvas
        val barWidth = (size.width / (barCount * 1.5f))
        val spacing = (size.width - (barCount * barWidth)) / (barCount - 1)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val amp = activeWaveform[i]
            val magnitude = if (isActivelyCapturing) {
                (amp * (size.height / 2.2f)).coerceAtLeast(4f)
            } else {
                6f
            }
            val x = i * (barWidth + spacing)
            drawRoundRect(
                color = if (isActivelyCapturing && amp > 0.35f) primaryColor else secondaryColor.copy(alpha = 0.7f),
                topLeft = Offset(x, centerY - magnitude),
                size = Size(barWidth, magnitude * 2f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}

@Composable
private fun LiveAcousticMetricsRow(
    viewModel: BarkTalkViewModel,
    captureMode: String,
    isMediaRecording: Boolean,
    isListening: Boolean
) {
    val mediaDuration by viewModel.mediaRecordingDurationSeconds.collectAsStateWithLifecycle()
    val mediaDb by viewModel.mediaRecorderVolumeDb.collectAsStateWithLifecycle()
    val livePitch by viewModel.livePitchHz.collectAsStateWithLifecycle()
    val liveDb by viewModel.liveVolumeDb.collectAsStateWithLifecycle()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (captureMode == "MediaRecorder") {
                        if (isMediaRecording) String.format("⏱️ %.1f s", mediaDuration) else "⏱️ 0.0 s (Timer)"
                    } else {
                        if (isListening && livePitch > 0) "$livePitch Hz (Pitch)" else "-- Hz (Pitch)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🔊",
                    fontSize = 14.sp
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (captureMode == "MediaRecorder") {
                        if (isMediaRecording) "${mediaDb.toInt()} dB (Peak)" else "-- dB (Peak)"
                    } else {
                        if (isListening) "${liveDb.toInt()} dB (Level)" else "-- dB (Level)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

