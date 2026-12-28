package dev.athena.study

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.DayOfWeek.MONDAY
import java.time.LocalTime
import kotlin.test.assertEquals

class BlockDetailsTest {

	@Test
	fun `a block that ends after it starts is accepted`() {
		assertEquals(LocalTime.of(19, 50), block(start = "19:00", end = "19:50").endTime)
	}

	@Test
	fun `a block that ends before it starts is refused`() {
		assertThrows<BlockEndsBeforeStart> { block(start = "20:00", end = "19:00") }
	}

	@Test
	fun `a block that ends when it starts is refused`() {
		assertThrows<BlockEndsBeforeStart> { block(start = "20:00", end = "20:00") }
	}

	@Test
	fun `an empty activity is refused`() {
		assertThrows<InvalidActivity> { block(activity = "   ") }
	}

	@Test
	fun `an activity can have 100 characters, but not 101`() {
		assertEquals(100, block(activity = "a".repeat(100)).activity.length)
		assertThrows<InvalidActivity> { block(activity = "a".repeat(101)) }
	}

	@Test
	fun `line breaks and invisible codes are refused`() {
		assertThrows<InvalidActivity> { block(activity = "two\nlines") }
		assertThrows<InvalidActivity> { block(activity = "zero\u0000") }
	}

	private fun block(start: String = "19:00", end: String = "19:50", activity: String = "Docker") =
		BlockDetails(MONDAY, LocalTime.parse(start), LocalTime.parse(end), activity)
}
