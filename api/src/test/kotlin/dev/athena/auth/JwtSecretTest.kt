package dev.athena.auth

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Clock
import kotlin.test.assertFalse

class JwtSecretTest {

	@Test
	fun `a secret shorter than 32 bytes stops the start, without showing it`() {
		for (secret in listOf("", "a".repeat(31))) {
			val error = assertThrows<IllegalArgumentException> { AccessTokens(secret, Clock.systemUTC()) }
			assertFalse(secret.isNotEmpty() && error.message.orEmpty().contains(secret))
		}
		AccessTokens("a".repeat(32), Clock.systemUTC())
	}
}
