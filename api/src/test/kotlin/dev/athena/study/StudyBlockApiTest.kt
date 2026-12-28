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
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import org.springframework.transaction.annotation.Transactional

/** Uses the whole API with a real database. Each test is rolled back at the end. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(TestcontainersConfiguration::class, LoggedInOwner::class)
class StudyBlockApiTest(@Autowired private val mvc: MockMvc, @Autowired private val db: JdbcClient) {

	@Test
	fun `creates a block`() {
		mvc.post("/api/study/blocks") {
			contentType = APPLICATION_JSON
			content = block()
		}.andExpect {
			status { isCreated() }
			header { exists("Location") }
			jsonPath("$.id") { isNumber() }
			jsonPath("$.weekday") { value("MONDAY") }
			jsonPath("$.startTime") { value("19:00") }
			jsonPath("$.endTime") { value("19:50") }
			jsonPath("$.activity") { value("Full Cycle") }
			jsonPath("$.userId") { doesNotExist() }
		}
	}

	@Test
	fun `lists blocks from Monday to Sunday, then by start time`() {
		create(block(weekday = "SUNDAY", activity = "fourth"))
		create(block(weekday = "MONDAY", start = "20:00", end = "20:50", activity = "second"))
		create(block(weekday = "FRIDAY", activity = "third"))
		create(block(weekday = "MONDAY", start = "19:00", end = "19:50", activity = "first"))

		mvc.get("/api/study/blocks").andExpect {
			status { isOk() }
			jsonPath("$[*].activity", contains("first", "second", "third", "fourth"))
		}
	}

	@Test
	fun `edits a block`() {
		val id = create(block())

		mvc.put("/api/study/blocks/$id") {
			contentType = APPLICATION_JSON
			content = block(weekday = "TUESDAY", start = "20:00", end = "20:50", activity = "English")
		}.andExpect { status { isOk() } }

		mvc.get("/api/study/blocks").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].weekday") { value("TUESDAY") }
			jsonPath("$[0].startTime") { value("20:00") }
			jsonPath("$[0].endTime") { value("20:50") }
			jsonPath("$[0].activity") { value("English") }
		}
	}

	@Test
	fun `deletes a block`() {
		val id = create(block())

		mvc.delete("/api/study/blocks/$id").andExpect { status { isNoContent() } }

		mvc.get("/api/study/blocks").andExpect { jsonPath("$.length()") { value(0) } }
		mvc.delete("/api/study/blocks/$id").andExpect { status { isNotFound() } }
	}

	@Test
	fun `refuses a block that ends before it starts, on create and on edit`() {
		val wrong = block(start = "20:00", end = "19:00")
		val id = create(block())

		mvc.post("/api/study/blocks") { contentType = APPLICATION_JSON; content = wrong }.andExpect {
			status { isBadRequest() }
			jsonPath("$.detail") { value("The end time must be after the start time") }
		}
		mvc.put("/api/study/blocks/$id") { contentType = APPLICATION_JSON; content = wrong }
			.andExpect { status { isBadRequest() } }

		mvc.get("/api/study/blocks").andExpect {
			jsonPath("$.length()") { value(1) }
			jsonPath("$[0].startTime") { value("19:00") }
		}
	}

	@ParameterizedTest
	@ValueSource(
		strings = [
			"""{"weekday":"FUNDAY","startTime":"19:00","endTime":"19:50","activity":"x"}""",
			"""{"weekday":"MONDAY","startTime":"25:00","endTime":"26:00","activity":"x"}""",
			"""{"weekday":"MONDAY","startTime":"19:00","endTime":"19:50"}""",
			"""{"weekday":"MONDAY","startTime":"19:00","endTime":"19:50","activity":"  "}""",
			"""not json""",
		],
	)
	fun `refuses invalid data`(body: String) {
		mvc.post("/api/study/blocks") { contentType = APPLICATION_JSON; content = body }
			.andExpect { status { isBadRequest() } }
	}

	@Test
	fun `never shows or changes a block of another user`() {
		val otherUser = db.sql(
			"insert into app_user (email, password_hash, timezone) values ('other@example.com', 'x', 'UTC') returning id",
		).query(Long::class.java).single()
		val id = db.sql(
			"""
			insert into study_block (user_id, weekday, start_time, end_time, activity)
			values (:user, 1, '19:00', '19:50', 'private') returning id
			""",
		).param("user", otherUser).query(Long::class.java).single()

		mvc.get("/api/study/blocks").andExpect { jsonPath("$.length()") { value(0) } }
		mvc.put("/api/study/blocks/$id") { contentType = APPLICATION_JSON; content = block() }
			.andExpect { status { isNotFound() } }
		mvc.delete("/api/study/blocks/$id").andExpect { status { isNotFound() } }
	}

	private fun create(body: String): Int {
		val response = mvc.post("/api/study/blocks") { contentType = APPLICATION_JSON; content = body }
			.andExpect { status { isCreated() } }
			.andReturn().response.contentAsString
		return JsonPath.read(response, "$.id")
	}

	private fun block(
		weekday: String = "MONDAY",
		start: String = "19:00",
		end: String = "19:50",
		activity: String = "Full Cycle",
	) = """{"weekday":"$weekday","startTime":"$start","endTime":"$end","activity":"$activity"}"""
}
