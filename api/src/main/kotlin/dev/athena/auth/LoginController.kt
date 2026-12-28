package dev.athena.auth

import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth")
class LoginController(private val service: LoginService, private val currentUser: CurrentUser) {

	@PostMapping("/login")
	fun login(@RequestBody request: LoginRequest): ResponseEntity<Unit> {
		val token = service.login(request.email, request.password)
		return ResponseEntity.noContent().header(SET_COOKIE, AccessCookie.with(token).toString()).build()
	}

	@PostMapping("/logout")
	fun logout(): ResponseEntity<Unit> =
		ResponseEntity.noContent().header(SET_COOKIE, AccessCookie.removed().toString()).build()

	@GetMapping("/me")
	fun me() = MeResponse(currentUser.email())
}

/** Not a data class, because its automatic toString() could write the password to a log. */
class LoginRequest(val email: String, val password: String)

data class MeResponse(val email: String)
