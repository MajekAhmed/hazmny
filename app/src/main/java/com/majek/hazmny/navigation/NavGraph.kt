package com.majek.hazmny.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.platform.LocalLayoutDirection
import com.majek.hazmny.ui.components.GooeyNavGeometry
import com.majek.hazmny.data.crash.ScreenTrace
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import com.majek.hazmny.ui.onboarding.OnboardingScreen
import com.majek.hazmny.ui.onboarding.OnboardingViewModel
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.majek.hazmny.ui.dashboard.DashboardHeader
import com.majek.hazmny.R
import com.majek.hazmny.data.database.AppDatabase
import com.majek.hazmny.data.prefs.SetupPrefs
import com.majek.hazmny.data.repository.HazmnyRepository
import com.majek.hazmny.theme.HazmnyColors
import com.majek.hazmny.ui.components.GooeyNavBar
import com.majek.hazmny.ui.components.NavTab
import com.majek.hazmny.ui.lock.AppLockScreen
import com.majek.hazmny.ui.reports.YearReportScreen
import com.majek.hazmny.ui.reports.YearReportViewModel
import com.majek.hazmny.ui.online.OnlineScreen
import com.majek.hazmny.ui.online.OnlineViewModel
import com.majek.hazmny.ui.dashboard.DashboardScreen
import com.majek.hazmny.ui.dashboard.MonthSheet
import com.majek.hazmny.ui.dashboard.DashboardViewModel
import com.majek.hazmny.ui.envelopedetail.EnvelopeDetailScreen
import com.majek.hazmny.ui.envelopedetail.EnvelopeDetailViewModel
import com.majek.hazmny.ui.envelopes.EnvelopesScreen
import com.majek.hazmny.ui.envelopes.EnvelopesViewModel
import com.majek.hazmny.ui.monthsetup.MonthSetupScreen
import com.majek.hazmny.ui.monthsetup.MonthSetupViewModel
import com.majek.hazmny.ui.motion.HazmnyMotion
import com.majek.hazmny.ui.extra.ExtraScreen
import com.majek.hazmny.ui.settings.SettingsRouteContent
import com.majek.hazmny.ui.wallets.WalletsRoute
import com.majek.hazmny.ui.settings.SettingsViewModel
import com.majek.hazmny.ui.history.HistoryScreen
import com.majek.hazmny.ui.addtransaction.AddTransactionRoute
import com.majek.hazmny.ui.about.AboutLinks
import com.majek.hazmny.ui.about.AboutScreen
import com.majek.hazmny.ui.legal.LegalLinks
import com.majek.hazmny.ui.legal.PrivacyScreen
import com.majek.hazmny.ui.legal.TermsScreen
import com.majek.hazmny.ui.importer.LegacyImportRoute
import com.majek.hazmny.ui.income.IncomeRoute
import com.majek.hazmny.ui.cards.CardsRoute
import com.majek.hazmny.ui.reports.ReportsScreen
import com.majek.hazmny.ui.reports.ReportsViewModel
import com.majek.hazmny.ui.transactions.TransactionsScreen
import com.majek.hazmny.ui.transactions.TransactionsViewModel
import com.majek.hazmny.ui.history.HistoryViewModel
import com.majek.hazmny.ui.history.MonthDetailScreen
import com.majek.hazmny.ui.history.MonthDetailViewModel
import com.majek.hazmny.ui.extra.ExtraViewModel
import com.majek.hazmny.ui.installments.InstallmentsScreen
import com.majek.hazmny.ui.installments.InstallmentsViewModel

/** Hands an address to whatever app on the phone opens it. A blank address does nothing. */
private fun android.content.Context.openUrl(url: String) {
    if (url.isBlank()) return
    startActivity(
        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/** Every route in the app. Feature screens replace the placeholders one by one. */
object Routes {
    const val Dashboard = "dashboard"

    /** The four onboarding steps; the step number lets the checklist open one directly. */
    const val OnboardingRoute = "onboarding/{step}"

    fun onboarding(step: Int = 1): String = "onboarding/$step"
    const val MonthSetup = "month_setup"
    const val Envelopes = "envelopes"
    const val Online = "online"
    const val Installments = "installments"

    /** صفحة «التزامات الشهر»: من كارت التذكير على الرئيسية. */
    const val MonthObligations = "month_obligations"

    /** تفاصيل الكارت: اللي عليه والتزاماته. */
    const val CardDetail = "card_detail"
    const val Extra = "extra"
    const val History = "history"

    /** The months list, reached from المعاملات's "السجل الكامل". */
    const val MonthsHistory = "months_history"
    const val Settings = "settings"

    /**
     * نفس شاشة الإعدادات، بس بتفتح على قسم النسخة الاحتياطية. زرار «نسخة احتياطية»
     * في الرئيسية بيدخل من هنا، فالزرار بيوصل للقسم اللي اسمه عليه مش لأول الشاشة.
     */
    fun settingsBackup(): String = "settings?focus=backup"

    /** التقارير: the last months as a line and by envelope, reached from الرئيسية. */
    const val Reports = "reports"

    /** الكروت: the card he spends from and its ceiling, reached from the كارت المشتريات strip. */
    const val Cards = "cards"

    /** المحافظ: الكاش والبنك والكارت، وأرصدتهم، والتحويل بينهم. من الإعدادات. */
    const val Wallets = "wallets"

    /** مصادر الدخل: the salary row and the sources he adds, reached from الإعدادات. */
    const val Income = "income"

    /** عن التطبيق: who wrote it and how to reach him, at the foot of الإعدادات. */
    const val About = "about"

    /** سياسة الخصوصية: إيه اللي بيتخزن وفين، من الإعدادات. */
    const val Privacy = "privacy"

    /** الشروط والأحكام: استخدام التطبيق وحدود المسؤولية، من الإعدادات. */
    const val Terms = "terms"

    /** استيراد بيانات النسخة القديمة: pick his 1.2 file, see the dry run, then agree. */
    const val LegacyImport = "legacy_import"

    /** تقرير السنة: what each envelope took across one year. */
    const val YearReport = "year_report"

    /** قفل التطبيق: the four digits asked for when the app opens. */
    const val AppLock = "app_lock"

    /** A past month, opened read-only from السجل. */
    const val MonthDetailRoute = "history_month/{monthId}"

    fun monthDetail(monthId: Long): String = "history_month/$monthId"

    /** Detail of one envelope: the id is passed in the route. */
    const val EnvelopeDetailRoute = "envelope_detail/{monthEnvelopeId}"

    fun envelopeDetail(monthEnvelopeId: Long) = "envelope_detail/$monthEnvelopeId"
}

private data class BottomDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

/** The tab a screen belongs to. A sub-screen keeps its parent tab lit. */
/** The bar's title: the screen's own name where it has one, the app's otherwise. */
@StringRes
private fun titleFor(route: String?): Int = when (route) {
    Routes.Reports -> R.string.reports_title
    Routes.Cards -> R.string.cards_title
    Routes.Income -> R.string.income_title
    Routes.Wallets -> R.string.wallets_title
    Routes.About -> R.string.about_title
    Routes.Privacy -> R.string.legal_privacy_title
    Routes.Terms -> R.string.legal_terms_title
    Routes.LegacyImport -> R.string.legacy_import_title
    Routes.AppLock -> R.string.lock_settings_title
    Routes.YearReport -> R.string.year_report_title
    else -> R.string.app_name
}

private fun activeTabFor(route: String?): String? = when (route) {
    Routes.Installments -> Routes.Online
    Routes.MonthObligations -> Routes.Dashboard
    Routes.CardDetail -> Routes.Dashboard
    Routes.EnvelopeDetailRoute -> Routes.Envelopes
    Routes.MonthSetup -> Routes.Envelopes
    Routes.Extra -> Routes.Dashboard
    // الإعدادات opens from the gear in الرئيسية's header, so الرئيسية stays lit.
    Routes.Settings -> Routes.Dashboard
    Routes.Reports -> Routes.Reports
    Routes.Income -> Routes.Dashboard
    Routes.About -> Routes.Dashboard
    Routes.Privacy -> Routes.Dashboard
    Routes.Terms -> Routes.Dashboard
    Routes.LegacyImport -> Routes.Dashboard
    Routes.AppLock -> Routes.Dashboard
    Routes.YearReport -> Routes.Dashboard
    Routes.MonthDetailRoute -> Routes.History
    Routes.MonthsHistory -> Routes.History
    else -> route
}

/**
 * The bar the approved design asks for: الرئيسية · الأظرف · **+** · التقارير · الحركات.
 * الأون لاين left the bar: it is a monthly errand, not a place he lives in, and its entry is
 * the «الالتزامات أون لاين» row in الإعدادات.
 */
private val bottomDestinations = listOf(
    BottomDestination(Routes.Dashboard, R.string.dashboard, Icons.Filled.Home),
    BottomDestination(Routes.Envelopes, R.string.envelopes, Icons.AutoMirrored.Filled.List),
    BottomDestination(Routes.Reports, R.string.reports_title, Icons.Filled.BarChart),
    BottomDestination(Routes.History, R.string.history, Icons.Filled.History)
)

/**
 * App shell: navy app bar, bottom navigation and the settings shortcut.
 * Split out of [HazmnyNavHost] so a single screen can be rendered inside the
 * real shell off-device (see DashboardScreenshotTest).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HazmnyScaffold(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit = {},
    /** The dashboard's add action: the sheet. Null keeps the old مصروف إضافي route. */
    onAdd: (() -> Unit)? = null,
    /**
     * The system navigation area the bottom bar must clear. Defaults to the real
     * inset; a still passes a number so every screen's still agrees with a device.
     */
    bottomInset: Dp? = null,
    /**
     * A screen whose name lives in its own data, like an envelope's, hands the bar its
     * title here; the route alone cannot know it. Null means the route decides.
     */
    titleOverride: String? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    // A tab screen offers the settings shortcut; anything else is somewhere you
    // navigated into, so it offers the way back instead.
    val isTab = bottomDestinations.any { it.route == currentRoute }
    Scaffold(
        topBar = {
            // الرئيسية carries its own header: monogram, name, welcome and the way into
            // الإعدادات. Every other screen keeps the plain title bar.
            if (currentRoute == Routes.Dashboard) {
                DashboardHeader(onSettings = { onNavigate(Routes.Settings) })
            } else CenterAlignedTopAppBar(
                title = {
                    Text(titleOverride ?: stringResource(titleFor(currentRoute)))
                },
                // The header carries the gradient: navy at the reading start, deeper at the
                // far edge. The container itself is transparent so this shows through.
                modifier = Modifier.background(
                    Brush.verticalGradient(listOf(HazmnyColors.NavyPrimary, HazmnyColors.NavyDeep))
                ),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                navigationIcon = {
                    if (!isTab) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    }
                },
                actions = {
                    if (isTab) {
                        IconButton(onClick = { onNavigate(Routes.Settings) }) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.settings)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            // The bar owns its own silhouette (GooeyNavBar): no Material
            // NavigationBar underneath it, or the gooey edge would sit on a
            // second bar's rectangle.
            GooeyNavBar(
                tabs = bottomDestinations.map {
                    NavTab(route = it.route, icon = it.icon, labelRes = it.labelRes)
                },
                // A nested screen keeps its parent tab lit; only a screen that belongs
                // to no tab leaves the bar with nothing active.
                currentRoute = activeTabFor(currentRoute),
                onNavigate = onNavigate,
                bottomInset = bottomInset,
                // The dashboard's add action lives in the bar's middle slot. Until the
                // add-transaction sheet exists it opens مصروف إضافي, the one standalone
                // entry the app has today.
                // One add, everywhere: the sheet is the app's single way to record a spend,
                // so the middle of the bar carries it on every tab.
                onAdd = onAdd ?: { onNavigate(Routes.Extra) }
            )
        },
        content = { inner ->
            // What the bar actually draws, from the one place that knows: the surface, the
            // bubble's rise and the system inset under it. The Scaffold's own measurement is
            // used when it is bigger, never when it is smaller - a screen's last row must
            // clear the bar on every phone, whatever inset the window reports.
            val screenWidth = LocalConfiguration.current.screenWidthDp.dp
            val systemInset = bottomInset ?: WindowInsets.navigationBars
                .asPaddingValues()
                .calculateBottomPadding()
            val reserved = GooeyNavGeometry.totalHeight(screenWidth, systemInset)
            val safe = PaddingValues(
                start = inner.calculateStartPadding(LocalLayoutDirection.current),
                end = inner.calculateEndPadding(LocalLayoutDirection.current),
                top = inner.calculateTopPadding(),
                bottom = maxOf(inner.calculateBottomPadding(), reserved)
            )
            content(safe)
        }
    )
}

@Composable
fun HazmnyNavHost(quickAddSignal: Int = 0, openMonthSheetSignal: Int = 0) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.hierarchy?.firstOrNull { it.route != null }?.route

    // The add sheet and the counter that tells the dashboard to re-read after a save.
    var showAddSheet by remember { mutableStateOf(false) }
    // Which envelope the sheet opens on. Set only when the sheet is started from an
    // envelope's own screen, so the entry is counted against that envelope; null means
    // the sheet opens on whatever it last used, which is the plain add from the bar.
    var addSheetEnvelopeId by remember { mutableStateOf<Long?>(null) }
    // The launcher's long-press shortcut asks for the sheet directly; the app still came
    // through its own lock before this composable was built.
    LaunchedEffect(quickAddSignal) {
        if (quickAddSignal > 0) {
            addSheetEnvelopeId = null
            showAddSheet = true
        }
    }
    var savedCount by remember { mutableIntStateOf(0) }
    // Held here, outside every lambda, because the widget refresh runs from a callback that
    // is not itself composable.
    val widgetContext = LocalContext.current.applicationContext

    // A screen can name the bar from its own data; leaving it clears the name again, so a
    // stale envelope name cannot follow him onto another screen.
    var barTitle by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentRoute) {
        barTitle = null
        // For the crash note: the crash he reported left a stack with no line of our own
        // code in it, so the note now records which screen was on top.
        ScreenTrace.onRoute(currentRoute)
    }

    HazmnyScaffold(
        currentRoute = currentRoute,
        onNavigate = { route -> navController.navigateToTab(route) },
        onBack = { navController.popBackStack() },
        onAdd = {
            addSheetEnvelopeId = null
            showAddSheet = true
        },
        titleOverride = barTitle
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Dashboard,
            modifier = Modifier.padding(innerPadding),
            // DESIGN-MOTION.md §4: tabs fade and lift a little, nothing linear.
            enterTransition = {
                fadeIn(tween(HazmnyMotion.ScreenDuration)) +
                    slideInVertically(
                        animationSpec = tween(HazmnyMotion.ScreenDuration),
                        initialOffsetY = { it / 24 }
                    )
            },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = {
                fadeOut(tween(200)) +
                    slideOutVertically(
                        animationSpec = tween(HazmnyMotion.ScreenDuration),
                        targetOffsetY = { it / 24 }
                    )
            }
        ) {
            composable(Routes.Dashboard) {
                DashboardRoute(
                    onEnvelopeClick = { id -> navController.navigate(Routes.envelopeDetail(id)) },
                    onSeeAllEnvelopes = { navController.navigateToTab(Routes.Envelopes) },
                    onAddMonth = { navController.navigate(Routes.onboarding(1)) },
                    onOpenSetupStep = { step -> navController.navigate(Routes.onboarding(step)) },
                    onRecordFirstExpense = { showAddSheet = true },
                    // الشريط السريع: نفس اللي الزرار العايم بيعمله، والبحث في الحركات،
                    // والنسخة الاحتياطية بتفتح الإعدادات على قسمها.
                    onAddExpense = { showAddSheet = true },
                    onOpenSearch = { navController.navigateToTab(Routes.History) },
                    onOpenBackup = { navController.navigate(Routes.settingsBackup()) },
                    onOpenClosedMonth = { monthId -> navController.navigate(Routes.monthDetail(monthId)) },
                    onOpenExtra = { navController.navigate(Routes.Extra) },
                    onOpenCard = { navController.navigate(Routes.CardDetail) },
                    onOpenWallets = { navController.navigate(Routes.Wallets) },
                    // مصروف الشهر بيفتح تبويب التاريخ، وهو نفسه شاشة المعاملات: بيفتح على
                    // الشهر الحالي من غير فلتر، مش قايمة مفلترة أو فاضية.
                    onOpenTransactions = { navController.navigateToTab(Routes.History) },
                    onOpenInstallments = { navController.navigateToTab(Routes.Installments) },
                    onOpenMonthObligations = { navController.navigate(Routes.MonthObligations) },
                    refreshKey = savedCount,
                    openMonthSheetSignal = openMonthSheetSignal
                )
            }
            composable(Routes.MonthSetup) {
                MonthSetupRoute(
                    onMonthStarted = { navController.navigateToTab(Routes.Dashboard) }
                )
            }
            // A destination of its own, next to the others: nested inside MonthSetup it was not
            // in the graph at all, so every «إضافة شهر» and every checklist row threw
            // "destination ... cannot be found" and the wizard could never be opened.
            composable(
                route = Routes.OnboardingRoute,
                arguments = listOf(navArgument("step") { type = NavType.IntType; defaultValue = 1 })
            ) { entry ->
                OnboardingRoute(
                    startStep = entry.arguments?.getInt("step") ?: 1,
                    onFinished = {
                        navController.navigate(Routes.Dashboard) {
                            popUpTo(Routes.Dashboard) { inclusive = true }
                        }
                    }
                )
            }
            composable(Routes.Envelopes) {
                EnvelopesRoute(
                    onEnvelopeClick = { id -> navController.navigate(Routes.envelopeDetail(id)) },
                    onAddMonth = { navController.navigateToTab(Routes.MonthSetup) }
                )
            }
            composable(
                route = Routes.EnvelopeDetailRoute,
                arguments = listOf(navArgument("monthEnvelopeId") { type = NavType.LongType }),
                enterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(HazmnyMotion.ScreenDuration)
                    )
                },
                popExitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(HazmnyMotion.ScreenDuration)
                    )
                }
            ) { entry ->
                EnvelopeDetailRoute(
                    monthEnvelopeId = entry.arguments?.getLong("monthEnvelopeId") ?: 0L,
                    reloadKey = savedCount,
                    // The envelope's own add button opens the one add sheet with this
                    // envelope already chosen, so the entry lands in the envelope he is
                    // looking at instead of in whichever one the sheet last had.
                    onAddExpense = {
                        addSheetEnvelopeId = entry.arguments?.getLong("monthEnvelopeId") ?: 0L
                        showAddSheet = true
                    },
                    onTitle = { barTitle = it },
                    onDeleted = { navController.popBackStack() }
                )
            }
            composable(Routes.LegacyImport) {
                LegacyImportRoute(onDone = { navController.popBackStack() })
            }
            composable(Routes.AppLock) {
                AppLockScreen(onBack = { navController.popBackStack() })
            }
            // التقارير had the same hole as مصادر الدخل: a route, a pill on الرئيسية that
            // navigates to it, and no destination. ReportsRoute was written and never wired.
            composable(Routes.MonthObligations) {
                com.majek.hazmny.ui.obligations.MonthObligationsRoute(
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.CardDetail) {
                com.majek.hazmny.ui.cards.CardDetailRoute(
                    onBack = { navController.popBackStack() },
                    onAddObligation = { navController.navigateToTab(Routes.Online) },
                    // تسجيل قسط من نفس الشاشة: كان مفيش غير «إضافة التزام» اللي بتوديه
                    // لفورم الأون لاين اللي مفيهوش عدد شهور، فالقسط ماكانش بيتسجل قسط.
                    onAddInstallment = { navController.navigateToTab(Routes.Installments) }
                )
            }
            composable(Routes.Cards) {
                CardsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.Reports) {
                ReportsRoute(onOpenYearReport = { navController.navigate(Routes.YearReport) })
            }
            composable(Routes.YearReport) {
                YearReportRoute()
            }
            // مصادر الدخل opens from الإعدادات. The route and the navigate call existed with
            // no destination behind them, so tapping it threw IllegalArgumentException and
            // took the app down. NavRoutesCoverageTest now fails the build if that returns.
            composable(Routes.Wallets) {
                WalletsRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.Income) {
                IncomeRoute(locale = LocalConfiguration.current.locales[0])
            }
            composable(Routes.About) {
                val context = LocalContext.current
                AboutScreen(
                    onOpenGithub = { context.openUrl(AboutLinks.GitHub) },
                    onOpenWhatsApp = { context.openUrl(AboutLinks.WhatsApp) },
                    onOpenProject = { context.openUrl(AboutLinks.Project) }
                )
            }
            // The full policy opens in the browser: the app asks for no internet permission,
            // so the page is never loaded inside it.
            composable(Routes.Privacy) {
                val context = LocalContext.current
                PrivacyScreen(
                    onOpenFullPolicy = { context.openUrl(LegalLinks.PrivacyPolicy) }
                )
            }
            composable(Routes.Terms) {
                TermsScreen()
            }
            composable(Routes.Online) {
                OnlineRoute(onOpenInstallments = { navController.navigate(Routes.Installments) })
            }
            composable(Routes.Installments) {
                InstallmentsRoute()
            }
            composable(Routes.Extra) {
                ExtraRoute()
            }
            // التاريخ is المعاملات now: the month's spends with their filters. The months
            // list it used to show lives one step in, behind "السجل الكامل".
            composable(Routes.History) {
                TransactionsRoute(onOpenMonths = { navController.navigate(Routes.MonthsHistory) })
            }
            composable(Routes.MonthsHistory) {
                HistoryRoute(onOpenMonth = { monthId ->
                    navController.navigate(Routes.monthDetail(monthId))
                })
            }
            composable(
                route = Routes.MonthDetailRoute,
                arguments = listOf(navArgument("monthId") { type = NavType.LongType })
            ) { entry ->
                MonthDetailRoute(
                    monthId = entry.arguments?.getLong("monthId") ?: 0L
                )
            }
            composable(
                route = Routes.Settings + "?focus={focus}",
                arguments = listOf(
                    navArgument("focus") { type = NavType.StringType; defaultValue = "" }
                ),
                enterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(HazmnyMotion.ScreenDuration)
                    )
                },
                popExitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(HazmnyMotion.ScreenDuration)
                    )
                }
            ) { entry ->
                SettingsRoute(
                    focusBackup = entry.arguments?.getString("focus") == "backup",
                    onOpenOnline = { navController.navigateToTab(Routes.Online) },
                    onOpenAbout = { navController.navigate(Routes.About) },
                    onOpenPrivacy = { navController.navigate(Routes.Privacy) },
                    onOpenTerms = { navController.navigate(Routes.Terms) },
                    onOpenIncome = { navController.navigate(Routes.Income) },
                    onOpenWallets = { navController.navigate(Routes.Wallets) },
                    onOpenLegacyImport = { navController.navigate(Routes.LegacyImport) },
                    onOpenMonthSetup = { navController.navigateToTab(Routes.MonthSetup) },
                    onOpenAppLock = { navController.navigate(Routes.AppLock) }
                )
            }
        }
        if (showAddSheet) {
            AddTransactionRoute(
                initialEnvelopeId = addSheetEnvelopeId,
                onDismiss = {
                    showAddSheet = false
                    addSheetEnvelopeId = null
                },
                onSaved = {
                    showAddSheet = false
                    addSheetEnvelopeId = null
                    savedCount += 1
                    // The home-screen widget is repainted now, not only when he leaves the app:
                    // a figure he just changed should never be stale on his home screen.
                    com.majek.hazmny.ui.widget.MonthWidget.refresh(widgetContext)
                }
            )
        }
    }
}

/** Wires the dashboard ViewModel to the stateless screen. */
@Composable
private fun DashboardRoute(
    onEnvelopeClick: (Long) -> Unit,
    onSeeAllEnvelopes: () -> Unit,
    onAddMonth: () -> Unit,
    onOpenExtra: () -> Unit = {},
    onOpenSetupStep: (Int) -> Unit = {},
    onRecordFirstExpense: () -> Unit = {},
    onAddExpense: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenClosedMonth: (Long) -> Unit = {},
    onOpenCard: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenTransactions: () -> Unit = {},
    onOpenInstallments: () -> Unit = {},
    onOpenMonthObligations: () -> Unit = {},
    refreshKey: Int = 0,
    openMonthSheetSignal: Int = 0
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    // A saved spend lands in the database, not in this ViewModel's state: re-read it.
    LaunchedEffect(refreshKey) {
        if (refreshKey > 0) viewModel.refresh()
    }

    // The dashboard is a tab and keeps its ViewModel, so a month created from another
    // screen would leave it saying «لا توجد بيانات» until the app was reopened. Every time
    // it comes back to the front it reads the database again, without flashing a spinner.
    val dashboardLifecycle = LocalLifecycleOwner.current
    DisposableEffect(dashboardLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshSilently()
        }
        dashboardLifecycle.lifecycle.addObserver(observer)
        onDispose { dashboardLifecycle.lifecycle.removeObserver(observer) }
    }

    // Closing the setup card is the one piece of it that is not in the database.
    var setupDismissed by remember { mutableStateOf(SetupPrefs.isDismissed(context)) }
    var showMonthSheet by remember { mutableStateOf(false) }

    // The payday notice asks about the new month, so its tap lands on the sheet that starts one.
    LaunchedEffect(openMonthSheetSignal) {
        if (openMonthSheetSignal > 0) showMonthSheet = true
    }

    DashboardScreen(
        state = state.copy(setup = state.setup.copy(dismissed = setupDismissed)),
        locale = locale,
        onEnvelopeClick = onEnvelopeClick,
        onSeeAllEnvelopes = onSeeAllEnvelopes,
        onAddMonth = onAddMonth,
        onOpenExtra = onOpenExtra,
        onPeriodChange = viewModel::setPeriod,
        onOpenCard = onOpenCard,
        onOpenWallets = onOpenWallets,
        onOpenTransactions = onOpenTransactions,
        onOpenInstallments = onOpenInstallments,
        onOpenSetupStep = onOpenSetupStep,
        onRecordFirstExpense = { onRecordFirstExpense() },
        onAddExpense = { onAddExpense() },
        onOpenSearch = { onOpenSearch() },
        onOpenBackup = { onOpenBackup() },
        onDismissSetup = {
            SetupPrefs.setDismissed(context, true)
            setupDismissed = true
        },
        onOpenMonthSheet = { showMonthSheet = true },
        // كارت «التزامات الشهر» في الداشبورد كان بياخد الافتراضي الفاضي، فالضغط عليه
        // مايعملش حاجة خالص. ده اللي كان بيخلي الصفحة «مش بتفتح».
        onOpenMonthObligations = onOpenMonthObligations,
        // «ابدأ شهر جديد» في بوب اب آخر الشهر: بيعمل الشهر على طول بأظرف الشهر اللي فات
        // ونفس التوزيعة، من غير ما يمشي لإعداد الشهر — الشكل المعتمد زرار واحد بس.
        onStartNewMonth = viewModel::startNextMonth,
        onRetry = viewModel::refresh
    )

    if (showMonthSheet) {
        MonthSheet(
            currentMonth = state.month,
            currentYear = state.year,
            currentPeriodStart = state.periodStart,
            currentPeriodEnd = state.periodEnd,
            closedMonths = state.closedMonths,
            locale = locale,
            onOpenClosedMonth = { monthId ->
                showMonthSheet = false
                onOpenClosedMonth(monthId)
            },
            // نفس اللي بوب اب آخر الشهر بيعمله بالظبط: دالة واحدة، مفيش نسخة تانية.
            // قبل كده كان بينادي بارامتر جاي من الـ NavGraph بلامبدا فاضية، فالزرار
            // كان بيقفل الشيت وبس.
            onStartNewMonth = {
                showMonthSheet = false
                viewModel.startNextMonth()
            },
            onDismiss = { showMonthSheet = false }
        )
    }
}

/** Wires the settings ViewModel to the settings screen. */
@Composable
private fun SettingsRoute(
    focusBackup: Boolean = false,
    onOpenOnline: () -> Unit,
    onOpenIncome: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenLegacyImport: () -> Unit = {},
    onOpenAppLock: () -> Unit = {},
    onOpenMonthSetup: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    SettingsRouteContent(
        focusBackup = focusBackup,
        onOpenIncome = onOpenIncome,
        onOpenWallets = onOpenWallets,
        onOpenAbout = onOpenAbout,
        onOpenPrivacy = onOpenPrivacy,
        onOpenTerms = onOpenTerms,
        onOpenLegacyImport = onOpenLegacyImport,
        onOpenAppLock = onOpenAppLock,
        onOpenMonthSetup = onOpenMonthSetup,
        viewModel = viewModel,
        state = state,
        onOpenOnline = onOpenOnline
    )
}

/** Wires تقرير السنة to its ViewModel. */
@Composable
private fun YearReportRoute() {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: YearReportViewModel =
        viewModel(factory = YearReportViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()
    YearReportScreen(state = state, locale = locale)
}

/** Wires التقارير to its ViewModel. */
@Composable
private fun ReportsRoute(onOpenYearReport: () -> Unit = {}) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: ReportsViewModel = viewModel(factory = ReportsViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    ReportsScreen(
        state = state,
        onWindowChange = viewModel::setWindow,
        locale = locale,
        onOpenYearReport = onOpenYearReport
    )
}

/** Wires المعاملات to its ViewModel. */
@Composable
private fun TransactionsRoute(onOpenMonths: () -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: TransactionsViewModel =
        viewModel(factory = TransactionsViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    // A tab keeps its ViewModel, so it comes back with the month it loaded last time: starting
    // a new month elsewhere left this screen's header and list a month behind. It re-reads on
    // every return, without a spinner.
    val transactionsLifecycle = LocalLifecycleOwner.current
    DisposableEffect(transactionsLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        transactionsLifecycle.lifecycle.addObserver(observer)
        onDispose { transactionsLifecycle.lifecycle.removeObserver(observer) }
    }

    TransactionsScreen(
        state = state,
        onFilterChange = viewModel::setFilter,
        onOpenMonths = onOpenMonths,
        locale = locale,
        onQueryChange = viewModel::setQuery,
        onEdit = viewModel::openEdit,
        onEditDescription = viewModel::onEditDescription,
        onEditAmount = viewModel::onEditAmount,
        onSaveEdit = viewModel::saveEdit,
        onDismissEdit = viewModel::dismissEdit
    )
}

/** Wires the history ViewModel to the stateless screen. */
@Composable
private fun HistoryRoute(onOpenMonth: (Long) -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    HistoryScreen(
        state = state,
        locale = locale,
        onRetry = viewModel::refresh,
        onOpenMonth = onOpenMonth
    )
}

/** Wires the read-only month detail ViewModel to the stateless screen. */
@Composable
private fun MonthDetailRoute(monthId: Long) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: MonthDetailViewModel = viewModel(
        factory = MonthDetailViewModel.Factory(repository, monthId)
    )
    val state by viewModel.state.collectAsState()

    MonthDetailScreen(
        state = state,
        locale = locale,
        onRetry = viewModel::refresh
    )
}

/** Wires the extra-expenses ViewModel to the stateless screen. */
@Composable
private fun ExtraRoute() {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: ExtraViewModel = viewModel(factory = ExtraViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    ExtraScreen(
        state = state,
        locale = locale,
        onRetry = viewModel::refresh,
        onAdd = viewModel::openNew,
        onOpen = viewModel::open,
        onDismissSheet = viewModel::dismissSheet,
        onDescriptionChange = viewModel::onDescriptionChange,
        onAmountChange = viewModel::onAmountChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onUndoDelete = viewModel::undoDelete
    )
}

/** Wires the onboarding ViewModel to the stateless wizard. */
@Composable
private fun OnboardingRoute(startStep: Int, onFinished: () -> Unit) {
    val context = LocalContext.current
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Factory(repository))
    OnboardingScreen(viewModel = viewModel, startStep = startStep, onFinished = onFinished)
}

/** Wires the month setup ViewModel to the stateless screen. */
@Composable
private fun MonthSetupRoute(onMonthStarted: () -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: MonthSetupViewModel = viewModel(
        factory = MonthSetupViewModel.Factory(
            repository,
            com.majek.hazmny.data.prefs.PrefsRolloverStore(context)
        )
    )
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.savedMonthId) {
        if (state.savedMonthId != null) {
            viewModel.consumeSavedMonth()
            com.majek.hazmny.ui.widget.MonthWidget.refresh(context)
            onMonthStarted()
        }
    }

    MonthSetupScreen(
        locale = locale,
        state = state,
        onSalaryChange = viewModel::onSalaryChange,
        onPaydayChange = viewModel::onPaydayChange,
        onPaydayStep = viewModel::onPaydayStep,
        onAllocationChange = viewModel::onAllocationChange,
        onCopyPrevious = viewModel::copyPreviousSettings,
        onCarryOverChange = viewModel::setCarryOver,
        onStartMonth = viewModel::startMonth,
        onRetry = viewModel::load,
        onAddEnvelope = { viewModel.openEnvelopeSheet(null) },
        onEditEnvelope = { id -> viewModel.openEnvelopeSheet(id) },
        onEnvelopeNameChange = viewModel::onEnvelopeNameChange,
        onSaveEnvelope = viewModel::saveEnvelope,
        onDeleteEnvelope = viewModel::deleteEnvelope,
        onDismissEnvelopeSheet = viewModel::dismissEnvelopeSheet
    )
}

/** Wires the envelopes ViewModel to the stateless screen. */
@Composable
private fun EnvelopesRoute(
    onEnvelopeClick: (Long) -> Unit,
    onAddMonth: () -> Unit
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: EnvelopesViewModel = viewModel(factory = EnvelopesViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()

    // The tab keeps its ViewModel while he is inside an envelope, so a بند he adds or deletes
    // there never reached the cards: they kept the figure from before. Coming back re-reads.
    val tabLifecycle = LocalLifecycleOwner.current
    DisposableEffect(tabLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshSilently()
        }
        tabLifecycle.lifecycle.addObserver(observer)
        onDispose { tabLifecycle.lifecycle.removeObserver(observer) }
    }

    EnvelopesScreen(
        state = state,
        locale = locale,
        // Debug builds can draw the three other shapes so they can be photographed; the
        // shipped build keeps the floating button until he picks one.
        // The shape he picked. A debug build can still draw the other three so they can be
        // photographed for the record.
        addStyle = if (com.majek.hazmny.BuildConfig.DEBUG) {
            com.majek.hazmny.ui.envelopes.EnvelopeAddStylePrefs.read(context)
        } else {
            com.majek.hazmny.ui.envelopes.EnvelopeAddStyle.ListCardAndHeader
        },
        onEnvelopeClick = onEnvelopeClick,
        onAddMonth = onAddMonth,
        onRetry = viewModel::refresh,
        onToggleEditMode = viewModel::toggleEditMode,
        onOpenAddSheet = viewModel::openAddSheet,
        onEditTemplate = viewModel::openEditSheet,
        onMoveTemplate = viewModel::moveTemplate,
        onRestoreTemplate = viewModel::restoreTemplate,
        onDismissSheet = viewModel::dismissSheet,
        onNameChange = viewModel::onNameChange,
        onIconSelect = viewModel::onIconSelect,
        onColorSelect = viewModel::onColorSelect,
        onKindSelect = viewModel::onKindSelect,
        onAmountChange = viewModel::onAmountChange,
        onUseItemSum = viewModel::useItemSum,
        onSaveTemplate = viewModel::saveTemplate,
        onDeleteTemplate = viewModel::deleteTemplate
    )
}

/** Wires the online ViewModel to the stateless screen. */
@Composable
private fun OnlineRoute(onOpenInstallments: () -> Unit = {}) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: OnlineViewModel =
        viewModel(factory = OnlineViewModel.Factory(repository, context.applicationContext))
    val state by viewModel.state.collectAsState()

    OnlineScreen(
        state = state,
        locale = locale,
        onTogglePaid = viewModel::togglePaid,
        onRetry = viewModel::refresh,
        onAddObligation = viewModel::openNewObligation,
        onOpenObligation = viewModel::openObligation,
        onDismissSheet = viewModel::dismissSheet,
        onNameChange = viewModel::onNameChange,
        onAmountChange = viewModel::onAmountChange,
        onCategoryChange = viewModel::onCategoryChange,
        onToolChange = viewModel::onToolChange,
        onSaveObligation = viewModel::saveObligation,
        onReminderToggle = viewModel::toggleReminder,
        onEnvelopeChange = viewModel::onEnvelopeChange,
        onReminderDate = viewModel::setReminderDate,
        onReminderTime = viewModel::setReminderTime,
        onUndoDelete = viewModel::undoDelete,
        onDeleteObligation = viewModel::deleteObligation,
        onOpenInstallments = onOpenInstallments
    )
}

/** Wires the purchases-card ViewModel to the stateless screen. */
@Composable
private fun InstallmentsRoute() {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: InstallmentsViewModel =
        viewModel(factory = InstallmentsViewModel.Factory(repository))
    val state by viewModel.state.collectAsState()
    // A new installment is paid with the purchases card by definition.
    val purchasesCard = stringResource(R.string.purchases_card_tool)

    InstallmentsScreen(
        state = state,
        locale = locale,
        onRetry = viewModel::refresh,
        onAdd = viewModel::openNew,
        onOpen = viewModel::open,
        onDismissSheet = viewModel::dismissSheet,
        onNameChange = viewModel::onNameChange,
        onAmountChange = viewModel::onAmountChange,
        onMonthsChange = viewModel::onMonthsChange,
        onStartMonthChange = viewModel::onStartMonthChange,
        onSave = { viewModel.save(purchasesCard) },
        onDelete = viewModel::delete,
        onUndoDelete = viewModel::undoDelete
    )
}

/** Wires the envelope detail ViewModel to the stateless screen. */
@Composable
private fun EnvelopeDetailRoute(
    monthEnvelopeId: Long,
    reloadKey: Int,
    onAddExpense: () -> Unit,
    onTitle: (String) -> Unit,
    onDeleted: () -> Unit = {}
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val repository = remember {
        HazmnyRepository.getInstance(AppDatabase.getDatabase(context.applicationContext))
    }
    val viewModel: EnvelopeDetailViewModel = viewModel(
        factory = EnvelopeDetailViewModel.Factory(repository, monthEnvelopeId)
    )
    val state by viewModel.state.collectAsState()

    // An entry saved from this screen's own button has to show up here, or the screen keeps
    // saying "مفيش عمليات" while the money has already been counted.
    LaunchedEffect(reloadKey) {
        if (reloadKey > 0) {
            viewModel.refresh()
            // A spend saved here changes the month's figures on the home-screen widget too.
            com.majek.hazmny.ui.widget.MonthWidget.refresh(context)
        }
    }

    // A month can be closed in الإعدادات while this screen is still in the back stack: on the
    // way back it re-reads, so a closed month never offers إضافة مصروف or تعديل الظرف.
    val detailLifecycle = LocalLifecycleOwner.current
    DisposableEffect(detailLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshSilently()
        }
        detailLifecycle.lifecycle.addObserver(observer)
        onDispose { detailLifecycle.lifecycle.removeObserver(observer) }
    }

    // The envelope's own name is the screen's title: the bar says ظرف مصروف البيت, not حزمني.
    LaunchedEffect(state.name) {
        if (state.name.isNotBlank()) onTitle(state.name)
    }

    EnvelopeDetailScreen(
        state = state,
        locale = locale,
        onAddExpense = onAddExpense,
        onRetry = viewModel::refresh,
        onAddItem = viewModel::openNewItem,
        onItemClick = viewModel::openItem,
        onToggleItemPaid = viewModel::toggleItemPaid,
        onToggleRecurringPaid = viewModel::toggleRecurringPaid,
        onCoverShortfall = viewModel::coverShortfall,
        onDismissItemSheet = viewModel::dismissItemSheet,
        onItemNameChange = viewModel::onItemNameChange,
        onItemAmountChange = viewModel::onItemAmountChange,
        onSaveItem = viewModel::saveItem,
        onDeleteItem = viewModel::deleteItem,
        onUndoDelete = viewModel::undoDelete,
        onExpenseClick = viewModel::openExpense,
        onDismissExpenseSheet = viewModel::dismissExpenseSheet,
        onDeleteExpense = viewModel::deleteExpense,
        onEditEnvelope = viewModel::openEditSheet,
        onDismissEditSheet = viewModel::dismissEditSheet,
        onEditNameChange = viewModel::onEditNameChange,
        onEditIconSelect = viewModel::onEditIconSelect,
        onEditColorSelect = viewModel::onEditColorSelect,
        onEditKindSelect = viewModel::onEditKindSelect,
        onEditAmountChange = viewModel::onEditAmountChange,
        onUseItemSum = viewModel::useEditItemSum,
        onSaveEdit = viewModel::saveEdit,
        onDeleteEnvelope = { viewModel.deleteEnvelope(onDeleted) },
        onReconcile = viewModel::openReconcile,
        onDismissReconcile = viewModel::dismissReconcile,
        onReconcileAmountChange = viewModel::onReconcileAmountChange,
        onSaveReconcile = viewModel::saveReconcile
    )
}

/**
 * Temporary body for a screen that is not built yet.
 * Keeps navigation and theming testable without shipping fake data.
 */
@Composable
private fun PlaceholderScreen(@StringRes titleRes: Int, icon: ImageVector) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(R.string.under_construction),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * Navigate between bottom-bar tabs without stacking duplicates.
 *
 * The tabs used to navigate with `saveState`/`restoreState` on the start destination, and on
 * one screen — the month screen opened from السجل الكامل — the tap did nothing at all: the bar
 * was there, the callback fired, and the app stayed put. Popping back to the start destination
 * and pushing the tab plainly always lands somewhere, which matters more than remembering a
 * list's scroll position.
 */
private fun androidx.navigation.NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { inclusive = false }
        launchSingleTop = true
    }
}
