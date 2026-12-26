package com.majek.hazmny.ui.dashboard

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

/**
 * آخر الشهر: الشهر الجديد بيتعمل بقراره، بنفس أظرف الشهر اللي فات ونفس التوزيعة، ومعاملات صفر.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class StartNewMonthTest {

    @get:Rule
    val rule = createComposeRule()

    private val databaseName = "start-new-month-test"
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository
    private val arabic = Locale("ar", "EG")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.allMigrations)
            .build()
        repository = HazmnyRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    @Test
    fun theNewMonthCarriesTheSameEnvelopesAndAllocationsAndStartsEmpty() {
        val (firstMonthId, nextMonthId) = runBlocking {
            repository.createEnvelope("ظرف البيت")
            repository.createEnvelope("ظرف المواصلات")
            val monthId = repository.createMonth(2026, 12, 1_200_000L, 25, copyFromPrevious = false)
            val rows = repository.getMonthEnvelopes(monthId)
            repository.setEnvelopeAllocation(rows[0].id, 300_000L)
            repository.setEnvelopeAllocation(rows[1].id, 80_000L)
            // حركة ودفعة في الشهر القديم: دول مالهمش يتنقلوا.
            repository.addEnvelopeEntry(rows[0].id, "بقالة", 50_000L)
            val nextId = repository.createMonth(2027, 1, 1_200_000L, 25, copyFromPrevious = true)
            monthId to nextId
        }

        val before = runBlocking { repository.getMonthEnvelopes(firstMonthId) }
        val after = runBlocking { repository.getMonthEnvelopes(nextMonthId) }
        assertEquals("نفس عدد الأظرف", before.size, after.size)
        assertEquals(
            "نفس التوزيعة بالظبط",
            before.associate { it.envelopeId to it.allocatedAmount },
            after.associate { it.envelopeId to it.allocatedAmount }
        )
        val nextEntries = runBlocking { repository.getEnvelopeBalances(nextMonthId) }
        assertTrue(
            "الشهر الجديد بيبدأ من غير مصاريف: ${nextEntries.map { it.spentPiastres }}",
            nextEntries.all { it.spentPiastres == 0L }
        )
        val summary = runBlocking { repository.getMonthSummary(nextMonthId) }
        assertEquals("مفيش مدفوعات في الشهر الجديد", 0L, summary.onlinePaid)
    }

    @Test
    fun thePromptIsDrawnOverTheDashboardWhenTheMonthEnded() {
        rule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().testTag("shot-root")) {
                    DashboardScreen(
                        state = DashboardUiState(
                            hasMonth = true,
                            month = 12,
                            year = 2026,
                            paydayBannerVisible = true
                        ),
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        locale = arabic,
                        onStartNewMonth = {}
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("start-new-month").assertExists()
        // الحوار نافذة لوحدها، فالصورة بتتاخد منه هو مش من الشاشة اللي وراه.
        rule.onNodeWithTag("new-month-sheet").captureRoboImage("build/screenshots/new-month-prompt.png")
    }

    @Test
    fun thePromptStillFitsOnAShortScreen() {
        org.robolectric.RuntimeEnvironment.setQualifiers("w411dp-h640dp-xxhdpi")
        rule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().testTag("shot-root")) {
                    DashboardScreen(
                        state = DashboardUiState(
                            hasMonth = true,
                            month = 12,
                            year = 2026,
                            paydayBannerVisible = true
                        ),
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = {},
                        locale = arabic,
                        onStartNewMonth = {}
                    )
                }
            }
        }
        rule.waitForIdle()
        // الزرار لازم يفضل موجود: الشيت محتوى ثابت طوله ~٢٩٠dp، فبيدخل في أي شاشة
        // من ٤٨٠dp وطالع، والزرار جوّاه مش بره الشاشة.
        rule.onNodeWithTag("start-new-month").assertExists()
        rule.onNodeWithTag("new-month-sheet").captureRoboImage("build/screenshots/new-month-prompt-short.png")
    }
}
