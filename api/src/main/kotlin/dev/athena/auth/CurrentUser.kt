package dev.athena.auth

/** The user of the current request. Features depend on this, not on how the login works. */
fun interface CurrentUser {
	fun id(): Long
}
