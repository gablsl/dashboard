package dev.athena.study

import dev.athena.auth.CurrentUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class StudyBlockService(private val blocks: StudyBlockRepository, private val currentUser: CurrentUser) {

	@Transactional(readOnly = true)
	fun list(): List<StudyBlock> = blocks.findByUserIdOrderByWeekdayAscStartTimeAscIdAsc(currentUser.id())

	fun create(details: BlockDetails): StudyBlock = blocks.save(StudyBlock(currentUser.id(), details))

	// No save(): Hibernate sees the change and writes it when the transaction ends
	fun change(id: Long, details: BlockDetails): StudyBlock = find(id).apply { change(details) }

	fun delete(id: Long) = blocks.delete(find(id))

	private fun find(id: Long) = blocks.findByIdAndUserId(id, currentUser.id()) ?: throw BlockNotFound(id)
}
