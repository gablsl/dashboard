package dev.athena.auth

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import java.time.ZoneId

/**
 * Every request belongs to the first user, until the login exists. Step 14 of the plan removes this class.
 * On a new installation, that is a user without a login. The sign-up turns it into the owner.
 */
@Component
class DevelopmentUser(private val db: JdbcClient) : CurrentUser, ApplicationRunner {

	override fun run(args: ApplicationArguments) {
		db.sql(
			"""
			insert into app_user (email, password_hash, timezone)
			select 'development@localhost', :none, 'America/Sao_Paulo' where not exists (select 1 from app_user)
			""",
		).param("none", SetupService.NO_LOGIN).update()
	}

	override fun id(): Long = db.sql("select min(id) from app_user").query(Long::class.java).single()

	override fun timezone(): ZoneId =
		db.sql("select timezone from app_user where id = :id").param("id", id())
			.query(String::class.java).single().let(ZoneId::of)
}
