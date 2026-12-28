package dev.athena.study

import org.springframework.data.repository.Repository

/**
 * Spring writes the SQL from the function names.
 * Every search needs a user, so nobody can read a block by guessing its id.
 */
interface StudyBlockRepository : Repository<StudyBlock, Long> {
	fun findByUserIdOrderByWeekdayAscStartTimeAscIdAsc(userId: Long): List<StudyBlock>
	fun findByIdAndUserId(id: Long, userId: Long): StudyBlock?
	fun save(block: StudyBlock): StudyBlock
	fun delete(block: StudyBlock)
}
