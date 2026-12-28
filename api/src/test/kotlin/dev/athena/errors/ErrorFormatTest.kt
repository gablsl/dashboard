package dev.athena.errors

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON
import org.springframework.http.MediaType.TEXT_PLAIN
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Every error has the same format and never shows how the API works inside. */
@WebMvcTest(ErrorFormatTest.ExampleController::class)
@AutoConfigureMockMvc(addFilters = false) // without the login, which has its own tests
@Import(ErrorFormatTest.ExampleController::class)
@ExtendWith(OutputCaptureExtension::class)
class ErrorFormatTest(@Autowired private val mvc: MockMvc) {

	@RestController
	class ExampleController {
		@GetMapping("/example/broken")
		fun broken(): String = error("secret database detail")

		@GetMapping("/example/{id}")
		fun byId(@PathVariable id: Long) = id

		@PostMapping("/example")
		fun create(@RequestBody body: ExampleBody) = body
	}

	data class ExampleBody(val name: String)

	@Test
	fun `an unexpected error is 500, and only the log has the details`(output: CapturedOutput) {
		mvc.get("/example/broken").andExpectProblem(500)

		assertContains(output.all, "secret database detail")
	}

	@Test
	fun `an unknown address is 404`() = mvc.get("/example/none/here").andExpectProblem(404)

	@Test
	fun `an id that is not a number is 400`() = mvc.get("/example/abc").andExpectProblem(400)

	@Test
	fun `a wrong method is 405`() = mvc.post("/example/1").andExpectProblem(405)

	@Test
	fun `a wrong content type is 415`() =
		mvc.post("/example") { contentType = TEXT_PLAIN; content = "x" }.andExpectProblem(415)

	@Test
	fun `broken JSON is 400`() =
		mvc.post("/example") { contentType = APPLICATION_JSON; content = "{" }.andExpectProblem(400)

	@Test
	fun `a missing field is 400`() =
		mvc.post("/example") { contentType = APPLICATION_JSON; content = "{}" }.andExpectProblem(400)

	private fun ResultActionsDsl.andExpectProblem(expected: Int) {
		val response = andExpect {
			content { contentType(APPLICATION_PROBLEM_JSON) }
			jsonPath("$.status") { value(expected) }
			jsonPath("$.title") { isNotEmpty() }
			jsonPath("$.detail") { isNotEmpty() }
		}.andReturn().response

		assertEquals(expected, response.status)
		for (secret in listOf("secret", "Exception", "dev.athena", "kotlin", "springframework", "trace")) {
			assertFalse(response.contentAsString.contains(secret, ignoreCase = true), response.contentAsString)
		}
	}
}
