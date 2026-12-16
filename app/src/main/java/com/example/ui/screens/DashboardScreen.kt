package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AlertItem
import com.example.ui.AlertType
import com.example.ui.ClubViewModel
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedContainer
import com.example.util.PhotoStorageHelper

@Composable
fun DashboardScreen(
    viewModel: ClubViewModel,
    onNavigateToAthletes: () -> Unit,
    onNavigateToTrainings: () -> Unit,
    onNavigateToPayments: () -> Unit,
    onOpenNewAthleteDialog: () -> Unit,
    onOpenCsvImportDialog: () -> Unit
) {
    val context = LocalContext.current
    val athletes by viewModel.athletes.collectAsState()
    val certs by viewModel.certificates.collectAsState()
    val sessions by viewModel.trainingSessions.collectAsState()
    val alerts by viewModel.inAppAlerts.collectAsState()

    val activeCount = athletes.count { it.isActive }
    val now = System.currentTimeMillis()

    val certsByAthlete = certs.groupBy { it.athleteId }
    val expiredCertsCount = athletes.filter { it.isActive }.count { ath ->
        val latest = certsByAthlete[ath.id]?.maxByOrNull { it.expiryTimestamp }
        latest == null || latest.expiryTimestamp < now
    }

    val unpaidCurrentMonthCount = alerts.count { it.type == AlertType.UNPAID_FEE }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))

            // Nordic Secretary & Parent Liaison Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp)),
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsRun,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // KPI Summary Cards Grid
        item {
            Text(
                text = stringResource(R.string.dashboard_overview),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = stringResource(R.string.kpi_expired_certs),
                    value = "$expiredCertsCount",
                    icon = Icons.Default.MedicalServices,
                    iconBg = if (expiredCertsCount > 0) StatusRedContainer else StatusGreenContainer,
                    iconColor = if (expiredCertsCount > 0) StatusRed else StatusGreen,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToAthletes
                )

                KpiCard(
                    title = stringResource(R.string.kpi_unpaid_fees),
                    value = "$unpaidCurrentMonthCount",
                    icon = Icons.Default.Payment,
                    iconBg = if (unpaidCurrentMonthCount > 0) StatusAmberContainer else StatusGreenContainer,
                    iconColor = if (unpaidCurrentMonthCount > 0) StatusAmber else StatusGreen,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToPayments
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = stringResource(R.string.kpi_active_athletes),
                    value = "$activeCount",
                    icon = Icons.Default.People,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToAthletes
                )

                KpiCard(
                    title = stringResource(R.string.kpi_trainings),
                    value = "${sessions.size}",
                    icon = Icons.Default.DirectionsRun,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToTrainings
                )
            }
        }

        // Quick Actions Row
        item {
            Text(
                text = stringResource(R.string.quick_actions),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenNewAthleteDialog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_new_athlete_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_new_athlete))
                }

                FilledTonalButton(
                    onClick = onOpenCsvImportDialog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_import_csv_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_import_csv))
                }
            }
        }

        // IN-APP NOTIFICATIONS & REMINDER CENTER
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.notification_center),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (alerts.isNotEmpty()) {
                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                        Text(stringResource(R.string.alerts_count, alerts.size))
                    }
                }
            }
        }

        if (alerts.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = StatusGreenContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = StatusGreen,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.all_clear_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.all_clear_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(alerts, key = { it.id }) { alert ->
                AlertItemCard(
                    alert = alert,
                    onContact = { phone, msg ->
                        PhotoStorageHelper.openWhatsApp(context, phone, msg)
                    },
                    onOpenSession = { sessionId ->
                        viewModel.selectSession(sessionId)
                        onNavigateToTrainings()
                    },
                    onOpenAthletes = onNavigateToAthletes,
                    onOpenPayments = onNavigateToPayments
                )
            }
        }

        // Tips card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.tips_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.tips_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconBg: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AlertItemCard(
    alert: AlertItem,
    onContact: (String, String) -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenAthletes: () -> Unit,
    onOpenPayments: () -> Unit
) {
    val context = LocalContext.current
    val (cardBg, accentColor, icon) = when (alert.type) {
        AlertType.CERTIFICATE_EXPIRED -> Triple(StatusRedContainer.copy(alpha = 0.4f), StatusRed, Icons.Default.Error)
        AlertType.CERTIFICATE_EXPIRING -> Triple(StatusAmberContainer.copy(alpha = 0.4f), StatusAmber, Icons.Default.Warning)
        AlertType.UNPAID_FEE -> Triple(StatusAmberContainer.copy(alpha = 0.3f), StatusAmber, Icons.Default.Payment)
        AlertType.UPCOMING_TRAINING -> Triple(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), MaterialTheme.colorScheme.primary, Icons.Default.DirectionsRun)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = alert.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (alert.phoneToContact.isNotBlank() && alert.athlete != null) {
                    val defaultMsg = when (alert.type) {
                        AlertType.CERTIFICATE_EXPIRED ->
                            context.getString(R.string.wa_cert_expired_msg, alert.athlete.fullName)
                        AlertType.CERTIFICATE_EXPIRING ->
                            context.getString(R.string.wa_cert_expiring_msg, alert.athlete.fullName, alert.dateInfo)
                        AlertType.UNPAID_FEE ->
                            context.getString(
                                R.string.wa_fee_msg,
                                "%.2f".format(alert.athlete.monthlyFee),
                                alert.athlete.fullName,
                                alert.dateInfo
                            )
                        else -> ""
                    }

                    FilledTonalButton(
                        onClick = { onContact(alert.phoneToContact, defaultMsg) },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_whatsapp_remind))
                    }
                } else if (alert.type == AlertType.UPCOMING_TRAINING && alert.trainingSessionId != null) {
                    Button(
                        onClick = { onOpenSession(alert.trainingSessionId) }
                    ) {
                        Text(stringResource(R.string.btn_take_attendance))
                    }
                } else if (alert.type == AlertType.UNPAID_FEE) {
                    OutlinedButton(onClick = onOpenPayments) {
                        Text(stringResource(R.string.btn_go_to_fees))
                    }
                } else {
                    OutlinedButton(onClick = onOpenAthletes) {
                        Text(stringResource(R.string.btn_view_athlete))
                    }
                }
            }
        }
    }
}
