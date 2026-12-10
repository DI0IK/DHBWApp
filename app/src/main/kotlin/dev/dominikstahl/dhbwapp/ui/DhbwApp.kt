package dev.dominikstahl.dhbwapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.platform.LocalContext
import dev.dominikstahl.dhbwapp.data.local.UserPreferences
import dev.dominikstahl.dhbwapp.data.local.DualisCredentialsManager
import dev.dominikstahl.dhbwapp.data.remote.ApiClient
import dev.dominikstahl.dhbwapp.data.remote.DualisClient
import dev.dominikstahl.dhbwapp.navigation.Screen
import dev.dominikstahl.dhbwapp.navigation.bottomNavItems
import dev.dominikstahl.dhbwapp.ui.dashboard.DashboardScreen
import dev.dominikstahl.dhbwapp.ui.mensa.MensaScreen
import dev.dominikstahl.dhbwapp.ui.more.MoreScreen
import dev.dominikstahl.dhbwapp.ui.onboarding.OnboardingScreen
import dev.dominikstahl.dhbwapp.ui.parking.ParkingScreen
import dev.dominikstahl.dhbwapp.ui.rooms.RoomAvailabilityScreen
import dev.dominikstahl.dhbwapp.ui.settings.SettingsScreen
import dev.dominikstahl.dhbwapp.ui.theme.DhbwAppTheme
import androidx.compose.material3.MaterialTheme
import dev.dominikstahl.dhbwapp.ui.lectures.LecturesScreen
import dev.dominikstahl.dhbwapp.ui.directory.DirectoryScreen
import dev.dominikstahl.dhbwapp.ui.directory.EntityTimetableScreen
import dev.dominikstahl.dhbwapp.ui.dualis.DualisScreen
import dev.dominikstahl.dhbwapp.data.remote.MoodleClient
import dev.dominikstahl.dhbwapp.data.local.MoodleSessionManager
import dev.dominikstahl.dhbwapp.data.repository.MoodleRepository
import dev.dominikstahl.dhbwapp.ui.moodle.MoodleScreen
import dev.dominikstahl.dhbwapp.ui.moodle.MoodleLoginScreen
import dev.dominikstahl.dhbwapp.ui.moodle.MoodleCourseDetailScreen
import dev.dominikstahl.dhbwapp.ui.moodle.MoodleViewModel
import dev.dominikstahl.dhbwapp.ui.moodle.MoodleMaterialScreen
import dev.dominikstahl.dhbwapp.data.local.NextcloudSessionManager
import dev.dominikstahl.dhbwapp.data.remote.NextcloudClient as NextcloudClientRemote
import dev.dominikstahl.dhbwapp.data.repository.NextcloudRepository
import dev.dominikstahl.dhbwapp.ui.nextcloud.NextcloudBrowserScreen
import dev.dominikstahl.dhbwapp.ui.nextcloud.NextcloudLoginScreen
import dev.dominikstahl.dhbwapp.ui.nextcloud.NextcloudViewerScreen
import dev.dominikstahl.dhbwapp.ui.nextcloud.NextcloudViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun OfflineBanner(lastSyncTime: Long?) {
    val formattedTime = remember(lastSyncTime) {
        if (lastSyncTime != null) {
            val instant = Instant.ofEpochMilli(lastSyncTime)
            val dateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault())
            dateTime.format(DateTimeFormatter.ofPattern("dd.MM. HH:mm"))
        } else {
            null
        }
    }

    val semanticColors = dev.dominikstahl.dhbwapp.ui.theme.DhbwTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = semanticColors.warningContainer,
        contentColor = semanticColors.onWarningContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = "Offline",
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (formattedTime != null) "Offline • Datenstand: $formattedTime" else "Offline-Modus",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DhbwFloatingBottomBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                bottomNavItems.forEach { item ->
                    val selected = currentRoute == item.screen.route
                    val pillColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        Color.Transparent
                    }
                    val contentColor = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillColor)
                            .clickable { onNavigate(item.screen) }
                            .padding(horizontal = if (selected) 16.dp else 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        AnimatedVisibility(visible = selected) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DhbwApp(httpClient: HttpClient, userPreferences: UserPreferences) {
    val selectedSite by userPreferences.selectedSite.collectAsState(initial = null)
    val selectedCourse by userPreferences.selectedCourse.collectAsState(initial = null)
    val currentUserType by userPreferences.userType.collectAsState(initial = null)
    val dynamicColorEnabled by userPreferences.dynamicColorEnabled.collectAsState(initial = false)
    val pinnedShortcuts by userPreferences.pinnedShortcuts.collectAsState(initial = setOf("dualis", "rooms", "moodle"))
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val context = LocalContext.current
    val apiClient = remember { ApiClient(httpClient) }
    val dualisClient = remember { DualisClient(httpClient) }
    val dualisCredentialsManager = remember { DualisCredentialsManager(context) }
    val database = remember { dev.dominikstahl.dhbwapp.data.local.db.AppDatabase.getDatabase(context) }
    val timetableRepository = remember { dev.dominikstahl.dhbwapp.data.repository.TimetableRepository(apiClient, database.lectureDao()) }
    val mensaRepository = remember { dev.dominikstahl.dhbwapp.data.repository.MensaRepository(apiClient, database.mensaDao()) }
    val moodleClient = remember { MoodleClient(httpClient) }
    val moodleSessionManager = remember { MoodleSessionManager(context) }
    val moodleRepository = remember { MoodleRepository(moodleClient, database.moodleDao()) }
    val nextcloudHttpClient = remember { HttpClient(OkHttp) { engine { config { followRedirects(true) } } } }
    DisposableEffect(Unit) {
        onDispose { nextcloudHttpClient.close() }
    }
    val nextcloudClient = remember { NextcloudClientRemote(nextcloudHttpClient) }
    val nextcloudSessionManager = remember { NextcloudSessionManager(context) }
    val nextcloudRepository = remember { NextcloudRepository(nextcloudClient, nextcloudSessionManager, database.nextcloudDao()) }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { bottomNavItems.size })

    val isOnline by remember { dev.dominikstahl.dhbwapp.util.NetworkMonitor(context).isOnline }.collectAsState(initial = true)
    
    val lecturesSyncTime by userPreferences.lecturesLastSyncTime.collectAsState(initial = null)
    val mensaSyncTime by userPreferences.mensaLastSyncTime.collectAsState(initial = null)
    val dualisSyncTime by userPreferences.lastSyncTime.collectAsState(initial = null)
    val moodleSyncTime by userPreferences.moodleLastSyncTime.collectAsState(initial = null)
    val nextcloudSyncTime by userPreferences.nextcloudLastSyncTime.collectAsState(initial = null)

    val currentSyncTime = remember(currentRoute, pagerState.currentPage, lecturesSyncTime, mensaSyncTime, dualisSyncTime, moodleSyncTime, nextcloudSyncTime) {
        when {
            (currentRoute == Screen.Dashboard.route && pagerState.currentPage == 1) || currentRoute?.startsWith("entity_timetable/") == true -> lecturesSyncTime
            currentRoute == Screen.Dashboard.route && pagerState.currentPage == 2 -> mensaSyncTime
            currentRoute == Screen.Dualis.route -> dualisSyncTime
            currentRoute == Screen.Moodle.route || currentRoute?.startsWith("moodle_course_detail/") == true || currentRoute?.startsWith("moodle_material/") == true -> moodleSyncTime
            currentRoute == Screen.Nextcloud.route || currentRoute?.startsWith("nextcloud_viewer") == true -> nextcloudSyncTime
            else -> listOfNotNull(lecturesSyncTime, mensaSyncTime, dualisSyncTime, moodleSyncTime, nextcloudSyncTime).maxOrNull()
        }
    }

    val activeTabRoute = if (currentRoute == Screen.Dashboard.route) {
        bottomNavItems.getOrNull(pagerState.currentPage)?.screen?.route ?: Screen.Dashboard.route
    } else {
        currentRoute
    }

    val mainRoutes = listOf(Screen.Dashboard.route, Screen.Mensa.route, Screen.Lectures.route, Screen.More.route)
    val detailRoutes = listOf(
        Screen.Parking.route,
        Screen.Rooms.route,
        Screen.Settings.route,
        Screen.Directory.route,
        Screen.EntityTimetable.route,
        Screen.Dualis.route,
        Screen.Moodle.route,
        Screen.MoodleLogin.route,
        Screen.MoodleCourseDetail.route,
        Screen.MoodleMaterial.route,
        Screen.Nextcloud.route,
        Screen.NextcloudViewer.route
    )
    val showBottomBar = selectedSite != null && currentRoute in mainRoutes + detailRoutes && currentRoute != Screen.MoodleMaterial.route && currentRoute != Screen.NextcloudViewer.route

    DhbwAppTheme(dynamicColor = dynamicColorEnabled) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    DhbwFloatingBottomBar(
                        currentRoute = activeTabRoute,
                        onNavigate = { screen ->
                            val targetPage = bottomNavItems.indexOfFirst { it.screen == screen }
                            if (targetPage >= 0) {
                                if (currentRoute != Screen.Dashboard.route) {
                                    navController.popBackStack(Screen.Dashboard.route, inclusive = false)
                                }
                                scope.launch {
                                    pagerState.animateScrollToPage(targetPage)
                                }
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = !isOnline,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    OfflineBanner(lastSyncTime = currentSyncTime)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                NavHost(
                    navController = navController,
                    startDestination = if (selectedSite != null) Screen.Dashboard.route else Screen.Onboarding.route,
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(
                            if (currentRoute == Screen.MoodleMaterial.route || 
                                currentRoute == Screen.Moodle.route || 
                                currentRoute == Screen.MoodleCourseDetail.route ||
                                currentRoute == Screen.NextcloudViewer.route) {
                                Modifier.fillMaxWidth()
                            } else {
                                Modifier.widthIn(max = 800.dp)
                            }
                        ),
                ) {
                composable(Screen.Onboarding.route) {
                    OnboardingScreen(
                        apiClient = apiClient,
                        onSiteSelected = { site ->
                            scope.launch {
                                userPreferences.setSelectedSite(site)
                            }
                        },
                        onCourseSelected = { course ->
                            scope.launch {
                                userPreferences.setSelectedCourse(course)
                            }
                        },
                    )
                }
                composable(Screen.Dashboard.route) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        when (page) {
                            0 -> DashboardScreen(
                                timetableRepository = timetableRepository,
                                mensaRepository = mensaRepository,
                                moodleRepository = moodleRepository,
                                apiClient = apiClient,
                                dualisClient = dualisClient,
                                credentialsManager = dualisCredentialsManager,
                                userPreferences = userPreferences,
                                site = selectedSite ?: "",
                                course = selectedCourse ?: "",
                                userType = currentUserType,
                                onNavigateToTimetable = {
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                },
                                onNavigateToMensa = {
                                    scope.launch { pagerState.animateScrollToPage(2) }
                                },
                                onNavigateToParking = { navController.navigate(Screen.Parking.route) },
                                onNavigateToRooms = { navController.navigate(Screen.Rooms.route) },
                                onNavigateToDualis = { navController.navigate(Screen.Dualis.route) },
                                onNavigateToMoodle = { navController.navigate(Screen.Moodle.route) },
                                onNavigateToNextcloud = { navController.navigate(Screen.Nextcloud.route) },
                                onNavigateToDirectory = { navController.navigate(Screen.Directory.route) },
                                pinnedShortcuts = pinnedShortcuts,
                            )
                            1 -> LecturesScreen(
                                timetableRepository = timetableRepository,
                                userPreferences = userPreferences,
                                course = selectedCourse ?: "",
                                onEntityClick = { type, name ->
                                    navController.navigate("entity_timetable/$type/$name")
                                }
                            )
                            2 -> MensaScreen(
                                mensaRepository = mensaRepository,
                                userPreferences = userPreferences,
                                site = selectedSite ?: "",
                                userType = currentUserType,
                            )
                            else -> MoreScreen(
                                pinnedShortcuts = pinnedShortcuts,
                                onTogglePinnedShortcut = { id ->
                                    scope.launch { userPreferences.togglePinnedShortcut(id) }
                                },
                                onParkingClick = {
                                    navController.navigate(Screen.Parking.route)
                                },
                                onRoomsClick = {
                                    navController.navigate(Screen.Rooms.route)
                                },
                                onSettingsClick = {
                                    navController.navigate(Screen.Settings.route)
                                },
                                onDirectoryClick = {
                                    navController.navigate(Screen.Directory.route)
                                },
                                onDualisClick = {
                                    navController.navigate(Screen.Dualis.route)
                                },
                                onMoodleClick = {
                                    navController.navigate(Screen.Moodle.route)
                                },
                                onNextcloudClick = {
                                    navController.navigate(Screen.Nextcloud.route)
                                }
                            )
                        }
                    }
                }
                composable(Screen.Dualis.route) {
                    DualisScreen(
                        dualisClient = dualisClient,
                        credentialsManager = dualisCredentialsManager,
                        userPreferences = userPreferences,
                        onBackClick = { navController.popBackStack() }
                    )
                }
                composable(Screen.Moodle.route) {
                    val moodleViewModel: MoodleViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = MoodleViewModel.Factory(
                            moodleSessionManager, moodleRepository, userPreferences
                        )
                    )
                    val uiState by moodleViewModel.uiState.collectAsState()
                    if (!uiState.isLoggedIn) {
                        LaunchedEffect(Unit) {
                            navController.navigate(Screen.MoodleLogin.route) {
                                popUpTo(Screen.Moodle.route) { inclusive = true }
                            }
                        }
                    } else {
                        MoodleScreen(
                            viewModel = moodleViewModel,
                            onBackClick = { navController.popBackStack() },
                            onNavigateToLogin = {
                                navController.navigate(Screen.MoodleLogin.route)
                            },
                            onCourseClick = { courseId ->
                                navController.navigate("moodle_course_detail/$courseId")
                            },
                            onNavigateToMaterial = { contentId, url, title, type ->
                                val encodedUrl = java.net.URLEncoder.encode(url ?: "", "UTF-8")
                                val encodedTitle = java.net.URLEncoder.encode(title, "UTF-8")
                                navController.navigate("moodle_material/$contentId?url=$encodedUrl&title=$encodedTitle&type=$type")
                            }
                        )
                    }
                }
                composable(Screen.MoodleLogin.route) {
                    val moodleViewModel: MoodleViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = MoodleViewModel.Factory(
                            moodleSessionManager, moodleRepository, userPreferences
                        )
                    )
                    MoodleLoginScreen(
                        moodleClient = moodleClient,
                        viewModel = moodleViewModel,
                        onBackClick = { navController.popBackStack() },
                        onLoginSuccess = {
                            navController.navigate(Screen.Moodle.route) {
                                popUpTo(Screen.MoodleLogin.route) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Screen.MoodleCourseDetail.route) { backStackEntry ->
                    val courseId = backStackEntry.arguments?.getString("courseId")?.toIntOrNull() ?: 0
                    val moodleViewModel: MoodleViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = MoodleViewModel.Factory(
                            moodleSessionManager, moodleRepository, userPreferences
                        )
                    )
                    MoodleCourseDetailScreen(
                        courseId = courseId,
                        viewModel = moodleViewModel,
                        onBackClick = { navController.popBackStack() },
                        onNavigateToMaterial = { contentId, url, title, type ->
                            val encodedUrl = java.net.URLEncoder.encode(url ?: "", "UTF-8")
                            val encodedTitle = java.net.URLEncoder.encode(title, "UTF-8")
                            navController.navigate("moodle_material/$contentId?url=$encodedUrl&title=$encodedTitle&type=$type")
                        }
                    )
                }
                composable(
                    route = "moodle_material/{contentId}?url={url}&title={title}&type={type}",
                    arguments = listOf(
                        androidx.navigation.navArgument("contentId") { type = androidx.navigation.NavType.IntType },
                        androidx.navigation.navArgument("url") { type = androidx.navigation.NavType.StringType },
                        androidx.navigation.navArgument("title") { type = androidx.navigation.NavType.StringType },
                        androidx.navigation.navArgument("type") { type = androidx.navigation.NavType.StringType }
                    )
                ) { backStackEntry ->
                    val contentId = backStackEntry.arguments?.getInt("contentId") ?: 0
                    val encodedUrl = backStackEntry.arguments?.getString("url") ?: ""
                    val encodedTitle = backStackEntry.arguments?.getString("title") ?: ""
                    val type = backStackEntry.arguments?.getString("type") ?: ""
                    val decodedUrl = java.net.URLDecoder.decode(encodedUrl, "UTF-8")
                    val decodedTitle = java.net.URLDecoder.decode(encodedTitle, "UTF-8")
                    val moodleViewModel: MoodleViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = MoodleViewModel.Factory(
                            moodleSessionManager, moodleRepository, userPreferences
                        )
                    )
                    MoodleMaterialScreen(
                        contentId = contentId,
                        url = decodedUrl,
                        title = decodedTitle,
                        type = type,
                        viewModel = moodleViewModel,
                        onBackClick = { navController.popBackStack() }
                    )
                }
                composable(Screen.Parking.route) {
                    ParkingScreen(
                        apiClient = apiClient,
                        site = selectedSite ?: "",
                    )
                }
                composable(Screen.Rooms.route) {
                    RoomAvailabilityScreen(
                        apiClient = apiClient,
                        site = selectedSite ?: "",
                        onEntityClick = { type, name ->
                            navController.navigate("entity_timetable/$type/$name")
                        }
                    )
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        apiClient = apiClient,
                        currentSite = selectedSite,
                        currentUserType = currentUserType,
                        currentCourse = selectedCourse,
                        onSiteSelected = { site ->
                            scope.launch {
                                userPreferences.setSelectedSite(site)
                                userPreferences.clearSelectedCourse()
                            }
                        },
                        onCourseSelected = { course ->
                            scope.launch {
                                userPreferences.setSelectedCourse(course)
                            }
                        },
                        onUserTypeSelected = { type ->
                            scope.launch {
                                userPreferences.setSelectedUserType(type)
                            }
                        },
                        dynamicColorEnabled = dynamicColorEnabled,
                        onDynamicColorChange = { enabled ->
                            scope.launch {
                                userPreferences.setDynamicColorEnabled(enabled)
                            }
                        },
                        onBackClick = { navController.popBackStack() },
                    )
                }
                composable(Screen.Directory.route) {
                    DirectoryScreen(
                        apiClient = apiClient,
                        site = selectedSite ?: "",
                        onBackClick = { navController.popBackStack() },
                        onEntityClick = { type, name ->
                            navController.navigate("entity_timetable/$type/$name")
                        }
                    )
                }
                composable(Screen.Nextcloud.route) {
                    val nextcloudViewModel: NextcloudViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = NextcloudViewModel.Factory(nextcloudRepository, context, nextcloudClient, userPreferences)
                    )
                    val ncState by nextcloudViewModel.uiState.collectAsState()

                    if (ncState.isInitializing) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (!ncState.isLoggedIn) {
                        NextcloudLoginScreen(
                            viewModel = nextcloudViewModel,
                            onBackClick = { navController.popBackStack() },
                            onLoginSuccess = {
                                navController.navigate(Screen.Nextcloud.route) {
                                    popUpTo(Screen.Nextcloud.route) { inclusive = true }
                                }
                            }
                        )
                    } else {
                        val fileToView = remember { mutableStateOf<dev.dominikstahl.dhbwapp.data.remote.NextcloudFile?>(null) }

                        if (fileToView.value != null) {
                            navController.navigate("nextcloud_viewer?path=${java.net.URLEncoder.encode(fileToView.value!!.path, "UTF-8")}&name=${java.net.URLEncoder.encode(fileToView.value!!.name, "UTF-8")}") {
                                launchSingleTop = true
                            }
                            fileToView.value = null
                        }

                        NextcloudBrowserScreen(
                            viewModel = nextcloudViewModel,
                            onBackClick = { navController.popBackStack() },
                            onFileClick = { file ->
                                fileToView.value = file
                            },
                            onLogout = {
                                nextcloudViewModel.logout()
                            }
                        )
                    }
                }
                composable(
                    route = "nextcloud_viewer?path={path}&name={name}",
                    arguments = listOf(
                        androidx.navigation.navArgument("path") { type = androidx.navigation.NavType.StringType },
                        androidx.navigation.navArgument("name") { type = androidx.navigation.NavType.StringType }
                    )
                ) { backStackEntry ->
                    val path = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("path") ?: "", "UTF-8")
                    val name = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("name") ?: "", "UTF-8")
                    val nextcloudViewModel: NextcloudViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        factory = NextcloudViewModel.Factory(nextcloudRepository, context, nextcloudClient, userPreferences)
                    )
                    val ncFile = dev.dominikstahl.dhbwapp.data.remote.NextcloudFile(
                        path = path,
                        name = name,
                        isDirectory = false,
                        size = 0,
                        lastModified = null,
                        contentType = null
                    )
                    NextcloudViewerScreen(
                        file = ncFile,
                        viewModel = nextcloudViewModel,
                        onBackClick = { navController.popBackStack() }
                    )
                }
                composable(Screen.EntityTimetable.route) { backStackEntry ->
                    val type = backStackEntry.arguments?.getString("type") ?: ""
                    val name = backStackEntry.arguments?.getString("name") ?: ""
                    EntityTimetableScreen(
                        apiClient = apiClient,
                        site = selectedSite ?: "",
                        type = type,
                        name = name,
                        onBackClick = { navController.popBackStack() },
                        onEntityClick = { entityType, entityName ->
                            navController.navigate("entity_timetable/$entityType/$entityName")
                        }
                    )
                }
            }
        }
    }
}
}
}