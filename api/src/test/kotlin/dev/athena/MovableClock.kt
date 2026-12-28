package dev.athena

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset.UTC

/** A clock that a test can set. */
class MovableClock(var now: Instant = Instant.EPOCH) : Clock() {
	override fun instant() = now
	override fun getZone() = UTC
	override fun withZone(zone: ZoneId): Clock = fixed(now, zone)

	@TestConfiguration(proxyBeanMethods = false)
	class Configuration {
		@Bean
		@Primary
		fun movableClock() = MovableClock()
	}
}
