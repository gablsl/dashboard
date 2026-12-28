package dev.athena.study

import com.fasterxml.jackson.annotation.JsonFormat
import org.springframework.http.HttpStatus.NO_CONTENT
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.DayOfWeek
import java.time.LocalTime

@RestController
@RequestMapping("/api/study/blocks")
class StudyBlockController(private val service: StudyBlockService) {

	@GetMapping
	fun list(): List<BlockResponse> = service.list().map(::BlockResponse)

	@PostMapping
	fun create(@RequestBody request: BlockRequest): ResponseEntity<BlockResponse> {
		val block = service.create(request.toDetails())
		return ResponseEntity.created(URI("/api/study/blocks/${block.id}")).body(BlockResponse(block))
	}

	@PutMapping("/{id}")
	fun change(@PathVariable id: Long, @RequestBody request: BlockRequest) =
		BlockResponse(service.change(id, request.toDetails()))

	@DeleteMapping("/{id}")
	@ResponseStatus(NO_CONTENT)
	fun delete(@PathVariable id: Long) = service.delete(id)
}

data class BlockRequest(
	val weekday: DayOfWeek,
	@field:JsonFormat(pattern = "HH:mm") val startTime: LocalTime,
	@field:JsonFormat(pattern = "HH:mm") val endTime: LocalTime,
	val activity: String,
	val courseId: Long? = null,
) {
	fun toDetails() = BlockDetails(weekday, startTime, endTime, activity.trim(), courseId)
}

data class BlockResponse(
	val id: Long,
	val weekday: DayOfWeek,
	@field:JsonFormat(pattern = "HH:mm") val startTime: LocalTime,
	@field:JsonFormat(pattern = "HH:mm") val endTime: LocalTime,
	val activity: String,
	val courseId: Long?,
) {
	constructor(block: StudyBlock) :
		this(block.id, block.weekday, block.startTime, block.endTime, block.activity, block.courseId)
}
