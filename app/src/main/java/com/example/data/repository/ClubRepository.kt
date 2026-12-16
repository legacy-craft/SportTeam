package com.example.data.repository

import android.content.Context
import com.example.data.local.ClubDao
import com.example.data.model.Athlete
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClubExpense
import com.example.data.model.MedicalCertificate
import com.example.data.model.MonthlyPayment
import com.example.data.model.TrainingSession
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ClubRepository(private val dao: ClubDao) {

    val allAthletes: Flow<List<Athlete>> = dao.getAllAthletes()
    val activeAthletes: Flow<List<Athlete>> = dao.getActiveAthletes()
    val allCertificates: Flow<List<MedicalCertificate>> = dao.getAllCertificates()
    val allTrainingSessions: Flow<List<TrainingSession>> = dao.getAllTrainingSessions()
    val allAttendances: Flow<List<Attendance>> = dao.getAllAttendances()
    val allPayments: Flow<List<MonthlyPayment>> = dao.getAllPayments()
    val unpaidPayments: Flow<List<MonthlyPayment>> = dao.getUnpaidPayments()
    val allExpenses: Flow<List<ClubExpense>> = dao.getAllExpenses()

    fun getAthleteById(id: Long): Flow<Athlete?> = dao.getAthleteById(id)
    suspend fun getAthleteByIdDirect(id: Long): Athlete? = dao.getAthleteByIdDirect(id)
    fun getCertificatesForAthlete(athleteId: Long): Flow<List<MedicalCertificate>> = dao.getCertificatesForAthlete(athleteId)
    fun getLatestCertificateForAthlete(athleteId: Long): Flow<MedicalCertificate?> = dao.getLatestCertificateForAthlete(athleteId)
    suspend fun getLatestCertificateForAthleteDirect(athleteId: Long): MedicalCertificate? = dao.getLatestCertificateForAthleteDirect(athleteId)

    fun getTrainingSessionById(id: Long): Flow<TrainingSession?> = dao.getTrainingSessionById(id)
    fun getAttendancesForSession(sessionId: Long): Flow<List<Attendance>> = dao.getAttendancesForSession(sessionId)
    suspend fun getAttendancesForSessionDirect(sessionId: Long): List<Attendance> = dao.getAttendancesForSessionDirect(sessionId)
    fun getAttendancesForAthlete(athleteId: Long): Flow<List<Attendance>> = dao.getAttendancesForAthlete(athleteId)

    fun getPaymentsForAthlete(athleteId: Long): Flow<List<MonthlyPayment>> = dao.getPaymentsForAthlete(athleteId)
    fun getPaymentsForPeriod(year: Int, month: Int): Flow<List<MonthlyPayment>> = dao.getPaymentsForPeriod(year, month)

    // Inserts & updates
    suspend fun saveAthlete(athlete: Athlete): Long {
        return dao.insertAthlete(athlete)
    }

    suspend fun saveAthleteAndCertificate(athlete: Athlete, certificate: MedicalCertificate?): Long {
        val insertedId = dao.insertAthlete(athlete)
        val actualAthleteId = if (athlete.id == 0L) insertedId else athlete.id
        if (certificate != null) {
            dao.insertCertificate(certificate.copy(athleteId = actualAthleteId))
        }
        return actualAthleteId
    }

    suspend fun importAthletesFromCsv(
        rows: List<com.example.util.CsvImportHelper.ImportedAthleteRow>,
        skipDuplicates: Boolean = true
    ): Pair<Int, Int> {
        val existing = dao.getAllAthletesDirect()
        val existingKeys = existing.map {
            "${it.firstName.trim().lowercase()}|${it.lastName.trim().lowercase()}|${it.birthDate.trim()}"
        }.toMutableSet()
        val existingNameOnlyKeys = existing.map {
            "${it.firstName.trim().lowercase()}|${it.lastName.trim().lowercase()}"
        }.toMutableSet()

        var importedCount = 0
        var skippedDuplicates = 0

        for (row in rows) {
            val a = row.athlete
            val fullKey = "${a.firstName.trim().lowercase()}|${a.lastName.trim().lowercase()}|${a.birthDate.trim()}"
            val nameKey = "${a.firstName.trim().lowercase()}|${a.lastName.trim().lowercase()}"
            val isDuplicate = if (a.birthDate.isNotBlank()) {
                existingKeys.contains(fullKey)
            } else {
                existingNameOnlyKeys.contains(nameKey)
            }

            if (skipDuplicates && isDuplicate) {
                skippedDuplicates++
                continue
            }

            val athleteId = dao.insertAthlete(a)
            val cert = com.example.util.CsvImportHelper.buildMedicalCertificate(athleteId, row)
            if (cert != null) {
                dao.insertCertificate(cert)
            }
            existingKeys.add(fullKey)
            existingNameOnlyKeys.add(nameKey)
            importedCount++
        }
        return importedCount to skippedDuplicates
    }

    suspend fun deleteAthlete(athlete: Athlete) {
        val certs = dao.getAllCertificatesDirect().filter { it.athleteId == athlete.id }
        certs.forEach { cert ->
            if (!cert.photoPath.isNullOrBlank()) {
                runCatching { File(cert.photoPath).delete() }
            }
        }
        dao.deleteAthlete(athlete)
    }

    suspend fun saveCertificate(certificate: MedicalCertificate): Long {
        return dao.insertCertificate(certificate)
    }

    suspend fun deleteCertificate(certificate: MedicalCertificate) {
        dao.deleteCertificate(certificate)
    }

    suspend fun saveTrainingSession(session: TrainingSession): Long {
        val id = dao.insertTrainingSession(session)
        val actualSessionId = if (session.id == 0L) id else session.id
        // Pre-create attendance records for all active athletes if new session
        if (session.id == 0L) {
            val athletes = dao.getAllAthletesDirect().filter { it.isActive }
            val existing = dao.getAttendancesForSessionDirect(actualSessionId).map { it.athleteId }.toSet()
            val newAttendances = athletes
                .filter { !existing.contains(it.id) }
                .map { athlete ->
                    Attendance(
                        trainingSessionId = actualSessionId,
                        athleteId = athlete.id,
                        status = AttendanceStatus.PRESENT
                    )
                }
            if (newAttendances.isNotEmpty()) {
                dao.insertAttendances(newAttendances)
            }
        }
        return actualSessionId
    }

    suspend fun deleteTrainingSession(session: TrainingSession) {
        dao.deleteTrainingSession(session)
    }

    suspend fun setAttendanceStatus(sessionId: Long, athleteId: Long, status: AttendanceStatus, note: String = "") {
        val existing = dao.getAttendancesForSessionDirect(sessionId).firstOrNull { it.athleteId == athleteId }
        dao.upsertAttendance(
            Attendance(
                id = existing?.id ?: 0L,
                trainingSessionId = sessionId,
                athleteId = athleteId,
                status = status,
                note = note.ifEmpty { existing?.note ?: "" }
            )
        )
    }

    suspend fun setAllPresent(sessionId: Long) {
        val athletes = dao.getAllAthletesDirect().filter { it.isActive }
        val existingMap = dao.getAttendancesForSessionDirect(sessionId).associateBy { it.athleteId }
        val list = athletes.map { ath ->
            val existing = existingMap[ath.id]
            Attendance(
                id = existing?.id ?: 0L,
                trainingSessionId = sessionId,
                athleteId = ath.id,
                status = AttendanceStatus.PRESENT,
                note = existing?.note ?: ""
            )
        }
        dao.insertAttendances(list)
    }

    suspend fun savePayment(payment: MonthlyPayment): Long {
        return dao.upsertPayment(payment)
    }

    suspend fun deletePayment(payment: MonthlyPayment) {
        dao.deletePayment(payment)
    }

    suspend fun generateMonthlyFeesForActiveAthletes(year: Int, month: Int, monthLabel: String) {
        val athletes = dao.getAllAthletesDirect().filter { it.isActive }
        val existing = dao.getAllPaymentsDirect().filter { it.year == year && it.month == month }
        val existingAthleteIds = existing.map { it.athleteId }.toSet()

        val newPayments = athletes
            .filter { !existingAthleteIds.contains(it.id) }
            .map { athlete ->
                MonthlyPayment(
                    athleteId = athlete.id,
                    year = year,
                    month = month,
                    monthLabel = monthLabel,
                    amountDue = athlete.monthlyFee,
                    amountPaid = 0.0,
                    isPaid = false
                )
            }
        if (newPayments.isNotEmpty()) {
            dao.insertPayments(newPayments)
        }
    }

    suspend fun saveExpense(expense: ClubExpense): Long {
        return dao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: ClubExpense) {
        dao.deleteExpense(expense)
    }

    // Direct access for export/backup
    suspend fun getAllAthletesDirect() = dao.getAllAthletesDirect()
    suspend fun getAllCertificatesDirect() = dao.getAllCertificatesDirect()
    suspend fun getAllTrainingSessionsDirect() = dao.getAllTrainingSessionsDirect()
    suspend fun getAllAttendancesDirect() = dao.getAllAttendancesDirect()
    suspend fun getAllPaymentsDirect() = dao.getAllPaymentsDirect()
    suspend fun getAllExpensesDirect() = dao.getAllExpensesDirect()

    suspend fun clearAllData(context: Context) {
        dao.clearAttendances()
        dao.clearTrainingSessions()
        dao.clearMonthlyPayments()
        dao.clearMedicalCertificates()
        dao.clearExpenses()
        dao.clearAthletes()

        // Delete locally stored certificate photos
        val certsDir = File(context.filesDir, "certificates")
        if (certsDir.exists()) {
            certsDir.listFiles()?.forEach { it.delete() }
        }

        // Prevent sample data from auto-repopulating on next launch
        val prefs = context.getSharedPreferences("sportteam_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("initial_seed_done", true).apply()
    }

    // Restore from backup
    suspend fun restoreDatabase(
        athletes: List<Athlete>,
        certificates: List<MedicalCertificate>,
        sessions: List<TrainingSession>,
        attendances: List<Attendance>,
        payments: List<MonthlyPayment>,
        expenses: List<ClubExpense>
    ) {
        dao.clearAttendances()
        dao.clearTrainingSessions()
        dao.clearMonthlyPayments()
        dao.clearMedicalCertificates()
        dao.clearExpenses()
        dao.clearAthletes()

        dao.insertAthletes(athletes)
        dao.insertCertificates(certificates)
        dao.insertTrainingSessions(sessions)
        dao.insertAttendances(attendances)
        dao.insertPayments(payments)
        dao.insertExpenses(expenses)
    }

    suspend fun seedInitialDataIfEmpty(context: Context) {
        val prefs = context.getSharedPreferences("sportteam_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("initial_seed_done", false)) return

        val count = dao.getAllAthletesDirect().size
        if (count > 0) {
            prefs.edit().putBoolean("initial_seed_done", true).apply()
            return
        }

        val sampleAthletes = listOf(
            Athlete(
                firstName = "Marco",
                lastName = "Rossi",
                address = "Via Roma 12",
                phone = "333 1234567",
                email = "famiglia.rossi@email.it",
                birthDate = "15/04/2015",
                category = "Esordienti 10",
                role = "60m / Vortex",
                membershipNumber = "FID-10421",
                parentName = "Paolo Rossi",
                parentPhone = "333 9876543",
                notes = "Taglia canotta: S",
                monthlyFee = 35.0,
                isActive = true
            ),
            Athlete(
                firstName = "Sofia",
                lastName = "Bianchi",
                address = "Corso Garibaldi 45",
                phone = "",
                email = "sofia.b@email.it",
                birthDate = "22/09/2014",
                category = "Ragazzi",
                role = "Salto in Lungo",
                membershipNumber = "FID-10422",
                parentName = "Laura Ferrari",
                parentPhone = "339 5551234",
                notes = "Scarpe chiodate 37",
                monthlyFee = 35.0,
                isActive = true
            ),
            Athlete(
                firstName = "Matteo",
                lastName = "Verdi",
                address = "Piazza Dante 8",
                phone = "",
                email = "verdi.matteo@email.it",
                birthDate = "10/01/2016",
                category = "Esordienti 8",
                role = "50m / Ostacoli",
                membershipNumber = "FID-10423",
                parentName = "Giuseppe Verdi",
                parentPhone = "340 9988776",
                notes = "",
                monthlyFee = 35.0,
                isActive = true
            ),
            Athlete(
                firstName = "Chiara",
                lastName = "Conti",
                address = "Via Verdi 19",
                phone = "",
                email = "conti.famiglia@email.it",
                birthDate = "03/11/2014",
                category = "Ragazzi",
                role = "600m Mezzofondo",
                membershipNumber = "FID-10424",
                parentName = "Roberto Conti",
                parentPhone = "347 1112233",
                notes = "Taglia M",
                monthlyFee = 35.0,
                isActive = true
            ),
            Athlete(
                firstName = "Lorenzo",
                lastName = "Russo",
                address = "Via Manzoni 3",
                phone = "",
                email = "russo.lorenzo@email.it",
                birthDate = "18/06/2015",
                category = "Esordienti 10",
                role = "Staffetta 4x50m",
                membershipNumber = "FID-10425",
                parentName = "Elena Russo",
                parentPhone = "320 8877665",
                notes = "",
                monthlyFee = 35.0,
                isActive = true
            )
        )

        val sdfDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val curCal = Calendar.getInstance()
        val curYear = curCal.get(Calendar.YEAR)
        val curMonth = curCal.get(Calendar.MONTH) + 1
        val curMonthLabel = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            .format(curCal.time)
            .replaceFirstChar { it.uppercase() }

        for (a in sampleAthletes) {
            val athleteId = dao.insertAthlete(a)
            val cal = Calendar.getInstance()
            when (a.firstName) {
                "Marco" -> {
                    cal.add(Calendar.MONTH, 8)
                    dao.insertCertificate(
                        MedicalCertificate(
                            athleteId = athleteId,
                            issueDate = sdfDate.format(Date()),
                            expiryDate = sdfDate.format(cal.time),
                            expiryTimestamp = cal.timeInMillis,
                            notes = "Non agonistico"
                        )
                    )
                }
                "Sofia" -> {
                    cal.add(Calendar.DAY_OF_YEAR, 12)
                    dao.insertCertificate(
                        MedicalCertificate(
                            athleteId = athleteId,
                            issueDate = "28/12/2025",
                            expiryDate = sdfDate.format(cal.time),
                            expiryTimestamp = cal.timeInMillis,
                            notes = "Agonistico"
                        )
                    )
                }
                "Matteo" -> {
                    cal.add(Calendar.DAY_OF_YEAR, -5)
                    dao.insertCertificate(
                        MedicalCertificate(
                            athleteId = athleteId,
                            issueDate = "10/12/2025",
                            expiryDate = sdfDate.format(cal.time),
                            expiryTimestamp = cal.timeInMillis,
                            notes = "Non agonistico"
                        )
                    )
                }
                "Chiara" -> {
                    cal.add(Calendar.MONTH, 5)
                    dao.insertCertificate(
                        MedicalCertificate(
                            athleteId = athleteId,
                            issueDate = "01/10/2025",
                            expiryDate = sdfDate.format(cal.time),
                            expiryTimestamp = cal.timeInMillis,
                            notes = "Agonistico"
                        )
                    )
                }
            }

            val isPaidCurrent = (a.firstName == "Marco" || a.firstName == "Matteo")
            dao.upsertPayment(
                MonthlyPayment(
                    athleteId = athleteId,
                    year = curYear,
                    month = curMonth,
                    monthLabel = curMonthLabel,
                    amountDue = a.monthlyFee,
                    amountPaid = if (isPaidCurrent) a.monthlyFee else 0.0,
                    paymentDate = if (isPaidCurrent) sdfDate.format(Date()) else null,
                    paymentMethod = if (isPaidCurrent) "Bonifico" else "Contanti",
                    isPaid = isPaidCurrent,
                    notes = ""
                )
            )
        }

        val today = Calendar.getInstance()
        val s1Id = dao.insertTrainingSession(
            TrainingSession(
                date = sdfDate.format(today.time),
                dateTimestamp = today.timeInMillis,
                time = "17:00 - 18:30",
                location = "Pista Comunale di Atletica",
                title = "Velocità, partenze e salto in lungo",
                notes = "Coni, funicelle e fettuccia metrica"
            )
        )
        val allAthletesList = dao.getAllAthletesDirect()
        for ((index, ath) in allAthletesList.withIndex()) {
            val status = when (index) {
                0, 1, 2 -> AttendanceStatus.PRESENT
                3 -> AttendanceStatus.EXCUSED
                else -> AttendanceStatus.ABSENT
            }
            dao.upsertAttendance(
                Attendance(
                    trainingSessionId = s1Id,
                    athleteId = ath.id,
                    status = status
                )
            )
        }

        val twoDaysAgo = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }
        val s2Id = dao.insertTrainingSession(
            TrainingSession(
                date = sdfDate.format(twoDaysAgo.time),
                dateTimestamp = twoDaysAgo.timeInMillis,
                time = "17:00 - 18:30",
                location = "Pista Comunale di Atletica",
                title = "Circuito ostacoli bassi e lancio del vortex",
                notes = "10 ostacolini da 40cm e 8 vortex"
            )
        )
        for (ath in allAthletesList) {
            dao.upsertAttendance(
                Attendance(
                    trainingSessionId = s2Id,
                    athleteId = ath.id,
                    status = AttendanceStatus.PRESENT
                )
            )
        }

        dao.insertExpense(
            ClubExpense(
                title = "Ostacolini bassi + 6 Vortex allenamento",
                amount = 92.0,
                date = sdfDate.format(Date()),
                category = "Materiale",
                notes = ""
            )
        )

        prefs.edit().putBoolean("initial_seed_done", true).apply()
    }
}
