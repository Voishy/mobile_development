package com.capstonebangkit.voishy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.capstonebangkit.voishy.navigation.NavItem
import com.capstonebangkit.voishy.navigation.Screen
import com.capstonebangkit.voishy.ui.screen.detail.article.ArticleDetailScreen
import com.capstonebangkit.voishy.ui.screen.detail.movie.MovieDetailScreen
import com.capstonebangkit.voishy.ui.screen.home.HomeScreen
import com.capstonebangkit.voishy.ui.screen.home.HomeState
import com.capstonebangkit.voishy.ui.screen.materials.MaterialsScreen
import com.capstonebangkit.voishy.ui.screen.onboarding.OnboardingScreen
import com.capstonebangkit.voishy.ui.screen.voice.RecordScreen
import com.capstonebangkit.voishy.ui.screen.voice.RecordState
import com.capstonebangkit.voishy.ui.screen.voice.ResultScreen
import com.capstonebangkit.voishy.ui.screen.voice.ResultState
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlinx.coroutines.delay

private val TABS = listOf(
    NavItem(R.string.tab_practice, Screen.Home),
    NavItem(R.string.tab_materials, Screen.Materials)
)

@Composable
fun VoishyApp() {
    // Until the settings are kept, the onboarding is shown at each start.
    var onboarding by rememberSaveable { mutableStateOf(true) }
    var firstTry by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val route = navController.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        containerColor = Voishy.colors.background,
        contentColor = Voishy.colors.ink,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = { if (TABS.any { it.screen.route == route }) Tabs(navController, route) }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding)) {
            if (onboarding) {
                OnboardingScreen(
                    offline = BuildConfig.FLAVOR == "offline",
                    canScore = true,
                    onTry = {
                        firstTry = true
                        onboarding = false
                    },
                    onLeave = { onboarding = false }
                )
            } else {
                Screens(navController)
                LaunchedEffect(Unit) {
                    if (firstTry) navController.navigate(Screen.Record.of(0))
                    firstTry = false
                }
            }
        }
    }
}

@Composable
private fun Screens(navController: NavHostController) {
    val number = listOf(navArgument("number") { type = NavType.IntType })
    val last = Samples.sentences.lastIndex

    /** Goes on without the finished recording or result in the history. */
    fun replace(route: String) = navController.navigate(route) {
        popUpTo(Screen.Home.route)
    }

    fun home() {
        navController.popBackStack(Screen.Home.route, inclusive = false)
    }

    NavHost(navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            HomeScreen(
                HomeState(Samples.sentences[1], "Speaking up in class", "The King's Speech"),
                onRecord = {
                    navController.navigate(Screen.Record.of(1)) { launchSingleTop = true }
                },
                onArticle = { navController.openTab(Screen.Materials) },
                onFilm = { navController.openTab(Screen.Materials) }
            )
        }
        composable(Screen.Record.route, number) { entry ->
            val at = entry.arguments?.getInt("number") ?: 0
            var scoring by rememberSaveable { mutableStateOf(false) }
            if (scoring) {
                LaunchedEffect(Unit) {
                    delay(1500)
                    // Who left while the screen fades out gave the score up.
                    if (navController.currentBackStackEntry?.id == entry.id) {
                        replace(Screen.Result.of(at))
                    }
                }
            }
            RecordScreen(
                RecordState(
                    Samples.sentences[at],
                    number = at,
                    of = if (at == 0) 1 else last,
                    loudness = Samples.loudness,
                    scoring = scoring
                ),
                onDone = { scoring = true },
                onCancel = ::home
            )
        }
        composable(Screen.Result.route, number) { entry ->
            val at = entry.arguments?.getInt("number") ?: 0
            ResultScreen(
                ResultState(Samples.sentences[at], Samples.attempt(at)),
                onAgain = { replace(Screen.Record.of(at)) },
                onNext = {
                    if (at < last) {
                        replace(Screen.Record.of(at + 1))
                    } else {
                        home()
                    }
                }
            )
        }
        composable(Screen.Materials.route) { MaterialsScreen(navController = navController) }
        composable(Screen.ArticleDetail.route) { entry ->
            ArticleDetailScreen(entry.arguments?.getString("articleTitle") ?: "")
        }
        composable(Screen.MovieDetail.route) { entry ->
            MovieDetailScreen(entry.arguments?.getString("movieId") ?: "")
        }
    }
}

private fun NavHostController.openTab(screen: Screen) = navigate(screen.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    restoreState = true
    launchSingleTop = true
}

@Composable
private fun Tabs(navController: NavHostController, route: String?) = FlowRow(
    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.SpaceBetween
) {
    for (tab in TABS) {
        val selected = tab.screen.route == route
        Text(
            stringResource(tab.title),
            Modifier
                .selectable(selected, role = Role.Tab) { navController.openTab(tab.screen) }
                .heightIn(min = 48.dp)
                .padding(8.dp)
                .align(Alignment.CenterVertically),
            style = if (selected) Voishy.type.strong else Voishy.type.body
        )
    }
}
