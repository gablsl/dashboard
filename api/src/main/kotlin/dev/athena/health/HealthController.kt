package dev.athena.health

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthController {

	@GetMapping("/api/health")
	fun health() = HealthResponse(status = "UP")
}

data class HealthResponse(val status: String)
