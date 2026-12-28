package dev.athena.study

import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus.BAD_REQUEST
import org.springframework.http.HttpStatus.CONFLICT
import org.springframework.http.HttpStatus.NOT_FOUND
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** Turns a refused study rule into an HTTP error. */
@RestControllerAdvice
@Order(0) // before the general ErrorHandler
class StudyErrorHandler {

	@ExceptionHandler
	fun handle(error: StudyRuleException): ProblemDetail {
		// No "else": a new rule does not compile until someone chooses its HTTP status
		val status = when (error) {
			is CourseNotFound, is ModuleNotFound, is BlockNotFound -> NOT_FOUND
			is BlockEndsBeforeStart, is InvalidText -> BAD_REQUEST
			is ModuleAlreadyStarted, is ModuleNotInProgress, is AnotherModuleInProgress, is BlockNotToday -> CONFLICT
		}
		return ProblemDetail.forStatusAndDetail(status, error.message.orEmpty())
	}
}
