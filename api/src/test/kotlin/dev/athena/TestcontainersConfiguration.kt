package dev.athena

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.postgresql.PostgreSQLContainer

/** Starts a real, empty PostgreSQL for the tests and connects Spring to it. */
@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

	// Keep the same version as compose.yaml
	@Bean
	@ServiceConnection
	fun postgres() = PostgreSQLContainer("postgres:18.7")
}
