package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Athlete
import com.example.data.model.MedicalCertificate
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

object CsvImportHelper {

    data class ImportedAthleteRow(
        val athlete: Athlete,
        val certificateExpiry: String? = null,
        val certificateExpiryTimestamp: Long? = null
    )

    data class CsvParseResult(
        val rows: List<ImportedAthleteRow>,
        val skippedLines: Int,
        val detectedDelimiter: Char
    )

    private enum class ColumnField {
        FIRST_NAME,
        LAST_NAME,
        FULL_NAME,
        CATEGORY,
        PARENT_NAME,
        PARENT_PHONE,
        PHONE,
        EMAIL,
        ADDRESS,
        BIRTH_DATE,
        MEMBERSHIP_NUMBER,
        MONTHLY_FEE,
        CERT_EXPIRY,
        NOTES,
        ROLE
    }

    fun parseCsvText(rawText: String, defaultFee: Double = 35.0): CsvParseResult {
        val cleaned = rawText.removePrefix("\uFEFF")
        val records = splitCsvRecords(cleaned)
        if (records.isEmpty()) {
            return CsvParseResult(emptyList(), skippedLines = 0, detectedDelimiter = ',')
        }

        val delimiter = detectDelimiter(records.first())
        val firstCells = parseCsvLine(records.first(), delimiter)
        val headerMap = detectHeaderMapping(firstCells)

        val startIndex = if (headerMap != null) 1 else 0
        val fieldMapping: Map<Int, ColumnField> = headerMap ?: mapOf(
            0 to ColumnField.FIRST_NAME,
            1 to ColumnField.LAST_NAME,
            2 to ColumnField.CATEGORY,
            3 to ColumnField.PARENT_NAME,
            4 to ColumnField.PARENT_PHONE,
            5 to ColumnField.EMAIL,
            6 to ColumnField.ADDRESS,
            7 to ColumnField.BIRTH_DATE,
            8 to ColumnField.MEMBERSHIP_NUMBER,
            9 to ColumnField.MONTHLY_FEE,
            10 to ColumnField.CERT_EXPIRY,
            11 to ColumnField.NOTES
        )

        val imported = mutableListOf<ImportedAthleteRow>()
        var skipped = 0

        for (i in startIndex until records.size) {
            val line = records[i]
            if (line.isBlank()) continue
            val cells = parseCsvLine(line, delimiter)
            if (cells.all { it.isBlank() }) continue

            fun getVal(field: ColumnField): String {
                val idx = fieldMapping.entries.firstOrNull { it.value == field }?.key ?: return ""
                return cells.getOrNull(idx)?.trim() ?: ""
            }

            var firstName = getVal(ColumnField.FIRST_NAME)
            var lastName = getVal(ColumnField.LAST_NAME)
            if (firstName.isBlank() && lastName.isBlank()) {
                val full = getVal(ColumnField.FULL_NAME)
                if (full.isNotBlank()) {
                    val parts = full.split(Regex("\\s+")).filter { it.isNotBlank() }
                    if (parts.size >= 2) {
                        firstName = parts.first()
                        lastName = parts.drop(1).joinToString(" ")
                    } else if (parts.size == 1) {
                        firstName = parts.first()
                        lastName = "-"
                    }
                }
            }

            if (firstName.isBlank() && lastName.isBlank()) {
                skipped++
                continue
            }

            if (firstName.isBlank()) firstName = "-"
            if (lastName.isBlank()) lastName = "-"

            val feeStr = getVal(ColumnField.MONTHLY_FEE)
                .replace("€", "")
                .replace("$", "")
                .replace("£", "")
                .replace(",", ".")
                .trim()
            val fee = feeStr.toDoubleOrNull()?.takeIf { it >= 0.0 } ?: defaultFee

            val certRaw = getVal(ColumnField.CERT_EXPIRY)
            val parsedCert = parseDateFlexible(certRaw)

            val athlete = Athlete(
                firstName = firstName,
                lastName = lastName,
                address = getVal(ColumnField.ADDRESS),
                phone = getVal(ColumnField.PHONE),
                email = getVal(ColumnField.EMAIL),
                birthDate = getVal(ColumnField.BIRTH_DATE),
                category = getVal(ColumnField.CATEGORY).ifBlank { "U12" },
                role = getVal(ColumnField.ROLE),
                membershipNumber = getVal(ColumnField.MEMBERSHIP_NUMBER),
                parentName = getVal(ColumnField.PARENT_NAME),
                parentPhone = getVal(ColumnField.PARENT_PHONE),
                notes = getVal(ColumnField.NOTES),
                monthlyFee = fee,
                isActive = true
            )

            imported.add(
                ImportedAthleteRow(
                    athlete = athlete,
                    certificateExpiry = parsedCert?.first,
                    certificateExpiryTimestamp = parsedCert?.second
                )
            )
        }

        return CsvParseResult(
            rows = imported,
            skippedLines = skipped,
            detectedDelimiter = delimiter
        )
    }

    fun readCsvFromUri(context: Context, uri: Uri, defaultFee: Double = 35.0): Result<CsvParseResult> {
        return try {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } ?: return Result.failure(Exception(context.getString(R.string.backup_file_read_error)))

            Result.success(parseCsvText(content, defaultFee))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun createSampleCsvFile(context: Context): File {
        val sampleContent = buildString {
            appendLine("first_name,last_name,category,parent_name,parent_phone,email,address,birth_date,membership_id,monthly_fee,cert_expiry,notes")
            appendLine("Marco,Rossi,Esordienti 10,Paolo Rossi,333 9876543,famiglia.rossi@example.org,Via Roma 12,15/04/2015,FID-10421,35.00,15/10/2026,")
            appendLine("Sofia,Bianchi,Ragazzi,Laura Ferrari,339 5551234,sofia.b@example.org,Corso Garibaldi 45,22/09/2014,FID-10422,35.00,28/12/2026,")
        }
        val file = File(context.cacheDir, "SportTeam_Roster_Template.csv")
        FileOutputStream(file).use { it.write(sampleContent.toByteArray(Charsets.UTF_8)) }
        return file
    }

    fun shareSampleCsvTemplate(context: Context) {
        val file = createSampleCsvFile(context)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.csv_template_subject))
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.csv_template_text))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.csv_template_chooser))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun buildMedicalCertificate(athleteId: Long, row: ImportedAthleteRow): MedicalCertificate? {
        val exp = row.certificateExpiry ?: return null
        val expTs = row.certificateExpiryTimestamp ?: return null
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return MedicalCertificate(
            athleteId = athleteId,
            issueDate = sdf.format(java.util.Date()),
            expiryDate = exp,
            expiryTimestamp = expTs,
            notes = ""
        )
    }

    private fun splitCsvRecords(text: String): List<String> {
        val records = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                ch == '"' -> {
                    inQuotes = !inQuotes
                    current.append(ch)
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') {
                        i++
                    }
                    if (current.isNotEmpty()) {
                        records.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(ch)
            }
            i++
        }
        if (current.isNotEmpty()) {
            records.add(current.toString())
        }
        return records
    }

    private fun detectDelimiter(headerLine: String): Char {
        val candidates = listOf(';', ',', '\t')
        return candidates.maxByOrNull { delim -> countUnquotedOccurrences(headerLine, delim) } ?: ','
    }

    private fun countUnquotedOccurrences(line: String, target: Char): Int {
        var inQuotes = false
        var count = 0
        for (c in line) {
            if (c == '"') inQuotes = !inQuotes
            else if (!inQuotes && c == target) count++
        }
        return count
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }

    private fun detectHeaderMapping(cells: List<String>): Map<Int, ColumnField>? {
        val map = mutableMapOf<Int, ColumnField>()
        cells.forEachIndexed { index, raw ->
            val key = normalizeHeader(raw)
            val field = when (key) {
                "firstname", "nome", "prenom", "vorname", "nombre", "名", "名字" -> ColumnField.FIRST_NAME
                "lastname", "cognome", "nom", "nachname", "apellido", "apellidos", "姓", "姓氏" -> ColumnField.LAST_NAME
                "fullname", "name", "athlete", "atleta", "nomecompleto", "alunno", "ragazzo", "姓名" -> ColumnField.FULL_NAME
                "category", "categoria", "group", "gruppo", "groupe", "gruppe", "grupo", "eta", "fascia", "组别" -> ColumnField.CATEGORY
                "parentname", "parent", "genitore", "nomegenitore", "guardian", "tutor", "eltern", "parents", "madrepadre", "家长", "家长姓名" -> ColumnField.PARENT_NAME
                "parentphone", "telefonogenitore", "cellularegenitore", "whatsapp", "parenttel", "cellulare", "mobile", "家长电话" -> ColumnField.PARENT_PHONE
                "phone", "telefono", "tel", "telephone", "telefon", "电话" -> ColumnField.PHONE
                "email", "mail", "posta", "postaelt", "邮箱" -> ColumnField.EMAIL
                "address", "indirizzo", "adresse", "direccion", "anschrift", "via", "地址" -> ColumnField.ADDRESS
                "birthdate", "dob", "datadinascita", "datanascita", "nascita", "naissance", "geburtsdatum", "fechanacimiento", "出生日期" -> ColumnField.BIRTH_DATE
                "membership", "membershipid", "membershipnumber", "card", "cardid", "tessera", "numerotessera", "fidal", "licence", "mitgliedsnummer", "licencia", "会员号" -> ColumnField.MEMBERSHIP_NUMBER
                "monthlyfee", "fee", "retta", "rettamensile", "quota", "quotamensile", "mensile", "cotisation", "beitrag", "cuota", "月费" -> ColumnField.MONTHLY_FEE
                "certexpiry", "certificateexpiry", "expiry", "expirydate", "scadenza", "scadenzacertificato", "certificato", "certificat", "attest", "certificado", "体检到期" -> ColumnField.CERT_EXPIRY
                "notes", "note", "notizen", "notas", "remarques", "allergie", "备注" -> ColumnField.NOTES
                "specialty", "specialita", "role", "ruolo", "event", "disciplina" -> ColumnField.ROLE
                else -> null
            }
            if (field != null && !map.values.contains(field)) {
                map[index] = field
            }
        }
        val hasName = map.values.any {
            it == ColumnField.FIRST_NAME || it == ColumnField.LAST_NAME || it == ColumnField.FULL_NAME
        }
        return if (hasName) map else null
    }

    private fun normalizeHeader(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace("à", "a")
            .replace("è", "e")
            .replace("é", "e")
            .replace("ì", "i")
            .replace("ò", "o")
            .replace("ù", "u")
            .replace("ó", "o")
            .replace("á", "a")
            .replace("í", "i")
            .replace("ú", "u")
            .replace("ü", "u")
            .replace("ä", "a")
            .replace("ö", "o")
            .replace(Regex("[\\s_\\-./#()]"), "")
    }

    private fun parseDateFlexible(raw: String): Pair<String, Long>? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        val patterns = listOf("dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd", "dd-MM-yyyy", "dd.MM.yyyy")
        val outSdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                val date = sdf.parse(trimmed)
                if (date != null) {
                    return outSdf.format(date) to date.time
                }
            } catch (_: Exception) { }
        }
        return null
    }
}
