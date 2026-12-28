package dev.athena.auth

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class LoginService(private val db: JdbcClient, private val passwords: PasswordEncoder, private val tokens: AccessTokens) {

	private class Account(val id: Long, val hash: String)

	// A real hash that belongs to nobody
	private val nobody = Account(id = 0, hash = checkNotNull(passwords.encode("nobody")))

	/** Returns the access token of the new session. */
	fun login(email: String, password: String): String {
		// BCrypt also runs for an unknown email. Otherwise, a fast answer would show that the email does not exist.
		val account = find(email.trim().lowercase()) ?: nobody
		val matches = passwords.matches(password, account.hash)
		if (!matches || account === nobody) throw WrongEmailOrPassword()
		return tokens.create(account.id)
	}

	private fun find(email: String): Account? =
		db.sql("select id, password_hash from app_user where email = :email").param("email", email)
			.query { row, _ -> Account(row.getLong("id"), row.getString("password_hash")) }
			.optional().orElse(null)
}
