package com.capstonebangkit.voishy.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")

    /** The number of a sentence of today, 0 for the one of the onboarding. */
    data object Record : Screen("record/{number}") {
        fun of(number: Int) = "record/$number"
    }

    data object Result : Screen("result/{number}") {
        fun of(number: Int) = "result/$number"
    }

    data object Materials : Screen("materials")
    data object ArticleDetail : Screen("articleDetail/{articleTitle}")
    data object MovieDetail : Screen("movieDetail/{movieId}")
}
