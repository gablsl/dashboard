package dev.athena.study

import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.LocalDate

/**
 * How many days the user studied without missing a weekday.
 *
 * - Today only counts after studying, but it does not break the streak before it ends.
 * - A free weekend day does not count and does not break. Weekend study counts.
 */
fun streak(studyDates: Set<LocalDate>, today: LocalDate): Int {
	val first = studyDates.minOrNull() ?: return 0

	return generateSequence(today) { it.minusDays(1) }
		.takeWhile { it >= first }
		.takeWhile { it in studyDates || it == today || it.isWeekend() }
		.count { it in studyDates }
}

private fun LocalDate.isWeekend() = dayOfWeek == SATURDAY || dayOfWeek == SUNDAY
