package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Athlete
import com.example.ui.ClubViewModel
import com.example.ui.screens.AthleteDetailDialog
import com.example.ui.screens.AthletesScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.CsvImportDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PaymentsScreen
import com.example.ui.screens.TrainingsScreen
import com.example.ui.theme.MyApplicationTheme

enum class MainTab(
    @StringRes val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    ATHLETES(R.string.nav_athletes, Icons.Filled.People, Icons.Outlined.People),
    TRAININGS(R.string.nav_trainings, Icons.Filled.DirectionsRun, Icons.Outlined.DirectionsRun),
    PAYMENTS(R.string.nav_payments, Icons.Filled.Payment, Icons.Outlined.Payment),
    BACKUP(R.string.nav_backup, Icons.Filled.Backup, Icons.Outlined.Backup)
}

class MainActivity : ComponentActivity() {

    private val viewModel: ClubViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                var currentTab by remember { mutableStateOf(MainTab.DASHBOARD) }

                var selectedAthleteForEdit by remember { mutableStateOf<Athlete?>(null) }
                var showAthleteDetailDialog by remember { mutableStateOf(false) }
                var showNewTrainingDialog by remember { mutableStateOf(false) }
                var showCsvImportDialog by remember { mutableStateOf(false) }

                val certificates by viewModel.certificates.collectAsState()
                val alerts by viewModel.inAppAlerts.collectAsState()
                val selectedSessionId by viewModel.selectedSessionId.collectAsState()

                BackHandler(enabled = selectedSessionId != null || currentTab != MainTab.DASHBOARD) {
                    if (selectedSessionId != null) {
                        viewModel.clearSelectedSession()
                    } else if (currentTab != MainTab.DASHBOARD) {
                        currentTab = MainTab.DASHBOARD
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DirectionsRun,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }
                            },
                            actions = {
                                if (alerts.isNotEmpty()) {
                                    IconButton(
                                        onClick = { currentTab = MainTab.DASHBOARD },
                                        modifier = Modifier.testTag("top_bar_notifications_btn")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text("${alerts.size}") }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = stringResource(R.string.cd_notifications)
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val isSelected = currentTab == tab
                                val title = stringResource(tab.titleRes)
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        if (tab == MainTab.TRAININGS && selectedSessionId != null) {
                                            viewModel.clearSelectedSession()
                                        }
                                        currentTab = tab
                                    },
                                    icon = {
                                        if (tab == MainTab.DASHBOARD && alerts.isNotEmpty()) {
                                            BadgedBox(badge = { Badge { Text("${alerts.size}") } }) {
                                                Icon(
                                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = title
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = title
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            MainTab.DASHBOARD -> DashboardScreen(
                                viewModel = viewModel,
                                onNavigateToAthletes = { currentTab = MainTab.ATHLETES },
                                onNavigateToTrainings = { currentTab = MainTab.TRAININGS },
                                onNavigateToPayments = { currentTab = MainTab.PAYMENTS },
                                onOpenNewAthleteDialog = {
                                    selectedAthleteForEdit = null
                                    showAthleteDetailDialog = true
                                },
                                onOpenCsvImportDialog = { showCsvImportDialog = true }
                            )

                            MainTab.ATHLETES -> AthletesScreen(
                                viewModel = viewModel,
                                onOpenAthleteDetail = { athlete ->
                                    selectedAthleteForEdit = athlete
                                    showAthleteDetailDialog = true
                                },
                                onOpenCsvImport = { showCsvImportDialog = true }
                            )

                            MainTab.TRAININGS -> TrainingsScreen(
                                viewModel = viewModel,
                                showNewSessionDialog = showNewTrainingDialog,
                                onDismissNewSessionDialog = { showNewTrainingDialog = false },
                                onOpenNewSessionDialog = { showNewTrainingDialog = true }
                            )

                            MainTab.PAYMENTS -> PaymentsScreen(
                                viewModel = viewModel
                            )

                            MainTab.BACKUP -> BackupScreen(
                                viewModel = viewModel,
                                onOpenCsvImport = { showCsvImportDialog = true }
                            )
                        }
                    }
                }

                if (showAthleteDetailDialog) {
                    val latestCert = selectedAthleteForEdit?.let { ath ->
                        certificates.filter { it.athleteId == ath.id }.maxByOrNull { it.expiryTimestamp }
                    }

                    AthleteDetailDialog(
                        athlete = selectedAthleteForEdit,
                        latestCertificate = latestCert,
                        onDismiss = {
                            showAthleteDetailDialog = false
                            selectedAthleteForEdit = null
                        },
                        onSaveAthleteAndCertificate = { athleteToSave, certToSave ->
                            viewModel.saveAthleteAndCertificate(athleteToSave, certToSave)
                        },
                        onDeleteAthlete = { athleteToDelete ->
                            viewModel.deleteAthlete(athleteToDelete)
                        },
                        onDeleteCertificate = { certToDelete ->
                            viewModel.deleteCertificate(certToDelete)
                        }
                    )
                }

                if (showCsvImportDialog) {
                    CsvImportDialog(
                        viewModel = viewModel,
                        onDismiss = { showCsvImportDialog = false }
                    )
                }
            }
        }
    }
}
