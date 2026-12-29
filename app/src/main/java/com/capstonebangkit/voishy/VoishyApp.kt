package com.capstonebangkit.voishy

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.capstonebangkit.voishy.components.Ask
import com.capstonebangkit.voishy.components.Loading
import com.capstonebangkit.voishy.components.Missing
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Window
import com.capstonebangkit.voishy.components.window
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.navigation.NavItem
import com.capstonebangkit.voishy.navigation.Screen
import com.capstonebangkit.voishy.recording.ExampleVoice
import com.capstonebangkit.voishy.ui.screen.articles.ArticleScreen
import com.capstonebangkit.voishy.ui.screen.articles.ArticleViewModel
import com.capstonebangkit.voishy.ui.screen.articles.ArticlesScreen
import com.capstonebangkit.voishy.ui.screen.articles.ArticlesViewModel
import com.capstonebangkit.voishy.ui.screen.films.EntryScreen
import com.capstonebangkit.voishy.ui.screen.films.EntryViewModel
import com.capstonebangkit.voishy.ui.screen.films.FilmScreen
import com.capstonebangkit.voishy.ui.screen.films.FilmViewModel
import com.capstonebangkit.voishy.ui.screen.films.FilmsScreen
import com.capstonebangkit.voishy.ui.screen.films.FilmsViewModel
import com.capstonebangkit.voishy.ui.screen.home.HomeScreen
import com.capstonebangkit.voishy.ui.screen.home.HomeViewModel
import com.capstonebangkit.voishy.ui.screen.onboarding.OnboardingScreen
import com.capstonebangkit.voishy.ui.screen.onboarding.OnboardingViewModel
import com.capstonebangkit.voishy.ui.screen.report.AboutScreen
import com.capstonebangkit.voishy.ui.screen.report.ReportScreen
import com.capstonebangkit.voishy.ui.screen.report.ReportViewModel
import com.capstonebangkit.voishy.ui.screen.voice.PracticeScreen
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlinx.coroutines.flow.StateFlow

private val TABS = listOf(
    NavItem(R.string.tab_practice, R.drawable.ic_practice, Screen.Home),
    NavItem(R.string.article, R.drawable.ic_article, Screen.Articles),
    NavItem(R.string.film, R.drawable.ic_film, Screen.Films),
    NavItem(R.string.report, R.drawable.ic_report, Screen.Report)
)

@Composable
fun VoishyApp(
    onboarding: OnboardingViewModel = hiltViewModel(),
    example: ExampleVoice = hiltViewModel()
) {
    val offline = BuildConfig.FLAVOR == "offline"
    val done = onboarding.done.collectAsStateWithLifecycle().value
    var firstTry by rememberSaveable { mutableStateOf(false) }
    val navController = rememberNavController()
    val route = navController.currentBackStackEntryAsState().value?.destination?.route

    val tabs = done == true && TABS.any { it.screen.route == route }
    val atBottom = window() == Window.NARROW

    // The example belongs to its screen.
    LaunchedEffect(route) { example.stop() }
    val missing = example.missing.collectAsStateWithLifecycle().value
    val other = example.other.collectAsStateWithLifecycle().value
    if (missing) {
        NoVoice(stringResource(R.string.no_voice), example::close)
    } else if (other != null) {
        val name = stringResource(
            if (other == Region.UK) R.string.british else R.string.australian
        )
        NoVoice(stringResource(R.string.other_voice, name), example::close)
    }

    Surface(
        Modifier.fillMaxSize(),
        color = Voishy.colors.snow,
        contentColor = Voishy.colors.ink
    ) {
        Tabs(tabs, atBottom, route, navController::openTab) {
            if (done == false) {
                OnboardingScreen(
                    offline,
                    // Without a server the online build cannot score.
                    canScore = offline || BuildConfig.SERVER.isNotEmpty(),
                    onTry = {
                        firstTry = true
                        onboarding.leave()
                    },
                    onLeave = onboarding::leave
                )
            } else if (done == true) {
                Screens(navController, offline, example)
                LaunchedEffect(Unit) {
                    if (firstTry) navController.navigate(Screen.Record.of(SentenceRef(0, 0)))
                    firstTry = false
                }
            }
        }
    }
}

@Composable
private fun Screens(navController: NavHostController, offline: Boolean, example: ExampleVoice) =
    NavHost(navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            val model = hiltViewModel<HomeViewModel>()
            OnView(model::load)
            Known(model.state) { state ->
                HomeScreen(
                    state,
                    onRetry = model::load,
                    onRecord = {
                        state.first?.let {
                            navController.open(Screen.Record.of(it, state.sentences))
                        }
                    },
                    onExample = {
                        state.sentence?.let { example.say(it, state.region ?: Region.US) }
                    },
                    onAnother = {
                        example.stop()
                        model.another()
                    },
                    onRegion = {
                        example.stop()
                        model.choose(it)
                    },
                    onAgain = { navController.open(Screen.Record.of(it)) },
                    onArticle = { navController.openTab(Screen.Articles) },
                    onFilm = { navController.openTab(Screen.Films) }
                )
            }
        }
        practice(navController, example)
        articles(navController, example)
        films(navController)
        composable(Screen.Report.route) {
            val model = hiltViewModel<ReportViewModel>()
            OnView(model::load)
            Known(model.state) { state ->
                ReportScreen(
                    state,
                    onRetry = model::load,
                    onPractise = { navController.openTab(Screen.Home) },
                    onWord = { navController.open(Screen.Record.of(it)) },
                    onAbout = { navController.open(Screen.About.route) }
                )
            }
        }
        composable(Screen.About.route) {
            val model = hiltViewModel<ReportViewModel>()
            AboutScreen(
                offline,
                account = BuildConfig.SERVER.isNotEmpty(),
                model.notErased.collectAsStateWithLifecycle().value,
                model.erasing.collectAsStateWithLifecycle().value
            ) {
                model.erase { navController.popBackStack(Screen.Home.route, inclusive = false) }
            }
        }
    }

private fun NavGraphBuilder.practice(navController: NavHostController, example: ExampleVoice) {
    fun practice(screen: Screen, vararg place: Pair<String, NavType<*>>) = composable(
        screen.route,
        place.map { (name, kind) -> navArgument(name) { type = kind } }
    ) {
        PracticeScreen(
            hiltViewModel(),
            onExample = example::say,
            onQuiet = example::stop,
            onLeave = { navController.close(screen) }
        )
    }
    practice(
        Screen.Record,
        "article" to NavType.IntType,
        "number" to NavType.IntType,
        "of" to NavType.IntType
    )
    practice(Screen.Review, "entry" to NavType.LongType)
}

private fun NavGraphBuilder.articles(navController: NavHostController, example: ExampleVoice) {
    composable(Screen.Articles.route) {
        val model = hiltViewModel<ArticlesViewModel>()
        OnView(model::load)
        Known(model.state) { state ->
            ArticlesScreen(state, onRetry = model::load) {
                navController.open(Screen.Article.of(it))
            }
        }
    }
    composable(
        Screen.Article.route,
        listOf(navArgument("id") { type = NavType.IntType })
    ) {
        val model = hiltViewModel<ArticleViewModel>()
        OnView(model::load)
        Show(model.article, onRetry = model::load) { article ->
            ArticleScreen(article, onSay = { example.say(it) }) {
                val sentence = SentenceRef(model.id, it)
                navController.open(Screen.Record.of(sentence, article.sentences.size))
            }
        }
    }
}

private fun NavGraphBuilder.films(navController: NavHostController) {
    composable(Screen.Films.route) {
        val model = hiltViewModel<FilmsViewModel>()
        OnView(model::load)
        Show(model.films) { films ->
            FilmsScreen(films) { navController.open(Screen.Film.of(it)) }
        }
    }
    composable(Screen.Film.route) {
        val model = hiltViewModel<FilmViewModel>()
        OnView(model::load)
        Show(model.state) { state ->
            val slug = state.film.slug
            FilmScreen(
                state,
                onAdd = { navController.open(Screen.Entry.of(slug, 0)) },
                onOpen = { navController.open(Screen.Entry.of(slug, it)) }
            )
        }
    }
    composable(
        Screen.Entry.route,
        listOf(navArgument("id") { type = NavType.LongType })
    ) {
        val model = hiltViewModel<EntryViewModel>()
        val back = { navController.close(Screen.Entry) }
        OnView(model::load)
        Show(model.state) { state ->
            EntryScreen(
                state,
                onSave = { model.save(it, back) },
                onDelete = { model.delete(back) },
                onRead = { navController.open(Screen.Review.of(model.id)) },
                onLeave = back
            )
        }
    }
}

/** Android's page for voices has no public name, so it can be missing. */
@Composable
private fun NoVoice(message: String, onClose: () -> Unit) {
    val context = LocalContext.current
    Ask(
        message,
        stringResource(R.string.open_settings),
        onYes = {
            onClose()
            try {
                context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
            } catch (_: ActivityNotFoundException) {
                context.startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        },
        onNo = onClose
    )
}

/** Loads now and each time the user comes back to the screen. */
@Composable
private fun OnView(load: () -> Unit) = LifecycleStartEffect(Unit) {
    load()
    onStopOrDispose {}
}

/** The [screen], when there is something to show. */
@Composable
private fun <T : Any> Known(state: StateFlow<T?>, screen: @Composable (T) -> Unit) {
    val now = state.collectAsStateWithLifecycle().value
    if (now == null) Page { Loading() } else screen(now)
}

/** The [screen], or why there is none. */
@Composable
internal fun <T> Show(
    loaded: StateFlow<Loaded<T>?>,
    onRetry: (() -> Unit)? = null,
    screen: @Composable (T) -> Unit
) = Known(loaded) {
    when (it) {
        is Loaded.Not -> Page { Missing(it.why, onRetry) }
        is Loaded.Ready -> screen(it.value)
    }
}

/** Two quick taps open a screen once. */
private fun NavHostController.open(route: String) = navigate(route) { launchSingleTop = true }

/** Two quick taps close a screen once. */
private fun NavHostController.close(screen: Screen) {
    popBackStack(screen.route, inclusive = true)
}

private fun NavHostController.openTab(screen: Screen) = navigate(screen.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    restoreState = true
    launchSingleTop = true
}

/** The tabs, if they are [shown], below the screen or beside it. */
@Composable
private fun Tabs(
    shown: Boolean,
    atBottom: Boolean,
    route: String?,
    onOpen: (Screen) -> Unit,
    screen: @Composable () -> Unit
) = Row {
    if (shown && !atBottom) {
        NavigationRail(
            // Large text needs more height than a phone on its side has.
            Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
            containerColor = Voishy.colors.mist
        ) {
            for (tab in TABS) {
                NavigationRailItem(
                    selected = tab.screen.route == route,
                    onClick = { onOpen(tab.screen) },
                    icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                    label = { TabName(tab) },
                    colors = NavigationRailItemDefaults.colors(
                        indicatorColor = Voishy.colors.snow,
                        unselectedIconColor = Voishy.colors.soft,
                        unselectedTextColor = Voishy.colors.soft
                    )
                )
            }
        }
    }
    Column(Modifier.weight(1f)) {
        val used = when {
            !shown -> WindowInsets()
            atBottom -> WindowInsets.navigationBars
            else -> WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
        }
        Box(Modifier.weight(1f).consumeWindowInsets(used)) { screen() }
        if (shown && atBottom) {
            NavigationBar(containerColor = Voishy.colors.snow) {
                for (tab in TABS) {
                    NavigationBarItem(
                        selected = tab.screen.route == route,
                        onClick = { onOpen(tab.screen) },
                        icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                        label = { TabName(tab) },
                        colors = NavigationBarItemDefaults.colors(
                            unselectedIconColor = Voishy.colors.soft,
                            unselectedTextColor = Voishy.colors.soft
                        )
                    )
                }
            }
        }
    }
}

/** Shrinks a little in place of being cut. */
@Composable
private fun TabName(tab: NavItem) = Text(
    stringResource(tab.title),
    style = Voishy.type.small,
    maxLines = 1,
    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 14.sp)
)
