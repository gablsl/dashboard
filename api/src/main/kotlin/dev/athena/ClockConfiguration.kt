package dev.athena

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

/** The only place that reads the real time. Tests replace it with a fixed clock. */
@Configuration(proxyBeanMethods = false)
class ClockConfiguration {

	@Bean
	fun clock(): Clock = Clock.systemUTC()
}
