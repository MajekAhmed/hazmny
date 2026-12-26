package com.majek.hazmny.ui.flows

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.dashboard.DashboardScreen
import com.majek.hazmny.ui.dashboard.DashboardViewModel
import com.majek.hazmny.ui.envelopedetail.EnvelopeDetailScreen
import com.majek.hazmny.ui.envelopedetail.EnvelopeDetailViewModel
import com.majek.hazmny.ui.online.OnlineScreen
import com.majek.hazmny.ui.online.OnlineViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * لقطات من **الداتا التجريبية** نفسها، مش من فيكستشرز: الشاشة اللي بتتصوّر هنا هي اللي
 * بيشوفها اللي بينزّل التطبيق في الديبج، بنفس الأرقام والأظرف.
 *
 * اللي بيتصوّر: الرئيسية كاملة (لآخر ظرف)، تفاصيل ظرف المرافق (الغاز والكهرباء كبنود
 * «كل شهر»)، وشاشة الالتزامات بكل فاتورة وظرفها.
 *
 * Output: app/build/screenshots/demo-*.png
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2600dp-xxhdpi")
class DemoDataScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val databaseName = "demo-screenshots-test"
    private val arabic = Locale("ar", "EG")
    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: HazmnyRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(databaseName)
        database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.allMigrations)
            .build()
        repository = HazmnyRepository(database)
        runBlocking { repository.seedDemoDataIfEmpty() }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shot-root").captureRoboImage("build/screenshots/demo-$name.png")
    }

    @Test
    fun theDemoDashboard() {
        val viewModel = DashboardViewModel(repository)
        composeRule.waitUntil(15_000) { !viewModel.state.value.isLoading }
        composeRule.setContent {
            val state by viewModel.state.collectAsState()
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("shot-root")) {
                    HazmnyScaffold(
                        currentRoute = Routes.Dashboard,
                        onNavigate = {},
                        bottomInset = 24.dp
                    ) { padding ->
                        DashboardScreen(
                            state = state,
                            onEnvelopeClick = {},
                            onSeeAllEnvelopes = {},
                            onAddMonth = {},
                            onRetry = {},
                            modifier = Modifier.padding(padding),
                            locale = arabic
                        )
                    }
                }
            }
        }
        capture("dashboard")
        assertTrue(
            "الرئيسية لازم تكون فيها أظرف من الداتا التجريبية",
            viewModel.state.value.envelopes.isNotEmpty()
        )
    }

    @Test
    fun theUtilitiesEnvelopeWithItsRecurringBills() {
        val month = runBlocking { repository.getLatestMonth() }
        val utilities = runBlocking {
            repository.getMonthEnvelopes(month!!.id).first { row ->
                repository.getEnvelopeDetail(row.id)?.name?.contains("المرافق") == true
            }
        }
        val viewModel = EnvelopeDetailViewModel(repository, utilities.id)
        composeRule.waitUntil(15_000) { !viewModel.state.value.isLoading }
        composeRule.setContent {
            val state by viewModel.state.collectAsState()
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("shot-root")) {
                    HazmnyScaffold(
                        currentRoute = Routes.Envelopes,
                        onNavigate = {},
                        bottomInset = 24.dp
                    ) { padding ->
                        EnvelopeDetailScreen(
                            state = state,
                            locale = arabic,
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
        capture("envelope-utilities")
        assertTrue(
            "الغاز والكهرباء لازم يكونوا بنود متكررة جوه ظرف المرافق",
            viewModel.state.value.recurringItems.size == 2
        )
    }

    @Test
    fun theObligationsScreenWithEachBillAndItsEnvelope() {
        val viewModel = OnlineViewModel(repository, context)
        composeRule.waitUntil(15_000) { !viewModel.state.value.isLoading }
        composeRule.setContent {
            val state by viewModel.state.collectAsState()
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("shot-root")) {
                    HazmnyScaffold(
                        currentRoute = Routes.Online,
                        onNavigate = {},
                        bottomInset = 24.dp
                    ) { padding ->
                        OnlineScreen(
                            state = state,
                            locale = arabic,
                            modifier = Modifier.padding(padding)
                        )
                    }
                }
            }
        }
        capture("obligations")
        assertTrue(
            "كل فاتورة لازم تكون معاها ظرفها، ما عدا اللي محتاج قرار",
            viewModel.state.value.rows.count { it.envelopeName != null } >= 9
        )
    }
}
