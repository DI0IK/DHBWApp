package dev.dominikstahl.dhbwapp.ui.nextcloud

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.dominikstahl.dhbwapp.ui.components.DhbwEmptyState
import dev.dominikstahl.dhbwapp.ui.components.DhbwErrorState
import dev.dominikstahl.dhbwapp.ui.components.DhbwPullToRefreshBox
import dev.dominikstahl.dhbwapp.ui.components.DhbwTopBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.dominikstahl.dhbwapp.data.remote.NextcloudFile
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextcloudBrowserScreen(
    viewModel: NextcloudViewModel,
    onBackClick: () -> Unit,
    onFileClick: (NextcloudFile) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    BackHandler(enabled = uiState.currentPath != "/") {
        viewModel.navigateBack()
    }

    val filteredFiles = remember(uiState.files, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase()
        if (q.isEmpty()) uiState.files
        else uiState.files.filter { it.name.lowercase().contains(q) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            DhbwTopBar(
                title = "Nextcloud",
                subtitle = uiState.breadcrumbs.lastOrNull()?.takeIf { it.path != "/" }?.name,
                onBackClick = {
                    if (!viewModel.navigateBack()) {
                        onBackClick()
                    }
                },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Abmelden")
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            BreadcrumbBar(
                breadcrumbs = uiState.breadcrumbs,
                onBreadcrumbClick = { viewModel.navigateToBreadcrumb(it) }
            )

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Datei oder Ordner suchen...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Suche leeren")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NextcloudSortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = uiState.sortOrder == order,
                        onClick = { viewModel.setSortOrder(order) },
                        label = { Text(order.label) },
                    )
                }
            }

            DhbwPullToRefreshBox(
                isRefreshing = uiState.isLoading && uiState.files.isNotEmpty(),
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (uiState.isLoading && uiState.files.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.error != null && uiState.files.isEmpty()) {
                    DhbwErrorState(
                        message = uiState.error ?: "Fehler",
                        onRetry = { viewModel.refresh() },
                    )
                } else if (filteredFiles.isEmpty()) {
                    DhbwEmptyState(
                        title = if (uiState.files.isEmpty()) "Leerer Ordner" else "Keine Treffer",
                        message = if (uiState.files.isEmpty()) {
                            "Dieser Ordner enthält keine Dateien."
                        } else {
                            "Keine Dateien passen zu \"${uiState.searchQuery}\"."
                        },
                        icon = Icons.Default.FolderOpen,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredFiles, key = { it.path }) { file ->
                            val downloaded = remember(file.path) { viewModel.isFileDownloaded(file) }
                            FileListItem(
                                file = file,
                                downloaded = downloaded,
                                onClick = {
                                    if (file.isDirectory) {
                                        viewModel.navigateToFolder(file.path)
                                    } else {
                                        onFileClick(file)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreadcrumbBar(
    breadcrumbs: List<Breadcrumb>,
    onBreadcrumbClick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        breadcrumbs.forEachIndexed { index, crumb ->
            if (index > 0) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(
                onClick = { onBreadcrumbClick(crumb.path) },
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = crumb.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (index == breadcrumbs.lastIndex)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FileListItem(
    file: NextcloudFile,
    downloaded: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (file.isDirectory) Icons.Default.Folder else getFileIcon(file.contentType, file.name),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = if (file.isDirectory)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (file.isDirectory) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!file.isDirectory) {
                    Text(
                        text = buildFileInfo(file),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (downloaded && !file.isDirectory) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Heruntergeladen",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun getFileIcon(contentType: String?, fileName: String): androidx.compose.ui.graphics.vector.ImageVector {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return when {
        ext == "pdf" -> Icons.Default.PictureAsPdf
        ext in listOf("md", "markdown") -> Icons.Default.Description
        ext == "txt" -> Icons.Default.Description
        ext in listOf("jpg", "jpeg", "png", "gif", "bmp", "webp") -> Icons.Default.Image
        ext in listOf("mp4", "mov", "avi", "mkv") -> Icons.Default.Videocam
        ext in listOf("mp3", "wav", "flac", "aac") -> Icons.Default.AudioFile
        contentType?.startsWith("text/") == true -> Icons.Default.Description
        else -> Icons.AutoMirrored.Filled.InsertDriveFile
    }
}

private fun buildFileInfo(file: NextcloudFile): String {
    val parts = mutableListOf(formatFileSize(file.size))
    file.lastModified?.let {
        try {
            val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY)
            // Try to parse HTTP date format
            val httpSdf = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
            val date = httpSdf.parse(it)
            if (date != null) {
                parts.add(sdf.format(date))
            } else {
                parts.add(it)
            }
        } catch (_: Exception) {
            parts.add(it)
        }
    }
    return parts.joinToString(" · ")
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${"%.1f".format(bytes.toDouble() / (1024 * 1024))} MB"
        else -> "${"%.2f".format(bytes.toDouble() / (1024 * 1024 * 1024))} GB"
    }
}
