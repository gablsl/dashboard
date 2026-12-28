package dev.athena.study

import java.time.Clock
import java.time.Instant

/** A course and its modules. Every change returns a new course, and the old one stays the same. */
data class Course(val id: Long, val name: String, val modules: List<CourseModule>) {

	fun start(moduleId: Long, clock: Clock): Course {
		val module = find(moduleId)
		if (module.progress != Progress.NotStarted) throw ModuleAlreadyStarted(module.title)

		val current = modules.find { it.progress is Progress.InProgress }
		if (current != null) throw AnotherModuleInProgress(current.title)

		return replace(module.copy(progress = Progress.InProgress(clock.instant())))
	}

	fun finish(moduleId: Long, clock: Clock): Course {
		val module = find(moduleId)
		val progress = module.progress as? Progress.InProgress ?: throw ModuleNotInProgress(module.title)

		// If the computer clock went back, the end would be before the start
		val finishedAt = maxOf(clock.instant(), progress.startedAt)
		return replace(module.copy(progress = Progress.Finished(progress.startedAt, finishedAt)))
	}

	private fun find(moduleId: Long) = modules.find { it.id == moduleId } ?: throw ModuleNotFound(moduleId)

	private fun replace(changed: CourseModule) =
		copy(modules = modules.map { if (it.id == changed.id) changed else it })
}

data class CourseModule(val id: Long, val title: String, val progress: Progress = Progress.NotStarted)

/** Each status carries only the dates it can have, so a wrong combination does not compile. */
sealed interface Progress {
	data object NotStarted : Progress
	data class InProgress(val startedAt: Instant) : Progress
	data class Finished(val startedAt: Instant, val finishedAt: Instant) : Progress
}
