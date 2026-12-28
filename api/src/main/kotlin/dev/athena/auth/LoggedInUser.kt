package dev.athena.auth

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import java.time.ZoneId

/** Reads the user that AccessTokenFilter found in the token. */
@Component
class LoggedInUser(private val db: JdbcClient) : CurrentUser {

	override fun id(): Long =
		SecurityContextHolder.getContext().authentication?.principal as? Long ?: error("This route has no logged in user")

	override fun email(): String =
		db.sql("select email from app_user where id = :id").param("id", id()).query(String::class.java).single()

	override fun timezone(): ZoneId =
		db.sql("select timezone from app_user where id = :id").param("id", id()).query(String::class.java).single()
			.let(ZoneId::of)
}
