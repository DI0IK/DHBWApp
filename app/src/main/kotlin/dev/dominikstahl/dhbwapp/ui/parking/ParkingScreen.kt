package dev.dominikstahl.dhbwapp.ui.parking

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.dominikstahl.dhbwapp.data.remote.ApiClient
import dev.dominikstahl.dhbwapp.remote.models.ParkingLot
import dev.dominikstahl.dhbwapp.ui.components.BentoCard
import dev.dominikstahl.dhbwapp.ui.components.DhbwEmptyState
import dev.dominikstahl.dhbwapp.ui.components.DhbwErrorState
import dev.dominikstahl.dhbwapp.ui.components.DhbwPullToRefreshBox
import dev.dominikstahl.dhbwapp.ui.components.StatusPill
import dev.dominikstahl.dhbwapp.ui.theme.DhbwTheme
import java.text.NumberFormat
import java.util.Locale

private val pctFormat = NumberFormat.getPercentInstance(Locale.GERMANY)

@Composable
fun ParkingScreen(
    apiClient: ApiClient,
    site: String,
) {
    val viewModel: ParkingViewModel = viewModel(
        factory = ParkingViewModel.Factory(apiClient),
    )
    LaunchedEffect(site) {
        viewModel.loadParking(site)
    }
    val state by viewModel.uiState.collectAsState()

    DhbwPullToRefreshBox(
        isRefreshing = state.loading && state.parkingLots.isNotEmpty(),
        onRefresh = { viewModel.loadParking(site) },
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.loading && state.parkingLots.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            state.error != null && state.parkingLots.isEmpty() -> {
                DhbwErrorState(
                    message = state.error ?: "Unbekannter Fehler",
                    onRetry = { viewModel.loadParking(site) },
                )
            }
            else -> {
                val totalFree = state.parkingLots.sumOf { it.latestUtilization?.totalAvailable ?: 0 }
                val totalCapacity = state.parkingLots.sumOf { it.totalCapacity ?: 0 }

                LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    item(key = "header") {
                        Text(
                            text = "Parken",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    if (state.parkingLots.isNotEmpty() && totalCapacity > 0) {
                        item(key = "summary") {
                            BentoCard(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Freie Parkplätze gesamt",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "$totalFree / $totalCapacity",
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    StatusPill(
                                        text = if (totalFree > 20) "Gut verfügbar" else if (totalFree > 0) "Wenig frei" else "Voll",
                                        containerColor = if (totalFree > 20) DhbwTheme.colors.successContainer else if (totalFree > 0) DhbwTheme.colors.warningContainer else DhbwTheme.colors.dangerContainer,
                                        contentColor = if (totalFree > 20) DhbwTheme.colors.onSuccessContainer else if (totalFree > 0) DhbwTheme.colors.onWarningContainer else DhbwTheme.colors.onDangerContainer,
                                    )
                                }
                            }
                        }
                    }
                    if (state.parkingLots.isEmpty()) {
                        item(key = "empty") {
                            DhbwEmptyState(
                                title = "Keine Parkdaten",
                                message = "Für diesen Standort sind aktuell keine Parkhäuser hinterlegt.",
                                icon = Icons.Default.LocalParking,
                            )
                        }
                    } else {
                        state.parkingLots.forEach { lot ->
                            item(key = lot.id) {
                                ParkingLotCard(lot)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun getParkingProgressColor(ratio: Double): Color {
    return when {
        ratio < 0.7 -> DhbwTheme.colors.success
        ratio < 0.9 -> DhbwTheme.colors.warning
        else -> DhbwTheme.colors.danger
    }
}

@Composable
private fun ParkingLotCard(lot: ParkingLot) {
    val context = LocalContext.current
    val utilization = lot.latestUtilization
    val totalRatio = if (utilization != null && lot.totalCapacity != null && lot.totalCapacity > 0) {
        utilization.totalUtilized
    } else 0.0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lot.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val address = lot.address
                    if (!address.isNullOrBlank()) {
                        Text(
                            text = address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                
                val address = lot.address
                if (!address.isNullOrBlank()) {
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(address)}"))
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = ButtonDefaults.ContentPadding,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Directions,
                            contentDescription = "Navigieren",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Route", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))

            if (utilization != null) {
                // Occupancy rings & overall info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(76.dp)
                    ) {
                        CircularProgressIndicator(
                            progress = { totalRatio.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 8.dp,
                            color = getParkingProgressColor(totalRatio),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                        Text(
                            text = pctFormat.format(totalRatio),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    
                    Column {
                        Text(
                            text = "Gesamtbelegung",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Frei: ${utilization.totalAvailable} / ${lot.totalCapacity ?: '-'}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Breakdown: Student vs Staff
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val studentRatio = if (utilization.studentUtilized != null) utilization.studentUtilized else {
                        val cap = lot.studentCapacity ?: 0
                        val av = utilization.studentAvailable ?: 0
                        if (cap > 0) (cap - av).toDouble() / cap else 0.0
                    }
                    
                    val employeeRatio = if (utilization.employeeUtilized != null) utilization.employeeUtilized else {
                        val cap = lot.employeeCapacity ?: 0
                        val av = utilization.employeeAvailable ?: 0
                        if (cap > 0) (cap - av).toDouble() / cap else 0.0
                    }

                    // Student Column
                    if (lot.studentCapacity != null && lot.studentCapacity > 0) {
                        BreakdownColumn(
                            title = "Studierende",
                            available = utilization.studentAvailable ?: 0,
                            total = lot.studentCapacity,
                            ratio = studentRatio,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Staff Column
                    if (lot.employeeCapacity != null && lot.employeeCapacity > 0) {
                        BreakdownColumn(
                            title = "Mitarbeitende",
                            available = utilization.employeeAvailable ?: 0,
                            total = lot.employeeCapacity,
                            ratio = employeeRatio,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalParking,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Keine Live-Auslastungsdaten verfügbar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownColumn(
    title: String,
    available: Int,
    total: Int,
    ratio: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$available frei von $total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { ratio.toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = getParkingProgressColor(ratio),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = pctFormat.format(ratio),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = getParkingProgressColor(ratio)
            )
        }
    }
}
