package com.majek.hazmny.ui.dashboard

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * الرئيسية على داتا ماجيك التجريبية — نفس اللي بيشوفه على تليفونه، عشان الأرقام
 * تتقارن بالصور المعتمدة بدل أرقام المعاينة.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
class DashboardDemoStillTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val databaseName = "dashboard-demo-still"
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
        runBlocking(Dispatchers.IO) { repository.seedDemoDataIfEmpty() }
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    @Composable
    private fun Host(viewModel: DashboardViewModel) {
        val state by viewModel.state.collectAsState()
        HazmnyTheme(darkTheme = false) {
            Box(Modifier.fillMaxSize().testTag("shot-root")) {
                HazmnyScaffold(currentRoute = Routes.Dashboard, onNavigate = {}, bottomInset = 24.dp) { padding ->
                    DashboardScreen(
                        state = state,
                        onEnvelopeClick = {},
                        onSeeAllEnvelopes = {},
                        onAddMonth = {},
                        onRetry = { viewModel.refresh() },
                        modifier = Modifier.padding(padding),
                        locale = arabic
                    )
                }
            }
        }
    }

    @Test
    fun theDashboardOnHisOwnData() {
        val viewModel = DashboardViewModel(repository)
        composeRule.waitUntil(10_000) { !viewModel.state.value.isLoading }
        composeRule.setContent { Host(viewModel) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shot-root").captureRoboImage("build/screenshots/demo-dashboard-1.7.0.png")
    }
}
