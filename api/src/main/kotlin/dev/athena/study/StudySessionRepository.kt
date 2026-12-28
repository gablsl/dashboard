package dev.athena.study

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset.UTC

/** Plain SQL instead of JPA, because JPA has no "on conflict do nothing". */
@Repository
class StudySessionRepository(private val db: JdbcClient) {

	/** Saves the session once. If it already exists, returns the first one without changes. */
	fun saveOnce(block: StudyBlock, studyDate: LocalDate, completedAt: Instant): StudySession {
		// PostgreSQL decides, so two requests at the same moment cannot create two sessions
		db.sql(
			"""
			insert into study_session (user_id, block_id, study_date, minutes, completed_at)
			values (:userId, :blockId, :studyDate, :minutes, :completedAt)
			on conflict (block_id, study_date) do nothing
			""",
		)
			.param("userId", block.userId)
			.param("blockId", block.id)
			.param("studyDate", studyDate)
			.param("minutes", block.minutes)
			.param("completedAt", completedAt.atOffset(UTC))
			.update()

		return db.sql(
			"""
			select id, block_id, study_date, minutes, completed_at from study_session
			where block_id = :blockId and study_date = :studyDate
			""",
		)
			.param("blockId", block.id)
			.param("studyDate", studyDate)
			.query { row, _ ->
				StudySession(
					id = row.getLong("id"),
					blockId = row.getLong("block_id"),
					studyDate = row.getObject("study_date", LocalDate::class.java),
					minutes = row.getInt("minutes"),
					completedAt = row.getObject("completed_at", OffsetDateTime::class.java).toInstant(),
				)
			}
			.single()
	}
}
