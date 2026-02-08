package com.pokemonvintage.tracker.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object SetDetail : Screen("set/{setId}") {
        fun createRoute(setId: String) = "set/$setId"
    }
    object CardPreview : Screen("set/{setId}/card/{cardId}/preview") {
        fun createRoute(setId: String, cardId: String) = "set/$setId/card/$cardId/preview"
    }
    object CardDetail : Screen("set/{setId}/card/{cardId}") {
        fun createRoute(setId: String, cardId: String) = "set/$setId/card/$cardId"
    }
    object Dashboard : Screen("dashboard")
    object MissingCardsForSet : Screen("missing/{setId}") {
        fun createRoute(setId: String) = "missing/$setId"
    }
    object GlobalSearch : Screen("search")
    object Tradables : Screen("tradables")
    object PromoSubsets : Screen("promo_subsets")
    object JpPromoSubsets : Screen("jp_promo_subsets")
    object SetAnalytics : Screen("set/{setId}/analytics") {
        fun createRoute(setId: String) = "set/$setId/analytics"
    }
    object Settings : Screen("settings")
}
