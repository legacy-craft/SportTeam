package com.example.ui

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.Athlete
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClubExpense
import com.example.data.model.MedicalCertificate
import com.example.data.model.MonthlyPayment
import com.example.data.model.TrainingSession
import com.example.data.repository.ClubRepository
import com.example.util.BackupManager
import com.example.util.CsvImportHelper
import com.example.util.PdfReportGenerator
import com.example.util.PhotoStorageHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AlertItem(
    val id: String,
    val type: AlertType,
    val title: String,
    val description: String,
    val dateInfo: String,
    val athlete: Athlete? = null,
    val phoneToContact: String = "",
    val trainingSessionId: Long? = null
)

enum class AlertType {
    CERTIFICATE_EXPIRED,
    CERTIFICATE_EXPIRING,
    UNPAID_FEE,
    UPCOMING_TRAINING
}

@OptIn(ExperimentalCoroutinesApi::class)
class ClubViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ClubRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = ClubRepository(db.clubDao())
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty(application)
        }
    }

    val athletes = repository.allAthletes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val certificates = repository.allCertificates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val trainingSessions = repository.allTrainingSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allAttendances = repository.allAttendances.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val payments = repository.allPayments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val expenses = repository.allExpenses.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _selectedSessionId = MutableStateFlow<Long?>(null)
    val selectedSessionId: StateFlow<Long?> = _selectedSessionId.asStateFlow()

    val sessionAttendances: StateFlow<List<Attendance>> = _selectedSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getAttendancesForSession(id)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val calendar = Calendar.getInstance()
    val selectedYear = MutableStateFlow(calendar.get(Calendar.YEAR))
    val selectedMonth = MutableStateFlow(calendar.get(Calendar.MONTH) + 1)

    val inAppAlerts: StateFlow<List<AlertItem>> = combine(
        athletes,
        certificates,
        payments,
        trainingSessions
    ) { athList, certList, payList, sessList ->
        computeAlerts(athList, certList, payList, sessList)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun selectSession(sessionId: Long) {
        _selectedSessionId.value = sessionId
    }

    fun clearSelectedSession() {
        _selectedSessionId.value = null
    }

    fun formatMoney(amount: Double): String {
        return try {
            NumberFormat.getCurrencyInstance(Locale.getDefault()).format(amount)
        } catch (e: Exception) {
            "€ %.2f".format(Locale.getDefault(), amount)
        }
    }

    private fun computeAlerts(
        athList: List<Athlete>,
        certList: List<MedicalCertificate>,
        payList: List<MonthlyPayment>,
        sessList: List<TrainingSession>
    ): List<AlertItem> {
        val ctx = getApplication<Application>()
        val alerts = mutableListOf<AlertItem>()
        val now = System.currentTimeMillis()
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000

        val athletesMap = athList.associateBy { it.id }
        val certsByAthlete = certList.groupBy { it.athleteId }

        for (athlete in athList.filter { it.isActive }) {
            val latestCert = certsByAthlete[athlete.id]?.maxByOrNull { it.expiryTimestamp }

            if (latestCert == null) {
                alerts.add(
                    AlertItem(
                        id = "cert_missing_${athlete.id}",
                        type = AlertType.CERTIFICATE_EXPIRED,
                        title = ctx.getString(R.string.alert_cert_missing_title),
                        description = ctx.getString(R.string.alert_cert_missing_desc, athlete.fullName),
                        dateInfo = ctx.getString(R.string.alert_urgent),
                        athlete = athlete,
                        phoneToContact = athlete.parentPhone.ifBlank { athlete.phone }
                    )
                )
            } else if (latestCert.expiryTimestamp < now) {
                alerts.add(
                    AlertItem(
                        id = "cert_expired_${athlete.id}",
                        type = AlertType.CERTIFICATE_EXPIRED,
                        title = ctx.getString(R.string.alert_cert_expired_title),
                        description = ctx.getString(R.string.alert_cert_expired_desc, athlete.fullName, latestCert.expiryDate),
                        dateInfo = ctx.getString(R.string.alert_expired_on, latestCert.expiryDate),
                        athlete = athlete,
                        phoneToContact = athlete.parentPhone.ifBlank { athlete.phone }
                    )
                )
            } else if (latestCert.expiryTimestamp <= now + thirtyDaysMillis) {
                val daysLeft = ((latestCert.expiryTimestamp - now) / (24 * 60 * 60 * 1000)).coerceAtLeast(0).toInt()
                alerts.add(
                    AlertItem(
                        id = "cert_expiring_${athlete.id}",
                        type = AlertType.CERTIFICATE_EXPIRING,
                        title = ctx.getString(R.string.alert_cert_expiring_title, daysLeft),
                        description = ctx.getString(R.string.alert_cert_expiring_desc, athlete.fullName, latestCert.expiryDate),
                        dateInfo = ctx.getString(R.string.alert_expires_on, latestCert.expiryDate),
                        athlete = athlete,
                        phoneToContact = athlete.parentPhone.ifBlank { athlete.phone }
                    )
                )
            }
        }

        val curCal = Calendar.getInstance()
        val curYear = curCal.get(Calendar.YEAR)
        val curMonth = curCal.get(Calendar.MONTH) + 1
        val curMonthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            .format(curCal.time)
            .replaceFirstChar { it.uppercase() }

        val unpaidCurrent = payList.filter { it.year == curYear && it.month == curMonth && !it.isPaid }
        for (payment in unpaidCurrent) {
            val athlete = athletesMap[payment.athleteId]
            if (athlete != null && athlete.isActive) {
                alerts.add(
                    AlertItem(
                        id = "unpaid_${payment.id}",
                        type = AlertType.UNPAID_FEE,
                        title = ctx.getString(R.string.alert_unpaid_title, curMonthLabel),
                        description = ctx.getString(R.string.alert_unpaid_desc, athlete.fullName, formatMoney(payment.amountDue)),
                        dateInfo = curMonthLabel,
                        athlete = athlete,
                        phoneToContact = athlete.parentPhone.ifBlank { athlete.phone }
                    )
                )
            }
        }

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayStr = sdf.format(Date())
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val threeDaysAhead = startOfToday + 3L * 24 * 60 * 60 * 1000

        val upcomingSessions = sessList.filter {
            it.date == todayStr || (it.dateTimestamp in startOfToday..threeDaysAhead)
        }.sortedBy { it.dateTimestamp }

        for (session in upcomingSessions.take(2)) {
            val isToday = session.date == todayStr
            alerts.add(
                AlertItem(
                    id = "training_upcoming_${session.id}",
                    type = AlertType.UPCOMING_TRAINING,
                    title = if (isToday) {
                        ctx.getString(R.string.alert_training_today_title)
                    } else {
                        ctx.getString(R.string.alert_training_upcoming_title, session.date)
                    },
                    description = ctx.getString(R.string.alert_training_desc, session.title, session.time, session.location),
                    dateInfo = "${session.date} ${session.time}",
                    trainingSessionId = session.id
                )
            )
        }

        return alerts
    }

    fun saveAthleteAndCertificate(
        athlete: Athlete,
        certificate: MedicalCertificate?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveAthleteAndCertificate(athlete, certificate)
            onComplete()
        }
    }

    fun deleteAthlete(athlete: Athlete) {
        viewModelScope.launch {
            repository.deleteAthlete(athlete)
        }
    }

    fun deleteCertificate(certificate: MedicalCertificate) {
        viewModelScope.launch {
            PhotoStorageHelper.deleteCertificateImage(certificate.photoPath)
            repository.deleteCertificate(certificate)
        }
    }

    fun saveTrainingSession(session: TrainingSession, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveTrainingSession(session)
            selectSession(id)
            onComplete(id)
        }
    }

    fun deleteTrainingSession(session: TrainingSession) {
        viewModelScope.launch {
            repository.deleteTrainingSession(session)
            if (_selectedSessionId.value == session.id) {
                _selectedSessionId.value = null
            }
        }
    }

    fun updateAttendanceStatus(sessionId: Long, athleteId: Long, status: AttendanceStatus, note: String = "") {
        viewModelScope.launch {
            repository.setAttendanceStatus(sessionId, athleteId, status, note)
        }
    }

    fun markAllPresent(sessionId: Long) {
        viewModelScope.launch {
            repository.setAllPresent(sessionId)
        }
    }

    fun generateMonthlyFees() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val y = selectedYear.value
            val m = selectedMonth.value
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, y)
                set(Calendar.MONTH, m - 1)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val label = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(cal.time)
                .replaceFirstChar { it.uppercase() }
            repository.generateMonthlyFeesForActiveAthletes(y, m, label)
            Toast.makeText(ctx, ctx.getString(R.string.fees_generated_toast, label), Toast.LENGTH_SHORT).show()
        }
    }

    fun togglePaymentPaid(payment: MonthlyPayment) {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val updated = if (payment.isPaid) {
                payment.copy(
                    isPaid = false,
                    amountPaid = 0.0,
                    paymentDate = null,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                payment.copy(
                    isPaid = true,
                    amountPaid = payment.amountDue,
                    paymentDate = sdf.format(Date()),
                    updatedAt = System.currentTimeMillis()
                )
            }
            repository.savePayment(updated)
        }
    }

    fun updatePaymentDetails(payment: MonthlyPayment, amountPaid: Double, method: String, date: String, notes: String) {
        viewModelScope.launch {
            val updated = payment.copy(
                amountPaid = amountPaid,
                isPaid = amountPaid >= payment.amountDue,
                paymentMethod = method,
                paymentDate = date,
                notes = notes,
                updatedAt = System.currentTimeMillis()
            )
            repository.savePayment(updated)
        }
    }

    fun saveExpense(expense: ClubExpense) {
        viewModelScope.launch {
            repository.saveExpense(expense)
        }
    }

    fun deleteExpense(expense: ClubExpense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun generateAndShareAthletesReport() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val aths = repository.getAllAthletesDirect()
            val certs = repository.getAllCertificatesDirect()
            val certsMap = aths.associate { ath ->
                ath.id to certs.filter { it.athleteId == ath.id }.maxByOrNull { it.expiryTimestamp }
            }
            val file = PdfReportGenerator.generateAthletesAndCertificatesReport(
                context = ctx,
                athletes = aths,
                certificatesMap = certsMap
            )
            PdfReportGenerator.sharePdf(ctx, file, ctx.getString(R.string.pdf_report_athletes_name))
        }
    }

    fun generateAndSharePaymentsReport(year: Int, month: Int) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val pays = repository.getAllPaymentsDirect().filter { it.year == year && it.month == month }
            val aths = repository.getAllAthletesDirect().associateBy { it.id }
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
            }
            val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(cal.time)
                .replaceFirstChar { it.uppercase() }

            val file = PdfReportGenerator.generateMonthlyPaymentsReport(
                context = ctx,
                monthLabel = monthLabel,
                payments = pays,
                athletesMap = aths
            )
            PdfReportGenerator.sharePdf(ctx, file, ctx.getString(R.string.pdf_report_payments_name, monthLabel))
        }
    }

    fun generateAndShareAttendanceReport(sessionId: Long) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val session = repository.getAllTrainingSessionsDirect().firstOrNull { it.id == sessionId } ?: return@launch
            val atts = repository.getAttendancesForSessionDirect(sessionId)
            val aths = repository.getAllAthletesDirect().associateBy { it.id }

            val file = PdfReportGenerator.generateAttendanceReport(
                context = ctx,
                session = session,
                attendances = atts,
                athletesMap = aths
            )
            PdfReportGenerator.sharePdf(ctx, file, ctx.getString(R.string.pdf_report_attendance_name, session.date))
        }
    }

    fun shareFullBackup() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            try {
                val file = BackupManager.createBackupFile(ctx, repository)
                BackupManager.shareBackup(ctx, file)
            } catch (e: Exception) {
                Toast.makeText(ctx, ctx.getString(R.string.backup_error_msg, e.message ?: ""), Toast.LENGTH_LONG).show()
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val result = BackupManager.restoreBackupFromUri(ctx, uri, repository)
            result.fold(
                onSuccess = { stats ->
                    val msg = ctx.getString(
                        R.string.restore_success_msg,
                        stats.athletesCount,
                        stats.certificatesCount,
                        stats.sessionsCount
                    )
                    onResult(true, msg)
                },
                onFailure = { error ->
                    onResult(false, ctx.getString(R.string.restore_error_msg, error.message ?: ""))
                }
            )
        }
    }

    fun importAthletesFromCsv(
        rows: List<CsvImportHelper.ImportedAthleteRow>,
        skipDuplicates: Boolean = true,
        onComplete: (Int, Int) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val (imported, skipped) = repository.importAthletesFromCsv(rows, skipDuplicates)
            val msg = if (skipped > 0) {
                ctx.getString(R.string.csv_import_done_with_skip, imported, skipped)
            } else {
                ctx.getString(R.string.csv_import_done, imported)
            }
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
            onComplete(imported, skipped)
        }
    }

    fun shareSampleCsvTemplate() {
        val ctx = getApplication<Application>()
        CsvImportHelper.shareSampleCsvTemplate(ctx)
    }

    fun clearAllData(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            repository.clearAllData(ctx)
            _selectedSessionId.value = null
            Toast.makeText(ctx, ctx.getString(R.string.data_cleared_toast), Toast.LENGTH_SHORT).show()
            onComplete()
        }
    }
}
