package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Athlete
import com.example.data.model.Attendance
import com.example.data.model.AttendanceStatus
import com.example.data.model.ClubExpense
import com.example.data.model.MedicalCertificate
import com.example.data.model.MonthlyPayment
import com.example.data.model.TrainingSession
import com.example.data.repository.ClubRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BackupManager {

    data class BackupStats(
        val athletesCount: Int,
        val certificatesCount: Int,
        val sessionsCount: Int,
        val attendancesCount: Int,
        val paymentsCount: Int,
        val expensesCount: Int,
        val timestamp: Long
    )

    suspend fun createBackupJsonString(context: Context, repository: ClubRepository): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("appName", "SportTeam")
        root.put("exportDate", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))
        root.put("timestamp", System.currentTimeMillis())

        val athletes = repository.getAllAthletesDirect()
        val athletesArray = JSONArray()
        for (a in athletes) {
            val obj = JSONObject().apply {
                put("id", a.id)
                put("firstName", a.firstName)
                put("lastName", a.lastName)
                put("address", a.address)
                put("phone", a.phone)
                put("email", a.email)
                put("birthDate", a.birthDate)
                put("category", a.category)
                put("role", a.role)
                put("membershipNumber", a.membershipNumber)
                put("parentName", a.parentName)
                put("parentPhone", a.parentPhone)
                put("notes", a.notes)
                put("monthlyFee", a.monthlyFee)
                put("isActive", a.isActive)
                put("createdAt", a.createdAt)
            }
            athletesArray.put(obj)
        }
        root.put("athletes", athletesArray)

        val certs = repository.getAllCertificatesDirect()
        val certsArray = JSONArray()
        for (c in certs) {
            val obj = JSONObject().apply {
                put("id", c.id)
                put("athleteId", c.athleteId)
                put("issueDate", c.issueDate)
                put("expiryDate", c.expiryDate)
                put("expiryTimestamp", c.expiryTimestamp)
                put("doctorOrCenter", c.doctorOrCenter)
                put("notes", c.notes)
                put("createdAt", c.createdAt)

                if (!c.photoPath.isNullOrBlank()) {
                    val photoFile = File(c.photoPath)
                    if (photoFile.exists()) {
                        try {
                            val bytes = photoFile.readBytes()
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            put("photoBase64", b64)
                            put("photoFileName", photoFile.name)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
            certsArray.put(obj)
        }
        root.put("medicalCertificates", certsArray)

        val sessions = repository.getAllTrainingSessionsDirect()
        val sessionsArray = JSONArray()
        for (s in sessions) {
            val obj = JSONObject().apply {
                put("id", s.id)
                put("date", s.date)
                put("dateTimestamp", s.dateTimestamp)
                put("time", s.time)
                put("location", s.location)
                put("title", s.title)
                put("notes", s.notes)
                put("createdAt", s.createdAt)
            }
            sessionsArray.put(obj)
        }
        root.put("trainingSessions", sessionsArray)

        val attendances = repository.getAllAttendancesDirect()
        val attendancesArray = JSONArray()
        for (att in attendances) {
            val obj = JSONObject().apply {
                put("id", att.id)
                put("trainingSessionId", att.trainingSessionId)
                put("athleteId", att.athleteId)
                put("status", att.status.name)
                put("note", att.note)
            }
            attendancesArray.put(obj)
        }
        root.put("attendances", attendancesArray)

        val payments = repository.getAllPaymentsDirect()
        val paymentsArray = JSONArray()
        for (p in payments) {
            val obj = JSONObject().apply {
                put("id", p.id)
                put("athleteId", p.athleteId)
                put("year", p.year)
                put("month", p.month)
                put("monthLabel", p.monthLabel)
                put("amountDue", p.amountDue)
                put("amountPaid", p.amountPaid)
                put("paymentDate", p.paymentDate ?: "")
                put("paymentMethod", p.paymentMethod)
                put("isPaid", p.isPaid)
                put("notes", p.notes)
                put("updatedAt", p.updatedAt)
            }
            paymentsArray.put(obj)
        }
        root.put("monthlyPayments", paymentsArray)

        val expenses = repository.getAllExpensesDirect()
        val expensesArray = JSONArray()
        for (exp in expenses) {
            val obj = JSONObject().apply {
                put("id", exp.id)
                put("title", exp.title)
                put("amount", exp.amount)
                put("date", exp.date)
                put("category", exp.category)
                put("notes", exp.notes)
                put("createdAt", exp.createdAt)
            }
            expensesArray.put(obj)
        }
        root.put("clubExpenses", expensesArray)

        return root.toString(2)
    }

    suspend fun createBackupFile(context: Context, repository: ClubRepository): File {
        val json = createBackupJsonString(context, repository)
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val file = File(context.cacheDir, "SportTeam_Backup_$timeStamp.json")
        FileOutputStream(file).use { it.write(json.toByteArray()) }
        return file
    }

    fun shareBackup(context: Context, backupFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            backupFile
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_backup_subject, backupFile.name))
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_backup_text))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(intent, context.getString(R.string.share_backup_chooser))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    suspend fun restoreBackupFromUri(context: Context, uri: Uri, repository: ClubRepository): Result<BackupStats> {
        return try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().use { it.readText() }
            } ?: return Result.failure(Exception(context.getString(R.string.backup_file_read_error)))

            restoreFromJsonString(context, jsonString, repository)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromJsonString(context: Context, jsonString: String, repository: ClubRepository): Result<BackupStats> {
        return try {
            val root = JSONObject(jsonString)

            val athletesList = mutableListOf<Athlete>()
            val athletesArray = root.optJSONArray("athletes") ?: JSONArray()
            for (i in 0 until athletesArray.length()) {
                val obj = athletesArray.getJSONObject(i)
                athletesList.add(
                    Athlete(
                        id = obj.optLong("id", 0L),
                        firstName = obj.optString("firstName"),
                        lastName = obj.optString("lastName"),
                        address = obj.optString("address"),
                        phone = obj.optString("phone"),
                        email = obj.optString("email"),
                        birthDate = obj.optString("birthDate"),
                        category = obj.optString("category", "U12"),
                        role = obj.optString("role"),
                        membershipNumber = obj.optString("membershipNumber"),
                        parentName = obj.optString("parentName"),
                        parentPhone = obj.optString("parentPhone"),
                        notes = obj.optString("notes"),
                        monthlyFee = obj.optDouble("monthlyFee", 30.0),
                        isActive = obj.optBoolean("isActive", true),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val certsList = mutableListOf<MedicalCertificate>()
            val certsDir = File(context.filesDir, "certificates").apply { mkdirs() }
            val certsArray = root.optJSONArray("medicalCertificates") ?: JSONArray()

            for (i in 0 until certsArray.length()) {
                val obj = certsArray.getJSONObject(i)
                var localPhotoPath: String? = null

                if (obj.has("photoBase64")) {
                    try {
                        val b64 = obj.getString("photoBase64")
                        val fileName = obj.optString("photoFileName", "cert_${System.currentTimeMillis()}_$i.jpg")
                        val file = File(certsDir, fileName)
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        FileOutputStream(file).use { it.write(bytes) }
                        localPhotoPath = file.absolutePath
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                certsList.add(
                    MedicalCertificate(
                        id = obj.optLong("id", 0L),
                        athleteId = obj.optLong("athleteId"),
                        issueDate = obj.optString("issueDate"),
                        expiryDate = obj.optString("expiryDate"),
                        expiryTimestamp = obj.optLong("expiryTimestamp"),
                        photoPath = localPhotoPath,
                        doctorOrCenter = obj.optString("doctorOrCenter"),
                        notes = obj.optString("notes"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val sessionsList = mutableListOf<TrainingSession>()
            val sessionsArray = root.optJSONArray("trainingSessions") ?: JSONArray()
            for (i in 0 until sessionsArray.length()) {
                val obj = sessionsArray.getJSONObject(i)
                sessionsList.add(
                    TrainingSession(
                        id = obj.optLong("id", 0L),
                        date = obj.optString("date"),
                        dateTimestamp = obj.optLong("dateTimestamp"),
                        time = obj.optString("time", "17:00"),
                        location = obj.optString("location"),
                        title = obj.optString("title"),
                        notes = obj.optString("notes"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val attendancesList = mutableListOf<Attendance>()
            val attendancesArray = root.optJSONArray("attendances") ?: JSONArray()
            for (i in 0 until attendancesArray.length()) {
                val obj = attendancesArray.getJSONObject(i)
                val statusStr = obj.optString("status", AttendanceStatus.PRESENT.name)
                val status = try {
                    AttendanceStatus.valueOf(statusStr)
                } catch (e: Exception) {
                    AttendanceStatus.PRESENT
                }
                attendancesList.add(
                    Attendance(
                        id = obj.optLong("id", 0L),
                        trainingSessionId = obj.optLong("trainingSessionId"),
                        athleteId = obj.optLong("athleteId"),
                        status = status,
                        note = obj.optString("note")
                    )
                )
            }

            val paymentsList = mutableListOf<MonthlyPayment>()
            val paymentsArray = root.optJSONArray("monthlyPayments") ?: JSONArray()
            for (i in 0 until paymentsArray.length()) {
                val obj = paymentsArray.getJSONObject(i)
                paymentsList.add(
                    MonthlyPayment(
                        id = obj.optLong("id", 0L),
                        athleteId = obj.optLong("athleteId"),
                        year = obj.optInt("year"),
                        month = obj.optInt("month"),
                        monthLabel = obj.optString("monthLabel"),
                        amountDue = obj.optDouble("amountDue"),
                        amountPaid = obj.optDouble("amountPaid"),
                        paymentDate = obj.optString("paymentDate").ifEmpty { null },
                        paymentMethod = obj.optString("paymentMethod", context.getString(R.string.default_payment_method)),
                        isPaid = obj.optBoolean("isPaid"),
                        notes = obj.optString("notes"),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            val expensesList = mutableListOf<ClubExpense>()
            val expensesArray = root.optJSONArray("clubExpenses") ?: JSONArray()
            for (i in 0 until expensesArray.length()) {
                val obj = expensesArray.getJSONObject(i)
                expensesList.add(
                    ClubExpense(
                        id = obj.optLong("id", 0L),
                        title = obj.optString("title"),
                        amount = obj.optDouble("amount"),
                        date = obj.optString("date"),
                        category = obj.optString("category", context.getString(R.string.default_expense_category)),
                        notes = obj.optString("notes"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            repository.restoreDatabase(
                athletes = athletesList,
                certificates = certsList,
                sessions = sessionsList,
                attendances = attendancesList,
                payments = paymentsList,
                expenses = expensesList
            )

            val stats = BackupStats(
                athletesCount = athletesList.size,
                certificatesCount = certsList.size,
                sessionsCount = sessionsList.size,
                attendancesCount = attendancesList.size,
                paymentsCount = paymentsList.size,
                expensesCount = expensesList.size,
                timestamp = root.optLong("timestamp", System.currentTimeMillis())
            )

            Result.success(stats)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}
