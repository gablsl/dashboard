package dev.athena.auth

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.ResponseCookie
import java.time.Duration

/** The cookie that carries the access token. */
object AccessCookie {
	private const val NAME = "athena_access"

	fun read(request: HttpServletRequest): String? = request.cookies?.firstOrNull { it.name == NAME }?.value

	fun with(token: String): ResponseCookie = build(token, AccessTokens.LIFETIME)

	/** A browser deletes a cookie that lasts zero seconds. */
	fun removed(): ResponseCookie = build("", Duration.ZERO)

	private fun build(value: String, lifetime: Duration) = ResponseCookie.from(NAME, value)
		.httpOnly(true) // JavaScript cannot read it, so a script attack cannot steal it
		.secure(true) // only HTTPS, or this computer
		.sameSite("Lax") // other sites cannot send it with their forms
		.path("/")
		.maxAge(lifetime)
		.build()
}
