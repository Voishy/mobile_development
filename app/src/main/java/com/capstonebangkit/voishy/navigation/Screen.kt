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

    data object Articles : Screen("articles")
    data object Article : Screen("article/{id}") {
        fun of(id: Int) = "article/$id"
    }

    data object Films : Screen("films")
    data object Film : Screen("film/{slug}") {
        fun of(slug: String) = "film/$slug"
    }

    /** Number 0 is a new entry. */
    data object Entry : Screen("entry/{slug}/{id}") {
        fun of(slug: String, id: Long) = "entry/$slug/$id"
    }

    data object Report : Screen("report")
    data object About : Screen("about")
}
