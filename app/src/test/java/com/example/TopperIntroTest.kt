package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.storage.StudentPreferences
import com.example.ui.screens.onboarding.TopperIntroCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TopperIntroTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("nexora_student_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun catalogCoversAllSixChaptersAndTwentyFourFeatures() {
        val chapters = TopperIntroCatalog.chapters
        assertEquals(6, chapters.size)

        chapters.forEachIndexed { index, chapter ->
            assertTrue("Chapter ${index + 1} headline must not be blank", chapter.headline.isNotBlank())
            assertTrue("Chapter ${index + 1} Gujarati tagline must not be blank", chapter.gujaratiTagline.isNotBlank())
            assertEquals("Each chapter must showcase 4 feature tiles", 4, chapter.features.size)
            assertEquals("Each chapter must have 3 metric pills", 3, chapter.metricPills.size)
            assertNotNull("Drawable resource must resolve", context.resources.getDrawable(chapter.heroArtRes, null))
        }

        assertNull("Final chapter should have null nextChapterHint", chapters.last().nextChapterHint)
    }

    @Test
    fun newTopperIntroFlagShowsOnFirstLaunchAndPersistsCompletion() {
        assertFalse(
            "New Genius Topper Intro must show on launch before completion",
            StudentPreferences.hasCompletedOnboarding(context)
        )

        StudentPreferences.setOnboardingCompleted(context, true)
        assertTrue(
            "Intro completion must persist once user enters app",
            StudentPreferences.hasCompletedOnboarding(context)
        )
    }

    @Test
    fun releaseVersionMetadataMatchesV3_2() {
        assertEquals("3.2", BuildConfig.VERSION_NAME)
        assertEquals(5, BuildConfig.VERSION_CODE)
    }
}
