package dev.athena.study

import java.time.DayOfWeek
import java.time.LocalTime

/** What the user chooses for a weekly block. An invalid one cannot be created. */
data class BlockDetails(
	val weekday: DayOfWeek,
	val startTime: LocalTime,
	val endTime: LocalTime,
	val activity: String,
	/** Not every block belongs to a course. For example, English practice. */
	val courseId: Long? = null,
) {
	init {
		if (endTime <= startTime) throw BlockEndsBeforeStart()
		checkShortText("activity", activity)
	}
}
