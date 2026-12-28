package dev.athena.auth

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

/**
 * Runs before every controller. With a good token, the request belongs to that user.
 * With a bad one it does nothing, and the closed routes answer 401. So an old cookie never blocks the login.
 *
 * Not a @Component, because Spring would also run it outside the security rules.
 */
class AccessTokenFilter(private val tokens: AccessTokens) : OncePerRequestFilter() {

	override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
		val userId = AccessCookie.read(request)?.let(tokens::read)
		if (userId != null) {
			val context = SecurityContextHolder.createEmptyContext()
			context.authentication = UsernamePasswordAuthenticationToken.authenticated(userId, null, emptyList())
			SecurityContextHolder.setContext(context)
		}
		chain.doFilter(request, response)
	}
}
