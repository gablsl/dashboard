package dev.athena.auth

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.PlainJWT
import com.nimbusds.jwt.SignedJWT
import dev.athena.MovableClock
import dev.athena.TestcontainersConfiguration
import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.Date
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension::class)
@Import(TestcontainersConfiguration::class, MovableClock.Configuration::class)
class LoginApiTest(
	@Autowired private val mvc: MockMvc,
	@Autowired private val db: JdbcClient,
	@Autowired private val passwords: PasswordEncoder,
	@Autowired private val clock: MovableClock,
) {

	private val email = "login-test@example.com"
	private val password = "correct horse battery"
	private val start = Instant.parse("2026-12-28T20:00:00Z")
	private var userId = 0L

	@BeforeEach
	fun createUser() {
		clock.now = start
		userId = db.sql(
			"insert into app_user (email, password_hash, timezone) values (:email, :hash, 'UTC') returning id",
		).param("email", email).param("hash", passwords.encode(password)).query(Long::class.java).single()
	}

	@Test
	fun `a correct login opens the closed routes`() {
		assertEquals(200, statusWith(sessionCookie(login()).value))
	}

	@Test
	fun `the cookie is hidden from JavaScript, only for this site, and lasts 15 minutes`() {
		val cookie = sessionCookie(login())

		assertTrue(cookie.isHttpOnly)
		assertTrue(cookie.secure)
		assertEquals("Lax", cookie.getAttribute("SameSite"))
		assertEquals("/", cookie.path)
		assertEquals(15 * 60, cookie.maxAge)
	}

	@Test
	fun `the token stops working after 15 minutes, even if the browser keeps the cookie`() {
		val token = sessionCookie(login()).value

		clock.now = start + Duration.ofMinutes(15) - Duration.ofSeconds(1)
		assertEquals(200, statusWith(token))
		clock.now = start + Duration.ofMinutes(15) + Duration.ofSeconds(1)
		assertEquals(401, statusWith(token))
	}

	@Test
	fun `a changed token is refused`() {
		val (header, payload, signature) = sessionCookie(login()).value.split(".")
		val other = SignedJWT(JWSHeader(JWSAlgorithm.HS256), claims(userId + 1)).payload.toBase64URL()

		assertEquals(401, statusWith("$header.$other.$signature"))
		assertEquals(401, statusWith("$header.$payload.${signature.reversed()}"))
		assertEquals(401, statusWith("not-a-token"))
	}

	@Test
	fun `a token without a signature or with another secret is refused`() {
		assertEquals(401, statusWith(PlainJWT(claims(userId)).serialize()))

		val forged = SignedJWT(JWSHeader(JWSAlgorithm.HS256), claims(userId))
		forged.sign(MACSigner("another-secret-another-secret-another"))
		assertEquals(401, statusWith(forged.serialize()))
	}

	@Test
	fun `a wrong email and a wrong password give the same answer`() {
		val wrongPassword = login(password = "wrong horse battery")
		val wrongEmail = login(email = "nobody@example.com")

		assertEquals(401, wrongPassword.status)
		assertEquals(401, wrongEmail.status)
		assertEquals(wrongPassword.contentAsString, wrongEmail.contentAsString)
		assertTrue(wrongPassword.contentAsString.contains("Wrong email or password"))
		assertTrue(wrongPassword.cookies.isEmpty() && wrongEmail.cookies.isEmpty())
	}

	@Test
	fun `a very long password is only a wrong password`() {
		assertEquals(401, login(password = "a".repeat(5_000)).status)
	}

	@Test
	fun `the email can have capital letters and spaces`() {
		assertEquals(204, login(email = " Login-Test@Example.com ").status)
	}

	@Test
	fun `shows who is logged in`() {
		mvc.get("/api/auth/me") { cookie(sessionCookie(login())) }.andExpect {
			status { isOk() }
			jsonPath("$.email") { value(email) }
			jsonPath("$.length()") { value(1) }
		}
	}

	@Test
	fun `logout removes the cookie, even with an old token`() {
		val response = mvc.post("/api/auth/logout") { cookie(Cookie("athena_access", "old")) }.andReturn().response

		assertEquals(204, response.status)
		assertEquals(0, sessionCookie(response).maxAge)
		assertEquals("", sessionCookie(response).value)
	}

	@Test
	fun `the log never has the password or the token`(output: CapturedOutput) {
		val token = sessionCookie(login()).value
		login(password = "wrong horse battery")

		assertFalse(output.all.contains(password))
		assertFalse(output.all.contains("wrong horse battery"))
		assertFalse(output.all.contains(token))
	}

	private fun login(email: String = this.email, password: String = this.password): MockHttpServletResponse =
		mvc.post("/api/auth/login") {
			contentType = APPLICATION_JSON
			content = """{"email":"$email","password":"$password"}"""
		}.andReturn().response

	private fun sessionCookie(response: MockHttpServletResponse): Cookie =
		assertNotNull(response.getCookie("athena_access"))

	private fun statusWith(token: String): Int =
		mvc.get("/api/study/blocks") { cookie(Cookie("athena_access", token)) }.andReturn().response.status

	private fun claims(user: Long): JWTClaimsSet = JWTClaimsSet.Builder()
		.subject(user.toString()).issuer("athena")
		.issueTime(Date.from(start)).expirationTime(Date.from(start + Duration.ofMinutes(15)))
		.build()
}
