package com.pokemonvintage.tracker.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.pokemonvintage.tracker.ui.screens.carddetail.CardDetailScreen
import com.pokemonvintage.tracker.ui.screens.cardpreview.CardPreviewScreen
import com.pokemonvintage.tracker.ui.screens.dashboard.DashboardScreen
import com.pokemonvintage.tracker.ui.screens.home.HomeScreen
import com.pokemonvintage.tracker.ui.screens.missing.MissingCardsForSetScreen
import com.pokemonvintage.tracker.ui.screens.search.GlobalSearchScreen
import com.pokemonvintage.tracker.ui.screens.setdetail.SetDetailScreen
import com.pokemonvintage.tracker.ui.screens.settings.SettingsScreen
import com.pokemonvintage.tracker.ui.screens.tradables.TradablesScreen
import com.pokemonvintage.tracker.ui.screens.promos.JpPromosScreen
import com.pokemonvintage.tracker.ui.screens.promos.PromosScreen
import com.pokemonvintage.tracker.ui.screens.setanalytics.SetAnalyticsScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Home.route,
    innerPadding: PaddingValues = PaddingValues(0.dp)
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(route = Screen.Home.route) {
            HomeScreen(
                onSetClick = { setId ->
                    navController.navigate(Screen.SetDetail.createRoute(setId))
                },
                onPromosExtrasClick = {
                    navController.navigate(Screen.PromoSubsets.route)
                },
                onJpPromosExtrasClick = {
                    navController.navigate(Screen.JpPromoSubsets.route)
                },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(
            route = Screen.SetDetail.route,
            arguments = listOf(navArgument("setId") { type = NavType.StringType })
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: return@composable
            SetDetailScreen(
                setId = setId,
                onBackClick = { navController.popBackStack() },
                onCardClick = { cardId ->
                    navController.navigate(Screen.CardPreview.createRoute(setId, cardId))
                },
                onCardLongPress = { cardId ->
                    navController.navigate(Screen.CardDetail.createRoute(setId, cardId))
                }
            )
        }

        composable(
            route = Screen.CardPreview.route,
            arguments = listOf(
                navArgument("setId") { type = NavType.StringType },
                navArgument("cardId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: return@composable
            val cardId = backStackEntry.arguments?.getString("cardId") ?: return@composable
            CardPreviewScreen(
                setId = setId,
                cardId = cardId,
                onBackClick = { navController.popBackStack() },
                onCardLongPress = { currentCardId ->
                    navController.navigate(Screen.CardDetail.createRoute(setId, currentCardId))
                }
            )
        }

        composable(
            route = Screen.CardDetail.route,
            arguments = listOf(
                navArgument("setId") { type = NavType.StringType },
                navArgument("cardId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: return@composable
            val cardId = backStackEntry.arguments?.getString("cardId") ?: return@composable
            CardDetailScreen(
                setId = setId,
                cardId = cardId,
                onBackClick = { navController.popBackStack() },
                onDoubleTapToCardView = { currentCardId ->
                    // Navigate to CardPreviewScreen (normal Card View) on double-tap
                    // Pop the current zoomed view first, then navigate
                    navController.popBackStack()
                    navController.navigate(Screen.CardPreview.createRoute(setId, currentCardId))
                }
            )
        }

        composable(route = Screen.Dashboard.route) {
            DashboardScreen(
                onCardClick = { setId, cardId ->
                    navController.navigate(Screen.CardPreview.createRoute(setId, cardId))
                },
                onMissingCardsClick = {
                    navController.navigate(Screen.Tradables.route)
                },
                onTradablesClick = {
                    navController.navigate(Screen.Tradables.route)
                },
                onSetAnalyticsClick = { setId ->
                    navController.navigate(Screen.SetAnalytics.createRoute(setId))
                },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(
            route = Screen.SetAnalytics.route,
            arguments = listOf(navArgument("setId") { type = NavType.StringType })
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: return@composable
            SetAnalyticsScreen(
                setId = setId,
                onBackClick = { navController.popBackStack() },
                onNavigateToHuntList = { huntSetId ->
                    navController.navigate(Screen.MissingCardsForSet.createRoute(huntSetId))
                }
            )
        }

        composable(route = Screen.GlobalSearch.route) {
            GlobalSearchScreen(
                onCardClick = { setId, cardId ->
                    navController.navigate(Screen.CardPreview.createRoute(setId, cardId))
                },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(
            route = Screen.MissingCardsForSet.route,
            arguments = listOf(navArgument("setId") { type = NavType.StringType })
        ) { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: return@composable
            MissingCardsForSetScreen(
                setId = setId,
                onBackClick = { navController.popBackStack() },
                onCardClick = { clickedSetId, cardId ->
                    navController.navigate(Screen.CardPreview.createRoute(clickedSetId, cardId))
                },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(route = Screen.Tradables.route) {
            TradablesScreen(
                onBackClick = null, // No back button when accessed from bottom nav
                onMissingSetClick = { setId ->
                    navController.navigate(Screen.MissingCardsForSet.createRoute(setId))
                },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(route = Screen.PromoSubsets.route) {
            PromosScreen(
                onSubsetClick = { setId ->
                    navController.navigate(Screen.SetDetail.createRoute(setId))
                },
                onBackClick = { navController.popBackStack() },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(route = Screen.JpPromoSubsets.route) {
            JpPromosScreen(
                onSubsetClick = { setId ->
                    navController.navigate(Screen.SetDetail.createRoute(setId))
                },
                onBackClick = { navController.popBackStack() },
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }

        composable(route = Screen.Settings.route) {
            SettingsScreen(
                bottomPadding = innerPadding.calculateBottomPadding()
            )
        }
    }
}
