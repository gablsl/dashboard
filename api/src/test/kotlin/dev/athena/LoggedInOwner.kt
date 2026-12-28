package dev.athena

import org.springframework.boot.ApplicationRunner
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.RequestPostProcessor

/** For tests of other features: creates a user, and every request comes from this user. */
@TestConfiguration(proxyBeanMethods = false)
class LoggedInOwner {

	@Bean
	fun createOwner(db: JdbcClient) = ApplicationRunner {
		db.sql(
			"""
			insert into app_user (email, password_hash, timezone)
			select 'development@localhost', 'no-login', 'America/Sao_Paulo' where not exists (select 1 from app_user)
			""",
		).update()
	}

	@Bean
	fun loggedInRequests(db: JdbcClient) = MockMvcBuilderCustomizer { builder ->
		val asOwner = RequestPostProcessor { request ->
			val id = db.sql("select min(id) from app_user").query(Long::class.java).single()
			authentication(UsernamePasswordAuthenticationToken.authenticated(id, null, emptyList()))
				.postProcessRequest(request)
		}
		builder.defaultRequest(get("/").with(asOwner))
	}
}
