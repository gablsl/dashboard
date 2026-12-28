package dev.athena.study

import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.test.assertEquals

/**
 * December 2026:
 *
 *     Mo Tu We Th Fr Sa Su
 *     14 15 16 17 18 19 20
 *     21 22 23 24 25 26 27
 */
class StreakTest {

	@Test
	fun `no sessions is zero`() = assertStreak(0, today = 23)

	@Test
	fun `studying only today is one`() = assertStreak(1, today = 23, 23)

	@Test
	fun `days in a row are added`() = assertStreak(3, today = 23, 21, 22, 23)

	@Test
	fun `today does not break the streak before it ends`() = assertStreak(2, today = 23, 21, 22)

	@Test
	fun `yesterday without study breaks the streak`() = assertStreak(0, today = 23, 20, 21)

	@Test
	fun `a missed weekday starts the count again`() = assertStreak(2, today = 24, 21, 23, 24)

	@Test
	fun `a free weekend does not break the streak and does not count`() = assertStreak(3, today = 22, 18, 21, 22)

	@Test
	fun `weekend study counts`() = assertStreak(4, today = 21, 18, 19, 20, 21)

	@Test
	fun `one weekend day counts and the free one does not break`() = assertStreak(3, today = 21, 18, 20, 21)

	@Test
	fun `on Sunday the streak from Friday is still there`() = assertStreak(2, today = 20, 17, 18)

	@Test
	fun `on Monday morning the streak from Friday is still there`() = assertStreak(2, today = 21, 17, 18)

	@Test
	fun `a missed Friday breaks the streak, even after a free weekend`() = assertStreak(1, today = 21, 17, 21)

	@Test
	fun `dates after today are ignored`() = assertStreak(1, today = 22, 22, 23)

	@Test
	fun `a streak continues into a new year`() {
		val dates = setOf(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1))

		assertEquals(2, streak(dates, today = LocalDate.of(2027, 1, 1)))
	}

	private fun assertStreak(expected: Int, today: Int, vararg studied: Int) =
		assertEquals(expected, streak(studied.map(::december).toSet(), december(today)))

	private fun december(day: Int) = LocalDate.of(2026, 12, day)
}
