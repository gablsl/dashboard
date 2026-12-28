package dev.athena.auth

import org.springframework.http.HttpStatus.CREATED
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/auth/setup")
class SetupController(private val service: SetupService) {

	/** The web uses this to decide if it shows the sign-up page. */
	@GetMapping
	fun status() = SetupStatus(open = service.isOpen())

	@PostMapping
	@ResponseStatus(CREATED)
	fun create(@RequestBody request: SetupRequest) =
		service.createOwner(NewAccount(request.email, request.password, request.timezone))
}

data class SetupStatus(val open: Boolean)

/** Not a data class, because its automatic toString() could write the password to a log. */
class SetupRequest(val email: String, val password: String, val timezone: String)
