package com.majek.hazmny.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.majek.hazmny.R
import com.majek.hazmny.theme.HazmnyColors

/** Every route in the app. Feature screens replace the placeholders one by one. */
object Routes {
    const val Dashboard = "dashboard"
    const val MonthSetup = "month_setup"
    const val Envelopes = "envelopes"
    const val EnvelopeDetail = "envelope_detail"
    const val Online = "online"
    const val Installments = "installments"
    const val Extra = "extra"
    const val History = "history"
    const val Settings = "settings"
}

private data class BottomDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.Dashboard, R.string.dashboard, Icons.Filled.Home),
    BottomDestination(Routes.Envelopes, R.string.envelopes, Icons.Filled.List),
    BottomDestination(Routes.Online, R.string.online, Icons.Filled.ShoppingCart),
    BottomDestination(Routes.History, R.string.history, Icons.Filled.DateRange),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HazmnyNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                actions = {
                    IconButton(onClick = { navController.navigateToTab(Routes.Settings) }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                bottomDestinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == destination.route
                    } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navController.navigateToTab(destination.route) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = HazmnyColors.OnlineLight,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = stringResource(destination.labelRes),
                            )
                        },
                        label = { Text(stringResource(destination.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Dashboard,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.Dashboard) {
                PlaceholderScreen(R.string.dashboard, Icons.Filled.Home)
            }
            composable(Routes.MonthSetup) {
                PlaceholderScreen(R.string.month_setup, Icons.Filled.DateRange)
            }
            composable(Routes.Envelopes) {
                PlaceholderScreen(R.string.envelopes, Icons.Filled.List)
            }
            composable(Routes.EnvelopeDetail) {
                PlaceholderScreen(R.string.envelope_detail, Icons.Filled.List)
            }
            composable(Routes.Online) {
                PlaceholderScreen(R.string.online, Icons.Filled.ShoppingCart)
            }
            composable(Routes.Installments) {
                PlaceholderScreen(R.string.installments, Icons.Filled.ShoppingCart)
            }
            composable(Routes.Extra) {
                PlaceholderScreen(R.string.extra_expense, Icons.Filled.ShoppingCart)
            }
            composable(Routes.History) {
                PlaceholderScreen(R.string.history, Icons.Filled.DateRange)
            }
            composable(Routes.Settings) {
                PlaceholderScreen(R.string.settings, Icons.Filled.Settings)
            }
        }
    }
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
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            text = stringResource(R.string.under_construction),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Navigate between bottom-bar tabs without stacking duplicates. */
private fun androidx.navigation.NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
