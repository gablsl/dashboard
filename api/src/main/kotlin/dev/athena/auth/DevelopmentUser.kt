package dev.athena.auth

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import java.time.ZoneId

/** One fixed user until the login exists. Step 14 of the plan removes this class. */
@Component
class DevelopmentUser(private val db: JdbcClient) : CurrentUser, ApplicationRunner {

	override fun run(args: ApplicationArguments) {
		// "no-login" is not a valid BCrypt hash, so no password can ever match it
		db.sql(
			"""
			insert into app_user (email, password_hash, timezone)
			values (:email, 'no-login', 'America/Sao_Paulo') on conflict (email) do nothing
			""",
		).param("email", EMAIL).update()
	}

	override fun id(): Long =
		db.sql("select id from app_user where email = :email").param("email", EMAIL).query(Long::class.java).single()

	override fun timezone(): ZoneId =
		db.sql("select timezone from app_user where email = :email").param("email", EMAIL)
			.query(String::class.java).single().let(ZoneId::of)

	private companion object {
		const val EMAIL = "development@localhost"
	}
}
