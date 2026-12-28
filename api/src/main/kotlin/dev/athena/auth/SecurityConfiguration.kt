package dev.athena.auth

import jakarta.servlet.DispatcherType
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod.GET
import org.springframework.http.HttpMethod.POST
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy.STATELESS
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.AccessDeniedHandler
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.savedrequest.NullRequestCache
import org.springframework.security.web.util.matcher.RequestMatcher
import org.springframework.web.servlet.HandlerExceptionResolver
import java.time.Clock

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

	@Bean
	fun securityRules(
		http: HttpSecurity,
		tokens: AccessTokens,
		@Qualifier("handlerExceptionResolver") errors: HandlerExceptionResolver,
	): SecurityFilterChain {
		http {
			authorizeHttpRequests {
				// The list of open routes. ClosedByDefaultTest checks it.
				authorize(GET, "/api/health", permitAll)
				authorize(GET, "/api/auth/setup", permitAll)
				authorize(POST, "/api/auth/setup", permitAll)
				authorize(POST, "/api/auth/login", permitAll)
				authorize(POST, "/api/auth/logout", permitAll)
				// The server's own error page. It is not a route that someone can call with success.
				authorize(RequestMatcher { it.dispatcherType == DispatcherType.ERROR }, permitAll)
				authorize(anyRequest, authenticated)
			}
			addFilterBefore<UsernamePasswordAuthenticationFilter>(AccessTokenFilter(tokens))
			exceptionHandling {
				// Sends both to AuthErrorHandler, so they have the same format as every other error
				authenticationEntryPoint = AuthenticationEntryPoint { request, response, error -> errors.resolveException(request, response, null, error) }
				accessDeniedHandler = AccessDeniedHandler { request, response, error -> errors.resolveException(request, response, null, error) }
			}
			// The token has all we need, so the server keeps no session
			sessionManagement { sessionCreationPolicy = STATELESS }
			// Step 18 of the plan turns this on. Until then, SameSite=Lax and JSON-only bodies protect the writes.
			csrf { disable() }
			formLogin { disable() }
			httpBasic { disable() }
			logout { disable() }
			requestCache { requestCache = NullRequestCache() }
		}
		return http.build()
	}

	@Bean
	fun accessTokens(@Value("\${athena.jwt-secret}") secret: String, clock: Clock) = AccessTokens(secret, clock)

	/** Slow on purpose: someone who steals the hashes can only try a few passwords per second. */
	@Bean
	fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder(12)
}
