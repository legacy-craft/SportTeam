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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Athlete
import com.example.data.model.AttendanceStatus
import com.example.data.model.MedicalCertificate
import com.example.ui.ClubViewModel
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedContainer
import com.example.util.PhotoStorageHelper

private enum class CertFilter { ALL, VALID, EXPIRING, EXPIRED }

@Composable
fun AthletesScreen(
    viewModel: ClubViewModel,
    onOpenAthleteDetail: (Athlete?) -> Unit,
    onOpenCsvImport: () -> Unit
) {
    val context = LocalContext.current
    val athletes by viewModel.athletes.collectAsState()
    val certificates by viewModel.certificates.collectAsState()
    val allAttendances by viewModel.allAttendances.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedCertFilter by remember { mutableStateOf(CertFilter.ALL) }

    val now = System.currentTimeMillis()
    val thirtyDays = 30L * 24 * 60 * 60 * 1000

    val certsMap = remember(certificates) {
        certificates.groupBy { it.athleteId }
    }

    val attendanceRateMap = remember(allAttendances) {
        allAttendances.groupBy { it.athleteId }.mapValues { (_, list) ->
            val present = list.count { it.status == AttendanceStatus.PRESENT }
            Pair(present, list.size)
        }
    }

    val categories = remember(athletes) {
        athletes.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredAthletes = athletes.filter { athlete ->
        val matchesSearch = searchQuery.isBlank() ||
            athlete.fullName.contains(searchQuery, ignoreCase = true) ||
            athlete.category.contains(searchQuery, ignoreCase = true) ||
            athlete.parentName.contains(searchQuery, ignoreCase = true) ||
            athlete.membershipNumber.contains(searchQuery, ignoreCase = true)

        val matchesCategory = selectedCategoryFilter == null || athlete.category == selectedCategoryFilter

        val cert = certsMap[athlete.id]?.maxByOrNull { it.expiryTimestamp }
        val matchesCert = when (selectedCertFilter) {
            CertFilter.VALID -> cert != null && cert.expiryTimestamp > now + thirtyDays
            CertFilter.EXPIRING -> cert != null && cert.expiryTimestamp in now..(now + thirtyDays)
            CertFilter.EXPIRED -> cert == null || cert.expiryTimestamp < now
            CertFilter.ALL -> true
        }

        matchesSearch && matchesCategory && matchesCert
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Search Bar & PDF button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_athletes_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.cd_clear))
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("athlete_search_input"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                Surface(
                    onClick = onOpenCsvImport,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("open_csv_import_btn")
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = stringResource(R.string.btn_import_csv),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    onClick = { viewModel.generateAndShareAthletesReport() },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("export_athletes_pdf_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = stringResource(R.string.btn_pdf),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_pdf),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Certificate Status Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedCertFilter == CertFilter.ALL,
                        onClick = { selectedCertFilter = CertFilter.ALL },
                        label = { Text(stringResource(R.string.filter_all, athletes.size)) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCertFilter == CertFilter.VALID,
                        onClick = { selectedCertFilter = CertFilter.VALID },
                        label = { Text(stringResource(R.string.filter_cert_ok)) },
                        leadingIcon = {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCertFilter == CertFilter.EXPIRING,
                        onClick = { selectedCertFilter = CertFilter.EXPIRING },
                        label = { Text(stringResource(R.string.filter_cert_expiring)) },
                        leadingIcon = {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(16.dp))
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCertFilter == CertFilter.EXPIRED,
                        onClick = { selectedCertFilter = CertFilter.EXPIRED },
                        label = { Text(stringResource(R.string.filter_cert_expired)) },
                        leadingIcon = {
                            Icon(Icons.Default.Error, contentDescription = null, tint = StatusRed, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }

            // Age Group / Category Filter Chips (ideal for ~50 kids across age groups)
            if (categories.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { selectedCategoryFilter = null },
                            label = { Text(stringResource(R.string.filter_cat_all)) }
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                            },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (filteredAthletes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (athletes.isEmpty()) stringResource(R.string.empty_athletes) else stringResource(R.string.empty_athletes_filtered),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredAthletes, key = { it.id }) { athlete ->
                        val cert = certsMap[athlete.id]?.maxByOrNull { it.expiryTimestamp }
                        val attStats = attendanceRateMap[athlete.id]
                        AthleteCard(
                            athlete = athlete,
                            certificate = cert,
                            formattedFee = viewModel.formatMoney(athlete.monthlyFee),
                            attendanceStats = attStats,
                            onClick = { onOpenAthleteDetail(athlete) },
                            onCall = { phone -> PhotoStorageHelper.dialPhone(context, phone) },
                            onWhatsApp = { phone, msg -> PhotoStorageHelper.openWhatsApp(context, phone, msg) },
                            onEmail = { email -> PhotoStorageHelper.sendEmail(context, email) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { onOpenAthleteDetail(null) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_athlete_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add_athlete))
        }
    }
}

@Composable
fun AthleteCard(
    athlete: Athlete,
    certificate: MedicalCertificate?,
    formattedFee: String,
    attendanceStats: Pair<Int, Int>?,
    onClick: () -> Unit,
    onCall: (String) -> Unit,
    onWhatsApp: (String, String) -> Unit,
    onEmail: (String) -> Unit
) {
    val context = LocalContext.current
    val now = System.currentTimeMillis()
    val thirtyDays = 30L * 24 * 60 * 60 * 1000

    val (certText, certBg, certColor, certIcon) = when {
        certificate == null -> Quad(
            stringResource(R.string.cert_missing),
            StatusRedContainer,
            StatusRed,
            Icons.Default.Error
        )
        certificate.expiryTimestamp < now -> Quad(
            stringResource(R.string.cert_expired, certificate.expiryDate),
            StatusRedContainer,
            StatusRed,
            Icons.Default.Error
        )
        certificate.expiryTimestamp <= now + thirtyDays -> Quad(
            stringResource(R.string.cert_expiring, certificate.expiryDate),
            StatusAmberContainer,
            StatusAmber,
            Icons.Default.Warning
        )
        else -> Quad(
            stringResource(R.string.cert_valid, certificate.expiryDate),
            StatusGreenContainer,
            StatusGreen,
            Icons.Default.CheckCircle
        )
    }

    val primaryPhone = athlete.parentPhone.ifBlank { athlete.phone }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("athlete_card_${athlete.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    val initials = "${athlete.firstName.take(1)}${athlete.lastName.take(1)}".uppercase()
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = athlete.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!athlete.isActive) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.inactive_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = athlete.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = "• $formattedFee",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }

                if (attendanceStats != null && attendanceStats.second > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${attendanceStats.first}/${attendanceStats.second}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Certificate Badge
            Surface(
                color = certBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = certIcon,
                        contentDescription = null,
                        tint = certColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = certText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = certColor
                    )

                    if (!certificate?.photoPath.isNullOrBlank()) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.cert_photo_attached),
                            style = MaterialTheme.typography.labelSmall,
                            color = certColor.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (athlete.parentName.isNotBlank() || primaryPhone.isNotBlank()) {
                    Text(
                        text = if (athlete.parentName.isNotBlank()) "${athlete.parentName}: $primaryPhone" else primaryPhone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (primaryPhone.isNotBlank()) {
                        IconButton(onClick = { onCall(primaryPhone) }) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = stringResource(R.string.cd_call),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                onWhatsApp(
                                    primaryPhone,
                                    context.getString(R.string.wa_general_msg, athlete.fullName)
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = stringResource(R.string.cd_whatsapp),
                                tint = StatusGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (athlete.email.isNotBlank()) {
                        IconButton(onClick = { onEmail(athlete.email) }) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = stringResource(R.string.cd_email),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
