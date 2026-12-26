package com.majek.hazmny.ui.flows

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.prefs.SetupPrefs
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.navigation.HazmnyScaffold
import com.majek.hazmny.navigation.Routes
import com.majek.hazmny.theme.HazmnyTheme
import com.majek.hazmny.ui.dashboard.DashboardScreen
import com.majek.hazmny.ui.dashboard.DashboardViewModel
import com.majek.hazmny.ui.dashboard.MonthSheet
import com.majek.hazmny.ui.onboarding.OnboardingScreen
import com.majek.hazmny.ui.onboarding.OnboardingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
 * Every new flow of 1.4.0, driven through the real screens with the real ViewModels over a real
 * Room database, and captured as a picture.
 *
 * There is no emulator on this machine (no /dev/kvm, no system image, one core), so the flows run
 * on Robolectric's Android runtime with native graphics, which is the same path the project's
 * screenshot tests already use. What that does NOT prove is anything a device alone has: real
 * touch, real fonts from the device, the widget on a home screen. It does prove that the screens
 * render, that the taps land on the real nodes, and that the data underneath changes as described.
 *
 * Output: app/build/screenshots/flows-*.png
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
class NewFlowsScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val databaseName = "flows-screenshots-test"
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
        SetupPrefs.setDismissed(context, false)
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(databaseName)
        Dispatchers.resetMain()
    }

    // ------------------------------------------------------------------------------------
    // The screens, wired the way the app wires them.
    // ------------------------------------------------------------------------------------

    @Composable
    private fun DashboardHost(
        viewModel: DashboardViewModel,
        onOpenSetupStep: (Int) -> Unit = {},
        onRecordFirstExpense: () -> Unit = {}
    ) {
        val state by viewModel.state.collectAsState()
        var sheetOpen by remember { mutableStateOf(false) }
        var dismissed by remember { mutableStateOf(SetupPrefs.isDismissed(context)) }

        HazmnyTheme(darkTheme = false) {
            Box(modifier = Modifier.fillMaxSize().testTag("flow-root")) {
            HazmnyScaffold(
                currentRoute = Routes.Dashboard,
                onNavigate = {},
                bottomInset = 24.dp
            ) { padding ->
                DashboardScreen(
                    state = state.copy(setup = state.setup.copy(dismissed = dismissed)),
                    onEnvelopeClick = {},
                    onSeeAllEnvelopes = {},
                    onAddMonth = {},
                    onRetry = { viewModel.refresh() },
                    modifier = Modifier.padding(padding),
                    locale = arabic,
                    onOpenSetupStep = onOpenSetupStep,
                    onRecordFirstExpense = onRecordFirstExpense,
                    onDismissSetup = {
                        SetupPrefs.setDismissed(context, true)
                        dismissed = true
                    },
                    onOpenMonthSheet = { sheetOpen = true }
                )
            }
            }

            if (sheetOpen && state.hasMonth) {
                MonthSheet(
                    currentMonth = state.month,
                    currentYear = state.year,
                    currentPeriodStart = state.periodStart,
                    currentPeriodEnd = state.periodEnd,
                    closedMonths = state.closedMonths,
                    locale = arabic,
                    onOpenClosedMonth = {},
                    onStartNewMonth = { sheetOpen = false },
                    onDismiss = { sheetOpen = false }
                )
            }
        }
    }

    private fun dashboardViewModel(): DashboardViewModel {
        val viewModel = DashboardViewModel(repository)
        composeRule.waitUntil(10_000) { !viewModel.state.value.isLoading }
        return viewModel
    }

    private fun waitFor(what: String, condition: () -> Boolean) {
        composeRule.waitUntil(10_000) { condition() }
        assertTrue("timed out waiting for $what", condition())
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flow-root").captureRoboImage("build/screenshots/flows-$name.png")
    }

    // ------------------------------------------------------------------------------------
    // 1 + 2. First launch: the four steps, one step skipped, and «تخطي الكل».
    // ------------------------------------------------------------------------------------

    @Test
    fun theFourStepsAndSkipping() {
        val viewModel = OnboardingViewModel(repository)
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("flow-root")) {
                    OnboardingScreen(viewModel = viewModel, startStep = 1, onFinished = {})
                }
            }
        }
        waitFor("step one") { viewModel.state.value.step == 1 }
        capture("wizard-1-salary")

        // Step 1 filled by hand, then «التالي» saves it and moves on.
        composeRule.onNodeWithTag("onboarding-salary").performTextInput("10000")
        composeRule.onNodeWithTag("onboarding-payday-25").performClick()
        composeRule.onNodeWithTag("onboarding-next").performClick()
        waitFor("step two") { viewModel.state.value.step == 2 }
        capture("wizard-2-envelopes")

        // «تخطي الخطوة» leaves the split alone and moves to the obligations.
        composeRule.onNodeWithTag("onboarding-skip-step").performClick()
        waitFor("step three") { viewModel.state.value.step == 3 }
        capture("wizard-3-obligations")

        composeRule.onNodeWithTag("onboarding-skip-step").performClick()
        waitFor("step four") { viewModel.state.value.step == 4 }
        capture("wizard-4-installments")

        // The month exists from step 1 alone, before the wizard is finished.
        val month = runBlocking(Dispatchers.IO) { repository.getLatestMonth() }
        assertEquals(1_000_000L, month?.salaryAmount)
        assertEquals(25, month?.salaryDay)
    }

    @Test
    fun skipAllOnAnEmptyFormWritesNothing() {
        val viewModel = OnboardingViewModel(repository)
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("flow-root")) {
                    OnboardingScreen(viewModel = viewModel, startStep = 1, onFinished = {})
                }
            }
        }
        waitFor("step one") { viewModel.state.value.step == 1 }
        capture("wizard-before-skip-all")

        composeRule.onNodeWithTag("onboarding-skip-all").performClick()
        composeRule.waitUntil(10_000) { viewModel.state.value.finished }
        assertNull(runBlocking(Dispatchers.IO) { repository.getLatestMonth() })
    }

    // ------------------------------------------------------------------------------------
    // 3. The dashboard with step 1 only.
    // ------------------------------------------------------------------------------------

    @Test
    fun theDashboardIsUsableAfterStepOneAlone() {
        seedMonth(salary = 1_000_000L, payday = 25, month = 12, year = 2026)
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        capture("dashboard-after-step-1")

        val state = viewModel.state.value
        assertEquals(1, state.setup.doneCount)
        // شهر لسه مبدوء ومفيش فيه أقساط شغالة: خطوة الأقساط ملهاش حاجة تتعمل،
        // فبتخرج من العد بدل ما تفضل عالقة كخطوة مستحيلة.
        assertEquals(4, state.setup.total)
        assertEquals(0L, state.cashSpentPiastres)
    }

    // ------------------------------------------------------------------------------------
    // 3b. A true first run in a build with an empty database: the split step has envelopes
    //     because the app starts them, not because the test planted them.
    // ------------------------------------------------------------------------------------

    @Test
    fun aTrueFirstRunStartsWithTheStarterEnvelopesAndTheSplitSumsToTheSalary() {
        // Nothing planted: no month, no envelope, no obligation. This is what a release build
        // finds on the first launch.
        assertEquals(0, runBlocking(Dispatchers.IO) { repository.getActiveEnvelopes().size })
        assertEquals(0, runBlocking(Dispatchers.IO) { repository.getAllMonths().size })

        val viewModel = OnboardingViewModel(repository)
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("flow-root")) {
                    OnboardingScreen(viewModel = viewModel, startStep = 1, onFinished = {})
                }
            }
        }
        waitFor("step one") { viewModel.state.value.step == 1 }

        // The wizard writes the starter set itself when it opens on nothing.
        composeRule.waitUntil(10_000) { viewModel.state.value.envelopes.isNotEmpty() }
        assertEquals(
            com.majek.hazmny.data.StarterEnvelopes.NAMES,
            viewModel.state.value.envelopes.map { it.name }
        )
        assertEquals(
            com.majek.hazmny.data.StarterEnvelopes.SET.map { it.icon },
            viewModel.state.value.envelopes.map { it.icon }
        )

        composeRule.onNodeWithTag("onboarding-salary").performTextInput("10000")
        composeRule.onNodeWithTag("onboarding-payday-25").performClick()
        composeRule.onNodeWithTag("onboarding-next").performClick()
        waitFor("step two") { viewModel.state.value.step == 2 }
        capture("first-run-step-2-with-starter-envelopes")

        composeRule.onNodeWithTag("onboarding-suggest").performClick()
        composeRule.waitForIdle()
        assertEquals(1_000_000L, viewModel.state.value.allocatedPiastres)
        capture("first-run-step-2-suggested")
    }

    // ------------------------------------------------------------------------------------
    // 4. «اقترح توزيع» sums to the salary, and a row edited by hand afterwards.
    // ------------------------------------------------------------------------------------

    @Test
    fun suggestSplitLandsOnTheSalaryAndARowCanBeEdited() {
        seedEnvelopes()
        seedMonth(salary = 1_000_000L, payday = 25, month = 12, year = 2026)

        val viewModel = OnboardingViewModel(repository)
        composeRule.setContent {
            HazmnyTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize().testTag("flow-root")) {
                    OnboardingScreen(viewModel = viewModel, startStep = 2, onFinished = {})
                }
            }
        }
        waitFor("the envelopes") { viewModel.state.value.envelopes.isNotEmpty() }
        capture("wizard-split-before-suggest")

        composeRule.onNodeWithTag("onboarding-suggest").performClick()
        composeRule.waitForIdle()
        assertEquals(1_000_000L, viewModel.state.value.allocatedPiastres)
        capture("wizard-split-suggested")

        // One row changed by hand afterwards: the sum follows, it is not re-balanced.
        val first = viewModel.state.value.envelopes.first()
        // The amount field is a pill with the tag on its wrapper, so the editable node is
        // reached through its action rather than its tag. First row, first field.
        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("2,500")
        composeRule.waitForIdle()
        assertEquals(250_000L, viewModel.state.value.envelopes.first().amountPiastres)
        capture("wizard-split-edited")
    }

    // ------------------------------------------------------------------------------------
    // 5 + 6. The setup checklist: partial, a row opening its step, dismissal, and done.
    // ------------------------------------------------------------------------------------

    @Test
    fun theChecklistRowOpensItsStepAndTheCardCanBeDismissed() {
        seedMonth(salary = 1_000_000L, payday = 25, month = 12, year = 2026)
        var openedStep = 0
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel, onOpenSetupStep = { openedStep = it }) }
        waitForState { viewModel.state.value.hasMonth }
        capture("checklist-partial")

        // كارت الإعداد بقى تحت الأزرار السريعة، فبيطلع برة نافذة الاختبار: بنوصّله الأول.
        composeRule.onNodeWithTag("dashboard-list")
            .performScrollToNode(hasTestTag("setup-row-obligations"))
        composeRule.onNodeWithTag("setup-row-obligations").performClick()
        assertEquals(3, openedStep)

        composeRule.onNodeWithTag("dashboard-list")
            .performScrollToNode(hasTestTag("setup-dismiss"))
        composeRule.onNodeWithTag("setup-dismiss").performClick()
        composeRule.waitForIdle()
        capture("checklist-dismissed")
        composeRule.onNodeWithTag("setup-checklist").assertDoesNotExist()
    }

    @Test
    fun theChecklistDisappearsWhenTheMonthIsComplete() {
        seedCompleteLedger()
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        assertEquals(5, viewModel.state.value.setup.doneCount)
        capture("checklist-done")
        // الشهر اللي إعداده خلص مالوش كارت خالص: لا خمس سطور ولا سطر أخضر.
        composeRule.onNodeWithTag("setup-checklist").assertDoesNotExist()
        composeRule.onNodeWithTag("setup-done").assertDoesNotExist()
    }

    // ------------------------------------------------------------------------------------
    // 7. The month chip and the «الشهر» sheet.
    // ------------------------------------------------------------------------------------

    @Test
    fun theMonthChipOpensTheSheetWithClosedMonthsAndTheNewMonthEntry() {
        seedCompleteLedger()
        val closed = seedMonth(salary = 900_000L, payday = 25, month = 11, year = 2026)
        runBlocking(Dispatchers.IO) { repository.closeMonth(closed) }

        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        composeRule.onNodeWithTag("month-chip").performClick()
        composeRule.waitForIdle()
        // The sheet is its own window, so it only appears in a whole-screen capture.
        composeRule.onNodeWithTag("month-sheet").assertExists()
        com.github.takahirom.roborazzi.captureScreenRoboImage("build/screenshots/flows-month-sheet.png")

        composeRule.waitUntil(10_000) {
            viewModel.state.value.closedMonths.isNotEmpty()
        }
        composeRule.onNodeWithTag("month-row-current").assertExists()
        val closedId = viewModel.state.value.closedMonths.first().id
        composeRule.onNodeWithTag("month-row-$closedId").assertExists()
        composeRule.onNodeWithTag("month-sheet-start-new").assertExists()
    }

    // ------------------------------------------------------------------------------------
    // 8. The payday banner: only after the payday has gone by, and only while the next month
    //    does not exist yet.
    // ------------------------------------------------------------------------------------

    @Test
    fun thePaydayBannerAppearsOnlyAfterThePaydayHasPassed() {
        // Payday 1 November: the next payday (1 December) has gone by, and December does not exist.
        seedMonth(salary = 1_000_000L, payday = 1, month = 11, year = 2026)
        val afterPayday = dashboardViewModel()
        composeRule.setContent { DashboardHost(afterPayday) }
        waitForState { afterPayday.state.value.hasMonth }
        assertTrue(afterPayday.state.value.paydayBannerVisible)
        capture("payday-banner")
        composeRule.onNodeWithTag("payday-banner").assertExists()
    }

    @Test
    fun noBannerBeforeThePaydayArrives() {
        // الشهر اللي جاي بيبدأ بكرة، فالنطاق لسه مابدأش والبانر مايظهرش.
        // التاريخ بيتحسب من الساعة بدل ما يكون مثبت على ٢٥ ديسمبر: الاختبار ده كان بيفشل
        // يوم ٢٥ ديسمبر بالظبط، لأن الشرط اللي بيثبت «لسه قبل يوم القبض» بيبقى غلط.
        val tomorrow = LocalDate.now().plusDays(1)
        seedMonth(
            salary = 1_000_000L,
            payday = tomorrow.dayOfMonth,
            month = tomorrow.monthValue,
            year = tomorrow.year
        )
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        val start = viewModel.state.value.periodStart
        assertTrue(
            "الاختبار لازم يبدأ قبل يوم القبض",
            start != null && LocalDate.now().isBefore(start)
        )
        assertFalse(viewModel.state.value.paydayBannerVisible)
        capture("no-payday-banner")
        composeRule.onNodeWithTag("payday-banner").assertDoesNotExist()
    }

    // ------------------------------------------------------------------------------------
    // 9. The honest empty state.
    // ------------------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun theSpendingAreaSaysWhatToDoInsteadOfDrawingAnEmptyCard() {
        seedMonth(salary = 1_000_000L, payday = 25, month = 12, year = 2026)
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        composeRule.onNodeWithTag("spending-empty-ring").assertExists()
        capture("spending-empty")
    }

    // ------------------------------------------------------------------------------------
    // 9b. نفس شكل تحذير الظرف على الداشبورد (اختيار ماجيك): شريط على الحرف وكبسولة.
    // ------------------------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h2400dp-xxhdpi")
    fun theDashboardCarriesTheSameWarningShapeAsTheEnvelopesTab() {
        seedMonth(salary = 1_000_000L, payday = 25, month = 12, year = 2026)
        runBlocking(Dispatchers.IO) {
            val envelopeId = repository.createEnvelope(name = "ظرف البيت", kind = "variable")
            val month = repository.getLatestMonth()!!
            val row = repository.getMonthEnvelopes(month.id).first { it.envelopeId == envelopeId }
            repository.setEnvelopeAllocation(row.id, 1_000_00L)
            repository.addEnvelopeEntry(row.id, "بقالة", 850_00L)
        }
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        waitForState { viewModel.state.value.envelopes.any { it.warning != null } }
        capture("dashboard-warning")
        // الكارت لوحده، عشان الكبسولة تبان كاملة بدل ما تتحشر في آخر الشاشة.
        composeRule.onNodeWithTag("dashboard-envelope-tiles")
            .captureRoboImage("build/screenshots/dashboard-warning-tiles.png")
    }

    // ------------------------------------------------------------------------------------
    // 10. An existing ledger opens on its own month, with no wizard in the way.
    // ------------------------------------------------------------------------------------

    @Test
    fun anExistingLedgerOpensOnItsMonthWithoutTheWizard() {
        seedCompleteLedger()
        val viewModel = dashboardViewModel()
        composeRule.setContent { DashboardHost(viewModel) }
        waitForState { viewModel.state.value.hasMonth }
        val state = viewModel.state.value
        val latest = runBlocking(Dispatchers.IO) { repository.getLatestMonth() }!!
        assertEquals(latest.displayMonth, state.month)
        assertEquals(latest.displayYear, state.year)
        capture("existing-ledger")
        composeRule.onNodeWithTag("onboarding").assertDoesNotExist()
    }

    // ------------------------------------------------------------------------------------
    // Ledger fixtures
    // ------------------------------------------------------------------------------------

    private fun waitForState(condition: () -> Boolean) {
        composeRule.waitUntil(10_000) { condition() }
        assertTrue(condition())
    }

    private fun seedEnvelopes() = runBlocking(Dispatchers.IO) {
        listOf("ظرف البيت", "ظرف الأكل", "ظرف المواصلات", "ظرف الطوارئ").forEach { name ->
            repository.createEnvelope(name = name)
        }
    }

    private fun seedMonth(salary: Long, payday: Int, month: Int, year: Int): Long =
        runBlocking(Dispatchers.IO) {
            repository.createMonth(
                year = year,
                month = month,
                salaryPiastres = salary,
                payday = payday,
                copyFromPrevious = false
            )
        }

    /** Salary, allocations, an active obligation, an installment and one expense: 5 of 5. */
    private fun seedCompleteLedger(): Long = runBlocking(Dispatchers.IO) {
        val monthId = repository.createMonth(
            year = 2026,
            month = 12,
            salaryPiastres = 1_000_000L,
            payday = 25,
            copyFromPrevious = false
        )
        val envelopeId = repository.createEnvelope(name = "ظرف البيت")
        val monthEnvelope = database.monthEnvelopeDao().getByMonth(monthId)
            .firstOrNull { it.envelopeId == envelopeId }
        if (monthEnvelope != null) {
            repository.setEnvelopeAllocation(monthEnvelope.id, 400_000L)
            repository.addEnvelopeEntry(
                monthEnvelopeId = monthEnvelope.id,
                description = "بقالة",
                amountPiastres = 120_000L,
                date = LocalDate.of(2026, 12, 14)
            )
        }
        repository.createOnlineObligation(
            name = "النت",
            amountPiastres = 50_000L,
            category = "بيت",
            paymentTool = "فيزا"
        )
        repository.createInstallment(
            name = "لابتوب",
            amountPiastres = 100_000L,
            months = 6,
            paymentTool = "فيزا"
        )
        monthId
    }
}
