package com.example

import com.example.data.model.Athlete
import com.example.data.model.AttendanceStatus
import com.example.util.CsvImportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun athlete_fullName_isFormattedCorrectly() {
        val athlete = Athlete(
            firstName = "Mario",
            lastName = "Rossi",
            category = "Ragazzi",
            role = "60m / Long Jump",
            membershipNumber = "FIDAL-2025-101",
            monthlyFee = 35.0
        )
        assertEquals("Mario Rossi", athlete.fullName)
        assertEquals("FIDAL-2025-101", athlete.membershipNumber)
        assertTrue(athlete.isActive)
        assertEquals(35.0, athlete.monthlyFee, 0.01)
    }

    @Test
    fun athlete_defaults_areAthleticsFocused() {
        val athlete = Athlete(firstName = "Giulia", lastName = "Bianchi")
        assertEquals("U12", athlete.category)
        assertEquals("", athlete.membershipNumber)
        assertEquals(30.0, athlete.monthlyFee, 0.01)
    }

    @Test
    fun attendanceStatus_enumValues() {
        assertEquals("PRESENT", AttendanceStatus.PRESENT.name)
        assertEquals("ABSENT", AttendanceStatus.ABSENT.name)
        assertEquals("EXCUSED", AttendanceStatus.EXCUSED.name)
        assertEquals("INJURED", AttendanceStatus.INJURED.name)
    }

    @Test
    fun csvImport_parsesSemicolonItalianHeadersAndQuotes() {
        val csv = "\uFEFFNome;Cognome;Categoria;Genitore;Telefono Genitore;Retta;Scadenza Certificato;Indirizzo\n" +
            "Luca;Neri;Esordienti 10;Anna Neri;333 1112233;€ 40,00;15/11/2026;\"Via Dante, 14\"\n" +
            ";;;;;;;\n" +
            "Elena;Galli;Ragazzi;Marco Galli;340 5556677;35;2026-12-01;Via Po 8\n"

        val result = CsvImportHelper.parseCsvText(csv)
        assertEquals(';', result.detectedDelimiter)
        assertEquals(2, result.rows.size)

        val first = result.rows[0]
        assertEquals("Luca", first.athlete.firstName)
        assertEquals("Neri", first.athlete.lastName)
        assertEquals("Esordienti 10", first.athlete.category)
        assertEquals("Anna Neri", first.athlete.parentName)
        assertEquals("333 1112233", first.athlete.parentPhone)
        assertEquals(40.0, first.athlete.monthlyFee, 0.01)
        assertEquals("Via Dante, 14", first.athlete.address)
        assertEquals("15/11/2026", first.certificateExpiry)
        assertNotNull(first.certificateExpiryTimestamp)

        val second = result.rows[1]
        assertEquals("Elena", second.athlete.firstName)
        assertEquals("01/12/2026", second.certificateExpiry)
    }

    @Test
    fun csvImport_parsesCommaWithoutHeadersPositionalFallback() {
        val csv = "Sara,Moretti,U12,Paola Moretti,347 0001122,paola@example.org\n"
        val result = CsvImportHelper.parseCsvText(csv)
        assertEquals(',', result.detectedDelimiter)
        assertEquals(1, result.rows.size)
        val row = result.rows[0].athlete
        assertEquals("Sara", row.firstName)
        assertEquals("Moretti", row.lastName)
        assertEquals("U12", row.category)
        assertEquals("Paola Moretti", row.parentName)
        assertEquals("347 0001122", row.parentPhone)
        assertEquals("paola@example.org", row.email)
    }
}
