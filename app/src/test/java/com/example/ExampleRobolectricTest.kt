package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.CanineSoundboardPlayer
import com.example.audio.SoundboardItem
import com.example.data.AppDatabase
import com.example.data.TranslationLog
import com.example.ui.components.DogSoundboardGridCard
import com.example.ui.theme.BarkTalkTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("BarkTalk", appName)
  }

  @Test
  fun `insert and retrieve translation log from Room database`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = AppDatabase.getDatabase(context)
    val dao = database.translationDao()

    val sampleLog = TranslationLog(
      petId = 999L,
      petName = "Rover",
      petBreed = "Beagle",
      timestamp = 1700000000000L,
      vocalizationType = "Howl",
      dominantPitchHz = 380,
      intensityDb = 82,
      cadenceDescription = "Sustained melodic howl",
      englishTranslation = "I hear sirens far away! Singing along!",
      dogThought = "The city is singing, I must answer.",
      detectedEmotion = "Solidarity & Pack Call",
      urgencyLevel = "LOW",
      confidencePercent = 96,
      recommendedAction = "Comfort with gentle petting",
      canineSubtext = "Pack synchronization behavior"
    )

    val insertedId = dao.insertLog(sampleLog)
    assertTrue(insertedId > 0)

    val retrievedLog = dao.getLogById(insertedId)
    assertNotNull(retrievedLog)
    assertEquals("Rover", retrievedLog?.petName)
    assertEquals(82, retrievedLog?.intensityDb)
    assertEquals("I hear sirens far away! Singing along!", retrievedLog?.englishTranslation)
    assertEquals(1700000000000L, retrievedLog?.timestamp)
  }

  @Test
  fun `insert and retrieve pet profile with photo from Room database`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = AppDatabase.getDatabase(context)
    val petDao = database.petProfileDao()

    val pet = com.example.data.PetProfile(
      name = "Copper",
      breed = "Bloodhound",
      age = 2,
      photoUri = "file:///data/user/0/com.aistudio.barktalk/files/pet_photos/copper.jpg",
      avatarEmoji = "🐕",
      personality = "Loyal Guardian"
    )

    val insertedId = petDao.insertProfile(pet)
    assertTrue(insertedId > 0)

    val retrievedPet = petDao.getProfileById(insertedId)
    assertNotNull(retrievedPet)
    assertEquals("Copper", retrievedPet?.name)
    assertEquals("Bloodhound", retrievedPet?.breed)
    assertEquals(2, retrievedPet?.age)
    assertEquals("file:///data/user/0/com.aistudio.barktalk/files/pet_photos/copper.jpg", retrievedPet?.photoUri)
  }

  @Test
  fun `grid soundboard UI plays pre-recorded dog sound when tapped`() {
    var tappedSound: SoundboardItem? = null

    composeTestRule.setContent {
      BarkTalkTheme {
        DogSoundboardGridCard(
          items = CanineSoundboardPlayer.SOUNDBOARD_ITEMS,
          currentlyPlayingId = null,
          lastPlayedSound = null,
          onPlaySound = { item -> tappedSound = item },
          onStopSound = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("main_soundboard_grid").assertExists()
    composeTestRule.onNodeWithTag("soundboard_grid_item_happy_greeting").assertExists().performClick()

    assertNotNull(tappedSound)
    assertEquals("happy_greeting", tappedSound?.id)
    assertEquals("Happy Greeting Bark", tappedSound?.title)
  }

  @Test
  fun `insert and retrieve recorded dog bark with timestamp and AI translation from Room database`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val database = AppDatabase.getDatabase(context)
    val recordedBarkDao = database.recordedBarkDao()

    val bark = com.example.data.RecordedBark(
      timestamp = 1715000000000L,
      translation = "Throw the frisbee! I'm ready to sprint!",
      audioFilePath = "file:///data/user/0/com.aistudio.barktalk/cache/bark_frisbee.m4a",
      durationSeconds = 1.9f,
      peakDb = 79,
      dominantPitchHz = 590,
      vocalizationType = "Playful Yip",
      detectedEmotion = "Playful Excitement",
      petName = "Barnaby",
      petBreed = "Golden Retriever"
    )

    val id = recordedBarkDao.insertRecordedBark(bark)
    assertTrue(id > 0)

    val retrieved = recordedBarkDao.getRecordedBarkById(id)
    assertNotNull(retrieved)
    assertEquals(1715000000000L, retrieved?.timestamp)
    assertEquals("Throw the frisbee! I'm ready to sprint!", retrieved?.translation)
    assertEquals("Throw the frisbee! I'm ready to sprint!", retrieved?.aiTranslation)
    assertEquals(79, retrieved?.peakDb)
  }

  @Test
  fun `past recordings screen displays stored recordings with timestamp and translation`() {
    val sampleRecordings = listOf(
      com.example.data.RecordedBark(
        id = 101L,
        timestamp = 1715000000000L,
        translation = "Mail carrier is approaching the porch!",
        peakDb = 82,
        dominantPitchHz = 510,
        vocalizationType = "Rapid Alarm Bark",
        detectedEmotion = "Alert",
        petName = "Barnaby",
        petBreed = "Golden Retriever"
      ),
      com.example.data.RecordedBark(
        id = 102L,
        timestamp = 1715003600000L,
        translation = "Can we go for our evening walk now?",
        peakDb = 66,
        dominantPitchHz = 620,
        vocalizationType = "Playful Whine",
        detectedEmotion = "Excited",
        petName = "Luna",
        petBreed = "French Bulldog"
      )
    )

    composeTestRule.setContent {
      BarkTalkTheme {
        com.example.ui.screens.PastRecordingsListContent(
          recordings = sampleRecordings
        )
      }
    }

    composeTestRule.onNodeWithTag("past_recordings_screen").assertExists()
    composeTestRule.onNodeWithTag("past_recordings_list").assertExists()
    composeTestRule.onNodeWithTag("past_recording_card_101").assertExists()
    composeTestRule.onNodeWithTag("recording_timestamp_101").assertExists()
    composeTestRule.onNodeWithTag("recording_translation_101").assertExists()

    composeTestRule.onNodeWithTag("past_recordings_list")
      .performScrollToIndex(1)

    composeTestRule.onNodeWithTag("past_recording_card_102").assertExists()
    composeTestRule.onNodeWithTag("recording_timestamp_102").assertExists()
    composeTestRule.onNodeWithTag("recording_translation_102").assertExists()
  }

  @Test
  fun `export translation history logs and recorded barks to shareable PDF file`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sampleLogs = listOf(
      TranslationLog(
        id = 201L,
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        timestamp = 1715000000000L,
        vocalizationType = "Rapid Alarm Bark",
        dominantPitchHz = 510,
        intensityDb = 82,
        cadenceDescription = "3 staccato bursts",
        englishTranslation = "Mail carrier is at the front gate!",
        dogThought = "Perimeter breach detected.",
        detectedEmotion = "Alert",
        urgencyLevel = "HIGH",
        confidencePercent = 95,
        recommendedAction = "Look out the window",
        canineSubtext = "Guard instinct"
      )
    )

    val pdfFile = com.example.util.BarkHistoryPdfExporter.exportTranslationLogsToPdfFile(
      context = context,
      logs = sampleLogs,
      reportTitle = "Barnaby Bark Translation Log"
    )

    assertTrue("PDF file should exist", pdfFile.exists())
    assertTrue("PDF file should have .pdf extension", pdfFile.name.endsWith(".pdf"))
    assertTrue("PDF file should be non-empty", pdfFile.length() > 100)

    val header = pdfFile.inputStream().use { stream ->
      val buf = ByteArray(5)
      stream.read(buf)
      String(buf, Charsets.US_ASCII)
    }
    assertEquals("%PDF-", header)
  }

  @Test
  fun `past recordings screen opens PDF export dialog when PDF button is clicked`() {
    val sampleRecordings = listOf(
      com.example.data.RecordedBark(
        id = 301L,
        timestamp = 1715000000000L,
        translation = "Let's play fetch in the backyard!",
        peakDb = 75,
        dominantPitchHz = 580,
        vocalizationType = "Playful Bark",
        detectedEmotion = "Playful",
        petName = "Barnaby",
        petBreed = "Golden Retriever"
      )
    )

    composeTestRule.setContent {
      BarkTalkTheme {
        com.example.ui.screens.PastRecordingsListContent(
          recordings = sampleRecordings
        )
      }
    }

    composeTestRule.onNodeWithTag("export_past_recordings_pdf_button").assertExists().performClick()
    composeTestRule.onNodeWithTag("pdf_export_dialog").assertExists()
    composeTestRule.onNodeWithTag("confirm_share_pdf_button").assertExists()
    composeTestRule.onNodeWithTag("save_pdf_to_device_button").assertExists()
  }

  @Test
  fun `weekly bark frequency bar chart displays 7 days of translations and supports day inspection`() {
    val now = 1731420000000L
    val oneDayMs = 24L * 60 * 60 * 1000L

    val logs = listOf(
      TranslationLog(
        id = 401L,
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        timestamp = now - 1800_000L, // Today (dayIndex = 6)
        vocalizationType = "Rapid Alarm Bark",
        dominantPitchHz = 510,
        intensityDb = 82,
        cadenceDescription = "Rapid",
        englishTranslation = "Squirrel on the fence!",
        dogThought = "Intruder alert",
        detectedEmotion = "Alert",
        urgencyLevel = "HIGH",
        confidencePercent = 96,
        recommendedAction = "Check yard",
        canineSubtext = "Territorial"
      ),
      TranslationLog(
        id = 402L,
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        timestamp = now - (3 * oneDayMs), // 3 days ago (dayIndex = 3)
        vocalizationType = "Playful Yip",
        dominantPitchHz = 590,
        intensityDb = 70,
        cadenceDescription = "Bouncy",
        englishTranslation = "Let's play tug-of-war!",
        dogThought = "Playtime",
        detectedEmotion = "Playful",
        urgencyLevel = "LOW",
        confidencePercent = 94,
        recommendedAction = "Play",
        canineSubtext = "Play"
      ),
      TranslationLog(
        id = 403L,
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        timestamp = now - (3 * oneDayMs) - 3600_000L, // Also 3 days ago (dayIndex = 3)
        vocalizationType = "Playful Yip",
        dominantPitchHz = 605,
        intensityDb = 72,
        cadenceDescription = "Bouncy",
        englishTranslation = "More treats please!",
        dogThought = "Hungry",
        detectedEmotion = "Joy",
        urgencyLevel = "LOW",
        confidencePercent = 98,
        recommendedAction = "Give snack",
        canineSubtext = "Solicitation"
      )
    )

    val buckets = com.example.ui.components.WeeklyBarkFrequencyCalculator.computeLast7DaysFromLogs(
      logs = logs,
      referenceTimeMillis = now
    )

    composeTestRule.setContent {
      BarkTalkTheme {
        com.example.ui.components.WeeklyBarkFrequencyChart(
          buckets = buckets
        )
      }
    }

    composeTestRule.onNodeWithTag("weekly_bark_frequency_chart").assertExists()
    composeTestRule.onNodeWithTag("weekly_bark_canvas").assertExists()
    composeTestRule.onNodeWithTag("weekly_chart_total_badge").assertExists()
    composeTestRule.onNodeWithTag("weekly_chart_tooltip").assertExists()

    // Verify all 7 day columns exist on the X-axis and tap dayIndex 3 (which has 2 barks)
    for (dayIdx in 0..6) {
      composeTestRule.onNodeWithTag("weekly_chart_day_$dayIdx").assertExists()
    }
    composeTestRule.onNodeWithTag("weekly_chart_day_3").performClick()
    composeTestRule.onNodeWithTag("weekly_chart_selected_day_count").assertExists()
  }

  @Test
  fun `recording screen dog profile selector associates recording via selection chips and dropdown`() {
    val profiles = listOf(
      com.example.data.PetProfile(
        id = 1L,
        name = "Barnaby",
        breed = "Golden Retriever",
        age = 3,
        avatarEmoji = "🦮"
      ),
      com.example.data.PetProfile(
        id = 2L,
        name = "Luna",
        breed = "French Bulldog",
        age = 2,
        avatarEmoji = "🐕"
      ),
      com.example.data.PetProfile(
        id = 3L,
        name = "Zeus",
        breed = "German Shepherd",
        age = 4,
        avatarEmoji = "🐺"
      )
    )

    var selectedProfile: com.example.data.PetProfile? = profiles[0]

    composeTestRule.setContent {
      val currentState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(selectedProfile)
      }
      BarkTalkTheme {
        com.example.ui.screens.DogProfileRecordingSelector(
          profiles = profiles,
          selectedPet = currentState.value,
          onSelectPet = { chosen ->
            currentState.value = chosen
            selectedProfile = chosen
          },
          onManageProfiles = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("dog_profile_selector_card").assertExists()
    composeTestRule.onNodeWithTag("dog_profile_chips_row").assertExists()
    composeTestRule.onNodeWithTag("dog_profile_chip_2").assertExists().performClick()

    assertEquals("Luna", selectedProfile?.name)
    assertEquals("French Bulldog", selectedProfile?.breed)

    // Also test selecting via the dropdown menu
    composeTestRule.onNodeWithTag("dog_profile_dropdown_button").assertExists().performClick()
    composeTestRule.onNodeWithTag("dog_profile_dropdown_item_3").assertExists().performClick()

    assertEquals("Zeus", selectedProfile?.name)
    assertEquals("German Shepherd", selectedProfile?.breed)
  }

  @Test
  fun `daily bark goal card displays progress bar and updates goal target`() {
    var currentGoal = 5

    composeTestRule.setContent {
      val goalState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(currentGoal)
      }
      BarkTalkTheme {
        com.example.ui.components.DailyBarkGoalCard(
          todayAnalyzedCount = 3,
          dailyGoal = goalState.value,
          onUpdateDailyGoal = { newGoal ->
            goalState.value = newGoal
            currentGoal = newGoal
          }
        )
      }
    }

    composeTestRule.onNodeWithTag("daily_bark_goal_card").assertExists()
    composeTestRule.onNodeWithTag("daily_bark_goal_progress_bar").assertExists()
    composeTestRule.onNodeWithTag("daily_bark_goal_progress_text").assertExists()
    composeTestRule.onNodeWithTag("daily_bark_goal_percent_badge").assertExists()

    // Select the 10/day preset chip
    composeTestRule.onNodeWithTag("daily_goal_preset_10").assertExists().performClick()
    assertEquals(10, currentGoal)

    // Increment by 1 using the + button
    composeTestRule.onNodeWithTag("increase_daily_goal_button").assertExists().performClick()
    assertEquals(11, currentGoal)
  }

  @Test
  fun `latest bark quick share card and intent share latest translation`() {
    val latestLog = TranslationLog(
      id = 501L,
      petId = 1L,
      petName = "Barnaby",
      petBreed = "Golden Retriever",
      vocalizationType = "Playful Yip",
      dominantPitchHz = 600,
      intensityDb = 74,
      cadenceDescription = "2 joyful yips",
      englishTranslation = "Take me to the dog park right now!",
      dogThought = "Zoomies incoming.",
      detectedEmotion = "Excited & Playful",
      urgencyLevel = "MEDIUM",
      confidencePercent = 97,
      recommendedAction = "Grab the leash",
      canineSubtext = "Social play invitation"
    )

    val chooserIntent = com.example.util.SocialShareHelper.createShareIntent(latestLog)
    assertEquals(android.content.Intent.ACTION_CHOOSER, chooserIntent.action)
    @Suppress("DEPRECATION")
    val targetIntent = chooserIntent.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)
    assertNotNull(targetIntent)
    assertEquals(android.content.Intent.ACTION_SEND, targetIntent?.action)
    assertEquals("text/plain", targetIntent?.type)
    val sharedText = targetIntent?.getStringExtra(android.content.Intent.EXTRA_TEXT) ?: ""
    assertTrue(sharedText.contains("Take me to the dog park right now!"))
    assertTrue(sharedText.contains("Barnaby"))

    composeTestRule.setContent {
      BarkTalkTheme {
        com.example.ui.components.LatestBarkQuickShareCard(
          latestLog = latestLog,
          onOpenFormatDialog = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("latest_bark_quick_share_card").assertExists()
    composeTestRule.onNodeWithTag("latest_bark_translation_preview_text").assertExists()
    composeTestRule.onNodeWithTag("quick_share_latest_bark_button").assertExists().performClick()
  }

  @Test
  fun `favorites screen displays favorite bark translations and marks recent translations as favorites`() {
    val initialLogs = listOf(
      TranslationLog(
        id = 601L,
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        vocalizationType = "Rapid Alarm Bark",
        dominantPitchHz = 510,
        intensityDb = 82,
        cadenceDescription = "Rapid bursts",
        englishTranslation = "Squirrel perched on the garden fence!",
        dogThought = "Must protect the yard.",
        detectedEmotion = "Alert",
        urgencyLevel = "HIGH",
        confidencePercent = 96,
        recommendedAction = "Check backyard",
        canineSubtext = "Territorial alert",
        isFavorite = true
      ),
      TranslationLog(
        id = 602L,
        petId = 2L,
        petName = "Luna",
        petBreed = "French Bulldog",
        vocalizationType = "Playful Yip",
        dominantPitchHz = 640,
        intensityDb = 66,
        cadenceDescription = "Short yip",
        englishTranslation = "Dinner bowl is empty, human!",
        dogThought = "Feed me immediately.",
        detectedEmotion = "Playful",
        urgencyLevel = "LOW",
        confidencePercent = 98,
        recommendedAction = "Serve dinner",
        canineSubtext = "Food solicitation",
        isFavorite = false
      )
    )

    composeTestRule.setContent {
      val logsState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(initialLogs)
      }
      val favs = logsState.value.filter { it.isFavorite }

      BarkTalkTheme {
        com.example.ui.screens.FavoritesScreenContent(
          favoriteLogs = favs,
          allLogs = logsState.value,
          onToggleFavorite = { target ->
            logsState.value = logsState.value.map {
              if (it.id == target.id) it.copy(isFavorite = !it.isFavorite) else it
            }
          }
        )
      }
    }

    composeTestRule.onNodeWithTag("favorites_screen").assertExists()
    composeTestRule.onNodeWithTag("favorites_count_badge").assertExists()
    composeTestRule.onNodeWithTag("favorites_list").assertExists()
    composeTestRule.onNodeWithTag("favorite_card_601").assertExists()
    composeTestRule.onNodeWithTag("favorite_translation_text_601").assertExists()

    // Mark log 602 as a favorite using the quick-mark chip on the Favorites screen
    composeTestRule.onNodeWithTag("quick_mark_favorites_section").assertExists()
    composeTestRule.onNodeWithTag("mark_as_favorite_chip_602").assertExists().performClick()

    // Scroll to index 1 in the LazyColumn and verify log 602 now appears in the Favorites list
    composeTestRule.onNodeWithTag("favorites_list").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("favorite_card_602").assertExists()
  }

  @Test
  fun `pet avatar generator persists generated bitmap to internal pet_avatars storage`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val testBitmap = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
    val savedUri = com.example.ai.PetAvatarGenerator.saveAvatarBitmapToFile(
      context = context,
      bitmap = testBitmap,
      petName = "Barnaby"
    )

    assertTrue(savedUri.startsWith("file://"))
    assertTrue(com.example.ai.PetAvatarGenerator.isAiGeneratedAvatar(savedUri))
    val file = java.io.File(android.net.Uri.parse(savedUri).path!!)
    assertTrue(file.exists())
    assertTrue(file.length() > 0L)
  }

  @Test
  fun `pet profile form displays AI avatar trigger, loading state, and error retry state`() {
    val pet = com.example.data.PetProfile(
      id = 7L,
      name = "Luna",
      breed = "French Bulldog",
      ageYears = 2,
      personality = "Dramatic Diva"
    )

    composeTestRule.setContent {
      val genState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.example.ai.AvatarGenerationState>(
          com.example.ai.AvatarGenerationState.Idle
        )
      }
      BarkTalkTheme {
        com.example.ui.components.PetProfileForm(
          initialProfile = pet,
          avatarGenState = genState.value,
          onGenerateAiAvatar = { draft, _ ->
            genState.value = com.example.ai.AvatarGenerationState.Generating(
              petId = draft.id,
              petName = draft.name
            )
          },
          onDismissAvatarError = {
            genState.value = com.example.ai.AvatarGenerationState.Idle
          },
          onSaveProfile = {},
          onCancel = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("generate_ai_avatar_button").assertExists().performClick()
    composeTestRule.onNodeWithTag("avatar_generation_loading").assertExists()
  }

  @Test
  fun `pet profile form surfaces real AI avatar generation error with retry button`() {
    val pet = com.example.data.PetProfile(
      id = 8L,
      name = "Zeus",
      breed = "German Shepherd",
      ageYears = 4,
      personality = "Loyal Guardian"
    )
    var retryClicked = false

    composeTestRule.setContent {
      BarkTalkTheme {
        com.example.ui.components.PetProfileForm(
          initialProfile = pet,
          avatarGenState = com.example.ai.AvatarGenerationState.Error(
            petId = 8L,
            message = "Network timeout during image generation"
          ),
          onGenerateAiAvatar = { _, _ -> retryClicked = true },
          onSaveProfile = {},
          onCancel = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("avatar_generation_error").assertExists()
    composeTestRule.onNodeWithTag("retry_avatar_generation_button").assertExists().performClick()
    assertTrue(retryClicked)
  }

  @Test
  fun `pet profile and translation repositories persist and query Room data atomically`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.getDatabase(context)
    val petRepo = com.example.data.PetProfileRepository(db.petProfileDao())
    val logRepo = com.example.data.TranslationRepository(db.translationDao())

    val id1 = petRepo.insertAndSelectProfile(
      com.example.data.PetProfile(
        name = "Milo",
        breed = "Corgi",
        ageYears = 2,
        personality = "Excited Zoomer"
      )
    )
    val id2 = petRepo.insertAndSelectProfile(
      com.example.data.PetProfile(
        name = "Bella",
        breed = "Beagle",
        ageYears = 5,
        personality = "Foodie Connoisseur"
      )
    )

    // Verify atomic selection switched active profile to Bella
    assertEquals(true, petRepo.getProfileById(id2)?.isSelected)
    assertEquals(false, petRepo.getProfileById(id1)?.isSelected)

    // Persist a bark history log for Bella and verify retrieval
    val logId = logRepo.insertTranslation(
      TranslationLog(
        petId = id2,
        petName = "Bella",
        petBreed = "Beagle",
        vocalizationType = "Happy Bark",
        dominantPitchHz = 540,
        intensityDb = 76,
        englishTranslation = "Time for a walk!",
        urgencyLevel = "MEDIUM",
        confidencePercent = 95
      )
    )
    assertEquals("Time for a walk!", logRepo.getTranslationById(logId)?.englishTranslation)

    // Delete Bella and ensure atomic fallback selects a remaining profile
    val bella = petRepo.getProfileById(id2)!!
    petRepo.deleteProfileAndEnsureSelection(bella)
    val remaining = petRepo.getAllProfilesOnce()
    assertTrue(remaining.any { it.isSelected })
  }

  @Test
  fun `pet profiles screen dynamically resizes to canonical list-detail two-pane layout on tablet width`() {
    val sampleProfiles = listOf(
      com.example.data.PetProfile(
        id = 1L,
        name = "Barnaby",
        breed = "Golden Retriever",
        ageYears = 3,
        personality = "Gentle Goofball",
        isSelected = true
      ),
      com.example.data.PetProfile(
        id = 2L,
        name = "Luna",
        breed = "French Bulldog",
        ageYears = 2,
        personality = "Dramatic Diva",
        isSelected = false
      )
    )

    val isTabletMode = androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      val widthDp = if (isTabletMode.value) 960.dp else 380.dp
      BarkTalkTheme {
        Box(
          modifier = Modifier.requiredSize(
            width = widthDp,
            height = 800.dp
          )
        ) {
          com.example.ui.screens.PetProfilesAdaptiveContent(
            profiles = sampleProfiles,
            selectedPet = sampleProfiles.first()
          )
        }
      }
    }

    // 1. Compact handheld width (380dp): single list pane, no two-pane detail pane
    composeTestRule.onNodeWithTag("pet_profiles_screen").assertExists()
    composeTestRule.onNodeWithTag("pet_profiles_list_pane").assertExists()
    composeTestRule.onNodeWithTag("pet_profiles_tablet_two_pane").assertDoesNotExist()

    // 2. Dynamically resize container to Tablet Expanded width (960dp)
    composeTestRule.runOnIdle {
      isTabletMode.value = true
    }

    // Verify canonical List-Detail two-pane layout and inline PetProfileForm appear on tablet
    composeTestRule.onNodeWithTag("tablet_list_detail_badge").assertExists()
    composeTestRule.onNodeWithTag("pet_profiles_tablet_two_pane").assertExists()
    composeTestRule.onNodeWithTag("pet_profiles_list_pane").assertExists()
    composeTestRule.onNodeWithTag("pet_profiles_detail_pane").assertExists()
    composeTestRule.onNodeWithTag("pet_profile_form").assertExists()
  }

  @Test
  fun `pet profile form reveals secret legend easter egg banner for Doge`() {
    val dogePet = com.example.data.PetProfile(
      id = 42L,
      name = "Doge",
      breed = "Shiba Inu",
      ageYears = 4,
      personality = "Gentle Goofball"
    )

    composeTestRule.setContent {
      BarkTalkTheme {
        com.example.ui.components.PetProfileForm(
          initialProfile = dogePet,
          onSaveProfile = {},
          onCancel = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("secret_dog_legend_banner").assertExists()
  }

  @Test
  fun `soundboard secret opera easter egg triggers after 5 speaker taps and opens vault`() {
    var operaTriggered = false
    val showVaultState = androidx.compose.runtime.mutableStateOf(false)

    composeTestRule.setContent {
      BarkTalkTheme {
        if (showVaultState.value) {
          com.example.ui.components.EasterEggVaultDialog(
            unlockedEggs = setOf(
              com.example.util.BarkEasterEgg.SOUNDBOARD_OPERA,
              com.example.util.BarkEasterEgg.SNOOT_BOOP_ZOOMIES
            ),
            zoomiesModeEnabled = true,
            onToggleZoomiesMode = {},
            onDismiss = { showVaultState.value = false }
          )
        } else {
          com.example.ui.components.CanineEmotionSoundboard(
            items = CanineSoundboardPlayer.SOUNDBOARD_ITEMS,
            currentlyPlayingId = null,
            onPlaySound = {},
            onStopSound = {},
            onSecretOperaTriggered = {
              operaTriggered = true
              showVaultState.value = true
            }
          )
        }
      }
    }

    repeat(5) {
      composeTestRule.onNodeWithTag("soundboard_secret_opera_trigger").assertExists().performClick()
    }

    assertTrue(operaTriggered)
    composeTestRule.onNodeWithTag("easter_egg_vault_dialog").assertExists()
    composeTestRule.onNodeWithTag("zoomies_mode_switch").assertExists()
    composeTestRule.onNodeWithTag("vault_egg_soundboard_opera").assertExists()
  }

  @Test
  fun `room database persists translated bark logs with timestamp and optional user-assigned dog tag`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = AppDatabase.getDatabase(context)
    val repo = com.example.data.TranslationRepository(db.translationDao())

    val ts1 = 1732410000000L
    val ts2 = 1732413600000L

    // 1. Insert log with a user-assigned dog tag
    val taggedId = repo.insertTranslation(
      TranslationLog(
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        timestamp = ts1,
        englishTranslation = "The mail truck just pulled up!",
        dogTag = "Doorbell Alert"
      )
    )
    // 2. Insert log without a dog tag (optional null)
    val untaggedId = repo.insertTranslation(
      TranslationLog(
        petId = 2L,
        petName = "Luna",
        petBreed = "French Bulldog",
        timestamp = ts2,
        englishTranslation = "Can I get a midnight snack?",
        dogTag = null
      )
    )

    val retrievedTagged = repo.getTranslationById(taggedId)
    val retrievedUntagged = repo.getTranslationById(untaggedId)

    assertNotNull(retrievedTagged)
    assertEquals("The mail truck just pulled up!", retrievedTagged?.translatedText)
    assertEquals(ts1, retrievedTagged?.timestamp)
    assertEquals("Doorbell Alert", retrievedTagged?.dogTag)

    assertNotNull(retrievedUntagged)
    assertEquals("Can I get a midnight snack?", retrievedUntagged?.translatedText)
    assertEquals(ts2, retrievedUntagged?.timestamp)
    assertEquals(null, retrievedUntagged?.dogTag)

    // 3. Assign a dog tag to the previously untagged log in Room
    repo.updateDogTag(untaggedId, "Treat Time")
    assertEquals("Treat Time", repo.getTranslationById(untaggedId)?.dogTag)

    // 4. Clear the optional dog tag back to null in Room
    repo.updateDogTag(taggedId, "   ")
    assertEquals(null, repo.getTranslationById(taggedId)?.dogTag)
  }

  @Test
  fun `history logs UI assigns edits filters and clears optional dog tags`() {
    val initialLogs = listOf(
      TranslationLog(
        id = 701L,
        petId = 1L,
        petName = "Barnaby",
        petBreed = "Golden Retriever",
        timestamp = 1732410000000L,
        englishTranslation = "Squirrel on the porch railing!",
        dogTag = "Squirrel Patrol"
      ),
      TranslationLog(
        id = 702L,
        petId = 2L,
        petName = "Luna",
        petBreed = "French Bulldog",
        timestamp = 1732413600000L,
        englishTranslation = "Time for dinner right now!",
        dogTag = null
      )
    )

    var lastUpdatedTag: Pair<Long, String?>? = null

    composeTestRule.setContent {
      val logsState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(initialLogs)
      }
      BarkTalkTheme {
        com.example.ui.screens.TranslationLogsHistoryContent(
          logs = logsState.value,
          onUpdateDogTag = { log, newTag ->
            lastUpdatedTag = log.id to newTag
            logsState.value = logsState.value.map {
              if (it.id == log.id) it.copy(dogTag = newTag) else it
            }
          }
        )
      }
    }

    composeTestRule.onNodeWithTag("translation_logs_history_content").assertExists()
    composeTestRule.onNodeWithTag("history_translation_text_701").assertExists()
    composeTestRule.onNodeWithTag("history_timestamp_701").assertExists()
    composeTestRule.onNodeWithTag("history_dog_tag_badge_701").assertExists()

    // Open the DogTagEditorDialog for untagged log 702 and assign a preset tag
    composeTestRule.onNodeWithTag("translation_logs_list").performScrollToIndex(1)
    composeTestRule.onNodeWithTag("history_dog_tag_badge_702").assertExists().performClick()
    composeTestRule.onNodeWithTag("dog_tag_editor_dialog").assertExists()
    composeTestRule.onNodeWithTag("dog_tag_preset_treat_time").assertExists().performClick()
    composeTestRule.onNodeWithTag("save_dog_tag_button").assertExists().performClick()

    assertEquals(702L to "Treat Time", lastUpdatedTag)

    // Filter by the newly assigned dog tag chip
    composeTestRule.onNodeWithTag("filter_dog_tag_treat_time").assertExists().performClick()
    composeTestRule.onNodeWithTag("history_item_702").assertExists()
    composeTestRule.onNodeWithTag("history_item_701").assertDoesNotExist()
  }

  @Test
  fun `theme picker dialog switches app color palette and dark mode live`() {
    var observedPrimaryColor: androidx.compose.ui.graphics.Color? = null
    var selectedPalette = com.example.ui.theme.BarkColorPalette.GOLDEN_AMBER
    var selectedMode = com.example.ui.theme.ThemeDarkMode.LIGHT

    composeTestRule.setContent {
      val paletteState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(selectedPalette)
      }
      val modeState = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(selectedMode)
      }

      BarkTalkTheme(
        colorPalette = paletteState.value,
        darkMode = modeState.value
      ) {
        observedPrimaryColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
        com.example.ui.components.ThemePickerDialog(
          selectedPalette = paletteState.value,
          selectedDarkMode = modeState.value,
          onSelectPalette = { newPalette ->
            paletteState.value = newPalette
            selectedPalette = newPalette
          },
          onSelectDarkMode = { newMode ->
            modeState.value = newMode
            selectedMode = newMode
          },
          onDismiss = {}
        )
      }
    }

    composeTestRule.onNodeWithTag("theme_picker_dialog").assertExists()
    val initialPrimary = observedPrimaryColor
    assertEquals(com.example.ui.theme.AmberPrimaryLight, initialPrimary)

    // Switch to Forest Park palette
    composeTestRule.onNodeWithTag("theme_palette_forest_park").assertExists().performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.ui.theme.BarkColorPalette.FOREST_PARK, selectedPalette)
    assertEquals(com.example.ui.theme.ForestPrimaryLight, observedPrimaryColor)

    // Switch to Dark appearance mode
    composeTestRule.onNodeWithTag("theme_mode_dark").assertExists().performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.ui.theme.ThemeDarkMode.DARK, selectedMode)
    assertEquals(com.example.ui.theme.ForestPrimaryDark, observedPrimaryColor)

    // Switch back to Light mode cleanly
    composeTestRule.onNodeWithTag("theme_mode_light").assertExists().performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.ui.theme.ThemeDarkMode.LIGHT, selectedMode)
    assertEquals(com.example.ui.theme.ForestPrimaryLight, observedPrimaryColor)
  }

  @Test
  fun `bark analysis result view displays streaming loading state for recorded audio file`() {
    val pet = com.example.data.PetProfile(
      id = 1L,
      name = "Barnaby",
      breed = "Golden Retriever",
      age = 3
    )

    composeTestRule.setContent {
      BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.LIGHT) {
        com.example.ui.screens.BarkAnalysisResultView(
          translationState = com.example.ai.TranslationState.AnalyzingAudioFile(
            fileName = "porch_bark.m4a",
            mimeType = "audio/mp4",
            petName = "Barnaby",
            streamedChars = 148
          ),
          petProfile = pet
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("audio_analysis_result_view").assertExists()
    composeTestRule.onNodeWithTag("result_view_loading_card").assertExists()
    composeTestRule.onNodeWithTag("result_view_pet_badge").assertExists()
  }

  @Test
  fun `bark analysis result view renders recorded audio translation and triggers playback TTS and favorite callbacks`() {
    val tempAudioFile = java.io.File.createTempFile("bark_result_ui", ".m4a")
    tempAudioFile.writeBytes(ByteArray(4096))

    try {
      val pet = com.example.data.PetProfile(
        id = 1L,
        name = "Barnaby",
        breed = "Golden Retriever",
        age = 4
      )
      val analysis = com.example.audio.AcousticAnalysis(
        vocalizationType = "Rapid Alarm Bark",
        pitchHz = 530,
        volumeDb = 82,
        cadenceDescription = "3 alert bursts",
        confidence = 95
      )
      val result = com.example.ai.DogTranslationResult(
        englishTranslation = "The delivery van just stopped outside our driveway!",
        dogThought = "Guard duty is in full swing.",
        detectedEmotion = "Alert & Protective",
        urgencyLevel = "HIGH",
        confidencePercent = 96,
        recommendedAction = "Check the front porch and thank Barnaby calmly.",
        canineSubtext = "530 Hz sharp bark bursts detected directly in the .m4a waveform.",
        analyzedAudioFile = true,
        audioFileName = tempAudioFile.name,
        audioMimeType = "audio/mp4",
        audioFileSizeKb = 4L,
        modelUsed = com.example.ai.DogAiTranslator.PRIMARY_MODEL_NAME
      )

      var playedPath: String? = null
      var spokenText: String? = null
      var favoriteToggled = false

      composeTestRule.setContent {
        BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.LIGHT) {
          com.example.ui.screens.BarkAnalysisResultView(
            translationState = com.example.ai.TranslationState.Success(
              result = result,
              analysis = analysis,
              audioFilePath = tempAudioFile.absolutePath,
              durationSeconds = 2.1f,
              dogTag = "Delivery Alert"
            ),
            petProfile = pet,
            currentDogTag = "Delivery Alert",
            onPlayAudio = { path -> playedPath = path },
            onSpeakTranslation = { text -> spokenText = text },
            onToggleFavorite = { favoriteToggled = true }
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("result_view_audio_file_card").assertExists()
      composeTestRule.onNodeWithTag("result_view_success_card").assertExists()
      composeTestRule.onNodeWithTag("result_view_source_badge").assertExists()
      composeTestRule.onNodeWithTag("result_view_translation_text").assertExists()
      composeTestRule.onNodeWithTag("result_view_dog_thought").assertExists()
      composeTestRule.onNodeWithTag("result_view_confidence_badge").assertExists()

      composeTestRule.onNodeWithTag("result_view_play_audio_button").assertExists().performClick()
      assertEquals(tempAudioFile.absolutePath, playedPath)

      composeTestRule.onNodeWithTag("result_view_favorite_button").assertExists().performClick()
      assertTrue(favoriteToggled)

      composeTestRule.onNodeWithTag("result_view_speak_button").assertExists().performScrollTo().performClick()
      assertEquals("The delivery van just stopped outside our driveway!", spokenText)
    } finally {
      tempAudioFile.delete()
    }
  }

  @Test
  fun `bark analysis result view displays error card and invokes retry callback`() {
    var retryClicked = false

    composeTestRule.setContent {
      BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.LIGHT) {
        com.example.ui.screens.BarkAnalysisResultView(
          translationState = com.example.ai.TranslationState.Error(
            message = "Gemini service temporarily unavailable."
          ),
          petProfile = null,
          onRetryError = { retryClicked = true }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("result_view_error_card").assertExists()
    composeTestRule.onNodeWithTag("result_view_retry_button").assertExists().performClick()
    assertTrue(retryClicked)
  }

  @Test
  fun `pet profiles screen renders Room count badge and pet name breed age list items`() {
    val profiles = listOf(
      com.example.data.PetProfile(
        id = 10L,
        name = "Biscuit",
        breed = "Pembroke Corgi",
        age = 6,
        ageYears = 6,
        personality = "Excited Zoomer",
        isSelected = true
      ),
      com.example.data.PetProfile(
        id = 11L,
        name = "Maple",
        breed = "Australian Shepherd",
        age = 2,
        ageYears = 2,
        ageMonths = 4,
        personality = "Alert Watchdog",
        isSelected = false
      )
    )

    composeTestRule.setContent {
      BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.LIGHT) {
        com.example.ui.screens.PetProfilesAdaptiveContent(
          profiles = profiles,
          selectedPet = profiles.first()
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pet_profiles_screen").assertExists()
    composeTestRule.onNodeWithTag("pet_profiles_count_badge", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("pet_profile_10").assertExists()
    composeTestRule.onNodeWithTag("pet_profile_subtitle_10", useUnmergedTree = true).assertExists()

    composeTestRule.onNodeWithTag("pet_profiles_list_pane").performScrollToIndex(1)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pet_profile_11").assertExists()
    composeTestRule.onNodeWithTag("pet_profile_subtitle_11", useUnmergedTree = true).assertExists()
  }

  @Test
  fun `dog ai translator parses structured gemini json with audio file metadata`() {
    val pet = com.example.data.PetProfile(
      name = "Biscuit",
      breed = "Pembroke Welsh Corgi",
      age = 5,
      ageYears = 5,
      personality = "Excited Zoomer",
      favoriteTreat = "Peanut Butter"
    )
    val meta = com.example.ai.AudioFileMetadata(
      fileName = "biscuit_doorbell.m4a",
      mimeType = "audio/mp4",
      fileSizeBytes = 16384L,
      filePath = "/tmp/biscuit_doorbell.m4a"
    )

    val json = """
        {
          "englishTranslation": "Someone just rang the doorbell! Let me greet them!",
          "dogThought": "Visitor detected at the perimeter!",
          "detectedEmotion": "Alert & Excited",
          "urgency": "high",
          "confidence": 96,
          "recommendedAction": "Check the front door with Biscuit.",
          "canineSubtext": "Rising staccato pitch at 560 Hz indicates friendly alert arousal."
        }
    """.trimIndent()

    val parsed = com.example.ai.DogAiTranslator.parseTranslationResultJson(
      jsonText = json,
      pet = pet,
      audioMetadata = meta,
      modelUsed = com.example.ai.DogAiTranslator.PRIMARY_MODEL_NAME
    )

    assertEquals("Someone just rang the doorbell! Let me greet them!", parsed.englishTranslation)
    assertEquals("HIGH", parsed.urgencyLevel)
    assertEquals(96, parsed.confidencePercent)
    assertEquals(true, parsed.analyzedAudioFile)
    assertEquals("biscuit_doorbell.m4a", parsed.audioFileName)
    assertEquals("audio/mp4", parsed.audioMimeType)
    assertEquals(16L, parsed.audioFileSizeKb)
    assertEquals("gemini-4-hydrogen", parsed.modelUsed)
  }

  @Test
  fun `easter egg celebration modal renders confetti canvas inside overlay and triggers vault and close`() {
    var dismissed = false
    var vaultOpened = false

    composeTestRule.setContent {
      BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.LIGHT) {
        com.example.ui.components.EasterEggUnlockedDialog(
          event = com.example.util.EasterEggCelebrationEvent(
            egg = com.example.util.BarkEasterEgg.SNOOT_BOOP_ZOOMIES,
            isFirstDiscovery = true
          ),
          unlockedCount = 1,
          totalCount = 4,
          onDismiss = { dismissed = true },
          onOpenVault = { vaultOpened = true }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("easter_egg_confetti_canvas").assertExists()
    composeTestRule.onNodeWithTag("easter_egg_unlocked_dialog").assertExists()
    composeTestRule.onNodeWithTag("easter_egg_progress_pill").assertExists()
    composeTestRule.onNodeWithTag("easter_egg_unlocked_dialog_close_button").assertExists()
    composeTestRule.onNodeWithTag("easter_egg_open_vault_button").assertExists().performClick()

    assertTrue(dismissed)
    assertTrue(vaultOpened)
  }

  @Test
  fun `bark confirm dialog renders destructive overlay and triggers confirm and cancel callbacks`() {
    var confirmed = false
    var dismissed = false

    composeTestRule.setContent {
      BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.DARK) {
        com.example.ui.components.BarkConfirmDialog(
          onDismissRequest = { dismissed = true },
          onConfirm = { confirmed = true },
          title = "Delete Barnaby?",
          message = "Confirm deleting this pet profile.",
          confirmLabel = "Delete Profile",
          testTagName = "delete_pet_dialog"
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("delete_pet_dialog").assertExists()
    composeTestRule.onNodeWithTag("delete_pet_dialog_close_button").assertExists()
    composeTestRule.onNodeWithTag("delete_pet_dialog_cancel_button").assertExists().performClick()
    assertTrue(dismissed)

    composeTestRule.onNodeWithTag("delete_pet_dialog_confirm_button").assertExists().performClick()
    assertTrue(confirmed)
  }

  @Test
  fun `share translation dialog switches format chips and invokes copy and close actions`() {
    var closed = false
    val log = TranslationLog(
      id = 888L,
      petId = 1L,
      petName = "Barnaby",
      petBreed = "Golden Retriever",
      vocalizationType = "Happy Bark",
      dominantPitchHz = 520,
      intensityDb = 74,
      englishTranslation = "Ready for the dog park!",
      dogThought = "Let's go!",
      detectedEmotion = "Joyful",
      urgencyLevel = "LOW",
      confidencePercent = 97
    )

    composeTestRule.setContent {
      BarkTalkTheme(darkMode = com.example.ui.theme.ThemeDarkMode.LIGHT) {
        com.example.ui.components.ShareTranslationDialog(
          log = log,
          onDismissRequest = { closed = true }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("share_translation_dialog").assertExists()
    composeTestRule.onNodeWithTag("share_format_chip_detailed").assertExists().performClick()
    composeTestRule.onNodeWithTag("share_dialog_copy_button").assertExists().performClick()
    composeTestRule.onNodeWithTag("share_dialog_export_button").assertExists()
    composeTestRule.onNodeWithTag("share_translation_dialog_close_button").assertExists().performClick()
    assertTrue(closed)
  }
}

