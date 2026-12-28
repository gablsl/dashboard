package dev.athena.study

import com.jayway.jsonpath.JsonPath
import dev.athena.LoggedInOwner
import dev.athena.TestcontainersConfiguration
import org.hamcrest.Matchers.contains
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MockMvcResultMatchersDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(TestcontainersConfiguration::class, LoggedInOwner::class)
class CourseApiTest(
	@Autowired private val mvc: MockMvc,
	@Autowired private val db: JdbcClient,
	@Autowired private val clock: Clock,
) {

	@Test
	fun `creates a course with its modules in order`() {
		createCourse()

		mvc.get("/api/study/courses").andExpect {
			status { isOk() }
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].name") { value("Full Cycle") }
			jsonPath("$[0].modules[*].title", contains("Docker", "Kafka"))
			jsonPath("$[0].modules[*].status", contains("NOT_STARTED", "NOT_STARTED"))
		}
	}

	@Test
	fun `adds a module at the end`() {
		val course = createCourse()

		post("/api/study/courses/${course.id}/modules", """{"title":"Kubernetes"}""") { status { isCreated() } }

		mvc.get("/api/study/courses").andExpect {
			jsonPath("$[0].modules[*].title", contains("Docker", "Kafka", "Kubernetes"))
		}
	}

	@Test
	fun `starts and finishes a module`() {
		val course = createCourse()

		post(course.start(0)) {
			status { isOk() }
			jsonPath("$.modules[0].status") { value("IN_PROGRESS") }
			jsonPath("$.modules[0].startedAt") { isNotEmpty() }
		}
		post(course.finish(0)) { status { isOk() } }

		mvc.get("/api/study/courses").andExpect {
			jsonPath("$[0].modules[*].status", contains("FINISHED", "NOT_STARTED"))
			jsonPath("$[0].modules[0].finishedAt") { isNotEmpty() }
		}
	}

	@Test
	fun `refuses a second module in progress and explains why`() {
		val course = createCourse()
		post(course.start(0)) { status { isOk() } }

		post(course.start(1)) {
			status { isConflict() }
			jsonPath("$.detail") { value("Finish \"Docker\" before starting another module") }
		}
	}

	@ParameterizedTest
	@ValueSource(
		strings = [
			"""{"name":" ","modules":[]}""",
			"""{"name":"Full Cycle","modules":["Docker",""]}""",
			"""{"name":"two\nlines","modules":[]}""",
			"""{"modules":[]}""",
		],
	)
	fun `refuses invalid courses`(body: String) {
		post("/api/study/courses", body) { status { isBadRequest() } }
		assertEquals(0, db.sql("select count(*) from course").query(Int::class.java).single())
	}

	@Test
	fun `completing a block saves the module in progress of its course`() {
		val course = createCourse()
		post(course.start(1)) { status { isOk() } }
		val block = createBlockForToday(course.id)

		post("/api/study/blocks/$block/complete") {
			status { isOk() }
			jsonPath("$.moduleId") { value(course.modules[1]) }
		}
	}

	@Test
	fun `a block without a course has no module, even if one is in progress`() {
		val course = createCourse()
		post(course.start(0)) { status { isOk() } }

		post("/api/study/blocks/${createBlockForToday(courseId = null)}/complete") {
			status { isOk() }
			jsonPath("$.moduleId") { isEmpty() }
		}
	}

	@Test
	fun `deleting a course keeps the blocks and the study history`() {
		val course = createCourse()
		post(course.start(0)) { status { isOk() } }
		val block = createBlockForToday(course.id)
		post("/api/study/blocks/$block/complete") { status { isOk() } }

		mvc.delete("/api/study/courses/${course.id}").andExpect { status { isNoContent() } }

		mvc.get("/api/study/courses").andExpect { jsonPath("$.length()") { value(0) } }
		assertEquals(1, db.sql("select count(*) from study_block where course_id is null").query(Int::class.java).single())
		assertEquals(1, db.sql("select count(*) from study_session where module_id is null").query(Int::class.java).single())
	}

	@Test
	fun `never shows, changes or links a course of another user`() {
		val other = db.sql(
			"insert into app_user (email, password_hash, timezone) values ('other@example.com', 'x', 'UTC') returning id",
		).query(Long::class.java).single()
		val course = db.sql("insert into course (user_id, name) values (:user, 'private') returning id")
			.param("user", other).query(Long::class.java).single()
		val module = db.sql("insert into course_module (course_id, title, position) values (:c, 'secret', 1) returning id")
			.param("c", course).query(Long::class.java).single()

		mvc.get("/api/study/courses").andExpect { jsonPath("$.length()") { value(0) } }
		post("/api/study/courses/$course/modules/$module/start") { status { isNotFound() } }
		post("/api/study/courses/$course/modules", """{"title":"x"}""") { status { isNotFound() } }
		mvc.delete("/api/study/courses/$course").andExpect { status { isNotFound() } }
		post("/api/study/blocks", blockForToday(course)) { status { isNotFound() } }
	}

	private class Created(val id: Int, val modules: List<Int>) {
		fun start(i: Int) = "/api/study/courses/$id/modules/${modules[i]}/start"
		fun finish(i: Int) = "/api/study/courses/$id/modules/${modules[i]}/finish"
	}

	private fun createCourse(): Created {
		val json = post("/api/study/courses", """{"name":"Full Cycle","modules":["Docker","Kafka"]}""") {
			status { isCreated() }
		}
		return Created(JsonPath.read(json, "$.id"), JsonPath.read(json, "$.modules[*].id"))
	}

	private fun createBlockForToday(courseId: Int?): Int =
		JsonPath.read(post("/api/study/blocks", blockForToday(courseId)) { status { isCreated() } }, "$.id")

	private fun blockForToday(courseId: Number?): String {
		val today = LocalDate.now(clock.withZone(ZoneId.of("America/Sao_Paulo"))).dayOfWeek
		return """{"weekday":"$today","startTime":"19:00","endTime":"19:50","activity":"Study","courseId":$courseId}"""
	}

	private fun post(url: String, body: String = "", expect: MockMvcResultMatchersDsl.() -> Unit): String =
		mvc.post(url) { contentType = APPLICATION_JSON; content = body }.andExpect(expect)
			.andReturn().response.contentAsString
}
