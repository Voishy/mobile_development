package com.capstonebangkit.voishy.navigation

import com.capstonebangkit.voishy.data.SentenceRef

sealed class Screen(val route: String) {
    data object Home : Screen("home")

    /** A sentence, and how many its session has. Article 0 is the sentence of the onboarding. */
    data object Record : Screen("record/{article}/{number}/{of}") {
        fun of(sentence: SentenceRef, of: Int = 1) =
            "record/${sentence.article}/${sentence.number}/$of"
    }

    data object Result : Screen("result/{article}/{number}/{of}") {
        fun of(sentence: SentenceRef, of: Int) = "result/${sentence.article}/${sentence.number}/$of"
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
