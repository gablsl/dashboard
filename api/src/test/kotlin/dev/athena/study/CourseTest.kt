package dev.athena.study

import dev.athena.study.Progress.Finished
import dev.athena.study.Progress.InProgress
import dev.athena.study.Progress.NotStarted
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset.UTC
import kotlin.test.assertContains
import kotlin.test.assertEquals

class CourseTest {

	private val january = Instant.parse("2026-01-10T20:00:00Z")
	private val february = Instant.parse("2026-02-10T20:00:00Z")

	@Test
	fun `starting a module saves the start date`() {
		val course = course(NotStarted, NotStarted).start(moduleId = 1, at(january))

		assertEquals(listOf(InProgress(january), NotStarted), course.modules.map { it.progress })
	}

	@Test
	fun `finishing a module keeps the start date and saves the end date`() {
		val course = course(InProgress(january), NotStarted).finish(moduleId = 1, at(february))

		assertEquals(listOf(Finished(january, february), NotStarted), course.modules.map { it.progress })
	}

	@Test
	fun `the next module can start after the current one is finished`() {
		val course = course(InProgress(january), NotStarted)
			.finish(moduleId = 1, at(february))
			.start(moduleId = 2, at(february))

		assertEquals(listOf(Finished(january, february), InProgress(february)), course.modules.map { it.progress })
	}

	@Test
	fun `modules can be started in any order`() {
		val course = course(NotStarted, NotStarted).start(moduleId = 2, at(january))

		assertEquals(listOf(NotStarted, InProgress(january)), course.modules.map { it.progress })
	}

	@Test
	fun `a second module cannot start while another is in progress`() {
		val error = assertThrows<AnotherModuleInProgress> {
			course(InProgress(january), NotStarted).start(moduleId = 2, at(february))
		}

		assertContains(error.message.orEmpty(), "Module 1")
	}

	@Test
	fun `a module in progress cannot start again`() {
		assertThrows<ModuleAlreadyStarted> { course(InProgress(january)).start(moduleId = 1, at(february)) }
	}

	@Test
	fun `a finished module cannot start again`() {
		assertThrows<ModuleAlreadyStarted> { course(Finished(january, january)).start(moduleId = 1, at(february)) }
	}

	@Test
	fun `a module that was not started cannot finish`() {
		assertThrows<ModuleNotInProgress> { course(NotStarted).finish(moduleId = 1, at(february)) }
	}

	@Test
	fun `a finished module cannot finish again`() {
		assertThrows<ModuleNotInProgress> { course(Finished(january, january)).finish(moduleId = 1, at(february)) }
	}

	@Test
	fun `a module from another course is refused`() {
		assertThrows<ModuleNotFound> { course(NotStarted).start(moduleId = 99, at(january)) }
		assertThrows<ModuleNotFound> { course(NotStarted).finish(moduleId = 99, at(january)) }
	}

	@Test
	fun `the end is never before the start, even if the computer clock went back`() {
		val course = course(InProgress(february)).finish(moduleId = 1, at(january))

		assertEquals(Finished(february, february), course.modules.single().progress)
	}

	/** Creates modules with ids 1, 2, 3... */
	private fun course(vararg progress: Progress) = Course(
		id = 1,
		name = "Full Cycle",
		modules = progress.mapIndexed { i, it -> CourseModule(id = i + 1L, title = "Module ${i + 1}", progress = it) },
	)

	private fun at(moment: Instant): Clock = Clock.fixed(moment, UTC)
}
