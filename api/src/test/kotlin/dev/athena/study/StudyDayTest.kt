package dev.athena.study

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Clock
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.TUESDAY
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset.UTC
import kotlin.test.assertEquals

/** 28 December 2026 is a Monday. Sao Paulo is 3 hours behind UTC. */
class StudyDayTest {

	private val saoPaulo = ZoneId.of("America/Sao_Paulo")
	private val monday = LocalDate.of(2026, 12, 28)

	@Test
	fun `the date is the local one, even when it is already tomorrow in UTC`() {
		val monday2130 = at("2026-12-29T00:30:00Z")

		assertEquals(monday, completionDate(MONDAY, monday2130, saoPaulo))
	}

	@Test
	fun `the day changes at local midnight`() {
		assertEquals(monday, completionDate(MONDAY, at("2026-12-29T02:59:59Z"), saoPaulo))
		assertEquals(monday.plusDays(1), completionDate(TUESDAY, at("2026-12-29T03:00:00Z"), saoPaulo))
	}

	@Test
	fun `a block of another weekday is refused`() {
		assertThrows<BlockNotToday> { completionDate(TUESDAY, at("2026-12-29T00:30:00Z"), saoPaulo) }
	}

	private fun at(moment: String): Clock = Clock.fixed(Instant.parse(moment), UTC)
}
