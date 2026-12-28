package dev.athena.study

import dev.athena.auth.CurrentUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
class StudySessionService(
	private val blocks: StudyBlockRepository,
	private val sessions: StudySessionRepository,
	private val courses: CourseRepository,
	private val currentUser: CurrentUser,
	private val clock: Clock,
) {

	@Transactional
	fun complete(blockId: Long): StudySession {
		val block = blocks.findByIdAndUserId(blockId, currentUser.id()) ?: throw BlockNotFound(blockId)
		val date = completionDate(block.weekday, clock, currentUser.timezone())
		val moduleId = block.courseId?.let(courses::findModuleInProgress)
		return sessions.saveOnce(block, moduleId, date, clock.instant())
	}
}
