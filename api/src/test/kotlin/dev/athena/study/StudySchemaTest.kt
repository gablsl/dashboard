package dev.athena.study

import dev.athena.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.simple.JdbcClient
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Checks the rules that PostgreSQL enforces. Each test is rolled back at the end. */
@JdbcTest
@Import(TestcontainersConfiguration::class)
class StudySchemaTest(@Autowired private val db: JdbcClient) {

	@Test
	fun `a course refuses a second module in progress`() {
		val course = insertCourse()
		insertModule(course, position = 1, status = "IN_PROGRESS")

		assertRefusedBy("course_module_one_in_progress") {
			insertModule(course, position = 2, status = "IN_PROGRESS")
		}
	}

	@Test
	fun `two courses can each have a module in progress`() {
		insertModule(insertCourse(), position = 1, status = "IN_PROGRESS")
		insertModule(insertCourse(), position = 1, status = "IN_PROGRESS")

		assertEquals(2, count("course_module"))
	}

	@Test
	fun `a course can have many modules not started or finished`() {
		val course = insertCourse()
		insertModule(course, position = 1, status = "FINISHED")
		insertModule(course, position = 2, status = "FINISHED")
		insertModule(course, position = 3, status = "IN_PROGRESS")
		insertModule(course, position = 4, status = "NOT_STARTED")
		insertModule(course, position = 5, status = "NOT_STARTED")

		assertEquals(5, count("course_module"))
	}

	@Test
	fun `an unknown status is refused`() {
		val course = insertCourse()

		assertRefusedBy("course_module_status_dates") {
			insertModule(course, position = 1, status = "PAUSED")
		}
	}

	@Test
	fun `a module in progress needs a start date`() {
		val course = insertCourse()

		assertRefusedBy("course_module_status_dates") {
			insertModule(course, position = 1, status = "IN_PROGRESS", startedAt = null)
		}
	}

	@Test
	fun `a module cannot finish before it starts`() {
		val course = insertCourse()

		assertRefusedBy("course_module_status_dates") {
			insertModule(course, position = 1, status = "FINISHED", finishedAt = "2025-12-31T10:00:00Z")
		}
	}

	@Test
	fun `two modules cannot share a position in one course`() {
		val course = insertCourse()
		insertModule(course, position = 1, status = "NOT_STARTED")

		assertRefusedBy("course_module_position_unique") {
			insertModule(course, position = 1, status = "NOT_STARTED")
		}
	}

	@Test
	fun `an email can be used only once`() {
		insertUser("owner@example.com")

		assertRefusedBy("app_user_email_unique") { insertUser("owner@example.com") }
	}

	@Test
	fun `an email must be saved in lower case`() {
		assertRefusedBy("app_user_email_lower_case") { insertUser("Owner@example.com") }
	}

	@Test
	fun `a block that ends before it starts is refused`() {
		assertRefusedBy("study_block_end_after_start") { insertBlock(weekday = 1, start = "20:00", end = "19:00") }
	}

	@Test
	fun `a weekday outside 1 to 7 is refused`() {
		assertRefusedBy("study_block_weekday") { insertBlock(weekday = 8, start = "19:00", end = "20:00") }
	}

	private fun insertBlock(weekday: Int, start: String, end: String) {
		db.sql(
			"""
			insert into study_block (user_id, weekday, start_time, end_time, activity)
			values (:user, :weekday, :start::time, :end::time, 'Docker')
			""",
		)
			.param("user", insertUser())
			.param("weekday", weekday)
			.param("start", start)
			.param("end", end)
			.update()
	}

	private var users = 0

	private fun insertUser(email: String = "user${++users}@example.com"): Long =
		db.sql(
			"""
			insert into app_user (email, password_hash, timezone)
			values (:email, 'fake-hash', 'America/Sao_Paulo') returning id
			""",
		).param("email", email).query(Long::class.java).single()

	private fun insertCourse(): Long =
		db.sql("insert into course (user_id, name) values (:user, 'Full Cycle') returning id")
			.param("user", insertUser()).query(Long::class.java).single()

	private fun insertModule(
		course: Long,
		position: Int,
		status: String,
		startedAt: String? = if (status == "NOT_STARTED") null else "2026-01-01T10:00:00Z",
		finishedAt: String? = if (status == "FINISHED") "2026-02-01T10:00:00Z" else null,
	) {
		db.sql(
			"""
			insert into course_module (course_id, title, position, status, started_at, finished_at)
			values (:course, 'Docker', :position, :status, :startedAt::timestamptz, :finishedAt::timestamptz)
			""",
		)
			.param("course", course)
			.param("position", position)
			.param("status", status)
			.param("startedAt", startedAt)
			.param("finishedAt", finishedAt)
			.update()
	}

	private fun count(table: String): Int =
		db.sql("select count(*) from $table").query(Int::class.java).single()

	private fun assertRefusedBy(rule: String, action: () -> Unit) {
		val error = assertThrows<DataIntegrityViolationException> { action() }
		assertContains(error.message.orEmpty(), rule)
	}
}
