package com.ridchive.myowntracker.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DurationParserTest {

    @Test
    fun `parse jam titik menit and sum accurately as whole minutes`() {
        val mon = DurationParser.parseToMinutes("2.30").getOrThrow()
        val tue = DurationParser.parseToMinutes("1.47").getOrThrow()

        assertEquals(150, mon)
        assertEquals(107, tue)
        assertEquals(257, mon + tue)
        assertEquals("4j 17m", DurationParser.formatHuman(mon + tue))
        assertEquals("4.17", DurationParser.formatCompact(mon + tue))
    }

    @Test
    fun `parse colon separator and whole hour inputs`() {
        assertEquals(150, DurationParser.parseToMinutes("2:30").getOrThrow())
        assertEquals(120, DurationParser.parseToMinutes("2").getOrThrow())
        assertEquals(45, DurationParser.parseToMinutes("0.45").getOrThrow())
        assertEquals(5, DurationParser.parseToMinutes("0.05").getOrThrow())
    }

    @Test
    fun `reject minutes 60 or above`() {
        assertTrue(DurationParser.parseToMinutes("2.60").isFailure)
        assertTrue(DurationParser.parseToMinutes("1.75").isFailure)
        assertTrue(DurationParser.fromHoursAndMinutes(2, 60).isFailure)
        assertTrue(DurationParser.fromHoursAndMinutes(2, -1).isFailure)
    }

    @Test
    fun `reject invalid strings and negative values`() {
        assertTrue(DurationParser.parseToMinutes("").isFailure)
        assertTrue(DurationParser.parseToMinutes("-1.30").isFailure)
        assertTrue(DurationParser.parseToMinutes("1.2.3").isFailure)
        assertTrue(DurationParser.parseToMinutes("2.300").isFailure)
        assertTrue(DurationParser.parseToMinutes("abc").isFailure)
    }

    @Test
    fun `format human and compact edge cases`() {
        assertEquals("0m", DurationParser.formatHuman(0))
        assertEquals("45m", DurationParser.formatHuman(45))
        assertEquals("2j", DurationParser.formatHuman(120))
        assertEquals("2j 5m", DurationParser.formatHuman(125))
        assertEquals("", DurationParser.formatCompact(0))
        assertEquals("2.05", DurationParser.formatCompact(125))
    }
}
