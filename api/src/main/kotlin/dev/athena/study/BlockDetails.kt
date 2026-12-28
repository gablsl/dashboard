package dev.athena.study

import java.time.DayOfWeek
import java.time.LocalTime

/** What the user chooses for a weekly block. An invalid one cannot be created. */
data class BlockDetails(val weekday: DayOfWeek, val startTime: LocalTime, val endTime: LocalTime, val activity: String) {

	init {
		if (endTime <= startTime) throw BlockEndsBeforeStart()
		// Control characters are line breaks and invisible codes. PostgreSQL cannot save some of them.
		if (activity.isBlank() || activity.length > MAX_ACTIVITY_LENGTH || activity.any(Char::isISOControl)) {
			throw InvalidActivity(MAX_ACTIVITY_LENGTH)
		}
	}

	companion object {
		const val MAX_ACTIVITY_LENGTH = 100
	}
}
