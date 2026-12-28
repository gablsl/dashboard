package dev.athena.study

import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

/** The date to save when a block is completed now. */
fun completionDate(weekday: DayOfWeek, clock: Clock, zone: ZoneId): LocalDate {
	val today = LocalDate.now(clock.withZone(zone))
	if (today.dayOfWeek != weekday) throw BlockNotToday(weekday)
	return today
}
