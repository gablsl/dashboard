package dev.athena.study

import dev.athena.auth.CurrentUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

@Service
@Transactional
class CourseService(
	private val courses: CourseRepository,
	private val currentUser: CurrentUser,
	private val clock: Clock,
) {

	@Transactional(readOnly = true)
	fun list(): List<Course> = courses.findAll(currentUser.id())

	fun create(name: String, moduleTitles: List<String>): Course {
		checkShortText("course name", name)
		moduleTitles.forEach { checkShortText("module title", it) }
		return moduleTitles.fold(courses.insert(currentUser.id(), name), courses::addModule)
	}

	fun addModule(courseId: Long, title: String): Course {
		checkShortText("module title", title)
		return courses.addModule(find(courseId), title)
	}

	fun startModule(courseId: Long, moduleId: Long): Course = save(find(courseId).start(moduleId, clock), moduleId)

	fun finishModule(courseId: Long, moduleId: Long): Course = save(find(courseId).finish(moduleId, clock), moduleId)

	fun delete(courseId: Long) {
		if (!courses.delete(courseId, currentUser.id())) throw CourseNotFound(courseId)
	}

	private fun save(course: Course, moduleId: Long): Course {
		courses.saveProgress(course.modules.first { it.id == moduleId })
		return course
	}

	private fun find(id: Long) = courses.findForChange(id, currentUser.id()) ?: throw CourseNotFound(id)
}
