package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Athlete
import com.example.data.model.MedicalCertificate
import com.example.util.PhotoStorageHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AthleteDetailDialog(
    athlete: Athlete?,
    latestCertificate: MedicalCertificate?,
    onDismiss: () -> Unit,
    onSaveAthleteAndCertificate: (Athlete, MedicalCertificate?) -> Unit,
    onDeleteAthlete: ((Athlete) -> Unit)?,
    onDeleteCertificate: ((MedicalCertificate) -> Unit)?
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    var firstName by remember { mutableStateOf(athlete?.firstName ?: "") }
    var lastName by remember { mutableStateOf(athlete?.lastName ?: "") }
    var address by remember { mutableStateOf(athlete?.address ?: "") }
    var phone by remember { mutableStateOf(athlete?.phone ?: "") }
    var email by remember { mutableStateOf(athlete?.email ?: "") }
    var birthDate by remember { mutableStateOf(athlete?.birthDate ?: "") }
    var category by remember { mutableStateOf(athlete?.category ?: "U12") }
    var role by remember { mutableStateOf(athlete?.role ?: "") }
    var membershipNumber by remember { mutableStateOf(athlete?.membershipNumber ?: "") }
    var parentName by remember { mutableStateOf(athlete?.parentName ?: "") }
    var parentPhone by remember { mutableStateOf(athlete?.parentPhone ?: "") }
    var notes by remember { mutableStateOf(athlete?.notes ?: "") }
    var monthlyFeeStr by remember { mutableStateOf(athlete?.monthlyFee?.toString() ?: "35.0") }
    var isActive by remember { mutableStateOf(athlete?.isActive ?: true) }

    var certIssueDate by remember { mutableStateOf(latestCertificate?.issueDate ?: "") }
    var certExpiryDate by remember { mutableStateOf(latestCertificate?.expiryDate ?: "") }
    var certDoctor by remember { mutableStateOf(latestCertificate?.doctorOrCenter ?: "") }
    var certNotes by remember { mutableStateOf(latestCertificate?.notes ?: "") }
    var certPhotoPath by remember { mutableStateOf(latestCertificate?.photoPath) }
    var showFullPhotoDialog by remember { mutableStateOf(false) }
    var showExtraNotesSection by remember {
        mutableStateOf(
            !athlete?.notes.isNullOrBlank() || !athlete?.role.isNullOrBlank() || !athlete?.phone.isNullOrBlank()
        )
    }

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    // Android Photo Picker (zero-permission)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = PhotoStorageHelper.saveCertificateImage(context, uri)
            if (savedPath != null) {
                certPhotoPath = savedPath
            }
        }
    }

    // Camera Capture via FileProvider (zero dangerous permission needed)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val file = pendingCameraFile
        if (success && file != null && file.exists()) {
            certPhotoPath = file.absolutePath
        } else if (file != null && file.exists()) {
            file.delete()
        }
        pendingCameraFile = null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxSize(0.92f)
                .clip(RoundedCornerShape(20.dp)),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = athlete?.fullName ?: stringResource(R.string.dialog_new_athlete),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (athlete == null) stringResource(R.string.dialog_new_athlete_sub) else stringResource(R.string.dialog_edit_athlete_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_athlete_dialog")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                // Tabs
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.tab_profile)) },
                        icon = { Icon(Icons.Default.Person, contentDescription = null) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.tab_medical_cert)) },
                        icon = { Icon(Icons.Default.MedicalServices, contentDescription = null) }
                    )
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedTab == 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                label = { Text(stringResource(R.string.field_first_name)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_first_name"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it },
                                label = { Text(stringResource(R.string.field_last_name)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_last_name"),
                                singleLine = true
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = { category = it },
                                label = { Text(stringResource(R.string.field_category)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = monthlyFeeStr,
                                onValueChange = { monthlyFeeStr = it },
                                label = { Text(stringResource(R.string.field_monthly_fee)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = birthDate,
                                onValueChange = { birthDate = it },
                                label = { Text(stringResource(R.string.field_birth_date)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = membershipNumber,
                                onValueChange = { membershipNumber = it },
                                label = { Text(stringResource(R.string.field_membership_id)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        // Parent Contact Card (Primary liaison section)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.parent_section_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = parentName,
                                    onValueChange = { parentName = it },
                                    label = { Text(stringResource(R.string.field_parent_name)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = parentPhone,
                                    onValueChange = { parentPhone = it },
                                    label = { Text(stringResource(R.string.field_parent_phone)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                                )
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it },
                                    label = { Text(stringResource(R.string.field_email)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                                )
                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    label = { Text(stringResource(R.string.field_address)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }

                        // Active Status Switch
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.field_active_status),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = stringResource(R.string.field_active_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isActive,
                                    onCheckedChange = { isActive = it },
                                    modifier = Modifier.testTag("switch_athlete_active")
                                )
                            }
                        }

                        // Subtle / secondary additional notes & optional fields
                        Surface(
                            onClick = { showExtraNotesSection = !showExtraNotesSection },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.section_additional_notes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (showExtraNotesSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (showExtraNotesSection) {
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text(stringResource(R.string.field_notes)) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 1,
                                maxLines = 3
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text(stringResource(R.string.field_phone)) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                                )
                                OutlinedTextField(
                                    value = role,
                                    onValueChange = { role = it },
                                    label = { Text(stringResource(R.string.field_specialty)) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    } else {
                        // TAB 1: MEDICAL CERTIFICATE
                        Text(
                            text = stringResource(R.string.cert_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.cert_section_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = certIssueDate,
                                onValueChange = {
                                    certIssueDate = it
                                    if (it.length == 10 && certExpiryDate.isBlank()) {
                                        try {
                                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                            val d = sdf.parse(it)
                                            if (d != null) {
                                                val c = Calendar.getInstance().apply { time = d; add(Calendar.YEAR, 1) }
                                                certExpiryDate = sdf.format(c.time)
                                            }
                                        } catch (_: Exception) { }
                                    }
                                },
                                label = { Text(stringResource(R.string.field_issue_date)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = certExpiryDate,
                                onValueChange = { certExpiryDate = it },
                                label = { Text(stringResource(R.string.field_expiry_date)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        OutlinedTextField(
                            value = certDoctor,
                            onValueChange = { certDoctor = it },
                            label = { Text(stringResource(R.string.field_doctor)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = certNotes,
                            onValueChange = { certNotes = it },
                            label = { Text(stringResource(R.string.field_cert_notes)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Photo Upload / Camera / Viewer Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cert_photo_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val (uri, file) = PhotoStorageHelper.createCameraPhotoFile(context)
                                            pendingCameraFile = file
                                            cameraLauncher.launch(uri)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.btn_take_photo))
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.btn_pick_gallery))
                                    }
                                }

                                if (certPhotoPath != null && File(certPhotoPath!!).exists()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                            .clickable { showFullPhotoDialog = true }
                                    ) {
                                        AsyncImage(
                                            model = File(certPhotoPath!!),
                                            contentDescription = stringResource(R.string.cert_photo_title),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )

                                        Surface(
                                            color = Color.Black.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(bottomStart = 8.dp),
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ZoomIn,
                                                    contentDescription = stringResource(R.string.tap_to_zoom),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.tap_to_zoom),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        if (latestCertificate != null && onDeleteCertificate != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    onDeleteCertificate(latestCertificate)
                                                    certPhotoPath = null
                                                    certIssueDate = ""
                                                    certExpiryDate = ""
                                                    certDoctor = ""
                                                    certNotes = ""
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(stringResource(R.string.btn_delete))
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.width(1.dp))
                                        }

                                        OutlinedButton(
                                            onClick = { certPhotoPath = null },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.btn_remove_photo))
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(110.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Default.Image,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(R.string.no_photo_attached),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Bottom Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (athlete != null && onDeleteAthlete != null) {
                        IconButton(
                            onClick = {
                                onDeleteAthlete(athlete)
                                onDismiss()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.btn_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text(stringResource(R.string.btn_cancel))
                        }

                        Button(
                            onClick = {
                                if (firstName.isBlank() || lastName.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.error_name_required),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    selectedTab = 0
                                    return@Button
                                }
                                val fee = monthlyFeeStr.replace(",", ".").toDoubleOrNull() ?: 35.0
                                val athleteToSave = (athlete ?: Athlete(firstName = firstName, lastName = lastName)).copy(
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    address = address.trim(),
                                    phone = phone.trim(),
                                    email = email.trim(),
                                    birthDate = birthDate.trim(),
                                    category = category.trim().ifBlank { "U12" },
                                    role = role.trim(),
                                    membershipNumber = membershipNumber.trim(),
                                    parentName = parentName.trim(),
                                    parentPhone = parentPhone.trim(),
                                    notes = notes.trim(),
                                    monthlyFee = fee,
                                    isActive = isActive
                                )

                                val certToSave = if (certExpiryDate.isNotBlank() || certPhotoPath != null) {
                                    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                    val expText = certExpiryDate.trim().ifBlank {
                                        val c = Calendar.getInstance().apply { add(Calendar.YEAR, 1) }
                                        sdf.format(c.time)
                                    }
                                    val expTimestamp = try {
                                        sdf.parse(expText)?.time ?: System.currentTimeMillis()
                                    } catch (_: Exception) {
                                        System.currentTimeMillis()
                                    }

                                    (latestCertificate ?: MedicalCertificate(
                                        athleteId = athleteToSave.id,
                                        issueDate = certIssueDate.ifBlank { sdf.format(Date()) },
                                        expiryDate = expText,
                                        expiryTimestamp = expTimestamp
                                    )).copy(
                                        issueDate = certIssueDate.trim().ifBlank { sdf.format(Date()) },
                                        expiryDate = expText,
                                        expiryTimestamp = expTimestamp,
                                        doctorOrCenter = certDoctor.trim(),
                                        notes = certNotes.trim(),
                                        photoPath = certPhotoPath
                                    )
                                } else {
                                    null
                                }

                                onSaveAthleteAndCertificate(athleteToSave, certToSave)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("save_athlete_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_save))
                        }
                    }
                }
            }
        }
    }

    if (showFullPhotoDialog && certPhotoPath != null) {
        CertificatePhotoViewerDialog(
            photoPath = certPhotoPath!!,
            athleteName = "$firstName $lastName",
            onDismiss = { showFullPhotoDialog = false }
        )
    }
}

@Composable
fun CertificatePhotoViewerDialog(
    photoPath: String,
    athleteName: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = stringResource(R.string.cert_viewer_title, athleteName),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.cert_viewer_title, athleteName),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
