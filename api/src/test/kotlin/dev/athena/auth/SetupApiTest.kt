package dev.athena.auth

import dev.athena.TestcontainersConfiguration
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.bcrypt.BCrypt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Not @Transactional, because one test needs many real transactions at the same time. */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension::class)
@Import(TestcontainersConfiguration::class)
class SetupApiTest(@Autowired private val mvc: MockMvc, @Autowired private val db: JdbcClient) {

	private val password = "correct horse battery"

	/** Back to a new installation: only the user without a login. */
	@BeforeEach
	@AfterEach
	fun reset() {
		db.sql("delete from app_user where email <> 'development@localhost' and password_hash = 'no-login'").update()
		db.sql("update app_user set email = 'development@localhost', password_hash = 'no-login', timezone = 'America/Sao_Paulo'")
			.update()
		db.sql(
			"""
			insert into app_user (email, password_hash, timezone)
			select 'development@localhost', 'no-login', 'America/Sao_Paulo' where not exists (select 1 from app_user)
			""",
		).update()
	}

	@Test
	fun `the first account is created, then the sign-up closes`() {
		assertOpen(true)

		assertEquals(201, signUp())

		assertOpen(false)
		assertEquals(409, signUp(email = "second@example.com"))
		assertEquals(listOf("owner@example.com"), emails())
	}

	@Test
	fun `the password is saved only as a BCrypt hash with strength 12`(output: CapturedOutput) {
		signUp()

		val hash = db.sql("select password_hash from app_user").query(String::class.java).single()
		assertTrue(hash.startsWith("$2a$12$"), hash)
		assertTrue(BCrypt.checkpw(password, hash))
		assertFalse(output.all.contains(password))
	}

	@Test
	fun `the email is saved in lower case and without spaces`() {
		signUp(email = "  Owner@Example.com ")

		assertEquals(listOf("owner@example.com"), emails())
	}

	@Test
	fun `the study data from before the account stays with the owner`() {
		val before = db.sql("select id from app_user").query(Long::class.java).single()

		signUp()

		assertEquals(before, db.sql("select id from app_user").query(Long::class.java).single())
	}

	@Test
	fun `works on a new installation without any user`() {
		db.sql("delete from app_user").update()
		assertOpen(true)

		assertEquals(201, signUp())

		assertEquals(listOf("owner@example.com"), emails())
	}

	@Test
	fun `many sign-ups at the same moment create one account`() {
		val statuses = Executors.newFixedThreadPool(4).use { pool ->
			pool.invokeAll(List(8) { i -> Callable { signUp(email = "owner$i@example.com") } }).map { it.get() }
		}

		assertEquals(1, statuses.count { it == 201 })
		assertEquals(7, statuses.count { it == 409 })
		assertEquals(1, emails().size)
	}

	@ParameterizedTest
	@CsvSource(
		"not-an-email,      correct horse battery, UTC,        Enter a valid email address",
		"two@at@example.com, correct horse battery, UTC,       Enter a valid email address",
		"owner@example.com, only14letters!,        UTC,        The password must have at least 15 characters",
		"owner@example.com, correct horse battery, Mars/Olympus, Unknown time zone",
	)
	fun `refuses invalid data and explains why`(email: String, password: String, timezone: String, detail: String) {
		mvc.post("/api/auth/setup") {
			contentType = APPLICATION_JSON
			content = body(email, password, timezone)
		}.andExpect {
			status { isBadRequest() }
			jsonPath("$.detail") { value(detail) }
		}
		assertOpen(true)
	}

	@Test
	fun `refuses a password that BCrypt would cut`() {
		// 40 characters, but 80 bytes. BCrypt reads only the first 72 bytes.
		assertEquals(400, signUp(password = "ã".repeat(40)))
		assertEquals(201, signUp(password = "ã".repeat(36)))
	}

	private fun signUp(email: String = "owner@example.com", password: String = this.password): Int =
		mvc.post("/api/auth/setup") { contentType = APPLICATION_JSON; content = body(email, password, "America/Sao_Paulo") }
			.andReturn().response.status

	private fun body(email: String, password: String, timezone: String) =
		"""{"email":"$email","password":"$password","timezone":"$timezone"}"""

	private fun assertOpen(open: Boolean) {
		mvc.get("/api/auth/setup").andExpect {
			status { isOk() }
			jsonPath("$.open") { value(open) }
		}
	}

	private fun emails(): List<String> = db.sql("select email from app_user").query(String::class.java).list().filterNotNull()
}
