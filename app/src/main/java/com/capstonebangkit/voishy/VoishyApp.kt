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
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Window
import com.capstonebangkit.voishy.components.window
import com.capstonebangkit.voishy.data.Loaded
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
import com.capstonebangkit.voishy.ui.screen.voice.PracticeViewModel
import com.capstonebangkit.voishy.ui.screen.voice.RecordScreen
import com.capstonebangkit.voishy.ui.screen.voice.RecordState
import com.capstonebangkit.voishy.ui.screen.voice.ResultScreen
import com.capstonebangkit.voishy.ui.screen.voice.ResultState
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlinx.coroutines.delay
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

    // Another screen, and above all the microphone, does not hear the example.
    LaunchedEffect(route) { example.stop() }
    if (example.missing.collectAsStateWithLifecycle().value) NoVoice(example::close)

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
                    canScore = offline,
                    onTry = {
                        firstTry = true
                        onboarding.leave()
                    },
                    onLeave = onboarding::leave
                )
            } else if (done == true) {
                Screens(navController, offline, example::say)
                LaunchedEffect(Unit) {
                    if (firstTry) navController.navigate(Screen.Record.of(SentenceRef(0, 0)))
                    firstTry = false
                }
            }
        }
    }
}

@Composable
private fun Screens(
    navController: NavHostController,
    offline: Boolean,
    onExample: (text: String) -> Unit
) = NavHost(navController, startDestination = Screen.Home.route) {
    composable(Screen.Home.route) {
        val model = hiltViewModel<HomeViewModel>()
        OnView(model::load)
        model.state.collectAsStateWithLifecycle().value?.let { state ->
            HomeScreen(
                state,
                onRecord = {
                    state.first?.let {
                        navController.open(Screen.Record.of(it, state.sentences))
                    }
                },
                onExample = { state.sentence?.let(onExample) },
                onAgain = { navController.open(Screen.Record.of(it)) },
                onArticle = { navController.openTab(Screen.Articles) },
                onFilm = { navController.openTab(Screen.Films) }
            )
        }
    }
    practice(navController, onExample)
    articles(navController)
    films(navController)
    composable(Screen.Report.route) {
        val model = hiltViewModel<ReportViewModel>()
        OnView(model::load)
        model.state.collectAsStateWithLifecycle().value?.let { state ->
            ReportScreen(
                state,
                onPractise = { navController.openTab(Screen.Home) },
                onWord = { navController.open(Screen.Record.of(it)) },
                onAbout = { navController.open(Screen.About.route) }
            )
        }
    }
    composable(Screen.About.route) {
        val model = hiltViewModel<ReportViewModel>()
        AboutScreen(offline, onErase = {
            model.erase { navController.popBackStack(Screen.Home.route, inclusive = false) }
        })
    }
}

private fun NavGraphBuilder.practice(
    navController: NavHostController,
    onExample: (text: String) -> Unit
) {
    val place = listOf("article", "number", "of").map {
        navArgument(it) { type = NavType.IntType }
    }

    /** Goes on without the finished recording or result in the history. */
    fun replace(old: Screen, route: String) = navController.navigate(route) {
        popUpTo(old.route) { inclusive = true }
        launchSingleTop = true
    }

    composable(Screen.Record.route, place) { entry ->
        val model = hiltViewModel<PracticeViewModel>()
        var scoring by rememberSaveable { mutableStateOf(false) }
        if (scoring) {
            LaunchedEffect(Unit) {
                delay(1500)
                // Who left while the screen fades out gave the score up.
                if (navController.currentBackStackEntry?.id == entry.id) {
                    replace(Screen.Record, Screen.Result.of(model.sentence, model.of))
                }
            }
        }
        Show(model.state) {
            RecordScreen(
                RecordState(
                    it.sentence,
                    number = model.sentence.number + 1,
                    of = model.of,
                    loudness = Samples.loudness,
                    scoring = scoring
                ),
                onDone = { scoring = true },
                onCancel = { navController.close(Screen.Record) }
            )
        }
    }
    composable(Screen.Result.route, place) {
        val model = hiltViewModel<PracticeViewModel>()
        val here = model.sentence
        Show(model.state) {
            ResultScreen(
                ResultState(
                    it.sentence,
                    Samples.attempt(here.number, it.sentence),
                    meanings = it.meanings,
                    canPlay = true
                ),
                onExample = onExample,
                onYourVoice = {},
                onAgain = { replace(Screen.Result, Screen.Record.of(here, model.of)) },
                onNext = {
                    if (here.number + 1 < model.of) {
                        val next = here.copy(number = here.number + 1)
                        replace(Screen.Result, Screen.Record.of(next, model.of))
                    } else {
                        navController.close(Screen.Result)
                    }
                }
            )
        }
    }
}

private fun NavGraphBuilder.articles(navController: NavHostController) {
    composable(Screen.Articles.route) {
        val model = hiltViewModel<ArticlesViewModel>()
        OnView(model::load)
        model.state.collectAsStateWithLifecycle().value?.let { state ->
            ArticlesScreen(state) { navController.open(Screen.Article.of(it)) }
        }
    }
    composable(
        Screen.Article.route,
        listOf(navArgument("id") { type = NavType.IntType })
    ) {
        val model = hiltViewModel<ArticleViewModel>()
        OnView(model::load)
        Show(model.article) { article ->
            ArticleScreen(article) {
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
                // Comes with the recording.
                onRead = {},
                onLeave = back
            )
        }
    }
}

/** Android's page for voices has no public name, so it can be missing. */
@Composable
private fun NoVoice(onClose: () -> Unit) {
    val context = LocalContext.current
    Ask(
        stringResource(R.string.no_voice),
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

/** The [screen], or why there is none. */
@Composable
internal fun <T> Show(loaded: StateFlow<Loaded<T>?>, screen: @Composable (T) -> Unit) {
    when (val it = loaded.collectAsStateWithLifecycle().value) {
        null -> {}
        is Loaded.Not -> Page { Text(stringResource(it.why.text)) }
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
