package dev.athena.study

import java.time.Instant
import java.time.LocalDate

/** A completed block. [studyDate] is the local date of the user, and [completedAt] is the exact moment. */
data class StudySession(
	val id: Long,
	val blockId: Long,
	val moduleId: Long?,
	val studyDate: LocalDate,
	val minutes: Int,
	val completedAt: Instant,
)
