package dev.athena.study

import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.LocalDate

@RestController
class StudySessionController(private val service: StudySessionService) {

	/** Safe to call again: the second call returns the same session. */
	@PostMapping("/api/study/blocks/{id}/complete")
	fun complete(@PathVariable id: Long) = SessionResponse(service.complete(id))
}

data class SessionResponse(
	val id: Long,
	val blockId: Long,
	val moduleId: Long?,
	val studyDate: LocalDate,
	val minutes: Int,
	val completedAt: Instant,
) {
	constructor(session: StudySession) :
		this(session.id, session.blockId, session.moduleId, session.studyDate, session.minutes, session.completedAt)
}
