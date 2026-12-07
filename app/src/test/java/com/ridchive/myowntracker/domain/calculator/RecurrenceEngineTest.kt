package com.ridchive.myowntracker.domain.calculator

import com.ridchive.myowntracker.domain.model.RecurrenceFrequency
import com.ridchive.myowntracker.domain.model.RecurrenceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class RecurrenceEngineTest {

    @Test
    fun `none or null recurrence returns null`() {
        val date = LocalDate.of(2026, 2, 10)
        assertNull(RecurrenceEngine.nextDueDate(date, null))
        assertNull(RecurrenceEngine.nextDueDate(date, RecurrenceRule(RecurrenceFrequency.NONE)))
    }

    @Test
    fun `daily recurrence with custom interval`() {
        val date = LocalDate.of(2026, 2, 10)
        assertEquals(
            LocalDate.of(2026, 2, 11),
            RecurrenceEngine.nextDueDate(date, RecurrenceRule(RecurrenceFrequency.DAILY, interval = 1))
        )
        assertEquals(
            LocalDate.of(2026, 2, 13),
            RecurrenceEngine.nextDueDate(date, RecurrenceRule(RecurrenceFrequency.DAILY, interval = 3))
        )
    }

    @Test
    fun `weekly recurrence with specific days Monday and Thursday`() {
        val monday = LocalDate.of(2026, 2, 9) // Monday (ISO 1)
        val thursday = LocalDate.of(2026, 2, 12) // Thursday (ISO 4)
        val rule = RecurrenceRule(
            frequency = RecurrenceFrequency.WEEKLY,
            interval = 1,
            daysOfWeek = setOf(1, 4)
        )

        assertEquals(thursday, RecurrenceEngine.nextDueDate(monday, rule))
        assertEquals(LocalDate.of(2026, 2, 16), RecurrenceEngine.nextDueDate(thursday, rule))
    }

    @Test
    fun `weekly recurrence with biweekly interval`() {
        val thursday = LocalDate.of(2026, 2, 12)
        val rule = RecurrenceRule(
            frequency = RecurrenceFrequency.WEEKLY,
            interval = 2,
            daysOfWeek = setOf(1, 4)
        )

        assertEquals(LocalDate.of(2026, 2, 23), RecurrenceEngine.nextDueDate(thursday, rule))
    }

    @Test
    fun `monthly and yearly recurrence clamp month end safely`() {
        val jan31 = LocalDate.of(2026, 1, 31)
        assertEquals(
            LocalDate.of(2026, 2, 28),
            RecurrenceEngine.nextDueDate(jan31, RecurrenceRule(RecurrenceFrequency.MONTHLY, interval = 1))
        )
        assertEquals(
            LocalDate.of(2027, 1, 31),
            RecurrenceEngine.nextDueDate(jan31, RecurrenceRule(RecurrenceFrequency.YEARLY, interval = 1))
        )
    }
}
