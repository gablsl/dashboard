package dev.athena.auth

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder

@Configuration(proxyBeanMethods = false)
class PasswordConfiguration {

	/** Slow on purpose: someone who steals the hashes can only try a few passwords per second. */
	@Bean
	fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder(12)
}
