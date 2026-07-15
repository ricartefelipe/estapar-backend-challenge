package br.com.estapar.garage.domain.operation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.time.Instant
import java.time.LocalTime

class SectorOperatingHoursPolicyTests {
    private val policy = SectorOperatingHoursPolicy()

    @Test
    fun `treats equal opening and closing hours as twenty four hours`() {
        assertTrue(policy.isOpen(Instant.parse("2025-01-01T18:00:00Z"), LocalTime.MIDNIGHT, LocalTime.MIDNIGHT))
    }

    @Test
    fun `opens at inclusive opening boundary and closes at exclusive closing boundary`() {
        assertTrue(policy.isOpen(Instant.parse("2025-01-01T08:00:00Z"), LocalTime.of(8, 0), LocalTime.of(18, 0)))
        assertFalse(policy.isOpen(Instant.parse("2025-01-01T18:00:00Z"), LocalTime.of(8, 0), LocalTime.of(18, 0)))
    }

    @Test
    fun `supports operating windows that cross midnight`() {
        assertTrue(policy.isOpen(Instant.parse("2025-01-01T23:00:00Z"), LocalTime.of(22, 0), LocalTime.of(6, 0)))
        assertTrue(policy.isOpen(Instant.parse("2025-01-01T05:59:59Z"), LocalTime.of(22, 0), LocalTime.of(6, 0)))
        assertFalse(policy.isOpen(Instant.parse("2025-01-01T12:00:00Z"), LocalTime.of(22, 0), LocalTime.of(6, 0)))
    }
}
