package dev.dominikstahl.dhbwapp.ui.dualis

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import dev.dominikstahl.dhbwapp.ui.components.BentoCard
import dev.dominikstahl.dhbwapp.ui.components.DhbwEmptyState
import dev.dominikstahl.dhbwapp.ui.components.DhbwErrorState
import dev.dominikstahl.dhbwapp.ui.components.DhbwPullToRefreshBox
import dev.dominikstahl.dhbwapp.ui.components.DhbwTopBar
import dev.dominikstahl.dhbwapp.ui.theme.DhbwTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.dominikstahl.dhbwapp.data.local.DualisCredentialsManager
import dev.dominikstahl.dhbwapp.data.local.UserPreferences
import dev.dominikstahl.dhbwapp.data.remote.DualisClient
import dev.dominikstahl.dhbwapp.data.remote.DualisDocument
import dev.dominikstahl.dhbwapp.data.remote.DualisOverallCourse
import dev.dominikstahl.dhbwapp.data.remote.DualisSemesterCourse
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.work.WorkManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualisScreen(
    dualisClient: DualisClient,
    credentialsManager: DualisCredentialsManager,
    userPreferences: UserPreferences,
    onBackClick: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: DualisViewModel = viewModel(
        factory = DualisViewModel.Factory(
            dualisClient = dualisClient,
            credentialsManager = credentialsManager,
            userPreferences = userPreferences,
            workManager = WorkManager.getInstance(context)
        )
    )
    val state by viewModel.uiState.collectAsState()
    
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var biometricError by remember { mutableStateOf<String?>(null) }

    val triggerBiometric = {
        val activity = context as? FragmentActivity
        if (activity != null) {
            showBiometricPrompt(
                activity = activity,
                onSuccess = {
                    biometricError = null
                    viewModel.unlockAndLogin()
                },
                onError = { error ->
                    biometricError = error
                }
            )
        } else {
            viewModel.unlockAndLogin()
        }
    }

    LaunchedEffect(state.isLocked) {
        if (state.isLocked) {
            triggerBiometric()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            DhbwTopBar(
                title = "Dualis Noten",
                subtitle = state.gpa?.let { "Gesamt-GPA: ${it.totalGPA}" },
                onBackClick = onBackClick,
                actions = {
                    if (state.isLoggedIn) {
                        IconButton(onClick = { viewModel.logout() }) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Abmelden")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                state.isLocked -> {
                    DualisLockedView(
                        onUnlockClick = { triggerBiometric() },
                        errorMessage = biometricError
                    )
                }
                state.isAutoLoggingIn -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Melde automatisch an...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                !state.isLoggedIn -> {
                    DualisLoginView(
                        loading = state.loading,
                        loginError = state.loginError,
                        onLogin = { email, password -> viewModel.login(email, password) }
                    )
                }
                else -> {
                    DualisDashboard(
                        state = state,
                        onSemesterSelect = { viewModel.selectSemester(it) },
                        onLoadExams = { semIdx, courseIdx -> viewModel.loadExamsForCourse(semIdx, courseIdx) },
                        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                        onFilterChange = { viewModel.updateFilter(it) },
                        onRefresh = { viewModel.loadData() },
                        onDocumentClick = { url ->
                            val fullUrl = if (url.startsWith("http")) url else "https://dualis.dhbw.de$url"
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fullUrl))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                // Fallback
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DualisLoginView(
    loading: Boolean,
    loginError: String?,
    onLogin: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.FactCheck,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Dualis Login",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Geben Sie Ihre DHBW Dualis-Zugangsdaten ein. Diese werden lokal auf Ihrem Gerät verschlüsselt gespeichert.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-Mail / Benutzername") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Passwort") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                if (loginError != null) {
                    Text(
                        text = loginError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { onLogin(email, password) },
                    enabled = email.isNotBlank() && password.isNotBlank() && !loading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Anmelden")
                    }
                }
            }
        }
    }
}

@Composable
fun DualisDashboard(
    state: DualisUiState,
    onSemesterSelect: (Int) -> Unit,
    onLoadExams: (Int, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (DualisFilter) -> Unit,
    onRefresh: () -> Unit,
    onDocumentClick: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Noten", "Module & GPA", "Dokumente")

    val formattedTime = remember(state.lastSyncTime) {
        if (state.lastSyncTime != null) {
            val instant = java.time.Instant.ofEpochMilli(state.lastSyncTime)
            val dateTime = java.time.LocalDateTime.ofInstant(instant, java.time.ZoneId.systemDefault())
            dateTime.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM. HH:mm"))
        } else {
            "Nie"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.workerState != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (state.workerState == "RUNNING") MaterialTheme.colorScheme.primary else DhbwTheme.colors.success,
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hintergrund-Sync: ${if (state.workerState == "RUNNING") "Läuft..." else "Aktiv"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Letzter Sync: $formattedTime",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        if (selectedTab != 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Modul oder Kurs suchen...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Suche leeren")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DualisFilter.entries.forEach { filterOption ->
                        FilterChip(
                            selected = state.filter == filterOption,
                            onClick = { onFilterChange(filterOption) },
                            label = { Text(filterOption.label) }
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (state.loading && state.semesters.isEmpty() && state.overallData == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 -> GradesTab(state, onSemesterSelect, onLoadExams, onRefresh)
                    1 -> ModulesTab(state, onRefresh)
                    2 -> DocumentsTab(state, onDocumentClick, onRefresh)
                }
            }
        }
    }
}

@Composable
fun GradesTab(
    state: DualisUiState,
    onSemesterSelect: (Int) -> Unit,
    onLoadExams: (Int, Int) -> Unit,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal Semesters selector
        if (state.semesters.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.semesters.forEachIndexed { index, semester ->
                    val selected = index == state.selectedSemesterIndex
                    FilterChip(
                        selected = selected,
                        onClick = { onSemesterSelect(index) },
                        label = { Text(semester.name) }
                    )
                }
            }
        }

        if (state.error != null) {
            DhbwErrorState(
                message = state.error,
                onRetry = onRefresh,
            )
        } else {
            val semester = state.semesters.getOrNull(state.selectedSemesterIndex)
            val allCourses = semester?.courses ?: emptyList()
            val query = state.searchQuery.trim().lowercase()
            val courses = allCourses.filter { course ->
                val matchesQuery = query.isEmpty() ||
                    course.name.lowercase().contains(query) ||
                    course.number.lowercase().contains(query)
                val hasGrade = dev.dominikstahl.dhbwapp.data.remote.DualisHtmlParser.isMeaningfulGrade(course.grade)
                val matchesFilter = when (state.filter) {
                    DualisFilter.ALL -> true
                    DualisFilter.PASSED -> hasGrade
                    DualisFilter.OPEN -> !hasGrade
                }
                matchesQuery && matchesFilter
            }

            var selectedCourse by remember { mutableStateOf<DualisSemesterCourse?>(null) }

            DhbwPullToRefreshBox(
                isRefreshing = state.loading,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                if (courses.isEmpty() && state.loading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (courses.isEmpty()) {
                    DhbwEmptyState(
                        title = "Keine Kurse gefunden",
                        message = if (allCourses.isEmpty()) {
                            "Für dieses Semester sind noch keine Kurse vorhanden."
                        } else {
                            "Keine Kurse passen zum aktuellen Filter."
                        },
                        icon = Icons.Default.School,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(courses) { _, course ->
                            val originalIndex = allCourses.indexOf(course).coerceAtLeast(0)
                            CourseGradeCard(
                                course = course,
                                onClick = {
                                    selectedCourse = course
                                    onLoadExams(state.selectedSemesterIndex, originalIndex)
                                }
                            )
                        }
                    }
                }
            }

            if (selectedCourse != null) {
                val currentCourse = semester?.courses?.find { it.number == selectedCourse!!.number } ?: selectedCourse!!
                CourseDetailBottomSheet(
                    course = currentCourse,
                    onDismissRequest = { selectedCourse = null }
                )
            }
        }
    }
}

@Composable
fun CourseGradeCard(
    course: DualisSemesterCourse,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = course.examLink != null, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.number,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = course.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Credits: ${course.credits}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Highlighted Grade Badge
            GradeBadge(grade = course.grade)

            if (course.examLink != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Details anzeigen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailBottomSheet(
    course: DualisSemesterCourse,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = course.number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = course.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column {
                    Text(
                        text = "Credits",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = course.credits.ifEmpty { "N/A" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column {
                    Text(
                        text = "Note",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GradeBadge(grade = course.grade)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Prüfungsleistungen",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            if (course.exams.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    course.exams.forEach { exam ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exam.topic,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            GradeBadge(grade = exam.grade, small = true)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun GradeBadge(grade: String, small: Boolean = false) {
    val cleanGrade = grade.trim()
    val isBestanden = cleanGrade.lowercase() == "b" || cleanGrade.lowercase() == "bestanden"
    val badgeColor = when {
        cleanGrade.isEmpty() -> MaterialTheme.colorScheme.surfaceVariant
        isBestanden -> DhbwTheme.colors.successContainer
        cleanGrade.startsWith("1") || cleanGrade.startsWith("2") -> DhbwTheme.colors.successContainer
        cleanGrade.startsWith("3") || cleanGrade.startsWith("4") -> DhbwTheme.colors.warningContainer
        else -> DhbwTheme.colors.dangerContainer
    }
    val textColor = when {
        cleanGrade.isEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant
        isBestanden -> DhbwTheme.colors.onSuccessContainer
        cleanGrade.startsWith("1") || cleanGrade.startsWith("2") -> DhbwTheme.colors.onSuccessContainer
        cleanGrade.startsWith("3") || cleanGrade.startsWith("4") -> DhbwTheme.colors.onWarningContainer
        else -> DhbwTheme.colors.onDangerContainer
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(if (small) 8.dp else 12.dp))
            .background(badgeColor)
            .padding(
                horizontal = if (small) 8.dp else 12.dp,
                vertical = if (small) 4.dp else 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isBestanden) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Bestanden",
                tint = textColor,
                modifier = Modifier.size(if (small) 16.dp else 20.dp)
            )
        } else {
            Text(
                text = cleanGrade.ifEmpty { "-" },
                style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
fun ModulesTab(state: DualisUiState, onRefresh: () -> Unit) {
    val overall = state.overallData
    val gpa = state.gpa

    DhbwPullToRefreshBox(
        isRefreshing = state.loading,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // GPA Card with vibrant gradient background
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Gesamt-GPA",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                            Text(
                                gpa?.totalGPA ?: "N/A",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Hauptfach-GPA",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                            Text(
                                gpa?.majorCourseGPA ?: "N/A",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    if (overall != null && overall.earnedCredits.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Credits: ${overall.earnedCredits}" + 
                                   if (overall.neededCredits.isNotEmpty()) " / ${overall.neededCredits}" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Text(
            text = "Module",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        val query = state.searchQuery.trim().lowercase()
        val courses = (overall?.courses ?: emptyList()).filter { course ->
            val matchesQuery = query.isEmpty() ||
                course.moduleName.lowercase().contains(query) ||
                course.moduleID.lowercase().contains(query)
            val matchesFilter = when (state.filter) {
                DualisFilter.ALL -> true
                DualisFilter.PASSED -> course.passed || dev.dominikstahl.dhbwapp.data.remote.DualisHtmlParser.isMeaningfulGrade(course.grade)
                DualisFilter.OPEN -> !course.passed && !dev.dominikstahl.dhbwapp.data.remote.DualisHtmlParser.isMeaningfulGrade(course.grade)
            }
            matchesQuery && matchesFilter
        }
        if (courses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Keine Modulergebnisse vorhanden.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                courses.forEach { course ->
                    ModuleCourseCard(course)
                }
            }
        }
    }
    }
}

@Composable
fun ModuleCourseCard(course: DualisOverallCourse) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.moduleID,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = course.moduleName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Credits: ${course.credits}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    )
                    Text(
                        text = if (course.passed) "Bestanden" else "Nicht Bestanden",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (course.passed) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            GradeBadge(grade = course.grade)
        }
    }
}

@Composable
fun DocumentsTab(
    state: DualisUiState,
    onDocumentClick: (String) -> Unit,
    onRefresh: () -> Unit
) {
    val docs = state.documents

    if (docs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Keine Dokumente gefunden.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(docs) { _, doc ->
                DocumentCard(doc, onDocumentClick)
            }
        }
    }
}

@Composable
fun DocumentCard(doc: DualisDocument, onDocumentClick: (String) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Erstellt am: ${doc.date}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            IconButton(
                onClick = { onDocumentClick(doc.url) },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(Icons.Default.Download, contentDescription = "Herunterladen")
            }
        }
    }
}

private fun showBiometricPrompt(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val biometricPrompt = BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }

            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Authentifizierung fehlgeschlagen")
            }
        }
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Dualis freischalten")
        .setSubtitle("Authentifizieren Sie sich mit Ihren biometrischen Daten")
        .setNegativeButtonText("Abbrechen")
        .build()

    biometricPrompt.authenticate(promptInfo)
}

@Composable
fun DualisLockedView(
    onUnlockClick: () -> Unit,
    errorMessage: String?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Dualis ist gesperrt",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Bitte entsperren Sie die App mit Ihren biometrischen Daten, um fortzufahren.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onUnlockClick) {
            Icon(Icons.Default.Fingerprint, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Entsperren")
        }
    }
}

