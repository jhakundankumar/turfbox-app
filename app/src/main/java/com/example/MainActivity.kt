package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import com.example.ui.theme.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.example.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import android.net.Uri
import com.example.data.live.LiveBroadcastManager
import com.example.data.local.AppDatabase
import com.example.data.repository.MatchRepository
import com.example.data.live.Follows
import com.example.data.sync.PhoneSync
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveMatchesScreen
import com.example.ui.screens.FollowedMatchScreen
import com.example.ui.screens.FollowingScreen
import com.example.ui.screens.LiveScoringScreen
import com.example.ui.screens.MatchSetupScreen
import com.example.ui.screens.MyTeamsScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.ReceiveMatchScannerScreen
import com.example.ui.screens.ScorecardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpectatorScoreboardScreen
import com.example.ui.screens.StatsDashboardScreen
import com.example.ui.screens.ScoreRequestDialog
import com.example.ui.screens.SyncConflictDialog
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.screens.TransferMatchSenderScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.GlassBackdrop
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalFloatingBarInset
import com.example.ui.theme.ProSpace
import com.example.ui.theme.ProType
import com.example.ui.theme.LocalTurfScoreColors
import com.example.ui.theme.TurfAppPrefs
import com.example.ui.theme.TurfBoxTheme
import com.example.ui.theme.glassSource
import com.example.ui.theme.isDarkNow
import com.example.ui.theme.isPro
import com.example.ui.theme.pro
import com.example.ui.theme.rememberGlassBackdrop
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.LiveMatchesViewModel
import com.example.ui.viewmodel.PlayersViewModel
import com.example.ui.viewmodel.ScoringViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.SetupViewModel
import com.example.ui.viewmodel.SpectatorScoreboardViewModel
import com.example.ui.viewmodel.TeamsViewModel
import com.example.ui.viewmodel.TournamentDetailViewModel
import com.example.ui.viewmodel.TournamentsViewModel

object Routes {
    const val HOME = "home"
    const val PLAYERS = "players"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val SETUP = "setup"
    const val SETUP_TEXT = "setup_text"
    const val MY_TEAMS = "my_teams"
    const val TOURNAMENTS = "tournaments"
    const val TOURNAMENT_DETAIL = "tournament/{tournamentId}"
    const val SETTINGS = "settings"
    const val SCORING = "scoring/{matchId}"
    const val SCORECARD = "scorecard/{matchId}"
    const val TRANSFER_SEND = "transfer_send/{matchId}"
    const val TRANSFER_RECEIVE = "transfer_receive"
    const val LIVE_MATCHES = "live_matches"
    const val SPECTATOR = "spectator/{hostIp}/{port}"
    const val FOLLOWING = "following"
    const val WATCH = "watch/{page}/{match}"

    fun scoring(matchId: Long) = "scoring/$matchId"
    fun scorecard(matchId: Long) = "scorecard/$matchId"
    fun tournamentDetail(tournamentId: Long) = "tournament/$tournamentId"
    fun watch(page: String, match: String) = "watch/$page/$match"
    fun transferSend(matchId: Long) = "transfer_send/$matchId"
    fun spectator(hostIp: String, port: Int) = "spectator/${Uri.encode(hostIp)}/$port"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = getSharedPreferences("turfbox_prefs", Context.MODE_PRIVATE)
        val initialTheme = AppThemeMode.fromKey(prefs.getString("app_theme_mode", AppThemeMode.NIGHT_STADIUM.storageKey))
        val initialAppPrefs = TurfAppPrefs.load(prefs)
        setContent {
            var currentTheme by remember { mutableStateOf(initialTheme) }
            var appPrefs by remember { mutableStateOf(initialAppPrefs) }
            val isDark = currentTheme.isDarkNow()
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
            TurfBoxTheme(themeMode = currentTheme, appPrefs = appPrefs) {
                TurfBoxApp(
                    currentTheme = currentTheme,
                    appPrefs = appPrefs,
                    onSelectTheme = { newMode ->
                        currentTheme = newMode
                        prefs.edit().putString("app_theme_mode", newMode.storageKey).apply()
                    },
                    onUpdateAppPrefs = { updated ->
                        appPrefs = updated
                        TurfAppPrefs.save(prefs, updated)
                    }
                )
            }
        }
    }
}

@Composable
fun TurfBoxApp(
    currentTheme: AppThemeMode,
    appPrefs: TurfAppPrefs,
    onSelectTheme: (AppThemeMode) -> Unit,
    onUpdateAppPrefs: (TurfAppPrefs) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) {
        val db = AppDatabase.getInstance(context)
        MatchRepository(db.matchDao(), db.playerProfileDao(), db.savedTeamDao(), db.tournamentDao())
    }
    val broadcastManager = remember(context, repository) {
        LiveBroadcastManager.getInstance(context.applicationContext, repository)
    }
    LaunchedEffect(broadcastManager) {
        broadcastManager.restoreIfNeeded()
    }
    val phoneSync = remember(context) { PhoneSync.get(context) }
    remember(context) { Follows.get(context) } // so "Clear all data" reaches it
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(phoneSync, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { phoneSync.runWhileVisible() }
    }
    SyncConflictDialog()
    ScoreRequestDialog()
    val broadcastState by broadcastManager.state.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repository))
    val playersViewModel: PlayersViewModel = viewModel(factory = PlayersViewModel.Factory(repository))
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val playerStats by playersViewModel.playerStats.collectAsStateWithLifecycle()

    val topLevelDestinations = remember {
        listOf(
            TopLevelDestination(Routes.HOME, "Arena", Icons.Filled.Home, Icons.Outlined.Home),
            TopLevelDestination(Routes.PLAYERS, "Players", Icons.Filled.Groups, Icons.Outlined.Groups),
            TopLevelDestination(Routes.HISTORY, "Matches", Icons.Filled.History, Icons.Outlined.History),
            TopLevelDestination(Routes.STATS, "Stats", Icons.Filled.BarChart, Icons.Outlined.BarChart)
        )
    }

    val showChromeNav = currentRoute in setOf(Routes.HOME, Routes.PLAYERS, Routes.HISTORY, Routes.STATS)

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        // Pro floats a glass bar over the content, so lists scroll behind it.
        val glassNav = isPro() && showChromeNav && !useNavRail
        val backdrop = rememberGlassBackdrop()

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showChromeNav && !useNavRail && !glassNav) {
                    FloatingPillBottomBar(
                        destinations = topLevelDestinations,
                        currentRoute = currentRoute,
                        onSelect = ::navigateTopLevel
                    )
                }
            }
        ) { innerPadding ->
            CompositionLocalProvider(
                LocalFloatingBarInset provides if (glassNav) innerPadding.calculateBottomPadding() + 88.dp else 0.dp
            ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (glassNav) Modifier.glassSource(backdrop).background(MaterialTheme.colorScheme.background) else Modifier)
                    .padding(
                        if (glassNav) PaddingValues(top = innerPadding.calculateTopPadding()) else innerPadding
                    )
            ) {
                if (showChromeNav && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            uiState = homeUiState,
                            currentTheme = currentTheme,
                            broadcastState = broadcastState.anyMatch(),
                            onSelectTheme = onSelectTheme,
                            onStartNewMatch = { navController.navigate(Routes.SETUP) },
                            onMatchFromText = { navController.navigate(Routes.SETUP_TEXT) },
                            onOpenTournaments = { navController.navigate(Routes.TOURNAMENTS) },
                            onOpenMyTeams = { navController.navigate(Routes.MY_TEAMS) },
                            onOpenLiveMatch = { matchId -> navController.navigate(Routes.scoring(matchId)) },
                            onOpenLiveMatches = { navController.navigate(Routes.LIVE_MATCHES) },
                            onOpenScorecard = { matchId -> navController.navigate(Routes.scorecard(matchId)) },
                            onOpenPlayers = { navigateTopLevel(Routes.PLAYERS) },
                            onOpenHistory = { navigateTopLevel(Routes.HISTORY) },
                            onOpenStats = { navigateTopLevel(Routes.STATS) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onReceiveMatch = { navController.navigate(Routes.TRANSFER_RECEIVE) }
                        )
                    }

                    composable(Routes.PLAYERS) {
                        PlayersScreen(
                            playerStats = playerStats,
                            viewModel = playersViewModel,
                            onOpenMyTeams = { navController.navigate(Routes.MY_TEAMS) }
                        )
                    }

                    composable(Routes.HISTORY) {
                        HistoryScreen(
                            matches = homeUiState.allMatches,
                            deletedMatches = homeUiState.deletedMatches,
                            onOpenLiveMatch = { matchId -> navController.navigate(Routes.scoring(matchId)) },
                            onOpenScorecard = { matchId -> navController.navigate(Routes.scorecard(matchId)) },
                            onRematch = { matchId, tossWinner, tossDecision ->
                                homeViewModel.createRematch(
                                    matchId = matchId,
                                    tossWinner = tossWinner,
                                    tossDecision = tossDecision
                                ) { newId ->
                                    navController.navigate(Routes.scoring(newId))
                                }
                            },
                            onDeleteMatch = homeViewModel::deleteMatch,
                            onRestoreMatch = homeViewModel::restoreDeletedMatch,
                            onPermanentlyDeleteMatch = homeViewModel::permanentlyDeleteMatch,
                            onEmptyRecycleBin = homeViewModel::emptyRecycleBin,
                            onReceiveMatch = { navController.navigate(Routes.TRANSFER_RECEIVE) },
                            onOpenFollowing = { navController.navigate(Routes.FOLLOWING) },
                            onWatch = { page, match -> navController.navigate(Routes.watch(page, match)) }
                        )
                    }

                    composable(Routes.FOLLOWING) {
                        FollowingScreen(
                            onBack = { navController.popBackStack() },
                            onWatch = { page, match -> navController.navigate(Routes.watch(page, match)) }
                        )
                    }

                    composable(
                        route = Routes.WATCH,
                        arguments = listOf(navArgument("page") { type = NavType.StringType }, navArgument("match") { type = NavType.StringType })
                    ) { entry ->
                        FollowedMatchScreen(
                            page = entry.arguments?.getString("page").orEmpty(),
                            matchId = entry.arguments?.getString("match").orEmpty(),
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.STATS) {
                        StatsDashboardScreen(
                            matches = homeUiState.allMatches,
                            records = homeUiState.turfRecords
                        )
                    }

                    composable(Routes.MY_TEAMS) {
                        val teamsViewModel: TeamsViewModel = viewModel(factory = TeamsViewModel.Factory(repository))
                        val teams by teamsViewModel.teams.collectAsStateWithLifecycle()
                        val profiles by teamsViewModel.profiles.collectAsStateWithLifecycle()
                        MyTeamsScreen(
                            teams = teams,
                            savedProfiles = profiles,
                            viewModel = teamsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.TOURNAMENTS) {
                        val tournamentsViewModel: TournamentsViewModel = viewModel(factory = TournamentsViewModel.Factory(repository))
                        val tournaments by tournamentsViewModel.tournaments.collectAsStateWithLifecycle()
                        val savedTeams by tournamentsViewModel.savedTeams.collectAsStateWithLifecycle()
                        TournamentsScreen(
                            tournaments = tournaments,
                            savedTeams = savedTeams,
                            viewModel = tournamentsViewModel,
                            onBack = { navController.popBackStack() },
                            onOpenTournament = { id -> navController.navigate(Routes.tournamentDetail(id)) }
                        )
                    }

                    composable(
                        route = Routes.TOURNAMENT_DETAIL,
                        arguments = listOf(navArgument("tournamentId") { type = NavType.LongType })
                    ) { entry ->
                        val tournamentId = entry.arguments?.getLong("tournamentId") ?: 0L
                        val detailVm: TournamentDetailViewModel = viewModel(
                            key = "tournament_$tournamentId",
                            factory = TournamentDetailViewModel.Factory(tournamentId, repository)
                        )
                        val snap by detailVm.snapshot.collectAsStateWithLifecycle()
                        TournamentDetailScreen(
                            snapshot = snap,
                            onBack = { navController.popBackStack() },
                            onOpenLiveMatch = { matchId -> navController.navigate(Routes.scoring(matchId)) },
                            onOpenScorecard = { matchId -> navController.navigate(Routes.scorecard(matchId)) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(repository))
                        SettingsScreen(
                            currentTheme = currentTheme,
                            appPrefs = appPrefs,
                            onSelectTheme = onSelectTheme,
                            onUpdateAppPrefs = onUpdateAppPrefs,
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    for (setupRoute in listOf(Routes.SETUP, Routes.SETUP_TEXT)) composable(setupRoute) {
                        val setupViewModel: SetupViewModel = viewModel(factory = SetupViewModel.Factory(repository))
                        LaunchedEffect(Unit) {
                            setupViewModel.applyDefaultRules(
                                overs = appPrefs.defaultOvers,
                                players = appPrefs.defaultPlayersPerSide,
                                masterCount = appPrefs.defaultMasterOversCount,
                                masterMultiplier = appPrefs.defaultMasterMultiplier
                            )
                        }
                        val setupState by setupViewModel.state.collectAsStateWithLifecycle()
                        val savedProfiles by setupViewModel.savedProfiles.collectAsStateWithLifecycle()
                        val savedTeams by setupViewModel.savedTeams.collectAsStateWithLifecycle()

                        MatchSetupScreen(
                            state = setupState,
                            savedProfiles = savedProfiles,
                            savedTeams = savedTeams,
                            viewModel = setupViewModel,
                            onBack = { navController.popBackStack() },
                            onMatchCreated = { matchId ->
                                navController.navigate(Routes.scoring(matchId)) {
                                    popUpTo(setupRoute) { inclusive = true }
                                }
                            },
                            fromText = setupRoute == Routes.SETUP_TEXT
                        )
                    }

                    composable(
                        route = Routes.SCORING,
                        arguments = listOf(navArgument("matchId") { type = NavType.LongType })
                    ) { entry ->
                        val matchId = entry.arguments?.getLong("matchId") ?: 0L
                        val scoringViewModel: ScoringViewModel = viewModel(
                            key = "scoring_$matchId",
                            factory = ScoringViewModel.Factory(matchId, repository)
                        )
                        val uiState by scoringViewModel.uiState.collectAsStateWithLifecycle()

                        LiveScoringScreen(
                            uiState = uiState,
                            viewModel = scoringViewModel,
                            currentTheme = currentTheme,
                            broadcastState = broadcastState.forMatch(matchId),
                            onToggleMakeLive = { broadcastManager.toggleLiveForMatch(matchId) },
                            onWifiDirectPermissionGranted = { broadcastManager.onWifiDirectPermissionGranted() },
                            onClearViewerReports = { broadcastManager.clearViewerReports(matchId) },
                            onSelectTheme = onSelectTheme,
                            onBack = { navController.popBackStack() },
                            onOpenFullScorecard = { id -> navController.navigate(Routes.scorecard(id)) },
                            onTransferMatch = { id -> navController.navigate(Routes.transferSend(id)) },
                            onRematchCreated = { newId ->
                                navController.navigate(Routes.scoring(newId)) {
                                    popUpTo(Routes.HOME) { inclusive = false }
                                }
                            }
                        )
                    }

                    composable(Routes.LIVE_MATCHES) {
                        val liveVm: LiveMatchesViewModel = viewModel(
                            factory = LiveMatchesViewModel.Factory(context.applicationContext)
                        )
                        val liveUiState by liveVm.uiState.collectAsStateWithLifecycle()
                        LiveMatchesScreen(
                            uiState = liveUiState,
                            onBack = { navController.popBackStack() },
                            onRefresh = { liveVm.refreshNow() },
                            onWifiDirectPermissionGranted = { liveVm.onWifiDirectPermissionGranted() },
                            onSelectLanMatch = { hostIp, port ->
                                navController.navigate(Routes.spectator(hostIp, port))
                            },
                            onConnectP2pMatch = { match -> liveVm.connectToP2pMatch(match) },
                            onCancelP2pConnect = { liveVm.cancelP2pConnect() },
                            onConsumeConnectedP2pTarget = { liveVm.consumeConnectedP2pTarget() }
                        )
                    }

                    composable(
                        route = Routes.SPECTATOR,
                        arguments = listOf(
                            navArgument("hostIp") { type = NavType.StringType },
                            navArgument("port") { type = NavType.IntType }
                        )
                    ) { entry ->
                        val rawIp = entry.arguments?.getString("hostIp").orEmpty()
                        val hostIp = Uri.decode(rawIp)
                        val port = entry.arguments?.getInt("port") ?: 0
                        val specVm: SpectatorScoreboardViewModel = viewModel(
                            key = "spectator_${hostIp}_$port",
                            factory = SpectatorScoreboardViewModel.Factory(context.applicationContext, hostIp, port)
                        )
                        val specState by specVm.uiState.collectAsStateWithLifecycle()
                        SpectatorScoreboardScreen(
                            uiState = specState,
                            onBack = { navController.popBackStack() },
                            onRetry = { specVm.retryConnection() }
                        )
                    }

                    composable(
                        route = Routes.TRANSFER_SEND,
                        arguments = listOf(navArgument("matchId") { type = NavType.LongType })
                    ) { entry ->
                        val matchId = entry.arguments?.getLong("matchId") ?: 0L
                        TransferMatchSenderScreen(
                            matchId = matchId,
                            repository = repository,
                            onBack = { navController.popBackStack() },
                            onTransferCompleted = {
                                navController.popBackStack(Routes.HOME, inclusive = false)
                            }
                        )
                    }

                    composable(Routes.TRANSFER_RECEIVE) {
                        ReceiveMatchScannerScreen(
                            repository = repository,
                            onBack = { navController.popBackStack() },
                            onMatchReceived = { newMatchId ->
                                navController.navigate(Routes.scoring(newMatchId)) {
                                    popUpTo(Routes.TRANSFER_RECEIVE) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.SCORECARD,
                        arguments = listOf(navArgument("matchId") { type = NavType.LongType })
                    ) { entry ->
                        val matchId = entry.arguments?.getLong("matchId") ?: 0L
                        val scoringViewModel: ScoringViewModel = viewModel(
                            key = "scorecard_$matchId",
                            factory = ScoringViewModel.Factory(matchId, repository)
                        )
                        val uiState by scoringViewModel.uiState.collectAsStateWithLifecycle()

                        ScorecardScreen(
                            uiState = uiState,
                            currentTheme = currentTheme,
                            onSelectTheme = onSelectTheme,
                            onBack = { navController.popBackStack() },
                            onRematch = { tossWinner, tossDecision ->
                                scoringViewModel.createRematch(
                                    tossWinner = tossWinner,
                                    tossDecision = tossDecision
                                ) { newId ->
                                    navController.navigate(Routes.scoring(newId)) {
                                        popUpTo(Routes.HOME) { inclusive = false }
                                    }
                                }
                            }
                        )
                    }
                }
            }
            }
        }

        if (glassNav) {
            ProBottomBar(topLevelDestinations, currentRoute, ::navigateTopLevel, backdrop, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun ProBottomBar(
    destinations: List<TopLevelDestination>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier
) {
    val t = pro
    GlassPanel(
        backdrop = backdrop,
        shape = RoundedCornerShape(32.dp),
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = ProSpace.m, vertical = ProSpace.s)
            .fillMaxWidth()
    ) {
        Row(Modifier.padding(ProSpace.s), horizontalArrangement = Arrangement.spacedBy(ProSpace.s)) {
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val ink = if (selected) t.accentForeground else t.textPrimary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (selected) t.accent else Color.Transparent)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(dest.route) })
                        .heightIn(min = 56.dp)
                        .padding(top = 6.dp)
                        .testTag("nav_${dest.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(dest.unselectedIcon, null, Modifier.size(24.dp), ink)
                    Text(dest.label, color = ink, style = ProType.caption, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun FloatingPillBottomBar(
    destinations: List<TopLevelDestination>,
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    val scoreColors = LocalTurfScoreColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = scoreColors.navBarBg,
            border = BorderStroke(1.dp, scoreColors.surfaceBorder),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (selected) scoreColors.navActivePill else Color.Transparent)
                            .clickable { onSelect(dest.route) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_${dest.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
