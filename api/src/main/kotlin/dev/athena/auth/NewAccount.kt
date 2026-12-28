package dev.athena.auth

import java.time.DateTimeException
import java.time.ZoneId

/** What the owner chooses on the sign-up page. An invalid one cannot be created. */
class NewAccount(email: String, val password: String, timezone: String) {

	val email: String = email.trim().lowercase()
	val timezone: ZoneId

	init {
		if (this.email.length > MAX_EMAIL_LENGTH || !EMAIL.matches(this.email)) throw InvalidEmail()

		// Length protects more than rules like "one number and one symbol"
		if (password.length < MIN_PASSWORD_LENGTH) throw PasswordTooShort(MIN_PASSWORD_LENGTH)
		// BCrypt ignores everything after 72 bytes, so a longer password would give false safety
		if (password.toByteArray().size > MAX_PASSWORD_BYTES) throw PasswordTooLong()

		this.timezone = try {
			ZoneId.of(timezone)
		} catch (_: DateTimeException) {
			throw UnknownTimezone()
		}
	}

	private companion object {
		// Only catches typing mistakes. The one real test of an email is to send a message to it.
		val EMAIL = Regex("""[^\s@\p{Cntrl}]+@[^\s@\p{Cntrl}]+\.[^\s@\p{Cntrl}]+""")
		const val MAX_EMAIL_LENGTH = 254
		const val MIN_PASSWORD_LENGTH = 15
		const val MAX_PASSWORD_BYTES = 72
	}
}
