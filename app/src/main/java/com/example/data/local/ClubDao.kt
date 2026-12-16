package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Athlete
import com.example.data.model.Attendance
import com.example.data.model.ClubExpense
import com.example.data.model.MedicalCertificate
import com.example.data.model.MonthlyPayment
import com.example.data.model.TrainingSession
import kotlinx.coroutines.flow.Flow

@Dao
interface ClubDao {

    // === ATHLETES ===
    @Query("SELECT * FROM athletes ORDER BY lastName ASC, firstName ASC")
    fun getAllAthletes(): Flow<List<Athlete>>

    @Query("SELECT * FROM athletes WHERE isActive = 1 ORDER BY lastName ASC, firstName ASC")
    fun getActiveAthletes(): Flow<List<Athlete>>

    @Query("SELECT * FROM athletes WHERE id = :id")
    fun getAthleteById(id: Long): Flow<Athlete?>

    @Query("SELECT * FROM athletes WHERE id = :id LIMIT 1")
    suspend fun getAthleteByIdDirect(id: Long): Athlete?

    @Query("SELECT * FROM athletes")
    suspend fun getAllAthletesDirect(): List<Athlete>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAthlete(athlete: Athlete): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAthletes(athletes: List<Athlete>)

    @Update
    suspend fun updateAthlete(athlete: Athlete)

    @Delete
    suspend fun deleteAthlete(athlete: Athlete)

    @Query("DELETE FROM athletes WHERE id = :id")
    suspend fun deleteAthleteById(id: Long)

    // === MEDICAL CERTIFICATES ===
    @Query("SELECT * FROM medical_certificates ORDER BY expiryTimestamp ASC")
    fun getAllCertificates(): Flow<List<MedicalCertificate>>

    @Query("SELECT * FROM medical_certificates")
    suspend fun getAllCertificatesDirect(): List<MedicalCertificate>

    @Query("SELECT * FROM medical_certificates WHERE athleteId = :athleteId ORDER BY expiryTimestamp DESC")
    fun getCertificatesForAthlete(athleteId: Long): Flow<List<MedicalCertificate>>

    @Query("SELECT * FROM medical_certificates WHERE athleteId = :athleteId ORDER BY expiryTimestamp DESC LIMIT 1")
    fun getLatestCertificateForAthlete(athleteId: Long): Flow<MedicalCertificate?>

    @Query("SELECT * FROM medical_certificates WHERE athleteId = :athleteId ORDER BY expiryTimestamp DESC LIMIT 1")
    suspend fun getLatestCertificateForAthleteDirect(athleteId: Long): MedicalCertificate?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificate(certificate: MedicalCertificate): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificates(certificates: List<MedicalCertificate>)

    @Update
    suspend fun updateCertificate(certificate: MedicalCertificate)

    @Delete
    suspend fun deleteCertificate(certificate: MedicalCertificate)

    // === TRAINING SESSIONS ===
    @Query("SELECT * FROM training_sessions ORDER BY dateTimestamp DESC")
    fun getAllTrainingSessions(): Flow<List<TrainingSession>>

    @Query("SELECT * FROM training_sessions")
    suspend fun getAllTrainingSessionsDirect(): List<TrainingSession>

    @Query("SELECT * FROM training_sessions WHERE id = :id")
    fun getTrainingSessionById(id: Long): Flow<TrainingSession?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrainingSession(session: TrainingSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrainingSessions(sessions: List<TrainingSession>)

    @Update
    suspend fun updateTrainingSession(session: TrainingSession)

    @Delete
    suspend fun deleteTrainingSession(session: TrainingSession)

    // === ATTENDANCES ===
    @Query("SELECT * FROM attendances WHERE trainingSessionId = :sessionId")
    fun getAttendancesForSession(sessionId: Long): Flow<List<Attendance>>

    @Query("SELECT * FROM attendances WHERE trainingSessionId = :sessionId")
    suspend fun getAttendancesForSessionDirect(sessionId: Long): List<Attendance>

    @Query("SELECT * FROM attendances WHERE athleteId = :athleteId")
    fun getAttendancesForAthlete(athleteId: Long): Flow<List<Attendance>>

    @Query("SELECT * FROM attendances")
    fun getAllAttendances(): Flow<List<Attendance>>

    @Query("SELECT * FROM attendances")
    suspend fun getAllAttendancesDirect(): List<Attendance>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(attendance: Attendance): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendances(attendances: List<Attendance>)

    @Query("DELETE FROM attendances WHERE trainingSessionId = :sessionId")
    suspend fun deleteAttendancesForSession(sessionId: Long)

    // === MONTHLY PAYMENTS ===
    @Query("SELECT * FROM monthly_payments ORDER BY year DESC, month DESC")
    fun getAllPayments(): Flow<List<MonthlyPayment>>

    @Query("SELECT * FROM monthly_payments")
    suspend fun getAllPaymentsDirect(): List<MonthlyPayment>

    @Query("SELECT * FROM monthly_payments WHERE athleteId = :athleteId ORDER BY year DESC, month DESC")
    fun getPaymentsForAthlete(athleteId: Long): Flow<List<MonthlyPayment>>

    @Query("SELECT * FROM monthly_payments WHERE year = :year AND month = :month")
    fun getPaymentsForPeriod(year: Int, month: Int): Flow<List<MonthlyPayment>>

    @Query("SELECT * FROM monthly_payments WHERE isPaid = 0 ORDER BY year ASC, month ASC")
    fun getUnpaidPayments(): Flow<List<MonthlyPayment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayment(payment: MonthlyPayment): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<MonthlyPayment>)

    @Update
    suspend fun updatePayment(payment: MonthlyPayment)

    @Delete
    suspend fun deletePayment(payment: MonthlyPayment)

    // === EXPENSES ===
    @Query("SELECT * FROM club_expenses ORDER BY createdAt DESC")
    fun getAllExpenses(): Flow<List<ClubExpense>>

    @Query("SELECT * FROM club_expenses")
    suspend fun getAllExpensesDirect(): List<ClubExpense>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ClubExpense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ClubExpense>)

    @Delete
    suspend fun deleteExpense(expense: ClubExpense)

    // === CLEAR ALL DATA (for restore) ===
    @Query("DELETE FROM attendances")
    suspend fun clearAttendances()

    @Query("DELETE FROM training_sessions")
    suspend fun clearTrainingSessions()

    @Query("DELETE FROM monthly_payments")
    suspend fun clearMonthlyPayments()

    @Query("DELETE FROM medical_certificates")
    suspend fun clearMedicalCertificates()

    @Query("DELETE FROM club_expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM athletes")
    suspend fun clearAthletes()
}
