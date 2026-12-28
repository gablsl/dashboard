package dev.athena.study

import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/** A study rule refused the action. "Sealed" means that all the cases are in this file. */
sealed class StudyRuleException(message: String) : RuntimeException(message)

class ModuleNotFound(moduleId: Long) : StudyRuleException("Module $moduleId is not in this course")

class ModuleAlreadyStarted(title: String) : StudyRuleException("\"$title\" was already started")

class ModuleNotInProgress(title: String) : StudyRuleException("\"$title\" is not in progress")

class AnotherModuleInProgress(title: String) : StudyRuleException("Finish \"$title\" before starting another module")

class BlockNotFound(blockId: Long) : StudyRuleException("Block $blockId does not exist")

class BlockEndsBeforeStart : StudyRuleException("The end time must be after the start time")

class InvalidText(field: String) :
	StudyRuleException("The $field must have 1 to $MAX_TEXT_LENGTH characters, on one line")

class CourseNotFound(courseId: Long) : StudyRuleException("Course $courseId does not exist")

class BlockNotToday(weekday: DayOfWeek) :
	StudyRuleException("This block is for ${weekday.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}, not for today")
