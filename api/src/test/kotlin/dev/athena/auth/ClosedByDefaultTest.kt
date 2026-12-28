package dev.athena.auth

import dev.athena.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.request
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Without a session, only the routes in this list may answer. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
class ClosedByDefaultTest(
	@Autowired private val mvc: MockMvc,
	@Autowired @Qualifier("requestMappingHandlerMapping") private val mapping: RequestMappingHandlerMapping,
) {

	private val open = setOf(
		"GET /api/health",
		"GET /api/auth/setup",
		"POST /api/auth/setup",
		"POST /api/auth/login",
		"POST /api/auth/logout",
	)

	@Test
	fun `every route of the API is closed, except the ones in the list`() {
		val routes = mapping.handlerMethods
			.filter { (_, method) -> method.beanType.packageName.startsWith("dev.athena") }
			.flatMap { (info, _) -> info.methodsCondition.methods.flatMap { m -> info.patternValues.map { "$m $it" } } }
			.toSet()
		assertTrue(routes.size > 10, "found only $routes")

		val answered = routes.filter { route ->
			val (method, path) = route.split(" ")
			mvc.request(HttpMethod.valueOf(method), path.replace(Regex("\\{[^}]+}"), "1"))
				.andReturn().response.status != 401
		}

		assertEquals(open, answered.toSet())
	}

	@Test
	fun `an unknown address is closed too, with the usual error format`() {
		mvc.get("/api/does/not/exist").andExpect {
			status { isUnauthorized() }
			content { contentType(APPLICATION_PROBLEM_JSON) }
			jsonPath("$.detail") { value("Log in to continue") }
		}
	}
}
