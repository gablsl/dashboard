package dev.athena.auth

import java.time.ZoneId

/** The user of the current request. Features depend on this, not on how the login works. */
interface CurrentUser {
	fun id(): Long
	fun email(): String
	fun timezone(): ZoneId
}
