package dev.athena.errors

import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler

/**
 * The last place that sees an error. The parent class turns the usual Spring errors,
 * such as broken JSON, into Problem Details. Each feature handles its own rules first.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
class ErrorHandler : ResponseEntityExceptionHandler() {

	private val log = LoggerFactory.getLogger(javaClass)

	@ExceptionHandler
	fun handleUnexpected(error: Exception): ProblemDetail {
		log.error("Unexpected error", error)
		return ProblemDetail.forStatusAndDetail(INTERNAL_SERVER_ERROR, "Something went wrong. Try again later.")
	}
}
