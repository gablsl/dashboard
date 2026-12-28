package dev.athena.auth

import com.nimbusds.jose.jwk.source.ImmutableSecret
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.security.oauth2.jwt.JwtException
import org.springframework.security.oauth2.jwt.JwtIssuerValidator
import org.springframework.security.oauth2.jwt.JwtTimestampValidator
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.time.Clock
import java.time.Duration
import javax.crypto.spec.SecretKeySpec

/**
 * Creates and reads the signed token of a session. Anyone can read what is inside a JWT,
 * so it only has the user id. Nobody can change it without the secret.
 */
class AccessTokens(secret: String, private val clock: Clock) {

	private val key = secret.toByteArray().let { bytes ->
		require(bytes.size >= MIN_SECRET_BYTES) { "JWT_SECRET must have at least $MIN_SECRET_BYTES bytes" }
		SecretKeySpec(bytes, "HmacSHA256")
	}

	private val encoder = NimbusJwtEncoder(ImmutableSecret(key))

	// Accepts only this algorithm, so a token that says "no signature needed" is refused
	private val decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(HS256).build().apply {
		val notExpired = JwtTimestampValidator(Duration.ZERO).apply { setClock(clock) }
		setJwtValidator(DelegatingOAuth2TokenValidator(notExpired, JwtIssuerValidator(ISSUER)))
	}

	fun create(userId: Long): String {
		val now = clock.instant()
		val claims = JwtClaimsSet.builder()
			.issuer(ISSUER).subject(userId.toString()).issuedAt(now).expiresAt(now + LIFETIME)
			.build()
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(HS256).build(), claims)).tokenValue
	}

	/** Returns the user id, or null when the token is expired, changed or not ours. */
	fun read(token: String): Long? = try {
		decoder.decode(token).subject?.toLongOrNull()
	} catch (_: JwtException) {
		null
	}

	companion object {
		val LIFETIME: Duration = Duration.ofMinutes(15)
		private const val ISSUER = "athena"
		private const val MIN_SECRET_BYTES = 32
	}
}
