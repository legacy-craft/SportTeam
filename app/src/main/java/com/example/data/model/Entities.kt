package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "athletes")
data class Athlete(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val firstName: String,
    val lastName: String,
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val birthDate: String = "",
    val category: String = "U12",
    val role: String = "",             // Event / Specialty (e.g. Sprint, Long Jump, Vortex)
    val membershipNumber: String = "", // Federation / Club card number (e.g. FIDAL)
    val parentName: String = "",
    val parentPhone: String = "",
    val notes: String = "",
    val monthlyFee: Double = 30.0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val fullName: String
        get() = "$firstName $lastName".trim()
}

@Entity(
    tableName = "medical_certificates",
    foreignKeys = [
        ForeignKey(
            entity = Athlete::class,
            parentColumns = ["id"],
            childColumns = ["athleteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["athleteId"])]
)
data class MedicalCertificate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val athleteId: Long,
    val issueDate: String,             // gg/mm/aaaa
    val expiryDate: String,            // gg/mm/aaaa
    val expiryTimestamp: Long,         // timestamp per calcolo scadenze e notifiche
    val photoPath: String? = null,     // percorso file salvato nella memoria interna
    val doctorOrCenter: String = "",   // es. Medico di base, Centro Medicina dello Sport
    val notes: String = "",            // es: Idoneità agonistica / non agonistica
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "training_sessions")
data class TrainingSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String,                  // gg/mm/aaaa
    val dateTimestamp: Long,           // epoch millis per ordinamento
    val time: String = "18:00",        // Orario inizio o fascia oraria
    val location: String = "Campo principale", // Campo o palestra
    val title: String = "Allenamento ordinario",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class AttendanceStatus {
    PRESENT,   // Presente
    ABSENT,    // Assente ingiustificato
    EXCUSED,   // Giustificato (motivi scolastici/familiari)
    INJURED    // Infortunato / Malattia
}

@Entity(
    tableName = "attendances",
    foreignKeys = [
        ForeignKey(
            entity = TrainingSession::class,
            parentColumns = ["id"],
            childColumns = ["trainingSessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Athlete::class,
            parentColumns = ["id"],
            childColumns = ["athleteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["trainingSessionId", "athleteId"], unique = true),
        Index(value = ["athleteId"])
    ]
)
data class Attendance(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val trainingSessionId: Long,
    val athleteId: Long,
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val note: String = ""
)

@Entity(
    tableName = "monthly_payments",
    foreignKeys = [
        ForeignKey(
            entity = Athlete::class,
            parentColumns = ["id"],
            childColumns = ["athleteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["athleteId", "year", "month"], unique = true),
        Index(value = ["athleteId"])
    ]
)
data class MonthlyPayment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val athleteId: Long,
    val year: Int,                     // es: 2024, 2025
    val month: Int,                    // 1 = Gennaio, 12 = Dicembre
    val monthLabel: String,            // es: "Ottobre 2024"
    val amountDue: Double,             // Importo dovuto
    val amountPaid: Double,            // Importo pagato effettivo
    val paymentDate: String? = null,   // Data pagamento gg/mm/aaaa
    val paymentMethod: String = "Contanti", // Contanti, Bonifico, POS, Satispay
    val isPaid: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "club_expenses")
data class ClubExpense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,                 // es: Palloni, Affitto campo, Pettorine
    val amount: Double,
    val date: String,
    val category: String = "Materiale",// Materiale, Campo/Struttura, Tesseramenti, Altro
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
