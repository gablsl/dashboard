package dev.athena.study

import dev.athena.LoggedInOwner
import dev.athena.TestcontainersConfiguration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.post
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset.UTC
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.assertEquals

/** Not @Transactional, because one test needs many real transactions at the same time. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, LoggedInOwner::class, StudySessionApiTest.MondayNight::class)
class StudySessionApiTest(@Autowired private val mvc: MockMvc, @Autowired private val db: JdbcClient) {

	@TestConfiguration
	class MondayNight {
		/** Monday 28 December 2026, 21:30 in Sao Paulo. In UTC it is already Tuesday. */
		@Bean
		@Primary
		fun mondayNight(): Clock = Clock.fixed(Instant.parse("2026-12-29T00:30:00Z"), UTC)
	}

	@BeforeEach
	@AfterEach
	fun clean() {
		db.sql("delete from study_session").update()
		db.sql("delete from study_block").update()
	}

	@Test
	fun `completing a block saves the local date and the minutes`() {
		val block = insertBlock(weekday = 1)

		mvc.post("/api/study/blocks/$block/complete").andExpect {
			status { isOk() }
			jsonPath("$.blockId") { value(block) }
			jsonPath("$.studyDate") { value("2026-12-28") }
			jsonPath("$.minutes") { value(50) }
			jsonPath("$.completedAt") { value("2026-12-29T00:30:00Z") }
		}
	}

	@Test
	fun `completing the same block twice in a day creates one session`() {
		val block = insertBlock(weekday = 1)

		repeat(2) { mvc.post("/api/study/blocks/$block/complete").andExpect { status { isOk() } } }

		assertEquals(1, sessions())
	}

	@Test
	fun `many requests at the same moment create one session`() {
		val block = insertBlock(weekday = 1)

		val statuses = Executors.newFixedThreadPool(8).use { pool ->
			pool.invokeAll(
				List(24) {
					Callable { mvc.post("/api/study/blocks/$block/complete").andReturn().response.status }
				},
			).map { it.get() }
		}

		assertEquals(setOf(200), statuses.toSet())
		assertEquals(1, sessions())
	}

	@Test
	fun `a block of another weekday is refused`() {
		val block = insertBlock(weekday = 2)

		mvc.post("/api/study/blocks/$block/complete").andExpect {
			status { isConflict() }
			jsonPath("$.detail") { value("This block is for Tuesday, not for today") }
		}
		assertEquals(0, sessions())
	}

	@Test
	fun `an unknown block is refused`() {
		mvc.post("/api/study/blocks/999999/complete").andExpect { status { isNotFound() } }
	}

	@Test
	fun `deleting a block keeps its study history`() {
		val block = insertBlock(weekday = 1)
		mvc.post("/api/study/blocks/$block/complete").andExpect { status { isOk() } }

		mvc.delete("/api/study/blocks/$block").andExpect { status { isNoContent() } }

		assertEquals(1, sessions())
	}

	private fun insertBlock(weekday: Int): Long =
		db.sql(
			"""
			insert into study_block (user_id, weekday, start_time, end_time, activity)
			select id, :weekday, '20:00', '20:50', 'Docker' from app_user where email = 'development@localhost'
			returning id
			""",
		).param("weekday", weekday).query(Long::class.java).single()

	private fun sessions(): Int = db.sql("select count(*) from study_session").query(Int::class.java).single()
}
