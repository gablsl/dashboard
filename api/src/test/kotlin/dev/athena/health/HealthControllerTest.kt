package dev.athena.health

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@WebMvcTest(HealthController::class)
@AutoConfigureMockMvc(addFilters = false) // without the login, which has its own tests
class HealthControllerTest(@Autowired private val mvc: MockMvc) {

	@Test
	fun `health returns UP`() {
		mvc.get("/api/health").andExpect {
			status { isOk() }
			jsonPath("$.status") { value("UP") }
		}
	}
}
