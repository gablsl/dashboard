package dev.athena.study

import org.springframework.http.HttpStatus.CREATED
import org.springframework.http.HttpStatus.NO_CONTENT
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping("/api/study/courses")
class CourseController(private val service: CourseService) {

	@GetMapping
	fun list(): List<CourseResponse> = service.list().map(::CourseResponse)

	@PostMapping
	@ResponseStatus(CREATED)
	fun create(@RequestBody request: CourseRequest) =
		CourseResponse(service.create(request.name.trim(), request.modules.map(String::trim)))

	@PostMapping("/{id}/modules")
	@ResponseStatus(CREATED)
	fun addModule(@PathVariable id: Long, @RequestBody request: ModuleRequest) =
		CourseResponse(service.addModule(id, request.title.trim()))

	@PostMapping("/{id}/modules/{moduleId}/start")
	fun start(@PathVariable id: Long, @PathVariable moduleId: Long) = CourseResponse(service.startModule(id, moduleId))

	@PostMapping("/{id}/modules/{moduleId}/finish")
	fun finish(@PathVariable id: Long, @PathVariable moduleId: Long) = CourseResponse(service.finishModule(id, moduleId))

	@DeleteMapping("/{id}")
	@ResponseStatus(NO_CONTENT)
	fun delete(@PathVariable id: Long) = service.delete(id)
}

data class CourseRequest(val name: String, val modules: List<String> = emptyList())

data class ModuleRequest(val title: String)

data class CourseResponse(val id: Long, val name: String, val modules: List<ModuleResponse>) {
	constructor(course: Course) : this(course.id, course.name, course.modules.map(::ModuleResponse))
}

enum class ModuleStatus { NOT_STARTED, IN_PROGRESS, FINISHED }

data class ModuleResponse(
	val id: Long,
	val title: String,
	val status: ModuleStatus,
	val startedAt: Instant?,
	val finishedAt: Instant?,
) {
	constructor(module: CourseModule) : this(
		id = module.id,
		title = module.title,
		status = when (module.progress) {
			Progress.NotStarted -> ModuleStatus.NOT_STARTED
			is Progress.InProgress -> ModuleStatus.IN_PROGRESS
			is Progress.Finished -> ModuleStatus.FINISHED
		},
		startedAt = when (val progress = module.progress) {
			Progress.NotStarted -> null
			is Progress.InProgress -> progress.startedAt
			is Progress.Finished -> progress.startedAt
		},
		finishedAt = (module.progress as? Progress.Finished)?.finishedAt,
	)
}
