package dev.athena

import org.springframework.boot.flyway.autoconfigure.FlywayConnectionDetails
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.containers.wait.strategy.WaitAllStrategy
import org.testcontainers.containers.wait.strategy.WaitAllStrategy.Mode.WITH_INDIVIDUAL_TIMEOUTS_ONLY
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Duration

/** Starts a real, empty PostgreSQL for the tests and connects Spring to it. */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

	/** Only Flyway gets the administrator, as in production. */
	@Bean
	@ServiceConnection(type = [FlywayConnectionDetails::class])
	fun postgres(): PostgreSQLContainer = shared

	/** The API and the test queries use the limited user, so a missing permission fails here first. */
	@Bean
	fun limitedUser(postgres: PostgreSQLContainer) = object : JdbcConnectionDetails {
		override fun getJdbcUrl(): String {
			postgres.start() // does nothing if it is already running
			return postgres.jdbcUrl
		}
		override fun getUsername() = "athena_api"
		override fun getPassword() = "test-api-password" // the same as in build.gradle.kts
	}

	private companion object {
		// One database for all test classes. Starting one for each class is slow.
		// Keep the same version as compose.yaml.
		val shared: PostgreSQLContainer = PostgreSQLContainer("postgres:18.7").apply {
			// The log says "ready" twice, because the first time is only the internal setup
			val databaseReady = Wait.forLogMessage(".*database system is ready to accept connections.*\\s", 2)
				.withStartupTimeout(Duration.ofSeconds(60))

			// On WSL, Docker Desktop can choose a port that a closed connection still holds.
			// That port never opens, so give up soon and try again: a new container gets a new port.
			val portOpen = Wait.forListeningPort().withStartupTimeout(Duration.ofSeconds(5))

			setWaitStrategy(
				WaitAllStrategy(WITH_INDIVIDUAL_TIMEOUTS_ONLY).withStrategy(databaseReady).withStrategy(portOpen),
			)
			withStartupAttempts(3)
		}
	}
}
