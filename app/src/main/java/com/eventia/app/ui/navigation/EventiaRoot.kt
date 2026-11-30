package com.eventia.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eventia.app.ui.screens.auth.LoginScreen
import com.eventia.app.ui.screens.auth.RegisterScreen
import com.eventia.app.ui.screens.eventdetail.EventDetailScreen
import com.eventia.app.ui.screens.explore.ExploreScreen
import com.eventia.app.ui.screens.favorites.FavoritesScreen
import com.eventia.app.ui.screens.map.MapScreen
import com.eventia.app.ui.screens.profile.ProfileScreen
import com.eventia.app.ui.screens.splash.SplashScreen
import com.eventia.app.ui.screens.venuedetail.VenueDetailScreen

@Composable
fun EventiaRoot(rootViewModel: RootViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val isOnline by rootViewModel.isOnline.collectAsStateWithLifecycle()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = TopDestination.entries.any { it.route == currentRoute }

    LaunchedEffect(Unit) {
        rootViewModel.sessionExpired.collect {
            navController.navigate(Routes.login(back = true, expired = true)) { launchSingleTop = true }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar) {
                Column {
                    if (!isOnline) OfflineStrip()
                    NavigationBar {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navController.navigateToTop(dest.route) },
                                icon = { Icon(if (selected) dest.selectedIcon else dest.icon, contentDescription = null) },
                                label = { Text(dest.label) },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onLoggedIn = { navController.navigate(Routes.EXPLORE) { popUpTo(navController.graph.id) { inclusive = true } } },
                    onNeedsLogin = { navController.navigate(Routes.login()) { popUpTo(navController.graph.id) { inclusive = true } } },
                )
            }
            composable(
                Routes.LOGIN,
                arguments = listOf(
                    navArgument("back") { type = NavType.BoolType; defaultValue = false },
                    navArgument("expired") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                val back = entry.arguments?.getBoolean("back") ?: false
                LoginScreen(
                    canGoBack = back,
                    sessionExpired = entry.arguments?.getBoolean("expired") ?: false,
                    onSuccess = { navController.finishAuth(back) },
                    onSkip = { navController.navigate(Routes.EXPLORE) { popUpTo(navController.graph.id) { inclusive = true } } },
                    onRegister = { navController.navigate(Routes.register(back)) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                Routes.REGISTER,
                arguments = listOf(navArgument("back") { type = NavType.BoolType; defaultValue = false }),
            ) { entry ->
                val back = entry.arguments?.getBoolean("back") ?: false
                RegisterScreen(
                    onSuccess = {
                        if (back) {
                            // Quitar registro y login: se vuelve a la pantalla que pidió sesión.
                            navController.popBackStack(Routes.LOGIN, inclusive = true)
                        } else {
                            navController.navigate(Routes.EXPLORE) { popUpTo(navController.graph.id) { inclusive = true } }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.EXPLORE) {
                ExploreScreen(
                    onEventClick = { navController.navigate(Routes.event(it)) },
                    onVenueClick = { navController.navigate(Routes.venue(it)) },
                    onGoToFavorites = { navController.navigateToTop(Routes.FAVORITES) },
                )
            }
            composable(Routes.MAP) {
                MapScreen(onEventClick = { navController.navigate(Routes.event(it)) })
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    onEventClick = { navController.navigate(Routes.event(it)) },
                    onExplore = { navController.navigateToTop(Routes.EXPLORE) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onEventClick = { navController.navigate(Routes.event(it)) },
                    onLogin = { navController.navigate(Routes.login(back = true)) },
                )
            }
            composable(
                Routes.EVENT,
                arguments = listOf(navArgument("eventId") { type = NavType.LongType }),
            ) {
                EventDetailScreen(
                    onBack = { navController.popBackStack() },
                    onVenueClick = { navController.navigate(Routes.venue(it)) },
                    onLoginRequired = { navController.navigate(Routes.login(back = true)) },
                    onSeeOtherEvents = { navController.navigateToTop(Routes.EXPLORE) },
                )
            }
            composable(
                Routes.VENUE,
                arguments = listOf(navArgument("venueId") { type = NavType.LongType }),
            ) {
                VenueDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEventClick = { navController.navigate(Routes.event(it)) },
                )
            }
        }
    }
}

private fun NavHostController.navigateToTop(route: String) {
    navigate(route) {
        popUpTo(Routes.EXPLORE) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavHostController.finishAuth(back: Boolean) {
    if (back) {
        popBackStack()
    } else {
        navigate(Routes.EXPLORE) { popUpTo(graph.id) { inclusive = true } }
    }
}

@Composable
private fun OfflineStrip() {
    Surface(color = Color(0xFFFFF4D6), contentColor = Color(0xFF6B4E00)) {
        Text(
            "Sin conexión · algunas funciones no están disponibles",
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        )
    }
}
