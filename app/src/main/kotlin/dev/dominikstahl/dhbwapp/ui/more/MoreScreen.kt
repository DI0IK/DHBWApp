package dev.dominikstahl.dhbwapp.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.dominikstahl.dhbwapp.ui.components.BentoCard
import dev.dominikstahl.dhbwapp.ui.components.SectionHeader

private data class MoreFeature(
    val id: String?,
    val icon: ImageVector,
    val title: String,
    val description: String,
    val onClick: () -> Unit,
)

@Composable
fun MoreScreen(
    pinnedShortcuts: Set<String> = emptySet(),
    onTogglePinnedShortcut: (String) -> Unit = {},
    onParkingClick: () -> Unit,
    onRoomsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDirectoryClick: () -> Unit,
    onDualisClick: () -> Unit,
    onMoodleClick: () -> Unit,
    onNextcloudClick: () -> Unit,
) {
    val academicFeatures = listOf(
        MoreFeature("dualis", Icons.AutoMirrored.Filled.FactCheck, "Dualis", "Noten, GPA und Studienergebnisse", onDualisClick),
        MoreFeature("moodle", Icons.AutoMirrored.Filled.Assignment, "Moodle", "Kurse, Materialien und Abgaben", onMoodleClick),
        MoreFeature("nextcloud", Icons.Default.Cloud, "Nextcloud", "Dateien durchsuchen und anzeigen", onNextcloudClick),
    )

    val campusFeatures = listOf(
        MoreFeature("rooms", Icons.Default.MeetingRoom, "Raumverfügbarkeit", "Freie Räume auf dem Campus finden", onRoomsClick),
        MoreFeature("parking", Icons.Default.LocalParking, "Parken", "Aktuelle Parkhausauslastung", onParkingClick),
        MoreFeature("directory", Icons.Default.Search, "Verzeichnis", "Pläne nach Dozent, Raum oder Kurs", onDirectoryClick),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Campus & Tools",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Pinne deine wichtigsten Tools für das Dashboard.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))
        SectionHeader(title = "Studium & Lernen")
        academicFeatures.forEach { feature ->
            MoreBentoItem(
                feature = feature,
                isPinned = feature.id != null && feature.id in pinnedShortcuts,
                onTogglePin = feature.id?.let { id -> { onTogglePinnedShortcut(id) } },
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionHeader(title = "Campus")
        campusFeatures.forEach { feature ->
            MoreBentoItem(
                feature = feature,
                isPinned = feature.id != null && feature.id in pinnedShortcuts,
                onTogglePin = feature.id?.let { id -> { onTogglePinnedShortcut(id) } },
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionHeader(title = "App")
        MoreBentoItem(
            feature = MoreFeature(
                id = null,
                icon = Icons.Default.Settings,
                title = "Einstellungen",
                description = "Standort, Kurs, Design & Cache verwalten",
                onClick = onSettingsClick,
            ),
            isPinned = false,
            onTogglePin = null,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MoreBentoItem(
    feature: MoreFeature,
    isPinned: Boolean,
    onTogglePin: (() -> Unit)?,
) {
    BentoCard(
        onClick = feature.onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = feature.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = feature.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onTogglePin != null) {
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "Vom Dashboard lösen" else "Auf Dashboard pinnen",
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
