package com.sporttracker.app.feature.programs.ui.components

import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import com.sporttracker.app.feature.programs.domain.model.ProgramScheduleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ProgramDurationProgressTest {

    private val zone = ZoneOffset.UTC

    @Test
    fun `unspecified duration returns null`() {
        val program = createProgram(
            durationValue = 0,
            durationUnit = ProgramDurationUnit.UNSPECIFIED,
            startedAtMillis = epochMillis(2026, 12, 1),
        )

        val result = calculateProgramDurationProgress(
            program = program,
            nowMillis = epochMillis(2026, 12, 10),
            zoneId = zone,
        )

        assertNull(result)
    }

    @Test
    fun `weeks duration calculates current week and progress`() {
        val program = createProgram(
            durationValue = 8,
            durationUnit = ProgramDurationUnit.WEEKS,
            startedAtMillis = epochMillis(2026, 12, 1),
        )

        // 9 days later -> day 10 of 56 -> week 2
        val result = calculateProgramDurationProgress(
            program = program,
            nowMillis = epochMillis(2026, 12, 10),
            zoneId = zone,
        )

        assertEquals("Неделя 2 из 8", result?.label)
        assertEquals(10f / 56f, result?.progress ?: 0f, 0.001f)
        assertFalse(result?.isCompleted ?: true)
    }

    @Test
    fun `days duration clamps at total when elapsed exceeds duration`() {
        val program = createProgram(
            durationValue = 30,
            durationUnit = ProgramDurationUnit.DAYS,
            startedAtMillis = epochMillis(2026, 11, 1),
        )

        val result = calculateProgramDurationProgress(
            program = program,
            nowMillis = epochMillis(2026, 12, 15),
            zoneId = zone,
        )

        assertEquals("День 30 из 30", result?.label)
        assertEquals(1f, result?.progress ?: 0f, 0.001f)
        assertTrue(result?.isCompleted ?: false)
    }

    private fun epochMillis(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun createProgram(
        durationValue: Int,
        durationUnit: ProgramDurationUnit,
        startedAtMillis: Long,
    ) = Program(
        id = 1L,
        name = "Test",
        scheduleType = ProgramScheduleType.SINGLE,
        weeklyPreset = null,
        durationValue = durationValue,
        durationUnit = durationUnit,
        isActive = true,
        isArchived = false,
        nextPlanOrderIndex = 0,
        createdAtMillis = startedAtMillis,
        startedAtMillis = startedAtMillis,
        archivedAtMillis = null,
        plans = emptyList(),
    )
}
