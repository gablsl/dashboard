package dev.athena.auth

import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus.BAD_REQUEST
import org.springframework.http.HttpStatus.CONFLICT
import org.springframework.http.HttpStatus.FORBIDDEN
import org.springframework.http.HttpStatus.UNAUTHORIZED
import org.springframework.http.ProblemDetail
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** Turns a refused account rule into an HTTP error. */
@RestControllerAdvice
@Order(0) // before the general ErrorHandler
class AuthErrorHandler {

	@ExceptionHandler
	fun handle(error: AuthRuleException): ProblemDetail {
		val status = when (error) {
			is InvalidEmail, is PasswordTooShort, is PasswordTooLong, is UnknownTimezone -> BAD_REQUEST
			is WrongEmailOrPassword -> UNAUTHORIZED
			is SetupClosed -> CONFLICT
		}
		return ProblemDetail.forStatusAndDetail(status, error.message.orEmpty())
	}

	/** No session, or it expired. */
	@ExceptionHandler
	fun handle(error: AuthenticationException): ProblemDetail =
		ProblemDetail.forStatusAndDetail(UNAUTHORIZED, "Log in to continue")

	@ExceptionHandler
	fun handle(error: AccessDeniedException): ProblemDetail =
		ProblemDetail.forStatusAndDetail(FORBIDDEN, "This action is not allowed")
}
