package dev.athena.study

import dev.athena.TestcontainersConfiguration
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
import org.springframework.test.web.servlet.get
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset.UTC

/** The user studied on Monday 21 and did not study on Tuesday 22 December 2026. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(TestcontainersConfiguration::class, StreakApiTest.ClockForTest::class)
class StreakApiTest(
	@Autowired private val mvc: MockMvc,
	@Autowired private val db: JdbcClient,
	@Autowired private val clock: MovableClock,
) {

	class MovableClock(var now: Instant = Instant.EPOCH) : Clock() {
		override fun instant() = now
		override fun getZone() = UTC
		override fun withZone(zone: ZoneId): Clock = fixed(now, zone)
	}

	@TestConfiguration
	class ClockForTest {
		@Bean
		@Primary
		fun movableClock() = MovableClock()
	}

	@Test
	fun `at 23h59 on Tuesday, local time, the streak is still there`() {
		studied("2026-12-21")
		assertStreakAt("2026-12-23T02:59:00Z", 1)
	}

	@Test
	fun `at 00h01 on Wednesday, local time, the streak is lost`() {
		studied("2026-12-21")
		assertStreakAt("2026-12-23T03:01:00Z", 0)
	}

	@Test
	fun `two blocks on the same day count as one day`() {
		studied("2026-12-21")
		studied("2026-12-21")
		assertStreakAt("2026-12-21T23:00:00Z", 1)
	}

	@Test
	fun `study of another user does not count`() {
		db.sql("insert into app_user (email, password_hash, timezone) values ('other@example.com', 'x', 'UTC')").update()
		studied("2026-12-21", email = "other@example.com")
		assertStreakAt("2026-12-21T23:00:00Z", 0)
	}

	private fun assertStreakAt(moment: String, days: Int) {
		clock.now = Instant.parse(moment)
		mvc.get("/api/study/streak").andExpect {
			status { isOk() }
			jsonPath("$.days") { value(days) }
		}
	}

	private fun studied(date: String, email: String = "development@localhost") {
		db.sql(
			"""
			insert into study_session (user_id, study_date, minutes, completed_at)
			select id, :date::date, 50, now() from app_user where email = :email
			""",
		).param("date", date).param("email", email).update()
	}
}
