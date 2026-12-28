package dev.athena.study

/** A study rule refused the action. "Sealed" means that all the cases are in this file. */
sealed class StudyRuleException(message: String) : RuntimeException(message)

class ModuleNotFound(moduleId: Long) : StudyRuleException("Module $moduleId is not in this course")

class ModuleAlreadyStarted(title: String) : StudyRuleException("\"$title\" was already started")

class ModuleNotInProgress(title: String) : StudyRuleException("\"$title\" is not in progress")

class AnotherModuleInProgress(title: String) : StudyRuleException("Finish \"$title\" before starting another module")
