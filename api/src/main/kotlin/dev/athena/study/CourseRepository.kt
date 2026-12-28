package dev.athena.study

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.sql.Types
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset.UTC

/** Converts between the tables and the [Course] of the study rules. */
@Repository
class CourseRepository(private val db: JdbcClient) {

	fun findAll(userId: Long): List<Course> {
		// Two queries for any number of courses, instead of one more query for each course
		val modules = db.sql(
			"""
			select m.* from course_module m join course c on c.id = m.course_id
			where c.user_id = :userId order by m.position
			""",
		)
			.param("userId", userId)
			.query { row, _ -> row.getLong("course_id") to toModule(row) }
			.list()
			.groupBy({ it.first }, { it.second })

		return db.sql("select id, name from course where user_id = :userId order by id")
			.param("userId", userId)
			.query { row, _ -> Course(row.getLong("id"), row.getString("name"), modules[row.getLong("id")].orEmpty()) }
			.list()
	}

	/** Locks the course until the transaction ends, so two changes at the same moment happen one after the other. */
	fun findForChange(id: Long, userId: Long): Course? {
		val name = db.sql("select name from course where id = :id and user_id = :userId for update")
			.param("id", id).param("userId", userId)
			.query(String::class.java).optional().orElse(null) ?: return null

		val modules = db.sql("select * from course_module where course_id = :id order by position")
			.param("id", id).query { row, _ -> toModule(row) }.list()
		return Course(id, name, modules)
	}

	fun exists(id: Long, userId: Long): Boolean =
		db.sql("select exists(select 1 from course where id = :id and user_id = :userId)")
			.param("id", id).param("userId", userId).query(Boolean::class.java).single()

	fun findModuleInProgress(courseId: Long): Long? =
		db.sql("select id from course_module where course_id = :id and status = 'IN_PROGRESS'")
			.param("id", courseId).query(Long::class.java).optional().orElse(null)

	fun insert(userId: Long, name: String): Course {
		val id = db.sql("insert into course (user_id, name) values (:userId, :name) returning id")
			.param("userId", userId).param("name", name).query(Long::class.java).single()
		return Course(id, name, emptyList())
	}

	/** Adds a module after the last one. */
	fun addModule(course: Course, title: String): Course {
		val id = db.sql(
			"""
			insert into course_module (course_id, title, position)
			select :courseId, :title, coalesce(max(position), 0) + 1 from course_module where course_id = :courseId
			returning id
			""",
		)
			.param("courseId", course.id).param("title", title).query(Long::class.java).single()
		return course.copy(modules = course.modules + CourseModule(id, title))
	}

	fun saveProgress(module: CourseModule) {
		val (status, startedAt, finishedAt) = when (val progress = module.progress) {
			Progress.NotStarted -> Triple("NOT_STARTED", null, null)
			is Progress.InProgress -> Triple("IN_PROGRESS", progress.startedAt, null)
			is Progress.Finished -> Triple("FINISHED", progress.startedAt, progress.finishedAt)
		}
		db.sql("update course_module set status = :status, started_at = :startedAt, finished_at = :finishedAt where id = :id")
			.param("status", status)
			.param("startedAt", startedAt?.atOffset(UTC), Types.TIMESTAMP_WITH_TIMEZONE)
			.param("finishedAt", finishedAt?.atOffset(UTC), Types.TIMESTAMP_WITH_TIMEZONE)
			.param("id", module.id)
			.update()
	}

	/** Returns false when this user has no such course. */
	fun delete(id: Long, userId: Long): Boolean =
		db.sql("delete from course where id = :id and user_id = :userId")
			.param("id", id).param("userId", userId).update() == 1

	private fun toModule(row: ResultSet) = CourseModule(
		id = row.getLong("id"),
		title = row.getString("title"),
		progress = when (val status = row.getString("status")) {
			"NOT_STARTED" -> Progress.NotStarted
			"IN_PROGRESS" -> Progress.InProgress(row.instant("started_at"))
			"FINISHED" -> Progress.Finished(row.instant("started_at"), row.instant("finished_at"))
			else -> error("Unknown module status: $status")
		},
	)

	private fun ResultSet.instant(column: String): Instant = getObject(column, OffsetDateTime::class.java).toInstant()
}
